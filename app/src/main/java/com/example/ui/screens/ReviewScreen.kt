package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DinoStage
import com.example.data.model.WordEntity
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.DinoMint
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.SkyBlue
import com.example.viewmodel.GameViewModel
import java.util.Locale

@Composable
fun ReviewScreen(viewModel: GameViewModel) {
    val wordsToReview by viewModel.wordsToReview.collectAsState()
    val allWords by viewModel.dictionary.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val completedLevels by viewModel.completedCount.collectAsState()
    val stage = DinoStage.safeValueOf(progress?.dinoStage ?: DinoStage.EGG.name)

    var sessionWords by remember { mutableStateOf<List<WordEntity>>(emptyList()) }
    var currentWordIndex by remember { mutableIntStateOf(0) }
    var correctAnswers by remember { mutableIntStateOf(0) }
    var wrongAnswers by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    val isQuizStarted = sessionWords.isNotEmpty()

    fun restart() {
        sessionWords = wordsToReview.shuffled()
        currentWordIndex = 0; correctAnswers = 0; wrongAnswers = 0; combo = 0
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DinoMint.copy(alpha = 0.16f), MaterialTheme.colorScheme.background)))
            .statusBarTop()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        when {
            !isQuizStarted -> ReviewStartView(
                count = wordsToReview.size, stage = stage, completedLevels = completedLevels, onStart = ::restart
            )
            currentWordIndex < sessionWords.size -> {
                val currentWord = sessionWords[currentWordIndex]
                val options = remember(currentWord.id) { generateReviewOptions(currentWord, allWords) }
                key(currentWord.id) { QuizView(
                    word = currentWord,
                    options = options,
                    currentIndex = currentWordIndex,
                    totalCount = sessionWords.size,
                    correct = correctAnswers,
                    wrong = wrongAnswers,
                    combo = combo,
                    stage = stage,
                    completedLevels = completedLevels,
                    onAnswerRecorded = { isCorrect ->
                        viewModel.updateWordReview(currentWord.id, isCorrect)
                        viewModel.playAnswerSound(isCorrect)
                        if (isCorrect) { correctAnswers++; combo++ } else { wrongAnswers++; combo = 0 }
                    },
                    onNext = { currentWordIndex++ }
                ) }
            }
            else -> ReviewFinishedView(
                correctAnswers = correctAnswers,
                wrongAnswers = wrongAnswers,
                stage = stage,
                completedLevels = completedLevels,
                onRestart = ::restart,
                onBack = { sessionWords = emptyList(); currentWordIndex = 0 }
            )
        }
    }
}

@Composable
private fun ReviewHeader(subtitle: String) {
    Column(Modifier.fillMaxWidth()) {
        Text("Kelime Tekrarı", fontWeight = FontWeight.Black, fontSize = 24.sp, color = DeepEmerald)
        Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
    }
}

@Composable
fun ReviewStartView(count: Int, stage: DinoStage, completedLevels: Int, onStart: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ReviewHeader("Zorlandığın kelimeleri dinozorunla tekrar et.")
        Spacer(Modifier.height(28.dp))
        DinoSpeechBubble(if (count > 0) "Hadi, $count kelimeyi birlikte hatırlayalım!" else "Şimdilik tekrar edecek kelime yok. Bölüm oyna!")
        Spacer(Modifier.height(6.dp))
        DinoAnimatedCharacter(size = 150.dp, stage = stage, completedLevels = completedLevels, mood = if (count > 0) "Happy" else "Calm")
        Spacer(Modifier.height(20.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$count", fontSize = 52.sp, fontWeight = FontWeight.Black, color = EmeraldGreen)
                Text("tekrar bekleyen kelime", fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoChip("🇹🇷 Anlamı gör", GoldenAmber)
                    InfoChip("🇬🇧 Kelimeyi seç", SkyBlue)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onStart,
            enabled = count > 0,
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
        ) { Text("TEKRARA BAŞLA", fontWeight = FontWeight.Black, fontSize = 16.sp) }
    }
}

@Composable
private fun InfoChip(text: String, color: Color) {
    Text(
        text, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color,
        modifier = Modifier.clip(CircleShape).background(color.copy(alpha = 0.13f)).padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

@Composable
private fun ScorePill(icon: androidx.compose.ui.graphics.vector.ImageVector, value: String, color: Color) {
    Row(
        Modifier.clip(CircleShape).background(color.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Black, color = color)
    }
}

@Composable
fun QuizView(
    word: WordEntity,
    options: List<String>,
    currentIndex: Int,
    totalCount: Int,
    correct: Int,
    wrong: Int,
    combo: Int,
    stage: DinoStage,
    completedLevels: Int,
    onAnswerRecorded: (Boolean) -> Unit,
    onNext: () -> Unit
) {
    var selectedOption by remember(word.id) { mutableStateOf<String?>(null) }
    val submitted = selectedOption != null
    val isCorrect = selectedOption == word.english
    val shake = remember(word.id) { Animatable(0f) }
    val cardPop = remember(word.id) { Animatable(0.9f) }

    LaunchedEffect(word.id) {
        cardPop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
    }
    LaunchedEffect(selectedOption) {
        if (selectedOption != null && !isCorrect) {
            for (x in listOf(14f, -12f, 9f, -6f, 3f, 0f)) shake.animateTo(x, tween(45))
        }
    }
    val progressAnim by animateFloatAsState(
        ((currentIndex + if (submitted) 1 else 0).toFloat() / totalCount).coerceIn(0f, 1f), tween(400), label = "p"
    )

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Kelime Tekrarı", fontWeight = FontWeight.Black, fontSize = 20.sp, color = DeepEmerald)
                Text("${currentIndex + 1} / $totalCount", fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
            }
            ScorePill(Icons.Filled.Check, "$correct", EmeraldGreen)
            Spacer(Modifier.width(6.dp))
            ScorePill(Icons.Filled.Close, "$wrong", ErrorRed)
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(12.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(
                Modifier.fillMaxHeight().fillMaxWidth(progressAnim).clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(DinoMint, EmeraldGreen)))
            )
        }

        Spacer(Modifier.height(14.dp))

        // Dinozor + konuşma balonu
        Row(verticalAlignment = Alignment.Bottom) {
            DinoAnimatedCharacter(
                size = 64.dp, stage = stage, completedLevels = completedLevels,
                mood = if (submitted && isCorrect) "Happy" else "Calm"
            )
            Spacer(Modifier.width(6.dp))
            DinoSpeechBubble(
                when {
                    !submitted && combo >= 3 -> "$combo seri! Devam et 🔥"
                    !submitted -> "Bunun İngilizcesi neydi?"
                    isCorrect -> listOf("Harika! 🎉", "Süpersin!", "Aynen öyle!", "Çok iyi!")[currentIndex % 4]
                    else -> "Olsun, bir dahakine!"
                }
            )
        }
        Spacer(Modifier.height(8.dp))

        Card(
            modifier = Modifier.fillMaxWidth().scale(cardPop.value).offset(x = shake.value.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(6.dp)
        ) {
            Column(
                Modifier.fillMaxWidth()
                    .background(Brush.linearGradient(listOf(EmeraldGreen, DeepEmerald)))
                    .padding(vertical = 26.dp, horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("TÜRKÇE", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.White.copy(alpha = 0.7f), letterSpacing = 2.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    word.turkish.uppercase(Locale("tr", "TR")),
                    fontSize = 32.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center
                )
                if (word.turkishDefinition.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.18f)).padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Lightbulb, null, tint = GoldenAmber, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(word.turkishDefinition, fontSize = 12.sp, color = Color.White)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        options.forEachIndexed { i, option ->
            ReviewAnswerButton(
                letter = ('A' + i).toString(),
                option = option,
                correctAnswer = word.english,
                selected = selectedOption == option,
                submitted = submitted,
                onClick = {
                    if (!submitted) {
                        selectedOption = option
                        onAnswerRecorded(option == word.english)
                    }
                }
            )
            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.weight(1f))

        AnimatedVisibility(visible = submitted, enter = slideInVertically { it } + fadeIn()) {
            val color = if (isCorrect) EmeraldGreen else ErrorRed
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(color.copy(alpha = 0.12f)).padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(30.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
                        Icon(if (isCorrect) Icons.Filled.Check else Icons.Filled.Close, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        if (isCorrect) "Doğru! Güzel hatırladın." else "Doğrusu: ${word.english.uppercase(Locale.ENGLISH)}",
                        fontSize = 15.sp, fontWeight = FontWeight.Black, color = color
                    )
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onNext,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = color)
                ) {
                    Text(if (currentIndex + 1 < totalCount) "DEVAM" else "SONUÇLARI GÖR", fontWeight = FontWeight.Black, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun ReviewAnswerButton(
    letter: String,
    option: String,
    correctAnswer: String,
    selected: Boolean,
    submitted: Boolean,
    onClick: () -> Unit
) {
    val isCorrectOption = option == correctAnswer
    val accent = when {
        submitted && isCorrectOption -> EmeraldGreen
        submitted && selected -> ErrorRed
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val bg by animateColorAsState(
        when {
            submitted && isCorrectOption -> EmeraldGreen.copy(alpha = 0.14f)
            submitted && selected -> ErrorRed.copy(alpha = 0.12f)
            else -> MaterialTheme.colorScheme.surface
        }, label = "bg"
    )
    val dimmed = submitted && !isCorrectOption && !selected
    val pop by animateFloatAsState(
        if (submitted && isCorrectOption) 1.03f else 1f,
        spring(dampingRatio = Spring.DampingRatioHighBouncy), label = "pop"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .scale(pop)
            .shadow(if (dimmed) 0.dp else 2.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(enabled = !submitted, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(32.dp).clip(RoundedCornerShape(10.dp))
                .background(if (submitted && (isCorrectOption || selected)) accent else DinoMint.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            when {
                submitted && isCorrectOption -> Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                submitted && selected -> Icon(Icons.Filled.Close, null, tint = Color.White, modifier = Modifier.size(18.dp))
                else -> Text(letter, fontWeight = FontWeight.Black, color = DeepEmerald)
            }
        }
        Spacer(Modifier.width(14.dp))
        Text(
            option.uppercase(Locale.ENGLISH),
            fontWeight = FontWeight.ExtraBold, fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (dimmed) 0.4f else 1f)
        )
    }
}

@Composable
fun ReviewFinishedView(
    correctAnswers: Int,
    wrongAnswers: Int,
    stage: DinoStage,
    completedLevels: Int,
    onRestart: () -> Unit,
    onBack: () -> Unit
) {
    val total = (correctAnswers + wrongAnswers).coerceAtLeast(1)
    val percent = correctAnswers * 100 / total
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        DinoSpeechBubble(
            when {
                percent >= 90 -> "Muhteşem! Hepsini hatırladın! 🏆"
                percent >= 60 -> "Çok iyi gidiyorsun!"
                else -> "Tekrar ettikçe kolaylaşacak 💪"
            }
        )
        Spacer(Modifier.height(6.dp))
        Box(contentAlignment = Alignment.Center) {
            DinoAnimatedCharacter(size = 150.dp, stage = stage, completedLevels = completedLevels, mood = "Happy")
            if (percent >= 60) DinoCelebrationEffect()
        }
        Spacer(Modifier.height(12.dp))
        Text("Tekrar Bitti!", fontSize = 28.sp, fontWeight = FontWeight.Black, color = DeepEmerald)
        Spacer(Modifier.height(16.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                ResultStat("$correctAnswers", "Doğru", EmeraldGreen)
                ResultStat("$wrongAnswers", "Yanlış", ErrorRed)
                ResultStat("%$percent", "Başarı", GoldenAmber)
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
            shape = RoundedCornerShape(18.dp)
        ) { Text("TAMAM", fontWeight = FontWeight.Black, fontSize = 16.sp) }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onRestart,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, EmeraldGreen)
        ) {
            Icon(Icons.Filled.Refresh, null, tint = EmeraldGreen, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("TEKRAR ÇALIŞ", fontWeight = FontWeight.Bold, color = EmeraldGreen)
        }
    }
}

@Composable
private fun ResultStat(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 26.sp, fontWeight = FontWeight.Black, color = color)
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
    }
}

fun generateReviewOptions(correctWord: WordEntity, allWords: List<WordEntity>): List<String> {
    val options = mutableSetOf(correctWord.english)
    allWords
        .filter { it.id != correctWord.id }
        .shuffled()
        .forEach { word ->
            if (options.size < 4) options.add(word.english)
        }
    return options.toList().shuffled()
}
