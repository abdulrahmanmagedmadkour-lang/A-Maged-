package com.example.ui.screens

import android.content.Context
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Filter2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ai.FirebaseAiQuizAndMentor
import com.example.data.local.IslamicQuizBank
import com.example.data.local.QuizQuestion
import com.example.ui.theme.AmiriFontFamily
import kotlinx.coroutines.launch
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslamicMillionaireScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("quiz_prefs", Context.MODE_PRIVATE) }
    val aiEngine = remember { FirebaseAiQuizAndMentor() }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    BackHandler(onBack = onBack)

    var questions by remember { mutableStateOf(IslamicQuizBank.buildSession15()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var answerRevealed by remember { mutableStateOf(false) }
    var gameFinished by remember { mutableStateOf(false) }
    var wonAll by remember { mutableStateOf(false) }
    var finalPrize by remember { mutableLongStateOf(0L) }
    var bestPrize by remember { mutableLongStateOf(prefs.getLong("best_prize", 0L)) }

    // Lifelines
    var usedFiftyFifty by remember { mutableStateOf(false) }
    var usedAudience by remember { mutableStateOf(false) }
    var usedAiHint by remember { mutableStateOf(false) }
    var hiddenOptions by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var audiencePoll by remember { mutableStateOf<Map<Int, Int>?>(null) }
    var aiHintText by remember { mutableStateOf<String?>(null) }
    var isLoadingAiHint by remember { mutableStateOf(false) }
    var isGeneratingFreshQuiz by remember { mutableStateOf(false) }
    var showLadderSheet by remember { mutableStateOf(false) }

    val deepEmerald = Color(0xFF0A3628)
    val richGreen = Color(0xFF145A44)
    val warmGold = Color(0xFFDFBE6E)

    fun saveBest(prize: Long) {
        if (prize > bestPrize) {
            bestPrize = prize
            prefs.edit().putLong("best_prize", prize).apply()
        }
    }

    fun safePrizeForIndex(idx: Int): Long = when {
        idx > 9 -> IslamicQuizBank.prizeLadder[9]
        idx > 4 -> IslamicQuizBank.prizeLadder[4]
        else -> 0L
    }

    fun resetGame(newQuestions: List<QuizQuestion> = IslamicQuizBank.buildSession15()) {
        questions = newQuestions
        currentIndex = 0
        selectedOption = null
        answerRevealed = false
        gameFinished = false
        wonAll = false
        finalPrize = 0L
        usedFiftyFifty = false
        usedAudience = false
        usedAiHint = false
        hiddenOptions = emptySet()
        audiencePoll = null
        aiHintText = null
    }

    val currentQuestion = questions.getOrNull(currentIndex)
    val currentPrize = IslamicQuizBank.prizeLadder.getOrElse(currentIndex) { 1_000_000L }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = deepEmerald,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF07291E),
                    titleContentColor = warmGold,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = warmGold
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("quiz_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "من سيربح المليون الإسلامية",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = warmGold
                        )
                        Text(
                            text = "أعلى رصيد حققته: ${formatNumber(bestPrize)} نقطة",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFCDE2D9)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showLadderSheet = true },
                        modifier = Modifier.testTag("quiz_ladder_button")
                    ) {
                        Icon(Icons.Outlined.EmojiEvents, contentDescription = "سلّم الجوائز")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF07291E), deepEmerald, Color(0xFF052017))))
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (gameFinished || currentQuestion == null) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = richGreen),
                        border = BorderStroke(1.5.dp, warmGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Outlined.EmojiEvents,
                                contentDescription = "الكأس",
                                tint = warmGold,
                                modifier = Modifier.size(64.dp)
                            )
                            Text(
                                text = if (wonAll) "ما شاء الله! فزت بالمليون!" else "أحسنت المحاولة — زادك الله علماً",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = AmiriFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = warmGold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "رصيدك في هذه الجولة: ${formatNumber(finalPrize)} نقطة",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Button(
                                onClick = { resetGame() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = warmGold,
                                    contentColor = Color(0xFF281D03)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_replay_button")
                            ) {
                                Icon(Icons.Outlined.Replay, contentDescription = null)
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("العب جولة جديدة (بدون إنترنت)")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (isGeneratingFreshQuiz) return@OutlinedButton
                                    isGeneratingFreshQuiz = true
                                    scope.launch {
                                        aiEngine.generateFreshQuizSession(15).fold(
                                            onSuccess = { list ->
                                                resetGame(list)
                                                onShowMessage("تم توليد 15 سؤالاً إسلامياً جديداً عبر الذكاء الاصطناعي!")
                                            },
                                            onFailure = {
                                                onShowMessage("تعذّر توليد أسئلة جديدة الآن — تحقق من الاتصال بالإنترنت.")
                                            }
                                        )
                                        isGeneratingFreshQuiz = false
                                    }
                                },
                                border = BorderStroke(1.dp, warmGold),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = warmGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isGeneratingFreshQuiz) {
                                    CircularProgressIndicator(
                                        color = warmGold,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                                }
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("توليد أسئلة جديدة بالذكاء الاصطناعي")
                            }
                        }
                    }
                }
            } else {
                // Status + Prize pill row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color(0x33DFBE6E),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, warmGold.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "السؤال ${currentIndex + 1} / ${questions.size} · ${currentQuestion.category}",
                                style = MaterialTheme.typography.labelLarge,
                                color = warmGold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            onClick = { showLadderSheet = true },
                            color = warmGold,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "${formatNumber(currentPrize)} نقطة",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF281D03),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // 3 Lifelines row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LifelineButton(
                            label = "حذف إجابتين",
                            icon = Icons.Rounded.Filter2,
                            enabled = !usedFiftyFifty && !answerRevealed,
                            warmGold = warmGold,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                usedFiftyFifty = true
                                val wrong = (0..3).filter { it != currentQuestion.correctIndex }.shuffled()
                                hiddenOptions = wrong.take(2).toSet()
                            }
                        )
                        LifelineButton(
                            label = "رأي الجمهور",
                            icon = Icons.Outlined.Groups,
                            enabled = !usedAudience && !answerRevealed,
                            warmGold = warmGold,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                usedAudience = true
                                val baseCorrect = Random.nextInt(52, 74)
                                var remaining = 100 - baseCorrect
                                val map = mutableMapOf<Int, Int>()
                                val wrongs = (0..3).filter { it != currentQuestion.correctIndex && it !in hiddenOptions }
                                map[currentQuestion.correctIndex] = baseCorrect
                                wrongs.forEachIndexed { i, optIdx ->
                                    val share = if (i == wrongs.lastIndex) remaining else Random.nextInt(0, remaining + 1)
                                    map[optIdx] = share
                                    remaining -= share
                                }
                                audiencePoll = map
                            }
                        )
                        LifelineButton(
                            label = "تلميح AI",
                            icon = Icons.Outlined.Psychology,
                            enabled = !usedAiHint && !answerRevealed && !isLoadingAiHint,
                            warmGold = warmGold,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                usedAiHint = true
                                isLoadingAiHint = true
                                scope.launch {
                                    aiEngine.askLifelineHint(currentQuestion).fold(
                                        onSuccess = { aiHintText = it },
                                        onFailure = {
                                            aiHintText = "تعذّر جلب تلميح الذكاء الاصطناعي — تأكد من اتصالك بالإنترنت."
                                        }
                                    )
                                    isLoadingAiHint = false
                                }
                            }
                        )
                    }
                }

                // Question card
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = richGreen),
                        border = BorderStroke(1.5.dp, warmGold.copy(alpha = 0.85f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = currentQuestion.question,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = AmiriFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Optional AI Hint or Audience poll banners
                if (isLoadingAiHint || aiHintText != null) {
                    item {
                        Surface(
                            color = Color(0xFF1F6A52),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, warmGold.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isLoadingAiHint) {
                                    CircularProgressIndicator(
                                        color = warmGold,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text("جارٍ استشارة المساعد الذكي...", color = Color.White)
                                } else {
                                    Icon(Icons.Outlined.Psychology, contentDescription = null, tint = warmGold)
                                    Text(
                                        text = "تلميح: ${aiHintText.orEmpty()}",
                                        color = Color(0xFFF6E6BE),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }

                // Options
                val letters = listOf("أ", "ب", "ج", "د")
                itemsIndexed(currentQuestion.options) { idx, optionText ->
                    val isHidden = idx in hiddenOptions
                    val isSelected = selectedOption == idx
                    val isCorrect = idx == currentQuestion.correctIndex

                    val bgColor = when {
                        answerRevealed && isCorrect -> Color(0xFF1B8A5A)
                        answerRevealed && isSelected && !isCorrect -> Color(0xFF9C2D2D)
                        isSelected -> Color(0xFF28745B)
                        else -> Color(0xFF0E4434)
                    }
                    val borderColor = when {
                        answerRevealed && isCorrect -> Color(0xFF8FF0B8)
                        answerRevealed && isSelected && !isCorrect -> Color(0xFFFFB4B4)
                        else -> warmGold.copy(alpha = if (isHidden) 0.15f else 0.55f)
                    }

                    Surface(
                        onClick = {
                            if (answerRevealed || isHidden) return@Surface
                            selectedOption = idx
                            answerRevealed = true
                            val right = idx == currentQuestion.correctIndex
                            haptics.performHapticFeedback(
                                if (right) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress
                            )
                            if (right) {
                                finalPrize = currentPrize
                                saveBest(finalPrize)
                            } else {
                                finalPrize = safePrizeForIndex(currentIndex)
                                saveBest(finalPrize)
                            }
                        },
                        enabled = !isHidden && !answerRevealed,
                        shape = RoundedCornerShape(16.dp),
                        color = bgColor.copy(alpha = if (isHidden) 0.25f else 1f),
                        border = BorderStroke(1.2.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quiz_option_$idx")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = warmGold.copy(alpha = if (isHidden) 0.2f else 0.9f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = letters.getOrElse(idx) { "${idx + 1}" },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF281D03),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = if (isHidden) "—" else optionText,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = AmiriFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isHidden) Color.White.copy(alpha = 0.2f) else Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            val pollPct = audiencePoll?.get(idx)
                            if (pollPct != null && !isHidden) {
                                Text(
                                    text = "$pollPct%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = warmGold
                                )
                            }
                            if (answerRevealed && isCorrect) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "صحيح", tint = Color(0xFF8FF0B8))
                            } else if (answerRevealed && isSelected && !isCorrect) {
                                Icon(Icons.Rounded.Cancel, contentDescription = "خطأ", tint = Color(0xFFFFB4B4))
                            }
                        }
                    }
                }

                // Explanation & Next / Finish button
                if (answerRevealed) {
                    val wasCorrect = selectedOption == currentQuestion.correctIndex
                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(
                                containerColor = if (wasCorrect) Color(0xFF154E3A) else Color(0xFF4D1E1E)
                            ),
                            border = BorderStroke(1.dp, if (wasCorrect) warmGold else Color(0xFFFF8F8F)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (wasCorrect) "إجابة صحيحة! بارك الله في علمك" else "حظاً أوفر — الإجابة الصحيحة موضّحة أعلاه",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (wasCorrect) warmGold else Color(0xFFFFD0D0)
                                )
                                if (currentQuestion.explanation.isNotBlank()) {
                                    Text(
                                        text = currentQuestion.explanation,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White
                                    )
                                }
                                Button(
                                    onClick = {
                                        if (wasCorrect) {
                                            if (currentIndex + 1 >= questions.size) {
                                                wonAll = true
                                                gameFinished = true
                                            } else {
                                                currentIndex += 1
                                                selectedOption = null
                                                answerRevealed = false
                                                hiddenOptions = emptySet()
                                                audiencePoll = null
                                                aiHintText = null
                                            }
                                        } else {
                                            gameFinished = true
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = warmGold,
                                        contentColor = Color(0xFF281D03)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quiz_next_button")
                                ) {
                                    Text(
                                        if (!wasCorrect) "عرض النتيجة"
                                        else if (currentIndex + 1 >= questions.size) "استلام المليون"
                                        else "السؤال التالي"
                                    )
                                }
                            }
                        }
                    }
                }

                // Fresh AI questions trigger
                item {
                    OutlinedButton(
                        onClick = {
                            if (isGeneratingFreshQuiz) return@OutlinedButton
                            isGeneratingFreshQuiz = true
                            scope.launch {
                                aiEngine.generateFreshQuizSession(15).fold(
                                    onSuccess = { list ->
                                        resetGame(list)
                                        onShowMessage("تم تحديث الجولة بـ 15 سؤالاً جديداً من Gemini AI!")
                                    },
                                    onFailure = {
                                        onShowMessage("تعذّر توليد أسئلة سحابية الآن — تستمر الأسئلة الأوفلاين.")
                                    }
                                )
                                isGeneratingFreshQuiz = false
                            }
                        },
                        border = BorderStroke(1.dp, warmGold.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = warmGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isGeneratingFreshQuiz) {
                            CircularProgressIndicator(
                                color = warmGold,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("تحدٍّ جديد بالذكاء الاصطناعي (Gemini AI)")
                    }
                }
            }
        }
    }

    if (showLadderSheet) {
        ModalBottomSheet(onDismissRequest = { showLadderSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "سلّم الجوائز (15 مستوى)",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                IslamicQuizBank.prizeLadder.reversed().forEachIndexed { revIdx, value ->
                    val realIdx = IslamicQuizBank.prizeLadder.lastIndex - revIdx
                    val isCurrent = realIdx == currentIndex && !gameFinished
                    val isSafe = realIdx in IslamicQuizBank.safeLevelIndices
                    Surface(
                        color = when {
                            isCurrent -> MaterialTheme.colorScheme.primary
                            isSafe -> MaterialTheme.colorScheme.secondaryContainer
                            else -> Color.Transparent
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "المستوى ${realIdx + 1}" + if (isSafe) " (محطة أمان)" else "",
                                color = if (isCurrent) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${formatNumber(value)} نقطة",
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrent) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun LifelineButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    warmGold: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = if (enabled) Color(0x33DFBE6E) else Color(0x11FFFFFF),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (enabled) warmGold.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.15f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) warmGold else Color.White.copy(alpha = 0.35f),
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) Color.White else Color.White.copy(alpha = 0.35f),
                maxLines = 1
            )
        }
    }
}

private fun formatNumber(value: Long): String =
    "%,d".format(value)
