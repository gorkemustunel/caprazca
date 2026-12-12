package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.scale
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.theme.*
import com.example.ui.util.cleanTurkishText
import com.example.viewmodel.GameViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(viewModel: GameViewModel) {
    val progress by viewModel.progress.collectAsState()
    val completedCount by viewModel.completedCount.collectAsState()
    val learnedCount by viewModel.learnedCount.collectAsState()
    val totalStars by viewModel.totalStars.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val isClaimedToday by viewModel.isClaimedToday.collectAsState()
    val nextAvailableRewardDay by viewModel.nextAvailableRewardDay.collectAsState()

    val isSoundEnabled by viewModel.soundEnabled.collectAsState()
    val isVibrationEnabled by viewModel.vibrationEnabled.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var showEditNameDialog by remember { mutableStateOf(false) }
    var showEditDinoNameDialog by remember { mutableStateOf(false) }
    var tempName by remember { mutableStateOf("") }
    var tempDinoName by remember { mutableStateOf("") }

    var showResetDialog by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 100.dp)
        ) {
            // Profile Info Box
            progress?.let { prog ->
                ProfileInfoCard(
                    progress = prog,
                    totalStars = totalStars,
                    completedCount = completedCount,
                    learnedCount = learnedCount,
                    onEditNameClick = {
                        tempName = prog.username
                        showEditNameDialog = true
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Dino Evolution Progress Block
                DinoProgressBlock(
                    progress = prog,
                    completedCount = completedCount,
                    totalStars = totalStars,
                    onEditDinoNameClick = {
                        tempDinoName = prog.dinoNickname
                        showEditDinoNameDialog = true
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Daily Reward Grid
                DailyLoginRewardGrid(
                    currentStreak = prog.streak,
                    lastClaimedDay = prog.lastClaimedLoginDay,
                    isClaimedToday = isClaimedToday,
                    nextAvailableDay = nextAvailableRewardDay,
                    onClaimClick = { day ->
                        viewModel.claimDailyReward(day) { result ->
                            coroutineScope.launch {
                                when (result) {
                                    is DailyRewardResult.Claimed -> snackbarHostState.showSnackbar(
                                        "${result.day}. gün ödülü alındı: +${result.coins} jeton".cleanTurkishText()
                                    )
                                    DailyRewardResult.AlreadyClaimedToday -> snackbarHostState.showSnackbar(
                                        "Bugünkü giriş ödülünü zaten aldın.".cleanTurkishText()
                                    )
                                }
                            }
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Notifications log (Event Log)
            NotificationLogBlock(
                notifications = notifications,
                onClearAll = { viewModel.clearAllNotifications() }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Settings Block
            SettingsBlock(
                isSoundEnabled = isSoundEnabled,
                onSoundToggle = { viewModel.setSoundEnabled(it) },
                isVibrationEnabled = isVibrationEnabled,
                onVibrationToggle = { viewModel.setVibrationEnabled(it) },
                onResetClick = { showResetDialog = true }
            )
        }
    }

    // Edit Name Dialog
    if (showEditNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text("Kullanıcı Adını Düzenle".cleanTurkishText(), fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = tempName,
                    onValueChange = { tempName = it },
                    label = { Text("Kullanıcı Adı".cleanTurkishText()) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (tempName.isNotBlank()) {
                            viewModel.updateProfile(tempName, "ic_avatar_default")
                            showEditNameDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                ) {
                    Text("Kaydet")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text("İptal".cleanTurkishText(), color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    // Dino Name Dialog
    if (showEditDinoNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditDinoNameDialog = false },
            title = { Text("Dinozorunun Adını Değiştir".cleanTurkishText(), fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = tempDinoName,
                    onValueChange = { tempDinoName = it },
                    label = { Text("Dino Adı (2-14 karakter)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (tempDinoName.length in 2..14) {
                            viewModel.renameDino(tempDinoName)
                            showEditDinoNameDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DinoMint)
                ) {
                    Text("Kaydet")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDinoNameDialog = false }) {
                    Text("İptal".cleanTurkishText(), color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    // Reset Progress Dialog
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("İlerlemeyi Sıfırla?".cleanTurkishText(), fontWeight = FontWeight.Bold, color = ErrorRed) },
            text = { Text("Tüm çözülen bulmacalar, toplanan jetonlar, kelimeler ve başarımlar tamamen silinecektir. Bu işlem geri alınamaz!".cleanTurkishText()) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetAllProgress()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) {
                    Text("Sıfırla".cleanTurkishText())
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Vazgeç".cleanTurkishText(), color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }
}

@Composable
fun DinoProgressBlock(
    progress: UserProgressEntity,
    completedCount: Int,
    totalStars: Int,
    onEditDinoNameClick: () -> Unit
) {
    val currentStage = DinoStage.safeValueOf(progress.dinoStage)
    val nextMilestone = DinoEvolutionPlan.nextMilestone(completedCount)
    val prevTarget = DinoEvolutionPlan.milestones.lastOrNull { it.completedLevels <= completedCount }?.completedLevels ?: 0
    val stageRatio = if (nextMilestone == null) 1f
        else ((completedCount - prevTarget).toFloat() / (nextMilestone.completedLevels - prevTarget)).coerceIn(0f, 1f)
    val animRatio by animateFloatAsState(stageRatio, tween(900), label = "dinoRatio")
    val levelsLeft = ((nextMilestone?.completedLevels ?: completedCount) - completedCount).coerceAtLeast(0)

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        // Dinozor sahnesi
        Box(
            Modifier
                .fillMaxWidth()
                .height(190.dp)
                .background(Brush.verticalGradient(listOf(Color(0xFFDDF7EE), Color(0xFFB8EBD8))))
        ) {
            // zemin tepesi
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(46.dp)
                    .clip(RoundedCornerShape(topStart = 120.dp, topEnd = 120.dp))
                    .background(DinoMint.copy(alpha = 0.45f))
            )
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    currentStage.displayName.cleanTurkishText().uppercase(),
                    fontSize = 11.sp, fontWeight = FontWeight.Black, color = DeepEmerald, letterSpacing = 1.5.sp,
                    modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.75f)).padding(horizontal = 10.dp, vertical = 4.dp)
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onEditDinoNameClick) {
                    Icon(Icons.Filled.DriveFileRenameOutline, "Adını değiştir", tint = DeepEmerald, modifier = Modifier.size(20.dp))
                }
            }
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)) {
                DinoAnimatedCharacter(size = 130.dp, stage = currentStage, completedLevels = completedCount, mood = "Calm")
            }
        }

        Column(Modifier.padding(18.dp)) {
            Text(progress.dinoNickname.cleanTurkishText(), fontSize = 22.sp, fontWeight = FontWeight.Black)
            Text(currentStage.description.cleanTurkishText(), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))

            Spacer(Modifier.height(14.dp))

            // Aşama yolu
            val stages = DinoStage.entries
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                stages.forEachIndexed { i, st ->
                    val reached = st.ordinal <= currentStage.ordinal
                    val isCurrent = st == currentStage
                    Box(
                        Modifier.size(if (isCurrent) 34.dp else 26.dp).clip(CircleShape)
                            .background(if (reached) DinoMint else MaterialTheme.colorScheme.surfaceVariant)
                            .border(if (isCurrent) 3.dp else 0.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            when (st) {
                                DinoStage.EGG -> "🥚"; DinoStage.TINY_BABY -> "🐣"; DinoStage.GROWING_BABY -> "🦖"
                                DinoStage.EXPLORER -> "🎒"; DinoStage.SCHOLAR -> "📚"; DinoStage.MASTER -> "👑"
                            },
                            fontSize = if (isCurrent) 16.sp else 12.sp,
                            modifier = Modifier.then(if (reached) Modifier else Modifier.scale(0.9f))
                        )
                    }
                    if (i < stages.lastIndex) {
                        Box(
                            Modifier.weight(1f).height(4.dp).padding(horizontal = 2.dp).clip(CircleShape)
                                .background(if (st.ordinal < currentStage.ordinal) DinoMint else MaterialTheme.colorScheme.surfaceVariant)
                        )
                    }
                }
            }

            if (nextMilestone != null) {
                Spacer(Modifier.height(16.dp))
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(DinoMint.copy(alpha = 0.10f)).padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🎁", fontSize = 20.sp)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(nextMilestone.title.cleanTurkishText(), fontSize = 14.sp, fontWeight = FontWeight.Black, color = DeepEmerald)
                            Text(nextMilestone.description.cleanTurkishText(), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(Color.White)) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(animRatio).clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(DinoMint, EmeraldGreen))))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (levelsLeft == 1) "Sadece 1 bölüm kaldı!" else "$levelsLeft bölüm sonra",
                        fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DeepEmerald
                    )
                }
            } else {
                Spacer(Modifier.height(12.dp))
                Text("👑 En yüksek forma ulaştı!", fontWeight = FontWeight.Black, color = GoldenAmber)
            }
        }
    }
}

@Composable
fun EvolutionRequirementRow(label: String, current: Int, target: Int) {
    val isMet = current >= target
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isMet) Icons.Filled.CheckCircle else Icons.Filled.Circle,
            contentDescription = null,
            tint = if (isMet) EmeraldGreen else Color.Gray.copy(alpha = 0.3f),
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = "${label.cleanTurkishText()}: $current / $target", fontSize = 11.sp, color = if (isMet) TextDark else Color.Gray)
    }
}

@Composable
fun ProfileInfoCard(
    progress: UserProgressEntity,
    totalStars: Int = 0,
    completedCount: Int = 0,
    learnedCount: Int = 0,
    onEditNameClick: () -> Unit
) {
    val nextLevelXp = progress.level * 200
    val ratio = (progress.xp.toFloat() / nextLevelXp).coerceIn(0f, 1f)
    val animRatio by animateFloatAsState(ratio, tween(900), label = "xp")

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(Brush.verticalGradient(listOf(EmeraldGreen, DeepEmerald)))
            .statusBarTop()
            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Box(
                    Modifier.size(84.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f))
                        .border(3.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    DinoHeadAvatar(
                        size = 72.dp,
                        stage = DinoStage.safeValueOf(progress.dinoStage),
                        completedLevels = completedCount
                    )
                }
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(GoldenAmber)
                        .border(2.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${progress.level}", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color.White)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        progress.username.cleanTurkishText(), fontSize = 21.sp, fontWeight = FontWeight.Black, color = Color.White,
                        maxLines = 1, modifier = Modifier.weight(1f, fill = false)
                    )
                    IconButton(onClick = onEditNameClick, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Filled.Edit, "Düzenle".cleanTurkishText(), tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
                    }
                }
                Text(
                    "Seviye ${progress.level} Çaprazcı".cleanTurkishText(), fontSize = 12.sp, fontWeight = FontWeight.Black, color = DeepEmerald,
                    modifier = Modifier.clip(CircleShape).background(Color.White).padding(horizontal = 10.dp, vertical = 3.dp)
                )
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(animRatio).clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(GoldenAmber, Color(0xFFFFE08A)))))
                }
                Spacer(Modifier.height(4.dp))
                Text("${progress.xp} / $nextLevelXp XP", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.85f))
            }
        }

        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroStat("🔥", "${progress.streak}", "Gün seri", Modifier.weight(1f))
            HeroStat("🪙", "${progress.coins}", "Jeton", Modifier.weight(1f))
            HeroStat("⭐", "$totalStars", "Yıldız", Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroStat("🧩", "$completedCount", "Bölüm", Modifier.weight(1f))
            HeroStat("📖", "$learnedCount", "Kelime", Modifier.weight(1f))
            HeroStat("❤️", "${progress.hearts}", "Can", Modifier.weight(1f))
        }
    }
}

@Composable
private fun HeroStat(emoji: String, value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.15f)).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(emoji, fontSize = 18.sp)
        Text(value, fontSize = 17.sp, fontWeight = FontWeight.Black, color = Color.White)
        Text(label, fontSize = 10.sp, color = Color.White.copy(alpha = 0.8f))
    }
}

@Composable
fun DailyLoginRewardGrid(
    currentStreak: Int,
    lastClaimedDay: Int,
    isClaimedToday: Boolean,
    nextAvailableDay: Int,
    onClaimClick: (Int) -> Unit
) {
    val activeDay = when {
        nextAvailableDay in 1..7 -> nextAvailableDay
        isClaimedToday && lastClaimedDay in 1..7 -> lastClaimedDay
        currentStreak > 0 -> ((currentStreak - 1) % 7) + 1
        else -> 1
    }
    val activeRewardCoins = DailyRewardCatalog.rewards.firstOrNull { it.day == activeDay }?.coins ?: 40

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Günlük Giriş Ödülü".cleanTurkishText(),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = if (isClaimedToday) {
                            "Bugün +$activeRewardCoins jeton aldın.".cleanTurkishText()
                        } else {
                            "Kazanılan Seri: $currentStreak Gün".cleanTurkishText()
                        },
                        fontSize = 11.sp,
                        fontWeight = if (isClaimedToday) FontWeight.Bold else FontWeight.Normal,
                        color = if (isClaimedToday) EmeraldGreen else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }

                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = EmeraldGreen,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 7 Days Grid Row layout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (day in 1..7) {
                    val rewardCoins = DailyRewardCatalog.rewards.firstOrNull { it.day == day }?.coins ?: 40
                    val isClaimed = if (isClaimedToday) {
                        day <= activeDay
                    } else {
                        day < activeDay
                    }
                    val isAvailable = !isClaimedToday && day == activeDay

                    val dayBg = when {
                        isClaimed -> EmeraldGreen.copy(alpha = 0.1f)
                        isAvailable -> GoldenAmber.copy(alpha = 0.15f)
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    }

                    val dayBorder = when {
                        isClaimed -> EmeraldGreen
                        isAvailable -> GoldenAmber
                        else -> Color.Transparent
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(2.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(dayBg)
                            .border(1.dp, dayBorder, RoundedCornerShape(8.dp))
                            .clickable(enabled = isAvailable) { onClaimClick(day) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Gün $day".cleanTurkishText(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isClaimed) EmeraldGreen else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Icon(
                            imageVector = if (day == 7) Icons.Filled.CardGiftcard else Icons.Filled.MonetizationOn,
                            contentDescription = null,
                            tint = if (isClaimed) EmeraldGreen else if (isAvailable) GoldenAmber else Color.Gray,
                            modifier = Modifier.size(if (day == 7) 20.dp else 16.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = (if (day == 7) "Hazine" else "+$rewardCoins").cleanTurkishText(),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isClaimed) EmeraldGreen else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (isClaimedToday) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    color = EmeraldGreen.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.22f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Ödül hesabına eklendi: +$activeRewardCoins jeton".cleanTurkishText(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldGreen
                        )
                    }
                }
            }

            Button(
                onClick = { onClaimClick(activeDay) },
                enabled = !isClaimedToday,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = if (isClaimedToday) Icons.Filled.CheckCircle else Icons.Filled.CardGiftcard,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = (if (isClaimedToday) "BUGÜN +$activeRewardCoins JETON ALINDI" else "$activeDay. GÜN ÖDÜLÜNÜ AL").cleanTurkishText(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun PlayerStatsBlock(
    completedCount: Int,
    learnedCount: Int,
    xp: Int
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Öğrenim İstatistikleri".cleanTurkishText(),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatBadge(
                    title = "Çözülen Bölüm".cleanTurkishText(),
                    value = "$completedCount / 100",
                    icon = Icons.Filled.Explore,
                    color = SkyBlue
                )
                StatBadge(
                    title = "Öğrenilen Kelime".cleanTurkishText(),
                    value = "$learnedCount Kelime",
                    icon = Icons.Filled.MenuBook,
                    color = EmeraldGreen
                )
                StatBadge(
                    title = "Toplam Skor",
                    value = "$xp XP",
                    icon = Icons.Filled.EmojiEvents,
                    color = GoldenAmber
                )
            }
        }
    }
}

@Composable
fun RowScope.StatBadge(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .padding(4.dp)
            .background(color.copy(alpha = 0.05f), RoundedCornerShape(10.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title.cleanTurkishText(),
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            textAlign = TextAlign.Center
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = color,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun NotificationLogBlock(
    notifications: List<NotificationEntity>,
    onClearAll: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                text = "Aktivite Günlüğü".cleanTurkishText(),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
                if (notifications.isNotEmpty()) {
                    TextButton(onClick = onClearAll) {
                        Text("Temizle".cleanTurkishText(), fontSize = 11.sp, color = ErrorRed)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (notifications.isEmpty()) {
                Text(
                    text = "Henüz kaydedilmiş aktivite bulunmuyor.".cleanTurkishText(),
                    fontSize = 11.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 140.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    notifications.forEach { notif ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val cleanTitle = notif.title.cleanTurkishText()
                            val isAchievement = cleanTitle.contains("Başarım", ignoreCase = true)
                            val isTask = cleanTitle.contains("Görev", ignoreCase = true)
                            val isLevel = cleanTitle.contains("Seviye", ignoreCase = true) || cleanTitle.contains("Can", ignoreCase = true)

                            Icon(
                                imageVector = when {
                                    isAchievement -> Icons.Filled.EmojiEvents
                                    isTask -> Icons.Filled.CheckCircle
                                    isLevel -> Icons.Filled.Explore
                                    else -> Icons.Filled.Info
                                },
                                contentDescription = null,
                                tint = when {
                                    isAchievement -> GoldenAmber
                                    isTask -> SkyBlue
                                    isLevel -> EmeraldGreen
                                    else -> Color.Gray
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = notif.message.cleanTurkishText(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = formatTimestamp(notif.timestamp),
                                    fontSize = 9.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsBlock(
    isSoundEnabled: Boolean,
    onSoundToggle: (Boolean) -> Unit,
    isVibrationEnabled: Boolean,
    onVibrationToggle: (Boolean) -> Unit,
    onResetClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Ayarlar".cleanTurkishText(),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Sound Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Ses Efektleri".cleanTurkishText(), fontSize = 13.sp)
                }
                Switch(
                    checked = isSoundEnabled,
                    onCheckedChange = onSoundToggle,
                    colors = SwitchDefaults.colors(checkedThumbColor = EmeraldGreen)
                )
            }

            // Vibration Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Vibration, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Titreşim".cleanTurkishText(), fontSize = 13.sp)
                }
                Switch(
                    checked = isVibrationEnabled,
                    onCheckedChange = onVibrationToggle,
                    colors = SwitchDefaults.colors(checkedThumbColor = EmeraldGreen)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            // Danger action (Reset)
            Button(
                onClick = onResetClick,
                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed.copy(alpha = 0.15f)),
                border = BorderStroke(1.dp, ErrorRed),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Tüm İlerlemeyi Sıfırla".cleanTurkishText(), color = ErrorRed, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

fun formatTimestamp(timestamp: Long): String {
    // Elegant fallback formatting
    return "Şimdi"
}
