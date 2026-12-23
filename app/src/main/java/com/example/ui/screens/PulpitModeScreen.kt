package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material.icons.outlined.SpeakerNotes
import androidx.compose.material.icons.outlined.SpeakerNotesOff
import androidx.compose.material.icons.outlined.TextDecrease
import androidx.compose.material.icons.outlined.TextIncrease
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import com.example.data.ai.TargetTranslationLanguage
import com.example.domain.BlockKind
import com.example.domain.Citation
import com.example.domain.Sermon
import com.example.ui.TranslationUiState
import com.example.ui.components.GoldSectionDivider
import com.example.ui.components.VerificationBadge
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.KhatibTheme
import com.example.util.ArabicTextUtils
import com.example.util.PdfExporter
import com.example.util.QuoteCardExporter
import com.example.util.SermonJsonCodec
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PulpitModeScreen(
    sermon: Sermon,
    allCitations: List<Citation>,
    isDarkMode: Boolean,
    initialFontSp: Float,
    onToggleDarkMode: () -> Unit,
    onToggleDiacritics: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEditSermon: () -> Unit,
    onOpenAudioStudio: () -> Unit,
    translationState: TranslationUiState,
    onTranslate: (TargetTranslationLanguage) -> Unit,
    onClearTranslation: () -> Unit,
    onLogDelivery: (String, String) -> Unit,
    onDeleteSermon: () -> Unit,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val semantic = KhatibTheme.colors
    val scrollState = rememberScrollState()

    var fontSp by remember(initialFontSp) { mutableFloatStateOf(initialFontSp) }
    var showNotes by remember { mutableStateOf(true) }
    var showPronunciation by remember { mutableStateOf(false) }

    // Auto-scroll state
    var autoScrollRunning by remember { mutableStateOf(false) }
    var scrollSpeed by remember { mutableFloatStateOf(2f) } // 1..5

    // Smart timer state (linked to sermon.durationMinutes)
    val totalSeconds = maxOf(60, sermon.durationMinutes * 60)
    var elapsedSeconds by remember(sermon.id) { mutableIntStateOf(0) }
    var timerRunning by remember(sermon.id) { mutableStateOf(false) }
    var warned80 by remember(sermon.id) { mutableStateOf(false) }
    var warned100 by remember(sermon.id) { mutableStateOf(false) }

    var showExportSheet by remember { mutableStateOf(false) }
    var showLogDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showTranslateDialog by remember { mutableStateOf(false) }
    var selectedTransLang by remember { mutableStateOf(TargetTranslationLanguage.ENGLISH) }
    var mosqueDraft by remember(sermon.mosqueName) { mutableStateOf(sermon.mosqueName) }
    var reflectionDraft by remember { mutableStateOf("") }

    BackHandler(onBack = onBack)

    // Wake Lock: منع انطفاء الشاشة أثناء الوقوف على المنبر
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Smart Pulpit Timer Ticker + 80% / 100% Haptic Alerts
    LaunchedEffect(timerRunning, totalSeconds) {
        while (timerRunning) {
            delay(1000L)
            elapsedSeconds += 1
            val ratio = elapsedSeconds.toFloat() / totalSeconds.toFloat()
            if (ratio >= 0.8f && !warned80) {
                warned80 = true
                vibrateLight(context, doublePulse = false)
                onShowMessage("تنبيه المؤقت: انقضى 80% من وقت الخطبة")
            }
            if (ratio >= 1.0f && !warned100) {
                warned100 = true
                vibrateLight(context, doublePulse = true)
                onShowMessage("انتهى الوقت المستهدف (${sermon.durationMinutes} د) — يُستحب الإيجاز والدعاء")
            }
        }
    }

    // Smooth Auto-Scroll Loop
    LaunchedEffect(autoScrollRunning, scrollSpeed) {
        while (autoScrollRunning) {
            val deltaPx = scrollSpeed * 1.15f
            val consumed = scrollState.scrollBy(deltaPx)
            if (consumed == 0f && scrollState.value >= scrollState.maxValue) {
                autoScrollRunning = false
            }
            delay(32L)
        }
    }

    val progress = (elapsedSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    val timerColor = when {
        progress >= 1.0f -> semantic.timerCritical
        progress >= 0.8f -> semantic.timerWarning
        else -> MaterialTheme.colorScheme.primary
    }
    val remaining = totalSeconds - elapsedSeconds

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Top Pulpit Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("pulpit_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                        }
                        Text(
                            text = sermon.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = AmiriFontFamily, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onEditSermon,
                            modifier = Modifier.testTag("pulpit_edit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "تحرير الخطبة",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onOpenAudioStudio,
                            modifier = Modifier.testTag("pulpit_audio_studio_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GraphicEq,
                                contentDescription = "فتح استوديو الصوت والإلقاء",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = onToggleFavorite) {
                            Icon(
                                imageVector = if (sermon.isFavorite) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "المفضلة",
                                tint = if (sermon.isFavorite) semantic.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onToggleDarkMode,
                            modifier = Modifier.testTag("pulpit_theme_toggle")
                        ) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = "الوضع الليلي"
                            )
                        }
                        IconButton(
                            onClick = { showExportSheet = true },
                            modifier = Modifier.testTag("pulpit_export_button")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = "تصدير ومشاركة PDF")
                        }
                    }
                }

                // Compact reading tools strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(
                            selected = sermon.diacriticsEnabled,
                            onClick = onToggleDiacritics,
                            label = { Text("التشكيل") },
                            modifier = Modifier.testTag("toggle_diacritics_chip")
                        )
                        FilterChip(
                            selected = showNotes,
                            onClick = { showNotes = !showNotes },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (showNotes) Icons.Outlined.SpeakerNotes else Icons.Outlined.SpeakerNotesOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("الملاحظات") }
                        )
                        if (sermon.pronunciationAlerts.isNotEmpty()) {
                            IconButton(onClick = { showPronunciation = !showPronunciation }) {
                                Icon(
                                    imageVector = Icons.Outlined.Spellcheck,
                                    contentDescription = "تنبيهات ضبط اللسان",
                                    tint = if (showPronunciation) semantic.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { fontSp = (fontSp - 2f).coerceAtLeast(16f) }) {
                            Icon(Icons.Outlined.TextDecrease, contentDescription = "تصغير الخط")
                        }
                        Text(
                            text = "${fontSp.toInt()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(onClick = { fontSp = (fontSp + 2f).coerceAtMost(36f) }) {
                            Icon(Icons.Outlined.TextIncrease, contentDescription = "تكبير الخط")
                        }
                    }
                }
            }
        }

        // Pronunciation Alerts banner (collapsible)
        AnimatedVisibility(visible = showPronunciation && sermon.pronunciationAlerts.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(
                        text = "تنبيهات ضبط اللسان على المنبر:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    sermon.pronunciationAlerts.forEach { alert ->
                        Text(
                            text = "• ${alert.word}: ${alert.hint}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // Distraction-free Sermon Body (pause auto-scroll on touch!)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.any { it.pressed }) {
                                if (autoScrollRunning) autoScrollRunning = false
                            }
                        }
                    }
                }
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = sermon.title,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = AmiriFontFamily,
                        fontSize = (fontSp + 6f).sp,
                        lineHeight = (fontSp + 20f).sp
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VerificationBadge(sermon.verificationStatus)
                    Text(
                        text = "${sermon.hijriDate} • ${sermon.mosqueName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            sermon.sections.forEach { sec ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GoldSectionDivider(title = sec.title)

                    sec.blocks.forEach { b ->
                        if (b.kind == BlockKind.SPEAKER_NOTE && !showNotes) return@forEach
                        val displayBody = if (sermon.diacriticsEnabled) b.text else b.textPlain
                        when (b.kind) {
                            BlockKind.QURAN -> Surface(
                                color = semantic.quranBg,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, semantic.quranBorder.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "﴿ $displayBody ﴾",
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = AmiriFontFamily,
                                            fontSize = (fontSp + 1f).sp,
                                            lineHeight = (fontSp * 1.78f).sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = "نص قرآني موثّق",
                                            tint = semantic.quranBorder,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${b.reference.orEmpty()} • موثّق من المصدر",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = semantic.quranBorder
                                        )
                                    }
                                }
                            }

                            BlockKind.HADITH -> Surface(
                                color = semantic.hadithBg,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, semantic.hadithBorder.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "« $displayBody »",
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = AmiriFontFamily,
                                            fontSize = fontSp.sp,
                                            lineHeight = (fontSp * 1.72f).sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "${b.reference.orEmpty()} • ${b.authenticityGrade.orEmpty()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = semantic.hadithBorder
                                    )
                                }
                            }

                            BlockKind.SPEAKER_NOTE -> Surface(
                                color = semantic.noteBg,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, semantic.noteBorder.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RecordVoiceOver,
                                        contentDescription = "ملاحظة هامشية للخطيب",
                                        tint = semantic.noteBorder,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "ملاحظة هامشية (لا تُقرأ بصوت عالٍ)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = semantic.noteBorder
                                        )
                                        Text(
                                            text = b.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            BlockKind.PROSE -> Text(
                                text = displayBody,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = AmiriFontFamily,
                                    fontSize = fontSp.sp,
                                    lineHeight = (fontSp * 1.75f).sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(48.dp))
        }

        // Bottom Smart Timer + Auto-Scroll Control Deck
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = timerColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Smart timer controls
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { timerRunning = !timerRunning },
                            modifier = Modifier.testTag("pulpit_timer_toggle")
                        ) {
                            Icon(
                                imageVector = if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (timerRunning) "إيقاف المؤقت" else "تشغيل المؤقت",
                                tint = timerColor
                            )
                        }
                        Column {
                            Text(
                                text = if (remaining >= 0) ArabicTextUtils.formatDurationMmSs(remaining) else "+${ArabicTextUtils.formatDurationMmSs(-remaining)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = timerColor
                            )
                            Text(
                                text = "الوقت (${sermon.durationMinutes} د)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                timerRunning = false
                                elapsedSeconds = 0
                                warned80 = false
                                warned100 = false
                            }
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "تصفير المؤقت", modifier = Modifier.size(18.dp))
                        }
                    }

                    // Auto-scroll controls
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).padding(start = 8.dp)
                    ) {
                        FilterChip(
                            selected = autoScrollRunning,
                            onClick = { autoScrollRunning = !autoScrollRunning },
                            label = { Text(if (autoScrollRunning) "إيقاف" else "تمرير") },
                            modifier = Modifier.testTag("pulpit_autoscroll_toggle")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Slider(
                            value = scrollSpeed,
                            onValueChange = { scrollSpeed = it },
                            valueRange = 1f..5f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    // Export / Actions Bottom Sheet
    if (showExportSheet) {
        ModalBottomSheet(onDismissRequest = { showExportSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("تصدير ومشاركة الخطبة", style = MaterialTheme.typography.titleLarge)
                SheetActionRow(
                    icon = Icons.Outlined.PictureAsPdf,
                    title = "توليد ومشاركة PDF للطباعة",
                    subtitle = "تنسيق عربي A4 مميّز للآيات والأحاديث (أوفلاين)",
                    onClick = {
                        showExportSheet = false
                        PdfExporter.generateAndSharePdf(
                            context = context,
                            sermon = sermon,
                            showDiacritics = sermon.diacriticsEnabled,
                            includeSpeakerNotes = showNotes
                        ).onFailure {
                            onShowMessage("تعذّر توليد ملف PDF: ${it.localizedMessage ?: ""}")
                        }
                    }
                )
                SheetActionRow(
                    icon = Icons.Outlined.Image,
                    title = "بطاقة قبس الجمعة (صورة PNG)",
                    subtitle = "تصميم زمردي وذهبي جاهز للمشاركة عبر واتساب وإنستغرام",
                    onClick = {
                        showExportSheet = false
                        val highlight = sermon.sections.flatMap { it.blocks }
                            .firstOrNull { it.kind == BlockKind.QURAN || it.kind == BlockKind.HADITH }
                        val badge = when (highlight?.kind) {
                            BlockKind.QURAN -> "آية من خطبة الجمعة"
                            BlockKind.HADITH -> "حديث من خطبة الجمعة"
                            else -> "قبس من خطبة الجمعة"
                        }
                        val quote = when (highlight?.kind) {
                            BlockKind.QURAN -> "﴿ ${highlight.text} ﴾"
                            BlockKind.HADITH -> "« ${highlight.text} »"
                            else -> sermon.title
                        }
                        val ref = highlight?.reference?.takeIf { it.isNotBlank() } ?: sermon.topic
                        QuoteCardExporter.createAndShareQuoteCard(
                            context = context,
                            badgeLabel = badge,
                            quoteText = quote,
                            referenceText = ref,
                            footerSubtitle = "${sermon.mosqueName} • الخطيب الذكي"
                        ).onFailure {
                            onShowMessage("تعذّر إنشاء البطاقة: ${it.localizedMessage ?: ""}")
                        }
                    }
                )
                SheetActionRow(
                    icon = Icons.Outlined.Translate,
                    title = "ملخّص وترجمة الخطبة (لغات متعددة)",
                    subtitle = "English • اردو • Français • Türkçe للمصلين غير الناطقين بالعربية",
                    onClick = {
                        showExportSheet = false
                        showTranslateDialog = true
                    }
                )
                SheetActionRow(
                    icon = Icons.Outlined.ContentCopy,
                    title = "نسخ النص الكامل",
                    subtitle = "نص منسّق جاهز للإرسال أو المراجعة",
                    onClick = {
                        showExportSheet = false
                        val text = SermonJsonCodec.exportPlainText(sermon, sermon.diacriticsEnabled, showNotes)
                        clipboard.setText(AnnotatedString(text))
                        onShowMessage("تم نسخ نص الخطبة")
                    }
                )
                SheetActionRow(
                    icon = Icons.Outlined.Share,
                    title = "مشاركة نصية سريعة",
                    subtitle = "إرسال عبر التطبيقات المثبتة",
                    onClick = {
                        showExportSheet = false
                        val text = SermonJsonCodec.exportPlainText(sermon, sermon.diacriticsEnabled, showNotes)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, sermon.title)
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(intent, "مشاركة الخطبة"))
                    }
                )
                SheetActionRow(
                    icon = Icons.Outlined.Code,
                    title = "نسخ بصيغة JSON القياسية",
                    subtitle = "يتضمن وسوم التحقق والملاحظات الهامشية والمصادر",
                    onClick = {
                        showExportSheet = false
                        val json = SermonJsonCodec.exportFullSermonJson(sermon, allCitations)
                        clipboard.setText(AnnotatedString(json))
                        onShowMessage("تم نسخ الخطبة بصيغة JSON Schema")
                    }
                )
                SheetActionRow(
                    icon = Icons.Outlined.Mosque,
                    title = "تسجيل إلقاء الخطبة في مسجد",
                    subtitle = "لتفعيل تنبيه عدم التكرار خلال 90 يوماً",
                    onClick = {
                        showExportSheet = false
                        showLogDialog = true
                    }
                )
                SheetActionRow(
                    icon = Icons.Outlined.DeleteOutline,
                    title = "حذف الخطبة من الأرشيف",
                    subtitle = "لا يمكن التراجع عن الحذف المحلي",
                    isDestructive = true,
                    onClick = {
                        showExportSheet = false
                        showDeleteConfirm = true
                    }
                )
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    if (showLogDialog) {
        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            title = { Text("تسجيل إلقاء الخطبة وتقييم الأداء") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = mosqueDraft,
                        onValueChange = { mosqueDraft = it },
                        label = { Text("اسم المسجد") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reflectionDraft,
                        onValueChange = { reflectionDraft = it },
                        label = { Text("ملاحظة ما بعد الجمعة (اختياري)") },
                        placeholder = { Text("مثال: تفاعل رائع مع القصة الثانية، التوقيت ممتاز") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onLogDelivery(mosqueDraft, reflectionDraft)
                    reflectionDraft = ""
                    showLogDialog = false
                }) {
                    Text("تسجيل")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف الخطبة؟") },
            text = { Text("سيتم حذف «${sermon.title}» من الأرشيف المحلي على جهازك.") },
            confirmButton = {
                Button(onClick = {
                    showDeleteConfirm = false
                    onDeleteSermon()
                }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("إلغاء") }
            }
        )
    }

    if (showTranslateDialog) {
        AlertDialog(
            onDismissRequest = {
                showTranslateDialog = false
                onClearTranslation()
            },
            title = { Text("ملخّص وترجمة الخطبة") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TargetTranslationLanguage.entries) { lang ->
                            FilterChip(
                                selected = selectedTransLang == lang,
                                onClick = { selectedTransLang = lang },
                                label = { Text("${lang.labelAr} (${lang.nativeName})") }
                            )
                        }
                    }
                    Button(
                        onClick = { onTranslate(selectedTransLang) },
                        enabled = !translationState.isLoading,
                        modifier = Modifier.fillMaxWidth().testTag("generate_translation_button")
                    ) {
                        if (translationState.isLoading) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("جارٍ التلخيص والترجمة...")
                        } else {
                            Icon(Icons.Outlined.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ترجمة إلى ${selectedTransLang.labelAr}")
                        }
                    }

                    translationState.error?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }

                    translationState.result?.let { res ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(res.translatedTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(res.summary, style = MaterialTheme.typography.bodySmall)
                                if (res.keyTakeaways.isNotEmpty()) {
                                    res.keyTakeaways.forEach { t ->
                                        Text("• $t", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                if (res.note.isNotBlank()) {
                                    Text(res.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    val shareText = buildString {
                                        appendLine(res.translatedTitle)
                                        appendLine()
                                        appendLine(res.summary)
                                        if (res.keyTakeaways.isNotEmpty()) {
                                            appendLine()
                                            res.keyTakeaways.forEach { appendLine("• $it") }
                                        }
                                        if (res.note.isNotBlank()) {
                                            appendLine()
                                            append(res.note)
                                        }
                                    }
                                    TextButton(onClick = {
                                        clipboard.setText(AnnotatedString(shareText))
                                        onShowMessage("تم نسخ الملخّص المترجم")
                                    }) { Text("نسخ") }
                                    TextButton(onClick = {
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, res.translatedTitle)
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "مشاركة الملخّص المترجم"))
                                    }) { Text("مشاركة") }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showTranslateDialog = false
                    onClearTranslation()
                }) { Text("إغلاق") }
            }
        )
    }
}

@Composable
private fun SheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = tint)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = if (isDestructive) tint else MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun vibrateLight(context: Context, doublePulse: Boolean) {
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            mgr.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = if (doublePulse) {
                VibrationEffect.createWaveform(longArrayOf(0, 120, 90, 160), -1)
            } else {
                VibrationEffect.createOneShot(90, VibrationEffect.DEFAULT_AMPLITUDE)
            }
            vibrator.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(100)
        }
    }
}
