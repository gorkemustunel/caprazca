package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.DinoStage
import com.example.data.model.WordEntity
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.DinoMint
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.SkyBlue
import com.example.viewmodel.GameViewModel
import java.util.Locale

private enum class DictionaryMode(val label: String, val emoji: String) {
    LIST("Sözlük", "📖"),
    MULTIPLE_CHOICE("Test", "🎯"),
    MATCHING("Eşleştir", "🧩"),
    WRONGS("Yanlışlar", "🔁"),
    FAVORITES("Favoriler", "⭐")
}

@Composable
fun DictionaryScreen(viewModel: GameViewModel) {
    val words by viewModel.dictionary.collectAsState()
    val wordsToReview by viewModel.wordsToReview.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()

    val progress by viewModel.progress.collectAsState()
    val completedLevels by viewModel.completedCount.collectAsState()
    val dinoStage = DinoStage.safeValueOf(progress?.dinoStage ?: DinoStage.EGG.name)
    var mode by remember { mutableStateOf(DictionaryMode.LIST) }
    var activeReviewWord by remember { mutableStateOf<WordEntity?>(null) }
    var expandedWordId by remember { mutableStateOf<String?>(null) }

    val filteredWords = remember(words, searchQuery, selectedFilter) {
        words.filter { word ->
            val matchesFilter = when (selectedFilter) {
                "Favoriler" -> word.isFavorite
                "Öğrendiklerim" -> word.isLearned
                "A1" -> word.cefrLevel == "A1"
                "A2" -> word.cefrLevel == "A2"
                "B1" -> word.cefrLevel == "B1"
                else -> true
            }
            val normalizedQuery = normalizeTurkish(searchQuery)
            val matchesSearch = normalizedQuery.isEmpty() ||
                normalizeTurkish(word.english).contains(normalizedQuery) ||
                normalizeTurkish(word.turkish).contains(normalizedQuery)
            matchesFilter && matchesSearch
        }
    }

    val practicePool = remember(mode, filteredWords, words, wordsToReview) {
        when (mode) {
            DictionaryMode.WRONGS -> {
                val wrongWords = words.filter { it.timesWrong > 0 && it.timesWrong >= it.timesCorrect }
                if (wrongWords.isNotEmpty()) wrongWords else wordsToReview
            }
            DictionaryMode.FAVORITES -> words.filter { it.isFavorite }
            else -> filteredWords
        }
    }

    // "Tümü" listesi çalışılacak kelimeleri gösterir; öğrenilenler "Öğrendiklerim"e geçer.
    // Arama yapılırken öğrenilmiş kelimeler de bulunabilsin diye gizlenmez.
    val hideLearned = selectedFilter == "Tümü" && searchQuery.isBlank()
    val listWords = remember(filteredWords, hideLearned) {
        if (hideLearned) filteredWords.filter { !it.isLearned } else filteredWords
    }
    val allLearnedInView = hideLearned && listWords.isEmpty() && filteredWords.isNotEmpty()

    Scaffold(
        topBar = {
            DictionaryTopBar(
                totalWords = words.size,
                learnedWords = words.count { it.isLearned },
                favoriteWords = words.count { it.isFavorite },
                dinoStage = dinoStage,
                completedLevels = completedLevels,
                searchQuery = searchQuery,
                selectedFilter = selectedFilter,
                mode = mode,
                onSearchChange = viewModel::updateSearchQuery,
                onFilterChange = viewModel::updateSelectedFilter,
                onModeChange = { mode = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (mode) {
                DictionaryMode.LIST -> DictionaryWordList(
                    words = listWords,
                    emptyTitle = if (allLearnedInView) "Hepsini öğrendin!" else "Kelime bulunamadı",
                    emptyMessage = if (allLearnedInView) {
                        "Öğrendiğin kelimeler \"Öğrendiklerim\" filtresinde duruyor. Yeni bölümler çözdükçe buraya yeni kelimeler gelecek."
                    } else {
                        "Arama kriterlerini değiştir ya da yeni bulmacalar çözerek sözlüğünü büyüt."
                    },
                    expandedWordId = expandedWordId,
                    onExpandedWordChange = { expandedWordId = it },
                    onFavoriteToggle = viewModel::toggleFavorite,
                    onLearnedToggle = viewModel::markWordLearned,
                    onReviewClick = { activeReviewWord = it }
                )
                DictionaryMode.MATCHING -> MatchingPractice(
                    words = practicePool,
                    onAnswer = { word, correct ->
                        viewModel.updateWordReview(word.id, correct)
                        viewModel.playSound(if (correct) "correct_letter" else "wrong_letter")
                    },
                    onRoundComplete = { viewModel.playSound("star_earned") }
                )
                else -> MultipleChoicePractice(
                    mode = mode,
                    words = practicePool,
                    allWords = words,
                    onFavoriteToggle = viewModel::toggleFavorite,
                    onAnswer = { word, correct ->
                        viewModel.updateWordReview(word.id, correct)
                        viewModel.playAnswerSound(correct)
                    }
                )
            }
        }
    }

    activeReviewWord?.let { word ->
        val pool = remember(word.id) { buildTurkishOptions(word, words).mapNotNull { option -> words.firstOrNull { it.turkish == option } } }
        VocabularyReviewDialog(
            word = word,
            optionsPool = if (pool.any { it.id == word.id }) pool else listOf(word),
            onDismiss = { activeReviewWord = null },
            onChecked = { correct -> viewModel.playAnswerSound(correct) },
            onReviewSuccess = {
                viewModel.updateWordReview(word.id, true, markLearnedOnCorrect = true)
                if (expandedWordId == word.id) expandedWordId = null
                activeReviewWord = null
            },
            onReviewFailure = {
                viewModel.updateWordReview(word.id, false)
                activeReviewWord = null
            }
        )
    }
}

@Composable
private fun DictionaryTopBar(
    totalWords: Int,
    learnedWords: Int,
    favoriteWords: Int,
    dinoStage: DinoStage,
    completedLevels: Int,
    searchQuery: String,
    selectedFilter: String,
    mode: DictionaryMode,
    onSearchChange: (String) -> Unit,
    onFilterChange: (String) -> Unit,
    onModeChange: (DictionaryMode) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(EmeraldGreen, DeepEmerald)))
            .statusBarTop()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Sözlüğüm", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text("Topladığın kelimeler burada birikiyor", fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f))
            }
            Box(
                Modifier.size(58.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                DinoHeadAvatar(size = 52.dp, stage = dinoStage, completedLevels = completedLevels)
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeaderStat("📚", "$totalWords", "Kelime", Modifier.weight(1f))
            HeaderStat("✅", "$learnedWords", "Öğrenilen", Modifier.weight(1f))
            HeaderStat("⭐", "$favoriteWords", "Favori", Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))

        // Arama kutusu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(48.dp)
                .clip(CircleShape)
                .background(Color.White)
                .padding(horizontal = 14.dp)
                .testTag("dictionary_search_input"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = EmeraldGreen)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                    Text("Türkçe ya da İngilizce ara…", fontSize = 14.sp, color = Color.Gray)
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1F2937)),
                    cursorBrush = SolidColor(EmeraldGreen),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchChange("") }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.Clear, contentDescription = "Temizle", tint = Color.Gray)
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // Mod sekmeleri (beyaz zemin üstünde)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(MaterialTheme.colorScheme.background)
                .padding(top = 14.dp, bottom = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DictionaryMode.entries.forEach { item ->
                    ModeChip(label = item.emoji + " " + item.label, selected = mode == item, onClick = { onModeChange(item) })
                }
            }
            if (mode == DictionaryMode.LIST) {
                Spacer(Modifier.height(8.dp))
                ChipRow(
                    items = listOf("Tümü", "Favoriler", "Öğrendiklerim", "A1", "A2", "B1"),
                    selected = selectedFilter,
                    onSelected = onFilterChange
                )
            }
        }
    }
}

@Composable
private fun HeaderStat(emoji: String, value: String, label: String, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.16f)).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emoji, fontSize = 16.sp)
        Spacer(Modifier.width(6.dp))
        Column {
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White)
            Text(label, fontSize = 10.sp, color = Color.White.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun ChipRow(items: List<String>, selected: String, onSelected: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.forEach { filter ->
            val sel = selected == filter
            Text(
                filter,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (sel) DeepEmerald else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (sel) DinoMint.copy(alpha = 0.18f) else Color.Transparent)
                    .border(1.dp, if (sel) DinoMint else MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .clickable { onSelected(filter) }
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        targetValue = if (selected) EmeraldGreen else MaterialTheme.colorScheme.surface,
        label = "chipBg"
    )
    val textColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, if (selected) EmeraldGreen else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = textColor)
    }
}

@Composable
private fun DictionaryWordList(
    words: List<WordEntity>,
    emptyTitle: String,
    emptyMessage: String,
    expandedWordId: String?,
    onExpandedWordChange: (String?) -> Unit,
    onFavoriteToggle: (String) -> Unit,
    onLearnedToggle: (String) -> Unit,
    onReviewClick: (WordEntity) -> Unit
) {
    if (words.isEmpty()) {
        EmptyLearningState(
            title = emptyTitle,
            message = emptyMessage
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = 100.dp)
    ) {
        item {
            Text(
                "${words.size} kelime",
                fontSize = 12.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }
        items(words, key = { it.id }) { word ->
            val isExpanded = expandedWordId == word.id
            WordCardItem(
                word = word,
                isExpanded = isExpanded,
                onToggleExpand = { onExpandedWordChange(if (isExpanded) null else word.id) },
                onFavoriteToggle = { onFavoriteToggle(word.id) },
                onLearnedToggle = { onLearnedToggle(word.id) },
                onReviewClick = { onReviewClick(word) }
            )
        }
    }
}

@Composable
private fun MultipleChoicePractice(
    mode: DictionaryMode,
    words: List<WordEntity>,
    allWords: List<WordEntity>,
    onFavoriteToggle: (String) -> Unit,
    onAnswer: (WordEntity, Boolean) -> Unit
) {
    if (words.size < 2 || allWords.size < 4) {
        EmptyLearningState(
            title = when (mode) {
                DictionaryMode.FAVORITES -> "Favori kelime az"
                DictionaryMode.WRONGS -> "Tekrar edilecek yanlış yok"
                else -> "Quiz için kelime az"
            },
            message = when (mode) {
                DictionaryMode.FAVORITES -> "Favorilere birkaç kelime ekleyince buradan özel quiz başlayacak."
                DictionaryMode.WRONGS -> "Yanlış yaptığın kelimeler burada otomatik toplanacak."
                else -> "Yeni bölümler çözdükçe daha güçlü quizler açılacak."
            }
        )
        return
    }

    var currentWordId by remember(mode) { mutableStateOf(words.shuffled().first().id) }
    val currentWord = words.firstOrNull { it.id == currentWordId }
        ?: allWords.firstOrNull { it.id == currentWordId }
        ?: words.first()
    LaunchedEffect(mode, words.map { it.id }) {
        if (words.none { it.id == currentWordId }) {
            currentWordId = words.shuffled().first().id
        }
    }
    var selectedAnswer by remember(currentWordId) { mutableStateOf<String?>(null) }
    var submitted by remember(currentWordId) { mutableStateOf(false) }
    var correctCount by remember(mode) { mutableIntStateOf(0) }
    var totalCount by remember(mode) { mutableIntStateOf(0) }
    val options = remember(currentWordId) { buildTurkishOptions(currentWord, allWords) }
    val isCorrect = selectedAnswer == currentWord.turkish

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PracticeHeader(
                title = mode.label,
                subtitle = when (mode) {
                    DictionaryMode.WRONGS -> "Yanlış yaptıklarını tekrar yakala."
                    DictionaryMode.FAVORITES -> "Yıldızladığın kelimelerden mini test."
                    else -> "İngilizce kelimenin Türkçe anlamını seç."
                },
                scoreText = "$correctCount / $totalCount"
            )
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            currentWord.english.uppercase(Locale.getDefault()),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(onClick = { onFavoriteToggle(currentWord.id) }) {
                            Icon(
                                imageVector = if (currentWord.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = "Favori",
                                tint = if (currentWord.isFavorite) GoldenAmber else Color.Gray
                            )
                        }
                    }
                    Text(currentWord.phonetic, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
                    Spacer(modifier = Modifier.height(16.dp))
                    options.forEach { option ->
                        AnswerOption(
                            text = option,
                            selected = selectedAnswer == option,
                            correct = option == currentWord.turkish,
                            submitted = submitted,
                            onClick = { selectedAnswer = option }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    AnimatedVisibility(visible = submitted) {
                        Text(
                            text = if (isCorrect) "Doğru! Hafızaya bir çentik daha." else "Yanlış. Doğrusu: ${currentWord.turkish}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isCorrect) EmeraldGreen else ErrorRed,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            if (!submitted) {
                                submitted = true
                                totalCount += 1
                                if (isCorrect) correctCount += 1
                                onAnswer(currentWord, isCorrect)
                            } else {
                                currentWordId = words.filter { it.id != currentWord.id }.ifEmpty { words }.shuffled().first().id
                            }
                        },
                        enabled = selectedAnswer != null,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(if (submitted) "SONRAKİ KELİME" else "KONTROL ET", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchingPractice(
    words: List<WordEntity>,
    onAnswer: (WordEntity, Boolean) -> Unit,
    onRoundComplete: () -> Unit = {}
) {
    if (words.size < 4) {
        EmptyLearningState(
            title = "Eşleştirme için kelime az",
            message = "En az 4 kelime olduğunda kart eşleştirme oyunu açılacak."
        )
        return
    }

    // Tur, kelime nesnelerine değil ID'lere bağlı. Her eşleşmede veritabanı güncellenip
    // `words` listesi yeniden geldiği için eskiden tur 1 eşleşmeden sonra sıfırlanıyordu.
    val wordById = words.associateBy { it.id }
    var roundIds by remember { mutableStateOf(words.shuffled().take(4).map { it.id }) }
    LaunchedEffect(wordById.keys) {
        // Sadece arama/filtre değişip turdaki kelimeler listeden çıkarsa yeni tur kur.
        if (roundIds.any { it !in wordById }) {
            roundIds = words.shuffled().take(4).map { it.id }
        }
    }
    val roundWords = roundIds.mapNotNull { wordById[it] }
    var selectedEnglish by remember(roundIds) { mutableStateOf<WordEntity?>(null) }
    var selectedTurkish by remember(roundIds) { mutableStateOf<WordEntity?>(null) }
    var matchedIds by remember(roundIds) { mutableStateOf(setOf<String>()) }
    var message by remember(roundIds) { mutableStateOf("İngilizce ve Türkçe kartları eşleştir.") }
    val turkishCardIds = remember(roundIds) { roundIds.shuffled() }
    val turkishCards = turkishCardIds.mapNotNull { wordById[it] }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PracticeHeader(
                title = "Eşleştirme",
                subtitle = message,
                scoreText = "${matchedIds.size} / ${roundWords.size}"
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    roundWords.forEach { word ->
                        MatchCard(
                            text = word.english.uppercase(Locale.getDefault()),
                            selected = selectedEnglish?.id == word.id,
                            matched = word.id in matchedIds,
                            onClick = {
                                if (word.id !in matchedIds) selectedEnglish = word
                            }
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    turkishCards.forEach { word ->
                        MatchCard(
                            text = word.turkish,
                            selected = selectedTurkish?.id == word.id,
                            matched = word.id in matchedIds,
                            onClick = {
                                if (word.id !in matchedIds) selectedTurkish = word
                            }
                        )
                    }
                }
            }
        }
        item {
            val english = selectedEnglish
            val turkish = selectedTurkish
            Button(
                onClick = {
                    if (english != null && turkish != null) {
                        val correct = english.id == turkish.id
                        onAnswer(english, correct)
                        if (correct) {
                            matchedIds = matchedIds + english.id
                            val roundDone = matchedIds.size == roundWords.size
                            message = if (roundDone) "Tebrikler, hepsini eşleştirdin!" else "Doğru eşleşme."
                            if (roundDone) onRoundComplete()
                        } else {
                            message = "Yanlış eşleşme, tekrar dene."
                        }
                        selectedEnglish = null
                        selectedTurkish = null
                    }
                },
                enabled = selectedEnglish != null && selectedTurkish != null,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("EŞLEŞTİR", fontWeight = FontWeight.ExtraBold)
            }
            if (matchedIds.size == roundWords.size) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        roundIds = words.shuffled().take(4).map { it.id }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("YENİ TUR", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PracticeHeader(title: String, subtitle: String, scoreText: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Psychology, contentDescription = null, tint = EmeraldGreen)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f))
                }
            }
            Text(scoreText, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = EmeraldGreen)
        }
    }
}

@Composable
private fun AnswerOption(
    text: String,
    selected: Boolean,
    correct: Boolean,
    submitted: Boolean,
    onClick: () -> Unit
) {
    val bg = when {
        submitted && correct -> EmeraldGreen.copy(alpha = 0.16f)
        submitted && selected && !correct -> ErrorRed.copy(alpha = 0.15f)
        selected -> SkyBlue.copy(alpha = 0.18f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    }
    val border = when {
        submitted && correct -> EmeraldGreen
        submitted && selected && !correct -> ErrorRed
        selected -> SkyBlue
        else -> Color.Transparent
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !submitted, onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = bg),
        border = BorderStroke(1.5.dp, border),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                enabled = !submitted,
                colors = RadioButtonDefaults.colors(selectedColor = EmeraldGreen)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MatchCard(text: String, selected: Boolean, matched: Boolean, onClick: () -> Unit) {
    val bg = when {
        matched -> EmeraldGreen.copy(alpha = 0.16f)
        selected -> SkyBlue.copy(alpha = 0.2f)
        else -> MaterialTheme.colorScheme.surface
    }
    val border = when {
        matched -> EmeraldGreen
        selected -> SkyBlue
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clickable(enabled = !matched, onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = bg),
        border = BorderStroke(1.2.dp, border),
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
            Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun EmptyLearningState(title: String, message: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.MenuBook,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp, textAlign = TextAlign.Center)
        Text(
            message,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun WordCardItem(
    word: WordEntity,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onLearnedToggle: () -> Unit,
    onReviewClick: () -> Unit
) {
    val levelColor = when (word.cefrLevel) {
        "A1" -> EmeraldGreen
        "A2" -> SkyBlue
        else -> GoldenAmber
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable { onToggleExpand() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isExpanded) 6.dp else 2.dp),
        border = if (isExpanded) BorderStroke(1.5.dp, levelColor) else null,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Baş harf rozeti
                Box(
                    Modifier.size(46.dp).clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(levelColor.copy(alpha = 0.85f), levelColor))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(word.english.take(1).uppercase(Locale.ENGLISH), fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White)
                    if (word.isLearned) {
                        Box(
                            Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 4.dp).size(18.dp)
                                .clip(CircleShape).background(Color.White),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Filled.CheckCircle, null, tint = EmeraldGreen, modifier = Modifier.size(16.dp)) }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = word.english.uppercase(Locale.ENGLISH),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(6.dp))
                        SmallTag(word.cefrLevel, levelColor.copy(alpha = 0.15f), levelColor)
                    }
                    Text(
                        text = word.turkish.substringBefore(","),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Spacer(Modifier.height(6.dp))
                    // Hafıza ilerlemesi: 5 nokta
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        repeat(5) { i ->
                            Box(
                                Modifier.padding(end = 3.dp).size(width = 14.dp, height = 5.dp).clip(CircleShape)
                                    .background(if (i < word.reviewLevel) levelColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when {
                                word.isLearned -> "Öğrenildi"
                                word.reviewLevel >= 3 -> "Neredeyse!"
                                word.timesWrong > word.timesCorrect -> "Zorlanıyorsun"
                                else -> "Yeni"
                            },
                            fontSize = 10.sp, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
                IconButton(onClick = onFavoriteToggle, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = if (word.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Favori",
                        tint = if (word.isFavorite) GoldenAmber else Color.Gray.copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    DetailLabel("Kısa Açıklama:")
                    Text(word.turkishDefinition, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            DetailLabel("Örnek Cümle:")
                            Text(word.exampleSentence, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(word.exampleTranslation, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (word.synonyms.isNotEmpty()) Text("Eş anlamlılar: ${word.synonyms}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f))
                    if (word.antonyms.isNotEmpty()) Text("Zıt anlamlılar: ${word.antonyms}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f))
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onReviewClick,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp),
                            shape = RoundedCornerShape(9.dp)
                        ) {
                            Icon(Icons.Filled.School, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Çalış", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onLearnedToggle,
                            modifier = Modifier
                                .weight(1.55f)
                                .height(38.dp),
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = if (word.isLearned) Color.Gray else EmeraldGreen),
                            border = BorderStroke(1.dp, if (word.isLearned) Color.LightGray else EmeraldGreen)
                        ) {
                            Icon(
                                imageVector = if (word.isLearned) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (word.isLearned) "Öğrenildi" else "Öğrendim", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallTag(text: String, background: Color, content: Color) {
    Box(
        modifier = Modifier
            .background(background, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = content)
    }
}

@Composable
private fun DetailLabel(text: String) {
    Text(text, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = EmeraldGreen)
}

@Composable
fun VocabularyReviewDialog(
    word: WordEntity,
    optionsPool: List<WordEntity>,
    onDismiss: () -> Unit,
    onChecked: (Boolean) -> Unit = {},
    onReviewSuccess: () -> Unit,
    onReviewFailure: () -> Unit
) {
    var selectedOption by remember { mutableStateOf<WordEntity?>(null) }
    var isSubmitted by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Pratik Kelime Kartı", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = EmeraldGreen)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "Aşağıdaki kelimenin anlamı nedir?",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    word.english.uppercase(Locale.getDefault()),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(18.dp))
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    optionsPool.forEach { option ->
                        AnswerOption(
                            text = option.turkish,
                            selected = selectedOption == option,
                            correct = option.id == word.id,
                            submitted = isSubmitted,
                            onClick = { selectedOption = option }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
                if (!isSubmitted) {
                    Button(
                        onClick = {
                            isSubmitted = true
                            onChecked(selectedOption?.id == word.id)
                        },
                        enabled = selectedOption != null,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("KONTROL ET", fontWeight = FontWeight.Bold)
                    }
                } else {
                    val isUserCorrect = selectedOption?.id == word.id
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isUserCorrect) "Doğru cevap!" else "Yanlış cevap",
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isUserCorrect) EmeraldGreen else ErrorRed,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { if (isUserCorrect) onReviewSuccess() else onReviewFailure() },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(if (isUserCorrect) "TAMAM" else "KAPAT", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

private fun normalizeTurkish(text: String): String {
    return text.lowercase(Locale("tr", "TR"))
        .replace('ç', 'c')
        .replace('ğ', 'g')
        .replace('ı', 'i')
        .replace('ö', 'o')
        .replace('ş', 's')
        .replace('ü', 'u')
}

private fun buildTurkishOptions(correctWord: WordEntity, allWords: List<WordEntity>): List<String> {
    val options = mutableSetOf(correctWord.turkish)
    allWords
        .filter { it.id != correctWord.id && it.turkish.isNotBlank() }
        .shuffled()
        .forEach { word ->
            if (options.size < 4) options.add(word.turkish)
        }
    return options.toList().shuffled()
}
