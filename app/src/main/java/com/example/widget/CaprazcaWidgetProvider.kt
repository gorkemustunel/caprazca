package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Ana ekran widget'ı. Boyuta göre içerik açılır:
 *  - küçük (2x2): dino, günün kelimesi, Türkçe anlam düğmesi, seri
 *  - orta (4x2): + seviye/XP, sıradaki bölüm, "Oyna"
 *  - büyük (4x3+): + dünya ilerlemesi, örnek cümle, sözlük kısayolu
 */
class CaprazcaWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        renderAsync(context, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        renderAsync(context, intArrayOf(appWidgetId))
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REVEAL) {
            WidgetData.markRevealedToday(context)
            refresh(context)
            return
        }
        super.onReceive(context, intent)
    }

    private fun renderAsync(context: Context, ids: IntArray) {
        if (ids.isEmpty()) return
        val pending = goAsync()
        scope.launch {
            try {
                val snapshot = WidgetData.load(context.applicationContext)
                val manager = AppWidgetManager.getInstance(context)
                for (id in ids) {
                    manager.updateAppWidget(id, buildViews(context, manager, id, snapshot))
                }
            } catch (e: Exception) {
                android.util.Log.e("CaprazcaWidget", "Widget güncellenemedi", e)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REVEAL = "com.example.widget.ACTION_REVEAL"
        const val EXTRA_OPEN = "widget_open"
        const val OPEN_PLAY = "play"
        const val OPEN_DICTIONARY = "dictionary"

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        /** Oyun durumu değiştiğinde (bölüm bitti, seri arttı...) tüm widget'ları yeniler. */
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, CaprazcaWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val intent = Intent(context, CaprazcaWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }

        private fun openAppIntent(context: Context, target: String?, requestCode: Int): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                if (target != null) putExtra(EXTRA_OPEN, target)
            }
            return PendingIntent.getActivity(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun revealIntent(context: Context): PendingIntent {
            val intent = Intent(context, CaprazcaWidgetProvider::class.java).setAction(ACTION_REVEAL)
            return PendingIntent.getBroadcast(
                context, 10, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        internal fun buildViews(context: Context, manager: AppWidgetManager, id: Int, s: WidgetSnapshot): RemoteViews {
            val options = manager.getAppWidgetOptions(id)
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 110)
            val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
            val isMedium = minWidth >= 220
            val isLarge = isMedium && minHeight >= 200

            val views = RemoteViews(context.packageName, R.layout.widget_caprazca)
            views.setImageViewResource(R.id.widget_dino, s.dinoImageRes)
            views.setTextViewText(R.id.widget_word, "“${s.wordEnglish}”")
            views.setTextViewText(
                R.id.widget_streak,
                if (s.streak > 0) "🔥 ${s.streak} günlük seri!" else "🔥 Bugün seriyi başlat!"
            )

            if (s.revealed) {
                views.setTextViewText(R.id.widget_meaning, s.wordTurkish)
                views.setInt(R.id.widget_meaning, "setBackgroundResource", R.drawable.widget_meaning_revealed_bg)
                views.setOnClickPendingIntent(R.id.widget_meaning, openAppIntent(context, OPEN_DICTIONARY, 2))
            } else {
                views.setTextViewText(R.id.widget_meaning, "? Türkçe anlamını gör")
                views.setInt(R.id.widget_meaning, "setBackgroundResource", R.drawable.widget_meaning_bg)
                views.setOnClickPendingIntent(R.id.widget_meaning, revealIntent(context))
            }

            views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context, null, 1))

            // Orta ve büyük
            views.setViewVisibility(R.id.widget_side, if (isMedium) View.VISIBLE else View.GONE)
            if (isMedium) {
                val xpPct = if (s.xpToNext > 0) (s.xp * 100 / s.xpToNext).coerceIn(0, 100) else 0
                views.setTextViewText(R.id.widget_level, "Sv. ${s.playerLevel}  ·  ${s.xp}/${s.xpToNext} XP")
                views.setProgressBar(R.id.widget_xp_bar, 100, xpPct, false)
                views.setTextViewText(
                    R.id.widget_next,
                    if (s.nextLevelTitle != null) "Sıradaki: ${s.nextLevelNumber}. ${s.nextLevelTitle}" else "Tüm bölümler tamam!"
                )
                views.setOnClickPendingIntent(R.id.widget_play, openAppIntent(context, OPEN_PLAY, 3))
            }

            views.setViewVisibility(R.id.widget_large, if (isLarge) View.VISIBLE else View.GONE)
            if (isLarge) {
                views.setTextViewText(R.id.widget_world, "Dünya ilerlemesi: ${s.worldCompleted}/${s.worldTotal} bölüm")
                views.setProgressBar(
                    R.id.widget_world_bar, s.worldTotal.coerceAtLeast(1), s.worldCompleted, false
                )
                views.setTextViewText(
                    R.id.widget_example,
                    if (s.revealed && s.wordExample.isNotBlank()) s.wordExample else "${s.dinoName} seni bekliyor!"
                )
                views.setOnClickPendingIntent(R.id.widget_dictionary, openAppIntent(context, OPEN_DICTIONARY, 4))
            }
            return views
        }
    }
}
