package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.example.data.model.*
import com.example.data.repository.EconomyConfig
import com.example.data.repository.LevelsData
import com.example.ui.theme.*
import com.example.viewmodel.*
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

// Theme Colors
val CleanBgColor = Color(0xFFE6F6EE)
val PathStoneColor1 = Color(0xFFB8BEC1)
val PathStoneColor2 = Color(0xFFAEB5B8)
val PathStoneColor3 = Color(0xFFC5C9CB)
val PathStoneColor4 = Color(0xFF9FA7AA)
val LevelNodeGreen = Color(0xFF2EBD8A)
val WorldCardBg = Color(0xFFE8F5E9)
val WorldCardBorder = Color(0xFF81C784)
val TextDark = Color(0xFF2C3E50)
val GrassGreen = Color(0xFF689F38)
val BossPurple = Color(0xFF8E44AD)
val StreakOrange = Color(0xFFFF7A1A)

data class StoneData(
    val progress: Float,
    val lateralOffset: Float,
    val width: Float,
    val height: Float,
    val rotation: Float,
    val shapeVariant: Int,
    val color: Color
)

/** Her dünyanın renkleri, ikonları ve metinleri. */
data class WorldTheme(
    val id: Int,
    val name: String,
    val subtitle: String,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val hill: Color,
    val accent: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val icon: ImageVector,
    val decorIcons: List<ImageVector>
)

object WorldThemes {
    val all: List<WorldTheme> = listOf(
        WorldTheme(
            1, "Yeşil Vadi", "Minik Dino'nun ilk macerası",
            Color(0xFFD8F1E7), Color(0xFFEAF7EF), Color(0xFFDCEFE5),
            Color(0xFF7DBA84), Color(0xFF2EBD8A), Color(0xFFE8F5E9), Color(0xFF81C784),
            Icons.Filled.Park,
            listOf(Icons.Filled.Park, Icons.Filled.Forest, Icons.Filled.Grass, Icons.Filled.Terrain)
        ),
        WorldTheme(
            2, "Kristal Mağara", "Parlayan taşların arasında",
            Color(0xFFE6E0F5), Color(0xFFF1EDFA), Color(0xFFE2DAF2),
            Color(0xFF8E7CC3), Color(0xFF7E57C2), Color(0xFFF1ECFA), Color(0xFFB39DDB),
            Icons.Filled.Diamond,
            listOf(Icons.Filled.Diamond, Icons.Filled.AutoAwesome, Icons.Filled.Terrain, Icons.Filled.Diamond)
        ),
        WorldTheme(
            3, "Lav Dağı", "Sıcak taşlara dikkat!",
            Color(0xFFFBE3D6), Color(0xFFFDF0E8), Color(0xFFF8DCCB),
            Color(0xFFE07A4F), Color(0xFFE8663D), Color(0xFFFFF1E8), Color(0xFFFFAB91),
            Icons.Filled.LocalFireDepartment,
            listOf(Icons.Filled.LocalFireDepartment, Icons.Filled.Terrain, Icons.Filled.Whatshot, Icons.Filled.Terrain)
        ),
        WorldTheme(
            4, "Gökyüzü Adaları", "Bulutların üstünde",
            Color(0xFFDDEFFC), Color(0xFFEEF7FE), Color(0xFFD6EAFA),
            Color(0xFF7FB3E0), Color(0xFF3B8FD9), Color(0xFFEAF4FD), Color(0xFF90CAF9),
            Icons.Filled.Cloud,
            listOf(Icons.Filled.Cloud, Icons.Filled.Air, Icons.Filled.Cloud, Icons.Filled.WbSunny)
        ),
        WorldTheme(
            5, "Kayıp Şehir", "Antik sırlar seni bekliyor",
            Color(0xFFF3EBD9), Color(0xFFFAF5EA), Color(0xFFEFE4CC),
            Color(0xFFC2A46B), Color(0xFFB8892E), Color(0xFFFBF5E8), Color(0xFFD7C08A),
            Icons.Filled.AccountBalance,
            listOf(Icons.Filled.AccountBalance, Icons.Filled.Museum, Icons.Filled.HistoryEdu, Icons.Filled.AccountBalance)
        )
    )

    fun forWorld(worldId: Int): WorldTheme = all.getOrNull(worldId - 1) ?: all.last()
}

data class WorldStats(val completed: Int, val total: Int, val stars: Int, val maxStars: Int)

/** Düğümün yatay kayması (dp). Patika, düğüm ve Dino aynı formülü kullanır. */
fun nodeCurve(levelId: Int): Float = sin(levelId.toFloat() * 0.7f) * 70f

/** Dino'nun düğümün yanında durduğu yatay konum (dp). */
fun dinoOffsetX(levelId: Int): Float {
    val curve = nodeCurve(levelId)
    return if (curve > 0) curve - 92f else curve + 92f
}

/** İki ardışık düğüm arasındaki yaklaşık dikey mesafe (dp) — Dino yürüyüşü için. */
private const val DINO_WALK_DISTANCE = 215f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    viewModel: GameViewModel,
    onNavigateToGame: (Int) -> Unit
) {
    val progress by viewModel.progress.collectAsState()
    val levelStates by viewModel.levelStates.collectAsState()
    val totalStars by viewModel.totalStars.collectAsState()
    val completedCount by viewModel.completedCount.collectAsState()
    val tasks by viewModel.tasks.collectAsState()

    val levels = remember { LevelsData.getLevels() }
    val listState = rememberLazyListState()

    var selectedLevelForDialog by remember { mutableStateOf<PuzzleLevel?>(null) }
    var showNoHeartsDialog by remember { mutableStateOf(false) }
    var claimedChestRewards by remember { mutableStateOf<ChestClaimResult?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val startLevelResult by viewModel.startLevelResult.collectAsState()

    val currentLevelId = progress?.highestUnlockedLevelId ?: 1
    val currentIndex = levels.indexOfFirst { it.id == currentLevelId }
    val currentLevel = levels.getOrNull(currentIndex)

    val stateById = remember(levelStates) { levelStates.associateBy { it.levelId } }
    val worldStats = remember(stateById, levels) {
        levels.groupBy { it.worldId }.mapValues { (_, worldLevels) ->
            val playable = worldLevels.filter { !it.isChest }
            WorldStats(
                completed = worldLevels.count { stateById[it.id]?.completed == true },
                total = worldLevels.size,
                stars = playable.sumOf { stateById[it.id]?.stars ?: 0 },
                maxStars = playable.size * 3
            )
        }
    }

    // Günlük hedef: "2 bulmaca tamamla" görevi
    val dailyGoalTask = tasks.firstOrNull { it.id == "daily_1" }

    // Dino yürüyüşü: en yüksek açık bölüm arttıysa, Dino önceki bölümden yeni bölüme yürür.
    var walkFromLevelId by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(currentLevelId, progress != null) {
        if (progress == null) return@LaunchedEffect
        val last = viewModel.mapLastSeenLevelId
        if (last in 1 until currentLevelId) walkFromLevelId = last
        viewModel.mapLastSeenLevelId = currentLevelId
    }

    LaunchedEffect(startLevelResult) {
        if (startLevelResult == LevelStartResult.Started) {
            selectedLevelForDialog = null
            viewModel.clearStartLevelResult()
            onNavigateToGame(0)
        } else if (startLevelResult == LevelStartResult.NotEnoughLives) {
            showNoHeartsDialog = true
            viewModel.clearStartLevelResult()
        }
    }

    // Sadece açık bölüm değişince kaydır (jeton/XP değişiminde harita zıplamasın)
    LaunchedEffect(currentLevelId) {
        if (currentIndex >= 0) {
            listState.animateScrollToItem((currentIndex - 1).coerceAtLeast(0))
        }
    }

    // Ekranda görünen dünyaya göre arka plan
    val visibleWorldId by remember {
        derivedStateOf { levels.getOrNull(listState.firstVisibleItemIndex + 1)?.worldId ?: 1 }
    }
    val visibleTheme = WorldThemes.forWorld(visibleWorldId)
    val bgTop by animateColorAsState(visibleTheme.bgTop, tween(700), label = "bgTop")
    val bgMid by animateColorAsState(visibleTheme.bgMid, tween(700), label = "bgMid")
    val bgBottom by animateColorAsState(visibleTheme.bgBottom, tween(700), label = "bgBottom")
    val dayPhase = rememberDayPhase()
    val itemPx = with(LocalDensity.current) { DINO_WALK_DISTANCE.dp.toPx() }

    fun openLevel(level: PuzzleLevel) {
        if (level.isChest) {
            viewModel.claimChestReward(level.id) { claimedChestRewards = it }
        } else {
            selectedLevelForDialog = level
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopPlayerBar(
                progress = progress,
                totalStars = totalStars,
                completedLevels = completedCount,
                dailyGoalDone = dailyGoalTask?.currentValue,
                dailyGoalTarget = dailyGoalTask?.targetValue,
                onBuyHeartClick = { viewModel.buyHeart() }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Brush.verticalGradient(colors = listOf(bgTop, bgMid, bgBottom)))
        ) {
            // Arka plan katmanları: paralaks manzara -> gün ışığı tonu -> ortam animasyonları
            ParallaxLandscape(
                scrollPx = { listState.firstVisibleItemIndex * itemPx + listState.firstVisibleItemScrollOffset },
                theme = visibleTheme
            )
            DayTintOverlay(dayPhase)
            AmbientLayer(visibleTheme, dayPhase)

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("map_lazy_column"),
                contentPadding = PaddingValues(top = 12.dp, bottom = 140.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items(levels.size) { index ->
                    val level = levels[index]
                    val theme = WorldThemes.forWorld(level.worldId)
                    val levelState = stateById[level.id]

                    val isUnlocked = level.id <= currentLevelId
                    val isCurrent = level.id == currentLevelId
                    val isCompleted = levelState?.completed == true
                    val stars = levelState?.stars ?: 0

                    val isWorldStart = index == 0 || levels[index - 1].worldId != level.worldId
                    val worldLocked = level.id > currentLevelId
                    val previousLevel = levels.getOrNull(index - 1)

                    Box(modifier = Modifier.fillMaxWidth()) {
                        // Yol kenarı sahne objeleri (ağaç, kristal, sütun...)
                        SceneryProps(levelId = level.id, theme = theme, modifier = Modifier.matchParentSize())

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Dünya başlığı ve dünyalar arası kapı
                            if (isWorldStart) {
                                if (index > 0) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    WorldGateArt(theme = theme, locked = worldLocked)
                                }
                                WorldHeaderCard(
                                    theme = theme,
                                    stats = worldStats[level.worldId] ?: WorldStats(0, 0, 0, 0),
                                    lockedHint = if (worldLocked && previousLevel != null) {
                                        "Kilidi açmak için ${previousLevel.levelNumber}. bölümü bitir: ${previousLevel.title}"
                                    } else null
                                )
                            }

                            // Level Node Row with Dino
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isCurrent) {
                                    val fromLevel = walkFromLevelId
                                    val isWalkIn = fromLevel != null && fromLevel == level.id - 1
                                    val walkX = remember(level.id) {
                                        Animatable(if (isWalkIn) dinoOffsetX(level.id - 1) else dinoOffsetX(level.id))
                                    }
                                    val walkY = remember(level.id) {
                                        Animatable(if (isWalkIn) -DINO_WALK_DISTANCE else 0f)
                                    }
                                    LaunchedEffect(level.id, fromLevel) {
                                        if (isWalkIn) {
                                            walkX.snapTo(dinoOffsetX(level.id - 1))
                                            walkY.snapTo(-DINO_WALK_DISTANCE)
                                            launch {
                                                walkX.animateTo(dinoOffsetX(level.id), tween(1300, easing = FastOutSlowInEasing))
                                            }
                                            walkY.animateTo(0f, tween(1300, easing = FastOutSlowInEasing))
                                            walkFromLevelId = null
                                        } else {
                                            walkX.snapTo(dinoOffsetX(level.id))
                                            walkY.snapTo(0f)
                                        }
                                    }
                                    // Yürürken küçük zıplamalar
                                    val hop = if (walkY.value != 0f) -abs(sin(walkY.value / 18f)) * 10f else 0f
                                    DinoMascot(
                                        stage = DinoStage.safeValueOf(progress?.dinoStage ?: "EGG"),
                                        completedLevels = completedCount,
                                        isFacingLeft = nodeCurve(level.id) < 0,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .offset(x = walkX.value.dp, y = (12f + walkY.value + hop).dp)
                                            .zIndex(2f)
                                    )
                                }

                                // Rare Egg Decoration
                                if (level.id % 20 == 12) {
                                    DinoEggDecoration(
                                        modifier = Modifier
                                            .align(if (level.id % 2 != 0) Alignment.CenterEnd else Alignment.CenterStart)
                                            .padding(horizontal = 70.dp)
                                    )
                                }

                                LevelNode(
                                    level = level,
                                    isUnlocked = isUnlocked,
                                    isCurrent = isCurrent,
                                    isCompleted = isCompleted,
                                    stars = stars,
                                    theme = theme,
                                    onClick = { if (isUnlocked) openLevel(level) }
                                )
                            }

                            // Path between levels
                            if (index < levels.size - 1) {
                                LevelPath(
                                    levelId = level.id,
                                    isPassed = level.id < currentLevelId,
                                    isCurrentPath = level.id == currentLevelId - 1,
                                    accent = theme.accent
                                )
                            }
                        }
                    }
                }
            }

            // Sabit "Oyna" düğmesi: sıradaki bölüme tek dokunuşla git
            val showPlayButton = currentLevel != null &&
                !(stateById[currentLevel.id]?.completed == true && currentIndex == levels.lastIndex)
            if (showPlayButton && currentLevel != null) {
                val playTheme = WorldThemes.forWorld(currentLevel.worldId)
                Button(
                    onClick = {
                        scope.launch { listState.animateScrollToItem((currentIndex - 1).coerceAtLeast(0)) }
                        openLevel(currentLevel)
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 32.dp, end = 32.dp, bottom = 16.dp)
                        .fillMaxWidth()
                        .height(52.dp)
                        .shadow(8.dp, RoundedCornerShape(26.dp))
                        .testTag("map_play_button"),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = playTheme.accent)
                ) {
                    Icon(
                        imageVector = if (currentLevel.isChest) Icons.Filled.Redeem else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (currentLevel.isChest) "Sandığı Aç" else "Bölüm ${currentLevel.levelNumber}: ${currentLevel.title}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    // Dialogs
    selectedLevelForDialog?.let { level ->
        LevelDetailsDialog(
            level = level,
            bestTime = levelStates.find { it.levelId == level.id }?.bestTime,
            onDismiss = { selectedLevelForDialog = null },
            onPlayClick = { viewModel.requestStartLevel(level.id, LevelStartReason.MAP) },
            stage = DinoStage.safeValueOf(progress?.dinoStage ?: "EGG"),
            completedLevels = completedCount
        )
    }

    if (showNoHeartsDialog) {
        NoHeartsDialog(
            onDismiss = { showNoHeartsDialog = false },
            onBuyHeart = {
                viewModel.buyHeart { success ->
                    scope.launch {
                        if (success) {
                            showNoHeartsDialog = false
                            snackbarHostState.showSnackbar("Can alındı! ${EconomyConfig.HEART_COST} jeton harcandı.")
                        } else {
                            snackbarHostState.showSnackbar("Can alınamadı. Jetonun yetersiz olabilir veya canların dolu.")
                        }
                    }
                }
            },
            onFreeHeart = {
                viewModel.claimFreeDailyHeart { success ->
                    scope.launch {
                        if (success) {
                            showNoHeartsDialog = false
                            snackbarHostState.showSnackbar("Günlük bonus can alındı.")
                        } else {
                            snackbarHostState.showSnackbar("Bonus can bugün alınmış olabilir veya canların dolu.")
                        }
                    }
                }
            }
        )
    }

    claimedChestRewards?.let { result ->
        ChestRewardsDialog(result, onDismiss = { claimedChestRewards = null })
    }

    // Dino Evolution Celebration Dialog
    progress?.let { prog ->
        if (prog.lastEvolutionSeen == "PENDING_HATCHING") {
            DinoHatchingDialog(onNicknameChosen = { nickname ->
                viewModel.renameDino(nickname)
                viewModel.markEvolutionAsSeen()
            })
        } else if (prog.lastEvolutionSeen.startsWith("PENDING_")) {
            val milestone = DinoEvolutionPlan.milestones.firstOrNull { it.pendingKey == prog.lastEvolutionSeen }
            if (milestone?.stage != null) {
                DinoEvolutionDialog(
                    newStage = milestone.stage,
                    completedLevels = completedCount,
                    onDismiss = { viewModel.markEvolutionAsSeen() }
                )
            } else if (milestone != null) {
                DinoMilestoneDialog(
                    milestone = milestone,
                    stage = DinoStage.safeValueOf(prog.dinoStage),
                    completedLevels = completedCount,
                    onDismiss = { viewModel.markEvolutionAsSeen() }
                )
            } else {
                viewModel.markEvolutionAsSeen()
            }
        }
    }
}

@Composable
fun PrehistoricBackground(listState: LazyListState, theme: WorldTheme = WorldThemes.forWorld(1)) {
    val scrollOffset = listState.firstVisibleItemIndex * 200 + listState.firstVisibleItemScrollOffset
    val hillColor by animateColorAsState(theme.hill, tween(700), label = "hill")

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val farHill = Path().apply {
                moveTo(0f, size.height * 0.18f)
                cubicTo(size.width * 0.25f, size.height * 0.08f, size.width * 0.45f, size.height * 0.28f, size.width * 0.72f, size.height * 0.15f)
                cubicTo(size.width * 0.88f, size.height * 0.08f, size.width, size.height * 0.16f, size.width, size.height * 0.16f)
                lineTo(size.width, 0f)
                lineTo(0f, 0f)
                close()
            }
            drawPath(farHill, hillColor.copy(alpha = 0.13f))

            val width = size.width.toInt().coerceAtLeast(1)
            val height = size.height.toInt().coerceAtLeast(1)
            repeat(18) { i ->
                val x = ((i * 73) % width).toFloat()
                val y = ((i * 211 + scrollOffset / 3) % height).toFloat()
                drawOval(
                    color = hillColor.copy(alpha = 0.10f),
                    topLeft = Offset(x, y),
                    size = Size(24.dp.toPx(), 10.dp.toPx())
                )
            }
        }

        repeat(10) { i ->
            val yPos = (i * 900).dp - (scrollOffset * 0.15f).dp
            val isLeft = i % 2 == 0

            Box(
                modifier = Modifier
                    .offset(x = if (isLeft) (-10).dp else 300.dp, y = yPos)
                    .alpha(0.06f)
            ) {
                Icon(
                    imageVector = theme.decorIcons[i % theme.decorIcons.size],
                    contentDescription = null,
                    modifier = Modifier.size(120.dp),
                    tint = theme.accent
                )
            }
        }
    }
}

@Composable
fun WorldHeaderCard(theme: WorldTheme, stats: WorldStats, lockedHint: String? = null) {
    Card(
        modifier = Modifier
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = theme.cardBg),
        border = BorderStroke(1.5.dp, theme.cardBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(theme.accent.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(theme.icon, null, tint = theme.accent, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Dünya ${theme.id}: ${theme.name}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Text(text = theme.subtitle, fontSize = 11.sp, color = TextDark.copy(alpha = 0.6f))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${stats.completed}/${stats.total}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = theme.accent
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Star, null, tint = GoldenAmber, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "${stats.stars}/${stats.maxStars}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark.copy(alpha = 0.7f)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (lockedHint != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lock, null, tint = Color.Gray, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(lockedHint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.Gray)
                }
            } else {
                LinearProgressIndicator(
                    progress = { if (stats.total > 0) stats.completed.toFloat() / stats.total else 0f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = theme.accent,
                    trackColor = theme.accent.copy(alpha = 0.15f)
                )
            }
        }
    }
}

/** İki bölüm arasındaki yol: geçilen kısım dolu ve renkli, kilitli kısım kesik çizgili. */
@Composable
fun LevelPath(levelId: Int, isPassed: Boolean, isCurrentPath: Boolean, accent: Color) {
    val curve1 = nodeCurve(levelId)
    val curve2 = nodeCurve(levelId + 1)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val startX = size.width / 2 + curve1.dp.toPx()
            val endX = size.width / 2 + curve2.dp.toPx()
            val startY = -8.dp.toPx()
            val endY = size.height + 8.dp.toPx()
            val midY = size.height / 2

            val path = Path().apply {
                moveTo(startX, startY)
                cubicTo(startX, midY, endX, midY, endX, endY)
            }

            if (isPassed) {
                drawPath(path, accent.copy(alpha = 0.22f), style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round))
                drawPath(path, accent.copy(alpha = 0.85f), style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round))
            } else {
                drawPath(path, Color.Gray.copy(alpha = 0.10f), style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round))
                drawPath(
                    path,
                    Color.Gray.copy(alpha = 0.45f),
                    style = Stroke(
                        width = 4.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 10.dp.toPx()))
                    )
                )
            }

            // Mevcut bölüme giden yolda Dino'nun ayak izleri
            if (isCurrentPath) {
                val measure = PathMeasure()
                measure.setPath(path, false)
                val length = measure.length
                for (i in 1..3) {
                    val pos = measure.getPosition(length * i / 4f)
                    val side = if (i % 2 == 0) 9f else -9f
                    drawFootprint(pos.x + side, pos.y)
                }
            }
        }
    }
}

@Composable
fun LevelNode(
    level: PuzzleLevel,
    isUnlocked: Boolean,
    isCurrent: Boolean,
    isCompleted: Boolean,
    stars: Int,
    theme: WorldTheme = WorldThemes.forWorld(level.worldId),
    onClick: () -> Unit
) {
    val curveFactor = nodeCurve(level.id)
    val chestReady = level.isChest && isUnlocked && !isCompleted
    val nodeSize: Dp = when {
        level.isBoss -> 80.dp
        level.isChest -> 70.dp
        else -> 64.dp
    }
    val nodeColor = when {
        !isUnlocked -> Color.LightGray
        level.isBoss -> BossPurple
        level.isChest -> GoldenAmber
        else -> theme.accent
    }

    val transition = rememberInfiniteTransition("node_${level.id}")
    val pulse by transition.animateFloat(1f, 1.10f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), "pulse")
    val wobble by transition.animateFloat(-7f, 7f, infiniteRepeatable(tween(380, easing = FastOutSlowInEasing), RepeatMode.Reverse), "wobble")

    Column(
        modifier = Modifier
            .offset(x = curveFactor.dp)
            .clickable(enabled = isUnlocked) { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            // Boss için parıltı
            if (level.isBoss && isUnlocked) {
                Box(
                    modifier = Modifier
                        .size(nodeSize + 26.dp)
                        .scale(pulse)
                        .background(
                            Brush.radialGradient(listOf(BossPurple.copy(alpha = 0.35f), Color.Transparent)),
                            CircleShape
                        )
                )
            }

            // Mevcut bölüm / açılmayı bekleyen sandık için nabız halkası
            if ((isCurrent && !level.isChest) || chestReady) {
                Box(
                    modifier = Modifier
                        .size(nodeSize + 14.dp)
                        .scale(pulse)
                        .border(1.5.dp, nodeColor.copy(0.35f), CircleShape)
                )
            }

            Box(
                modifier = Modifier
                    .size(nodeSize)
                    .rotate(if (chestReady) wobble else 0f)
                    .shadow(elevation = if (isCurrent || chestReady) 8.dp else 4.dp, shape = CircleShape)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isUnlocked) 0.34f else 0.18f),
                                nodeColor
                            )
                        ),
                        shape = CircleShape
                    )
                    .border(width = 2.dp, color = Color.White.copy(0.58f), shape = CircleShape)
                    .border(width = 0.8.dp, color = nodeColor.copy(alpha = 0.45f), shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                when {
                    level.isChest -> Icon(
                        imageVector = if (isCompleted) Icons.Filled.Check else Icons.Filled.Redeem,
                        contentDescription = "Sandık",
                        tint = Color.White.copy(alpha = if (isUnlocked) 1f else 0.75f),
                        modifier = Modifier.size(32.dp)
                    )
                    level.isBoss -> Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = "Boss",
                        tint = Color.White.copy(alpha = if (isUnlocked) 1f else 0.75f),
                        modifier = Modifier.size(36.dp)
                    )
                    isCurrent -> Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Oyna",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                    else -> Text(
                        text = "${level.levelNumber}",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White.copy(alpha = if (isUnlocked) 1f else 0.85f)
                    )
                }
            }

            // Köşe rozetleri
            if (isCompleted && !level.isChest) {
                Icon(
                    Icons.Filled.CheckCircle, null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.BottomEnd)
                        .offset((-4).dp, (-4).dp)
                        .background(theme.accent, CircleShape)
                )
            } else if (!isUnlocked) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .align(Alignment.BottomEnd)
                        .offset((-2).dp, (-2).dp)
                        .background(Color.Gray, CircleShape)
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Lock, null, tint = Color.White, modifier = Modifier.size(12.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isCurrent && !level.isChest) "${level.levelNumber}. ${level.title}" else level.title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = when {
                !isUnlocked -> Color.Gray
                level.isBoss -> BossPurple
                else -> TextDark
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 140.dp)
        )

        if (isUnlocked && !level.isChest) {
            Row(horizontalArrangement = Arrangement.Center) {
                repeat(3) { i ->
                    Icon(
                        imageVector = if (i < stars) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = null,
                        tint = if (i < stars) GoldenAmber else Color.Gray.copy(alpha = 0.3f),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TopPlayerBar(
    progress: UserProgressEntity?,
    totalStars: Int,
    completedLevels: Int,
    dailyGoalDone: Int? = null,
    dailyGoalTarget: Int? = null,
    onBuyHeartClick: () -> Unit
) {
    val playerLevel = progress?.level ?: 1
    val xp = progress?.xp ?: 0
    val xpTarget = playerLevel * 200

    Surface(tonalElevation = 6.dp, shadowElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .background(DinoMint.copy(0.1f), CircleShape)
                            .border(2.dp, DinoMint, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        DinoCharacter(size = 34.dp, stage = DinoStage.safeValueOf(progress?.dinoStage ?: "EGG"), completedLevels = completedLevels)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            progress?.username ?: "Çaprazca Gezgini",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LinearProgressIndicator(
                                progress = { (xp.toFloat() / xpTarget.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                modifier = Modifier.width(56.dp).height(5.dp).clip(CircleShape),
                                color = DinoMint,
                                trackColor = Color.LightGray.copy(0.3f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Sv. $playerLevel · $xp/$xpTarget XP",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark.copy(alpha = 0.6f),
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row {
                    StatBadge(Icons.Filled.Favorite, "${progress?.hearts ?: 5}", HeartRed, onBuyHeartClick)
                    Spacer(modifier = Modifier.width(8.dp))
                    StatBadge(Icons.Filled.Egg, "${progress?.coins ?: 0}", GoldenAmber)
                    Spacer(modifier = Modifier.width(8.dp))
                    StatBadge(Icons.Filled.Star, "$totalStars", GoldenAmber)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                StreakChip(streak = progress?.streak ?: 0)
                if (dailyGoalDone != null && dailyGoalTarget != null && dailyGoalTarget > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    DailyGoalChip(done = dailyGoalDone, target = dailyGoalTarget)
                }
            }
        }
    }
}

@Composable
fun StreakChip(streak: Int) {
    val active = streak > 0
    Row(
        modifier = Modifier
            .background(if (active) StreakOrange.copy(alpha = 0.12f) else Color.LightGray.copy(alpha = 0.2f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.LocalFireDepartment,
            contentDescription = "Seri",
            tint = if (active) StreakOrange else Color.Gray,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "$streak gün seri",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) TextDark else Color.Gray
        )
    }
}

@Composable
fun DailyGoalChip(done: Int, target: Int) {
    val clamped = done.coerceIn(0, target)
    val finished = clamped >= target
    Row(
        modifier = Modifier
            .background(DinoMint.copy(alpha = 0.12f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(18.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { clamped.toFloat() / target },
                modifier = Modifier.fillMaxSize(),
                color = DinoMint,
                strokeWidth = 3.dp,
                trackColor = DinoMint.copy(alpha = 0.2f)
            )
            if (finished) {
                Icon(Icons.Filled.Check, null, tint = DinoMint, modifier = Modifier.size(11.dp))
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (finished) "Günlük hedef tamam!" else "Günlük hedef $clamped/$target bölüm",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
    }
}

@Composable
fun StatBadge(icon: ImageVector, value: String, color: Color, onClick: (() -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = if (onClick != null) Modifier.clickable { onClick() } else Modifier) {
        Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(2.dp))
        Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = TextDark)
    }
}

fun androidx.compose.ui.graphics.drawscope.DrawScope.drawOrganicStone(
    stone: StoneData,
    x: Float,
    y: Float,
    isPassed: Boolean
) {
    val path = Path()
    val w = stone.width.dp.toPx()
    val h = stone.height.dp.toPx()

    when (stone.shapeVariant) {
        0 -> {
            path.moveTo(-w/2, 0f)
            path.quadraticTo(-w/2, -h/2, 0f, -h/1.7f)
            path.quadraticTo(w/2, -h/2.3f, w/2.1f, 0f)
            path.quadraticTo(w/1.9f, h/2, 0f, h/2.2f)
            path.quadraticTo(-w/2.2f, h/2.1f, -w/2, 0f)
        }
        1 -> {
            path.moveTo(0f, -h/2)
            path.quadraticTo(w/2.2f, h/2.4f, w/2.8f, h/2)
            path.lineTo(-w/2.8f, h/2.1f)
            path.quadraticTo(-w/2.2f, h/2.4f, 0f, -h/2)
        }
        2 -> {
            path.moveTo(-w/3.5f, -h/2)
            path.lineTo(w/3f, -h/2.3f)
            path.lineTo(w/2.1f, h/2)
            path.lineTo(-w/2.2f, h/1.8f)
            path.close()
        }
        3 -> {
            val s = 0.75f
            path.moveTo(-w*s/2, -h*s/3)
            path.lineTo(w*s/3, -h*s/2)
            path.lineTo(w*s/2, h*s/4)
            path.lineTo(-w*s/4, h*s/2)
            path.close()
        }
        4 -> {
            path.moveTo(-w/2, h/3)
            path.lineTo(-w/3.2f, -h/2.2f)
            path.quadraticTo(0f, -h/1.4f, w/2, 0f)
            path.lineTo(w/3.5f, h/2.1f)
            path.close()
        }
        else -> {
            path.addOval(androidx.compose.ui.geometry.Rect(Offset(-w/2.2f, -h/2.5f), Size(w/2.4f, h/2.4f)))
            path.addOval(androidx.compose.ui.geometry.Rect(Offset(w/12f, h/12f), Size(w/3.2f, h/3.2f)))
        }
    }

    val baseColor = if (isPassed) stone.color.copy(0.6f) else stone.color

    drawContext.canvas.save()
    drawContext.canvas.translate(x, y)
    drawContext.canvas.rotate(stone.rotation)

    // Shadow
    drawContext.canvas.translate(2.5f, 2.5f)
    drawPath(path, Color.Black.copy(0.08f))
    drawContext.canvas.translate(-2.5f, -2.5f)

    // Fill
    drawPath(path, baseColor)

    // Top light highlight
    drawPath(path, Color.White.copy(0.12f), style = Stroke(width = 2f))

    drawContext.canvas.restore()
}

fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFootprint(x: Float, y: Float) {
    val c = DinoMint.copy(0.25f)
    drawCircle(c, radius = 5f, center = Offset(x, y))
    drawCircle(c, radius = 3.5f, center = Offset(x - 6f, y - 5f))
    drawCircle(c, radius = 3.5f, center = Offset(x + 6f, y - 5f))
}

fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMiniGrass(x: Float, y: Float) {
    val p = Path()
    p.moveTo(0f, 0f)
    p.quadraticTo(-4f, -12f, -8f, -18f)
    p.moveTo(0f, 0f)
    p.quadraticTo(0f, -15f, 2f, -22f)
    p.moveTo(0f, 0f)
    p.quadraticTo(4f, -10f, 10f, -16f)
    drawContext.canvas.save()
    drawContext.canvas.translate(x, y)
    drawPath(p, GrassGreen.copy(0.35f), style = Stroke(width = 3f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
    drawContext.canvas.restore()
}

@Composable
fun DinoMascot(stage: DinoStage, completedLevels: Int = 0, isFacingLeft: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition("dino")
    val bounce by transition.animateFloat(0f, -6f, infiniteRepeatable(tween(900), RepeatMode.Reverse), "bounce")

    Box(
        modifier = modifier
            .width(72.dp)
            .height(66.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .width(42.dp)
                .height(9.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.10f))
        )
        DinoCharacter(
            size = 58.dp,
            stage = stage,
            completedLevels = completedLevels,
            isFacingLeft = isFacingLeft,
            modifier = Modifier.offset(y = bounce.dp)
        )
    }
}

@Composable
fun DinoEggDecoration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(30.dp)) {
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(w/2, 0f)
            cubicTo(w*0.95f, 0f, w, h*0.65f, w/2, h)
            cubicTo(0f, h*0.65f, w*0.05f, 0f, w/2, 0f)
        }
        drawPath(p, EggCream)
        drawCircle(DinoMint.copy(0.3f), radius = w*0.18f, center = Offset(w*0.35f, h*0.45f))
        drawCircle(DinoSpike.copy(0.3f), radius = w*0.12f, center = Offset(w*0.65f, h*0.65f))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LevelDetailsDialog(level: PuzzleLevel, bestTime: Int?, onDismiss: () -> Unit, onPlayClick: () -> Unit, stage: DinoStage = DinoStage.EGG, completedLevels: Int = 0) {
    val avgLength = remember(level.wordIds) {
        level.wordIds.map { it.length }.average().takeIf { !it.isNaN() } ?: 0.0
    }
    val minWordLength = remember(level.wordIds) { level.wordIds.minOfOrNull { it.length } ?: 0 }
    val maxWordLength = remember(level.wordIds) { level.wordIds.maxOfOrNull { it.length } ?: 0 }
    val difficulty = when {
        level.isBoss -> "Boss"
        avgLength <= 4.5 -> "Kolay"
        avgLength <= 6.5 -> "Orta"
        else -> "Zor"
    }
    val estimatedTime = when (difficulty) {
        "Kolay" -> "1-2 dk"
        "Orta" -> "2-4 dk"
        "Boss" -> "4-6 dk"
        else -> "3-5 dk"
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                DinoCharacter(size = 80.dp, stage = stage, completedLevels = completedLevels)
                Spacer(Modifier.height(12.dp))
                Text("Bölüm ${level.levelNumber}", fontSize = 20.sp, fontWeight = FontWeight.Black)
                Text(level.title, color = DinoMint, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    DetailItem("Seviye", level.cefrLevel); DetailItem("Zorluk", difficulty); DetailItem("Süre", estimatedTime)
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    DetailItem("Kelime", "${level.wordIds.size}"); DetailItem("Ödül", "+${level.coinsReward}"); DetailItem("En İyi", bestTime?.let { formatCompletionTime(it) } ?: "--:--")
                }
                Spacer(Modifier.height(16.dp))
                Text("Bölüm özeti", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssistChip(
                        onClick = {},
                        label = { Text("${level.wordIds.size} gizli kelime", fontSize = 10.sp) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = DinoMint.copy(alpha = 0.08f)),
                        border = BorderStroke(1.dp, DinoMint.copy(alpha = 0.2f))
                    )
                    AssistChip(
                        onClick = {},
                        label = { Text("$minWordLength-$maxWordLength harf", fontSize = 10.sp) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = SkyBlue.copy(alpha = 0.08f)),
                        border = BorderStroke(1.dp, SkyBlue.copy(alpha = 0.2f))
                    )
                    AssistChip(
                        onClick = {},
                        label = { Text("Cevaplar oyun içinde açılır", fontSize = 10.sp) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = GoldenAmber.copy(alpha = 0.08f)),
                        border = BorderStroke(1.dp, GoldenAmber.copy(alpha = 0.2f))
                    )
                }
                Spacer(Modifier.height(24.dp))
                Button(onClick = onPlayClick, modifier = Modifier.fillMaxWidth().height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = DinoMint), shape = RoundedCornerShape(10.dp)) {
                    Text("MACERAYA BAŞLA", fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onDismiss) { Text("Kapat", color = Color.Gray) }
            }
        }
    }
}

@Composable fun DetailItem(l: String, v: String) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(l, fontSize = 11.sp, color = Color.Gray); Text(v, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextDark) } }

@Composable fun NoHeartsDialog(onDismiss: () -> Unit, onBuyHeart: () -> Unit, onFreeHeart: () -> Unit) { AlertDialog(onDismissRequest = onDismiss, title = { Text("Canlar Tükendi!") }, text = { Text("Yeni bölüme başlamak için canın kalmadı. Her ${EconomyConfig.HEART_RESTORE_MINUTES} dakikada 1 can yenilenir; istersen günlük bonus canını alabilir veya altın yumurtayla can satın alabilirsin.") }, confirmButton = { Column { Button(onClick = onFreeHeart, modifier = Modifier.fillMaxWidth()) { Text("Günlük Bonus Can") }; Spacer(Modifier.height(8.dp)); Button(onClick = onBuyHeart, modifier = Modifier.fillMaxWidth()) { Text("Can Al (${EconomyConfig.HEART_COST})") } } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Kapat") } }) }

@Composable fun ChestRewardsDialog(result: ChestClaimResult, onDismiss: () -> Unit) { Dialog(onDismissRequest = onDismiss) { Card(shape = RoundedCornerShape(24.dp), border = BorderStroke(2.dp, GoldenAmber)) { Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Filled.AutoAwesome, null, tint = GoldenAmber, modifier = Modifier.size(72.dp)); Text("Hazine Bulundu!", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold); Text("+${result.coinsEarned} Yumurta, +${result.xpEarned} XP", fontWeight = FontWeight.Bold); Spacer(Modifier.height(20.dp)); Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = GoldenAmber)) { Text("Harika!", color = Color.White) } } } } }
