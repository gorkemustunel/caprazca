package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import com.example.ui.theme.DeepEmerald
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DailyRewardCatalog
import com.example.data.model.UserTaskEntity
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.SkyBlue
import com.example.viewmodel.GameViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(viewModel: GameViewModel) {
    val tasks by viewModel.tasks.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val isClaimedToday by viewModel.isClaimedToday.collectAsState()
    val nextAvailableRewardDay by viewModel.nextAvailableRewardDay.collectAsState()

    val rotationKey = remember {
        SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()).toIntOrNull() ?: 0
    }
    val weeklyRotationKey = remember {
        val formatter = SimpleDateFormat("yyyyww", Locale.US)
        formatter.format(Date()).toIntOrNull() ?: rotationKey / 7
    }
    val dailyTasks = remember(tasks, rotationKey) {
        tasks.filter { it.type == "DAILY" }.rotatingSelection(rotationKey, 5)
    }
    val weeklyTasks = remember(tasks, weeklyRotationKey) {
        tasks.filter { it.type == "WEEKLY" }.rotatingSelection(weeklyRotationKey, 6)
    }
    val dailyReady = dailyTasks.count { it.isCompleted && !it.isClaimed }
    val weeklyReady = weeklyTasks.count { it.isCompleted && !it.isClaimed }

    Scaffold { _ ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = 110.dp)
        ) {
            item {
                DailyLoopCard(
                    streak = progress?.streak ?: 0,
                    isClaimedToday = isClaimedToday,
                    nextAvailableRewardDay = nextAvailableRewardDay,
                    dailyTasks = dailyTasks,
                    weeklyTasks = weeklyTasks,
                    onClaimDailyReward = {
                        val day = nextAvailableRewardDay.takeIf { it > 0 } ?: 1
                        viewModel.claimDailyReward(day)
                    },
                    onClaimReadyTasks = {
                        (dailyTasks + weeklyTasks)
                            .filter { it.isCompleted && !it.isClaimed }
                            .forEach { viewModel.claimTaskReward(it.id) }
                    }
                )
            }

            item {
                SectionHeader(
                    title = "Bugünün Görevleri",
                    subtitle = if (dailyReady > 0) "$dailyReady ödül toplanabilir" else "Her gece yenilenir",
                    color = EmeraldGreen,
                    emoji = "☀️"
                )
            }
            if (dailyTasks.isEmpty()) {
                item { EmptyTasksPlaceholder("Bugün için aktif görev yok.") }
            } else {
                items(dailyTasks, key = { it.id }) { task ->
                    TaskCard(task = task, onClaimClick = { viewModel.claimTaskReward(task.id) })
                }
            }

            item {
                Spacer(modifier = Modifier.height(14.dp))
                SectionHeader(
                    title = "Haftalık Hedefler",
                    subtitle = if (weeklyReady > 0) "$weeklyReady büyük ödül hazır" else "Yeni hafta başında yenilenir",
                    color = SkyBlue,
                    emoji = "🏆"
                )
            }
            if (weeklyTasks.isEmpty()) {
                item { EmptyTasksPlaceholder("Bu hafta için aktif hedef yok.") }
            } else {
                items(weeklyTasks, key = { it.id }) { task ->
                    TaskCard(task = task, onClaimClick = { viewModel.claimTaskReward(task.id) })
                }
            }
        }
    }
}

private fun List<UserTaskEntity>.rotatingSelection(seed: Int, limit: Int): List<UserTaskEntity> {
    val ready = filter { it.isCompleted && !it.isClaimed }
    val active = filter { !it.isClaimed && !it.isCompleted }
    val claimed = filter { it.isClaimed }
    val rotated = (active + claimed).sortedBy { task -> kotlin.math.abs((task.id.hashCode() * 31) + seed) }
    return (ready + rotated)
        .distinctBy { it.id }
        .take(limit.coerceAtLeast(ready.size))
}

@Composable
private fun DailyLoopCard(
    streak: Int,
    isClaimedToday: Boolean,
    nextAvailableRewardDay: Int,
    dailyTasks: List<UserTaskEntity>,
    weeklyTasks: List<UserTaskEntity>,
    onClaimDailyReward: () -> Unit,
    onClaimReadyTasks: () -> Unit
) {
    val readyRewards = (dailyTasks + weeklyTasks).count { it.isCompleted && !it.isClaimed }
    val rewardDay = nextAvailableRewardDay.takeIf { it > 0 } ?: ((streak.coerceAtLeast(1) - 1) % 7) + 1
    val rewardCoins = DailyRewardCatalog.rewards.firstOrNull { it.day == rewardDay }?.coins ?: 40

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(Brush.verticalGradient(listOf(EmeraldGreen, DeepEmerald)))
            .statusBarTop()
            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Görevler", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text("Görevleri bitir, ödülleri topla!", fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f))
            }
            // Seri alevi
            Column(
                Modifier.clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.16f)).padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("🔥", fontSize = 22.sp)
                Text("$streak gün", fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color.White)
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LoopRing("Günlük", dailyTasks.count { it.isCompleted }, dailyTasks.size, Color.White, Modifier.weight(1f))
            LoopRing("Haftalık", weeklyTasks.count { it.isCompleted }, weeklyTasks.size, Color(0xFFBFDBFE), Modifier.weight(1f))
        }

        Spacer(Modifier.height(16.dp))
        DailyRewardStrip(streak = streak, rewardDay = rewardDay, isClaimedToday = isClaimedToday)

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onClaimDailyReward,
                enabled = !isClaimedToday,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldenAmber, contentColor = Color.White,
                    disabledContainerColor = Color.White.copy(alpha = 0.18f), disabledContentColor = Color.White.copy(alpha = 0.75f)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text(if (isClaimedToday) "✓ Sandık alındı" else "🎁 +$rewardCoins Al", fontSize = 13.sp, fontWeight = FontWeight.Black)
            }
            Button(
                onClick = onClaimReadyTasks,
                enabled = readyRewards > 0,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White, contentColor = DeepEmerald,
                    disabledContainerColor = Color.White.copy(alpha = 0.18f), disabledContentColor = Color.White.copy(alpha = 0.75f)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text(if (readyRewards > 0) "Hepsini al ($readyRewards)" else "Hazır ödül yok", fontSize = 13.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun LoopRing(title: String, done: Int, total: Int, color: Color, modifier: Modifier = Modifier) {
    val ratio = if (total == 0) 0f else done.toFloat() / total
    val anim by animateFloatAsState(ratio, tween(900), label = "ring")
    Row(
        modifier.clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.14f)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w = 6.dp.toPx()
                drawArc(Color.White.copy(alpha = 0.22f), 0f, 360f, false, style = Stroke(w))
                drawArc(color, -90f, 360f * anim, false, style = Stroke(w, cap = StrokeCap.Round))
            }
            Text("${(ratio * 100).toInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.White)
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f))
            Text("$done / $total", fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color.White)
        }
    }
}

@Composable
private fun DailyRewardStrip(streak: Int, rewardDay: Int, isClaimedToday: Boolean) {
    val bounce = rememberInfiniteTransition(label = "chest")
    val lift by bounce.animateFloat(0f, -4f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "lift")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("7 günlük seri ödülü", fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color.White)
            Text(
                if (isClaimedToday) "Yarın tekrar gel" else "Bugün $rewardDay. gün",
                fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
            for (day in 1..7) {
                val completed = day < rewardDay || (day == rewardDay && isClaimedToday)
                val active = day == rewardDay && !isClaimedToday
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .graphicsLayer { translationY = if (active) lift.dp.toPx() else 0f }
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when {
                                active -> GoldenAmber
                                completed -> Color.White.copy(alpha = 0.9f)
                                else -> Color.White.copy(alpha = 0.14f)
                            }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        when {
                            completed -> "✅"
                            day == 7 -> "🎁"
                            else -> "🪙"
                        },
                        fontSize = if (day == 7) 18.sp else 15.sp
                    )
                    Text(
                        "$day. gün", fontSize = 9.sp, fontWeight = FontWeight.Black,
                        color = when {
                            active -> Color.White
                            completed -> DeepEmerald
                            else -> Color.White.copy(alpha = 0.8f)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String, color: Color, emoji: String = "") {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (emoji.isNotEmpty()) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) { Text(emoji, fontSize = 18.sp) }
            Spacer(Modifier.width(10.dp))
        }
        Column {
            Text(title, fontSize = 19.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
fun TaskCard(task: UserTaskEntity, onClaimClick: () -> Unit) {
    val progressRatio = (task.currentValue.toFloat() / task.targetValue.toFloat()).coerceIn(0f, 1f)
    val isReadyToClaim = task.isCompleted && !task.isClaimed
    val accent = when {
        task.isClaimed -> Color.Gray
        isReadyToClaim -> EmeraldGreen
        task.type == "WEEKLY" -> SkyBlue
        else -> GoldenAmber
    }

    // Ödül alındığı an (isClaimed false -> true) kısa bir kutlama: kart hafifçe
    // zıplar ve "+XP +Jeton" yazısı yukarı süzülüp kaybolur.
    var wasClaimed by remember(task.id) { mutableStateOf(task.isClaimed) }
    val cardScale = remember(task.id) { Animatable(1f) }
    val floatProgress = remember(task.id) { Animatable(1f) }
    LaunchedEffect(task.isClaimed) {
        if (task.isClaimed && !wasClaimed) {
            launch {
                cardScale.snapTo(0.96f)
                cardScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
            }
            floatProgress.snapTo(0f)
            floatProgress.animateTo(1f, tween(durationMillis = 1100, easing = FastOutSlowInEasing))
        }
        wasClaimed = task.isClaimed
    }

    val anim by animateFloatAsState(progressRatio, tween(700), label = "taskP")
    val pulse = rememberInfiniteTransition(label = "claimPulse")
    val pulseScale by pulse.animateFloat(1f, 1.06f, infiniteRepeatable(tween(550), RepeatMode.Reverse), label = "ps")

    Box {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .scale(cardScale.value),
        colors = CardDefaults.cardColors(
            // Opak renk: yarı saydam kart + gölge, kartın içinde gri bir kutu gibi görünüyordu.
            containerColor = if (isReadyToClaim) Color(0xFFECFDF5) else MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(if (task.isClaimed) 0.dp else 2.dp),
        border = if (isReadyToClaim) BorderStroke(2.dp, EmeraldGreen) else null
    ) {
        Row(Modifier.padding(14.dp).alpha(if (task.isClaimed) 0.55f else 1f), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.22f), accent.copy(alpha = 0.10f)))),
                contentAlignment = Alignment.Center
            ) {
                Text(if (task.isClaimed) "✅" else taskEmoji(task), fontSize = 24.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(task.title, fontWeight = FontWeight.Black, fontSize = 15.sp)
                Text(task.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
                        Box(
                            Modifier.fillMaxHeight().fillMaxWidth(anim).clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.7f), accent)))
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${task.currentValue.coerceAtMost(task.targetValue)}/${task.targetValue}",
                        fontWeight = FontWeight.Black, fontSize = 12.sp, color = accent
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RewardChip(text = "⚡ ${task.rewardXp} XP", color = SkyBlue)
                    RewardChip(text = "🪙 ${task.rewardCoins}", color = RichGoldColor)
                }
            }
            Spacer(Modifier.width(10.dp))
            when {
                task.isClaimed -> ClaimedBadge()
                isReadyToClaim -> Button(
                    onClick = onClaimClick,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.height(44.dp).scale(pulseScale)
                ) {
                    Text("AL 🎁", fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color.White)
                }
                else -> LockedBadge()
            }
        }
    }

    if (floatProgress.value < 1f) {
        val p = floatProgress.value
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer { translationY = -90f * p }
                .alpha(1f - p)
                .clip(RoundedCornerShape(50))
                .background(EmeraldGreen)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = GoldenAmber, modifier = Modifier.size(18.dp))
            Text(
                "+${task.rewardXp} XP  +${task.rewardCoins} Jeton",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
        }
    }
    }
}

@Composable
private fun RewardPill(text: String, color: Color, icon: ImageVector) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(text, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = color)
    }
}

@Composable
fun RewardChip(text: String, color: Color) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(text, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = color)
    }
}

@Composable
private fun ClaimedBadge() {
    Text("Alındı", fontSize = 11.sp, fontWeight = FontWeight.Black, color = EmeraldGreen)
}

@Composable
private fun LockedBadge() {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) { Icon(Icons.Filled.Timer, contentDescription = "Devam ediyor", tint = Color.Gray, modifier = Modifier.size(18.dp)) }
}

private val RichGoldColor = Color(0xFFD97706)

private fun taskEmoji(task: UserTaskEntity): String {
    val t = (task.title + " " + task.description).lowercase()
    return when {
        "hata" in t || "hatasız" in t -> "🎯"
        "ipucu" in t -> "🧠"
        "kelime" in t || "sözlük" in t -> "📖"
        "favori" in t -> "⭐"
        "dakika" in t || "süre" in t || "hızlı" in t -> "⚡"
        "yıldız" in t -> "🌟"
        "tekrar" in t -> "🔁"
        "seri" in t || "gün" in t -> "🔥"
        "bölüm" in t || "bulmaca" in t -> "🧩"
        task.type == "WEEKLY" -> "🏆"
        else -> "✨"
    }
}

@Composable
fun EmptyTasksPlaceholder(message: String = "Aktif görev bulunmuyor.") {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Filled.FactCheck, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(48.dp))
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = message, fontSize = 12.sp, color = Color.Gray, textAlign = TextAlign.Center)
    }
}

private fun List<UserTaskEntity>.completionRatio(): Float {
    if (isEmpty()) return 0f
    return count { it.isCompleted }.toFloat() / size.toFloat()
}

private fun taskIcon(task: UserTaskEntity): ImageVector {
    return when {
        task.id.contains("weekly") -> Icons.Filled.Stars
        task.id.contains("daily_9") -> Icons.Filled.CardGiftcard
        task.id.contains("daily_7") || task.id.contains("weekly_7") -> Icons.Filled.Timer
        task.id.contains("daily_3") || task.id.contains("daily_10") || task.id.contains("daily_11") -> Icons.Filled.MenuBook
        else -> Icons.Filled.FactCheck
    }
}
