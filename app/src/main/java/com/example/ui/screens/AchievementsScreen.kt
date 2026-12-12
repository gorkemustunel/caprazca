package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.AchievementEntity
import com.example.data.model.DinoStage
import com.example.ui.theme.*
import com.example.viewmodel.GameViewModel

private val EpicPurple = Color(0xFF8B5CF6)

private fun rarityColor(rarity: String) = when (rarity) {
    "COMMON" -> EmeraldGreen
    "RARE" -> SkyBlue
    "EPIC" -> EpicPurple
    else -> GoldenAmber
}

private fun rarityLabel(rarity: String) = when (rarity) {
    "COMMON" -> "Sıradan"
    "RARE" -> "Nadir"
    "EPIC" -> "Destansı"
    else -> "Efsanevi"
}

private fun badgeEmoji(a: AchievementEntity): String = when (a.id) {
    "first_step" -> "👣"; "warm_up" -> "🔥"; "puzzle_lover" -> "🧩"; "crossword_master" -> "👑"
    "first_word" -> "✏️"; "word_hunter" -> "🏹"; "word_hoarder" -> "💎"
    "perfect_clean" -> "✨"; "perfect_streak" -> "🌟"; "no_hints" -> "🧠"; "own_master" -> "🦾"
    "fast_thinker" -> "⚡"; "time_lord" -> "⏳"
    "first_fav" -> "⭐"; "fav_collector" -> "🗂️"; "learned_50" -> "📘"; "learned_100" -> "🎓"
    "three_days" -> "📅"; "seven_days" -> "🗓️"
    "world_1_clear" -> "🌿"; "world_2_clear" -> "🏜️"; "world_3_clear" -> "🌋"
    "night_owl" -> "🦉"; "early_bird" -> "🐦"
    else -> when (a.category) {
        "Progress" -> "🏆"; "Vocabulary" -> "📖"; "Skill" -> "🎯"; "Time" -> "⏱️"
        "Dictionary" -> "📚"; "Streak" -> "🔥"; "Theme" -> "🗺️"; else -> "🎖️"
    }
}

private fun ratio(a: AchievementEntity) =
    if (a.targetValue <= 0) 0f else (a.currentValue.toFloat() / a.targetValue).coerceIn(0f, 1f)

@Composable
fun AchievementsScreen(viewModel: GameViewModel) {
    val achievements by viewModel.achievements.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val completedLevels by viewModel.completedCount.collectAsState()
    val stage = DinoStage.safeValueOf(progress?.dinoStage ?: DinoStage.EGG.name)

    val visible = remember(achievements) { achievements.filter { it.id != "hints_used_stat" } }
    val unlocked = remember(visible) {
        visible.filter { it.isUnlocked }.sortedByDescending { it.unlockedAt }
    }
    val locked = remember(visible) {
        visible.filter { !it.isUnlocked }.sortedWith(
            compareBy<AchievementEntity> { it.isSecret }.thenByDescending { ratio(it) }
        )
    }
    val earnedCoins = unlocked.sumOf { it.rewardCoins }
    val earnedXp = unlocked.sumOf { it.rewardXp }
    var selected by remember { mutableStateOf<AchievementEntity?>(null) }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 100.dp),
        horizontalArrangement = Arrangement.spacedBy(0.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            TrophyHeader(
                unlocked = unlocked.size, total = visible.size,
                coins = earnedCoins, xp = earnedXp,
                stage = stage, completedLevels = completedLevels
            )
        }
        if (unlocked.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) { SectionTitle("🏅 Kazandıkların", "${unlocked.size}") }
            items(unlocked, key = { it.id }) { a -> BadgeTile(a, Modifier.padding(horizontal = 7.dp)) { selected = a } }
        }
        item(span = { GridItemSpan(maxLineSpan) }) { SectionTitle("🔒 Sıradaki Rozetler", "${locked.size}") }
        items(locked, key = { it.id }) { a -> BadgeTile(a, Modifier.padding(horizontal = 7.dp)) { selected = a } }
    }

    selected?.let { BadgeDetailDialog(it) { selected = null } }
}

@Composable
private fun TrophyHeader(unlocked: Int, total: Int, coins: Int, xp: Int, stage: DinoStage, completedLevels: Int) {
    val target = if (total == 0) 0f else unlocked.toFloat() / total
    val anim by animateFloatAsState(target, tween(900, easing = FastOutSlowInEasing), label = "ring")
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(Brush.verticalGradient(listOf(EmeraldGreen, DeepEmerald)))
            .statusBarTop()
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Text("Rozet Koleksiyonu", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Color.White)
        Text("Hedefleri tamamla, vitrinini doldur!", fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f))
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(110.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = 10.dp.toPx()
                    drawArc(Color.White.copy(alpha = 0.2f), 0f, 360f, false, style = Stroke(w))
                    drawArc(
                        Brush.sweepGradient(listOf(GoldenAmber, Color(0xFFFFE08A), GoldenAmber)),
                        -90f, 360f * anim, false, style = Stroke(w, cap = StrokeCap.Round)
                    )
                }
                DinoHeadAvatar(size = 78.dp, stage = stage, completedLevels = completedLevels)
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$unlocked", fontSize = 38.sp, fontWeight = FontWeight.Black, color = Color.White)
                    Text(" / $total", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.padding(bottom = 6.dp))
                }
                Text("rozet açıldı", fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f))
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HeaderPill("🪙 $coins")
                    HeaderPill("⚡ $xp XP")
                }
            }
        }
    }
}

@Composable
private fun HeaderPill(text: String) {
    Text(
        text, fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color.White,
        modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.18f)).padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
private fun SectionTitle(title: String, count: String) {
    Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Text(count, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f))
    }
}

@Composable
private fun BadgeMedal(a: AchievementEntity, size: androidx.compose.ui.unit.Dp) {
    val color = rarityColor(a.rarity)
    val secretLocked = a.isSecret && !a.isUnlocked
    val shine = rememberInfiniteTransition(label = "shine")
    val wobble by shine.animateFloat(
        -4f, 4f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "w"
    )
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        if (!a.isUnlocked && !secretLocked) {
            // ilerleme halkası
            val r = ratio(a)
            Canvas(Modifier.fillMaxSize()) {
                val w = 4.dp.toPx()
                drawArc(Color.LightGray.copy(alpha = 0.35f), 0f, 360f, false, style = Stroke(w))
                drawArc(color, -90f, 360f * r, false, style = Stroke(w, cap = StrokeCap.Round))
            }
        }
        Box(
            Modifier
                .size(size * 0.82f)
                .rotate(if (a.isUnlocked) wobble else 0f)
                .clip(CircleShape)
                .background(
                    if (a.isUnlocked) Brush.linearGradient(listOf(color.copy(alpha = 0.55f), color))
                    else Brush.linearGradient(listOf(Color(0xFFE5E7EB), Color(0xFFD1D5DB)))
                )
                .border(3.dp, if (a.isUnlocked) Color.White.copy(alpha = 0.8f) else Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (secretLocked) "❓" else badgeEmoji(a),
                fontSize = (size.value * 0.36f).sp,
                modifier = Modifier.alpha(if (a.isUnlocked) 1f else 0.45f)
            )
        }
        if (!a.isUnlocked) {
            Box(
                Modifier.align(Alignment.BottomEnd).size(size * 0.3f).clip(CircleShape).background(Color(0xFF6B7280)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Lock, null, tint = Color.White, modifier = Modifier.size(size * 0.17f)) }
        }
    }
}

@Composable
private fun BadgeTile(a: AchievementEntity, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val secretLocked = a.isSecret && !a.isUnlocked
    val near = !a.isUnlocked && !secretLocked && ratio(a) >= 0.7f
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                if (a.isUnlocked) rarityColor(a.rarity).copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BadgeMedal(a, 64.dp)
        Spacer(Modifier.height(8.dp))
        Text(
            if (secretLocked) "Gizli" else a.title,
            fontSize = 12.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
            color = if (a.isUnlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
        Spacer(Modifier.height(4.dp))
        when {
            a.isUnlocked -> Text(rarityLabel(a.rarity), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = rarityColor(a.rarity))
            secretLocked -> Text("???", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
            near -> Text("Az kaldı!", fontSize = 10.sp, fontWeight = FontWeight.Black, color = GoldenAmber)
            else -> Text("${a.currentValue}/${a.targetValue}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
        }
    }
}

@Composable
private fun BadgeDetailDialog(a: AchievementEntity, onDismiss: () -> Unit) {
    val secretLocked = a.isSecret && !a.isUnlocked
    val color = rarityColor(a.rarity)
    val pop = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .scale(pop.value)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BadgeMedal(a, 120.dp)
            Spacer(Modifier.height(14.dp))
            Text(if (secretLocked) "Gizli Rozet" else a.title, fontSize = 22.sp, fontWeight = FontWeight.Black)
            Text(
                rarityLabel(a.rarity).uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Black, color = color, letterSpacing = 2.sp,
                modifier = Modifier.padding(top = 4.dp).clip(CircleShape).background(color.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 3.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                if (secretLocked) "Bu rozet bir sürpriz. Oynamaya devam et, belki kendiliğinden açılır!" else a.description,
                fontSize = 14.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
            )
            if (!a.isUnlocked && !secretLocked) {
                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(ratio(a)).clip(CircleShape).background(color))
                }
                Text("${a.currentValue} / ${a.targetValue}", fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    color = Color.Gray, modifier = Modifier.padding(top = 4.dp))
            }
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.clip(RoundedCornerShape(14.dp)).background(GoldenAmber.copy(alpha = 0.12f)).padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    (if (a.isUnlocked) "Kazanıldı: " else "Ödül: ") + "🪙 ${a.rewardCoins}  ⚡ ${a.rewardXp} XP",
                    fontSize = 13.sp, fontWeight = FontWeight.Black, color = RichGold
                )
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
            ) { Text("TAMAM", fontWeight = FontWeight.Black) }
        }
    }
}
