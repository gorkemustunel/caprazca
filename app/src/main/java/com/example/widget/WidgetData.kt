package com.example.widget

import android.content.Context
import com.example.R
import com.example.data.db.AppDatabase
import com.example.data.model.DinoStage
import com.example.data.model.WordEntity
import com.example.data.repository.DictionaryData
import com.example.data.repository.LevelsData
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Widget'ın gösterdiği her şey oyunun kendi Room veritabanından okunur;
 * widget'a özel ikinci bir ilerleme kaynağı yoktur.
 */
data class WidgetSnapshot(
    val dinoImageRes: Int,
    val dinoName: String,
    val wordEnglish: String,
    val wordTurkish: String,
    val wordExample: String,
    val streak: Int,
    val playerLevel: Int,
    val xp: Int,
    val xpToNext: Int,
    val nextLevelTitle: String?,
    val nextLevelNumber: Int?,
    val worldCompleted: Int,
    val worldTotal: Int,
    val revealed: Boolean
)

/** Yerel saate göre gün (minSdk 24 uyumlu; java.time kullanılmaz). */
data class WidgetDay(val key: String, val dayNumber: Long) {
    companion object {
        fun today(now: Date = Date(), zone: TimeZone = TimeZone.getDefault()): WidgetDay {
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = zone }
            val cal = Calendar.getInstance(zone).apply { time = now }
            val localMillis = now.time + zone.getOffset(now.time)
            return WidgetDay(format.format(cal.time), Math.floorDiv(localMillis, 86_400_000L))
        }
    }
}

object WidgetData {
    private const val PREFS = "caprazca_widget"
    private const val KEY_REVEALED_DATE = "revealed_date"

    /** Günün kelimesi: tarihe göre belirlenir, gün içinde değişmez, herkes aynı kelimeyi görür. */
    fun wordOfTheDay(words: List<WordEntity>, day: WidgetDay): WordEntity? {
        val candidates = words
            .filter { "_" !in it.id && it.english.length in 3..12 && it.turkish.isNotBlank() }
            .sortedBy { it.id }
        if (candidates.isEmpty()) return null
        val index = Math.floorMod(day.dayNumber, candidates.size.toLong()).toInt()
        return candidates[index]
    }

    fun isRevealedToday(context: Context, today: WidgetDay = WidgetDay.today()): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_REVEALED_DATE, null) == today.key

    fun markRevealedToday(context: Context, today: WidgetDay = WidgetDay.today()) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_REVEALED_DATE, today.key).apply()
    }

    private fun dinoImageRes(stage: DinoStage): Int = when (stage) {
        DinoStage.EGG -> R.drawable.dino_egg
        DinoStage.TINY_BABY, DinoStage.GROWING_BABY -> R.drawable.dino_baby
        DinoStage.EXPLORER -> R.drawable.dino_explorer
        DinoStage.SCHOLAR -> R.drawable.dino_scholar
        DinoStage.MASTER -> R.drawable.dino_master
    }

    /** Veritabanından okur. Arka plan iş parçacığında çağrılmalıdır. */
    suspend fun load(context: Context, today: WidgetDay = WidgetDay.today()): WidgetSnapshot {
        val db = AppDatabase.getDatabase(context)
        val progress = db.userProgressDao().getProgressDirect()
        val dbWords = db.wordDao().getAllWords()
        val words = dbWords.ifEmpty { DictionaryData.getPreloadedWords() }
        val word = wordOfTheDay(words, today)

        val levels = LevelsData.getLevels()
        val completedIds = db.levelStateDao().getAllLevelStatesSync()
            .filter { it.completed }
            .map { it.levelId }
            .toSet()
        val highest = progress?.highestUnlockedLevelId ?: 1
        val next = levels
            .filter { !it.isChest && it.id <= highest && it.id !in completedIds }
            .minByOrNull { it.id }
            ?: levels.firstOrNull { it.id == highest && !it.isChest }
        val worldId = next?.worldId ?: levels.firstOrNull { it.id == highest }?.worldId ?: 1
        val worldLevels = levels.filter { it.worldId == worldId && !it.isChest }

        val playerLevel = progress?.level ?: 1
        return WidgetSnapshot(
            dinoImageRes = dinoImageRes(DinoStage.safeValueOf(progress?.dinoStage ?: "EGG")),
            dinoName = progress?.dinoNickname ?: "Mino",
            wordEnglish = word?.english?.replaceFirstChar { it.titlecase(Locale.ENGLISH) } ?: "Adventure",
            wordTurkish = word?.turkish ?: "Macera",
            wordExample = word?.exampleSentence.orEmpty(),
            streak = progress?.streak ?: 0,
            playerLevel = playerLevel,
            xp = progress?.xp ?: 0,
            // Oyundaki seviye atlama eşiğiyle aynı (GameRepository.completeLevel: seviye * 200)
            xpToNext = playerLevel * 200,
            nextLevelTitle = next?.title,
            nextLevelNumber = next?.levelNumber,
            worldCompleted = worldLevels.count { it.id in completedIds },
            worldTotal = worldLevels.size,
            revealed = isRevealedToday(context, today)
        )
    }
}
