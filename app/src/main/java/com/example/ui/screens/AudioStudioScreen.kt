package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ai.DeliveryCoachingReport
import com.example.data.audio.LocalTtsVoiceRepository
import com.example.domain.PacingCoach
import com.example.domain.SavedAudioRecording
import com.example.domain.SectionType
import com.example.domain.Sermon
import com.example.domain.VoiceDeliveryStyle
import com.example.ui.AudioStudioState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GoldSectionDivider
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.KhatibTheme
import com.example.util.ArabicTextUtils
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun AudioStudioScreen(
    state: AudioStudioState,
    sermons: List<Sermon>,
    recordings: List<SavedAudioRecording>,
    onSelectSermon: (String) -> Unit,
    onSelectStyle: (VoiceDeliveryStyle) -> Unit,
    onToggleCloudTts: (Boolean) -> Unit,
    onRateChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onToggleDiacritics: () -> Unit,
    onSelectSection: (SectionType?) -> Unit,
    onPreviewSpeak: (Sermon) -> Unit,
    onGenerateAndSave: (Sermon) -> Unit,
    onDeleteRecording: (SavedAudioRecording) -> Unit,
    onStartSelfRecording: () -> Unit,
    onTogglePauseRecording: () -> Unit,
    onStopAndSaveRecording: (Sermon) -> Unit,
    onCancelRecording: () -> Unit,
    onAnalyzeRecording: (SavedAudioRecording, Int) -> Unit,
    onDismissCoachingReport: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semantic = KhatibTheme.colors

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartSelfRecording()
        } else {
            onShowMessage("يلزم إذن الميكروفون لتسجيل بروفة الإلقاء الشخصية.")
        }
    }

    val waveformSamples = remember { mutableStateListOf<Float>().apply { repeat(28) { add(0.08f) } } }
    LaunchedEffect(state.isRecordingSelf, state.isRecordingPaused, state.recordingAmplitude) {
        if (state.isRecordingSelf && !state.isRecordingPaused) {
            waveformSamples.removeAt(0)
            waveformSamples.add(state.recordingAmplitude.coerceIn(0.08f, 1f))
        }
    }

    val selectedSermon = remember(sermons, state.selectedSermonId) {
        sermons.firstOrNull { it.id == state.selectedSermonId } ?: sermons.firstOrNull()
    }
    val pacingReport = remember(selectedSermon, state.selectedStyle) {
        selectedSermon?.let { PacingCoach.analyze(it, state.selectedStyle) }
    }

    // Embedded offline MediaPlayer for saved WAV files
    var activePlayerId by remember { mutableStateOf<String?>(null) }
    var isPlayingFile by remember { mutableStateOf(false) }
    var playPosMs by remember { mutableIntStateOf(0) }
    var playDurMs by remember { mutableIntStateOf(1) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    val mediaPlayerHolder = remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopAndReleasePlayer() {
        runCatching {
            mediaPlayerHolder.value?.stop()
            mediaPlayerHolder.value?.release()
        }
        mediaPlayerHolder.value = null
        activePlayerId = null
        isPlayingFile = false
        playPosMs = 0
    }

    fun togglePlayRecording(rec: SavedAudioRecording) {
        if (activePlayerId == rec.id && mediaPlayerHolder.value != null) {
            val mp = mediaPlayerHolder.value ?: return
            if (mp.isPlaying) {
                mp.pause()
                isPlayingFile = false
            } else {
                mp.start()
                isPlayingFile = true
            }
            return
        }
        stopAndReleasePlayer()
        val f = File(rec.filePath)
        if (!f.exists()) {
            onShowMessage("لم يُعثر على الملف الصوتي على الجهاز.")
            return
        }
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(f.absolutePath)
                prepare()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    playbackParams = playbackParams.setSpeed(playbackSpeed)
                }
                setOnCompletionListener {
                    isPlayingFile = false
                    playPosMs = 0
                    seekTo(0)
                }
                start()
            }
            mediaPlayerHolder.value = mp
            activePlayerId = rec.id
            playDurMs = maxOf(1, mp.duration)
            isPlayingFile = true
        }.onFailure {
            onShowMessage("تعذّر تشغيل الملف الصوتي: ${it.localizedMessage ?: ""}")
        }
    }

    LaunchedEffect(activePlayerId, isPlayingFile) {
        while (activePlayerId != null && isPlayingFile) {
            mediaPlayerHolder.value?.let { mp ->
                runCatching {
                    playPosMs = mp.currentPosition
                    playDurMs = maxOf(1, mp.duration)
                }
            }
            delay(250L)
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopAndReleasePlayer() }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "استوديو الصوت والإلقاء",
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = AmiriFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "استمع للخطبة وتدرّب عليها واحفظها ملفاً صوتياً أوفلاين",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.GraphicEq,
                            contentDescription = "استوديو الصوت",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Voice Engine Switcher: Gemini AI TTS vs Offline Device TTS
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, semantic.goldAccent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_engine_switcher_card")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.useCloudGeminiTts,
                            onClick = { onToggleCloudTts(true) },
                            leadingIcon = {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Gemini AI (طبيعي)") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("engine_gemini_tts_chip")
                        )
                        FilterChip(
                            selected = !state.useCloudGeminiTts,
                            onClick = { onToggleCloudTts(false) },
                            leadingIcon = {
                                Icon(Icons.Outlined.CloudOff, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("محرك الجهاز (أوفلاين)") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("engine_local_tts_chip")
                        )
                    }
                    Text(
                        text = if (state.useCloudGeminiTts) {
                            "توليد صوت عربي تعبيري طبيعي بنموذج Gemini TTS عبر Firebase AI Logic (دون أي مفاتيح API داخل APK)، ويُحفظ كملف WAV للاستماع أوفلاين."
                        } else {
                            "وضع الطوارئ دون إنترنت: يولّد الصوت ويحفظه محلياً عبر محرك النطق المدمج بالجهاز."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (selectedSermon == null) {
            item {
                EmptyStateView(
                    title = "لا توجد خطب بعد",
                    subtitle = "أضف خطبة من قسم التحضير ثم عُد لاستوديو الصوت للاستماع والتسجيل."
                )
            }
            return@LazyColumn
        }

        // Self-Rehearsal Voice Recorder («مسجّل البروفة الشخصية - اختبر نفسك»)
        item {
            SelfRecorderCard(
                isRecording = state.isRecordingSelf,
                isPaused = state.isRecordingPaused,
                seconds = state.recordingSeconds,
                waveform = waveformSamples,
                sermonTitle = selectedSermon.title,
                onStartClick = {
                    val hasPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPermission) {
                        onStartSelfRecording()
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onPauseResumeClick = onTogglePauseRecording,
                onStopSaveClick = { onStopAndSaveRecording(selectedSermon) },
                onCancelClick = onCancelRecording
            )
        }

        // AI Delivery Coaching Report / Loading / Error
        if (state.isAnalyzingAudio || state.coachingReport != null || !state.coachingError.isNullOrBlank()) {
            item {
                AiCoachingReportCard(
                    isLoading = state.isAnalyzingAudio,
                    report = state.coachingReport,
                    errorText = state.coachingError,
                    onDismiss = onDismissCoachingReport
                )
            }
        }

        // 1. Select Sermon & Section Scope
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GoldSectionDivider(title = "1. اختر الخطبة والمقطع")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(sermons, key = { it.id }) { s ->
                            FilterChip(
                                selected = s.id == selectedSermon.id,
                                onClick = { onSelectSermon(s.id) },
                                label = {
                                    Text(
                                        text = s.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }

                    Text("نطاق القراءة والتسجيل", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = state.sectionFilter == null,
                                onClick = { onSelectSection(null) },
                                label = { Text("الخطبة كاملة") }
                            )
                        }
                        items(
                            listOf(
                                SectionType.INTRO,
                                SectionType.FIRST_SERMON,
                                SectionType.SECOND_SERMON,
                                SectionType.DUA
                            )
                        ) { type ->
                            FilterChip(
                                selected = state.sectionFilter == type,
                                onClick = { onSelectSection(type) },
                                label = { Text(type.labelAr) }
                            )
                        }
                    }
                }
            }
        }

        // 2. Delivery Style (رقة، فصاحة، تحليلي، منبري)
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GoldSectionDivider(title = "2. أسلوب الإلقاء والنبرة")
                    val rows = VoiceDeliveryStyle.entries.chunked(2)
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { style ->
                                val selected = state.selectedStyle == style
                                Surface(
                                    onClick = { onSelectStyle(style) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("voice_style_${style.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.RecordVoiceOver,
                                                contentDescription = null,
                                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = style.labelAr,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = style.descriptionAr,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Fine-tuning sliders
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("سرعة الإلقاء", style = MaterialTheme.typography.labelLarge)
                            Text("${"%.2f".format(state.speechRate)}x", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                        }
                        Slider(value = state.speechRate, onValueChange = onRateChange, valueRange = 0.65f..1.4f)
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("طبقة الصوت والرخامة", style = MaterialTheme.typography.labelLarge)
                            Text("${"%.2f".format(state.pitch)}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                        }
                        Slider(value = state.pitch, onValueChange = onPitchChange, valueRange = 0.78f..1.25f)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("قراءة النص بالتشكيل", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "تُستبعد ملاحظات الخطيب الهامشية تلقائياً من الصوت.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = state.useDiacritics, onCheckedChange = { onToggleDiacritics() })
                    }

                    // Error notice if Arabic TTS voice missing
                    AnimatedVisibility(visible = !state.errorMessage.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                Text(
                                    text = state.errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onPreviewSpeak(selectedSermon) },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("audio_preview_button")
                        ) {
                            Icon(
                                imageVector = if (state.isPreviewSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (state.isPreviewSpeaking) "إيقاف الاستماع" else "استماع فوري")
                        }
                        Button(
                            onClick = { onGenerateAndSave(selectedSermon) },
                            enabled = !state.isGeneratingFile,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("audio_generate_save_button")
                        ) {
                            if (state.isGeneratingFile) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = state.generationProgressText ?: "جارٍ التوليد...",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            } else {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (state.useCloudGeminiTts) "توليد صوت AI" else "توليد وحفظ WAV")
                            }
                        }
                    }
                }
            }
        }

        // 3. Smart Pacing Coach (Bonus Idea!)
        pacingReport?.let { report ->
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = semantic.quranBg),
                    border = BorderStroke(1.dp, semantic.quranBorder.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Outlined.Speed, contentDescription = null, tint = semantic.quranBorder)
                            Text(
                                text = "مختبر ضبط الإلقاء (${state.selectedStyle.labelAr})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = semantic.quranBorder
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MiniMetric("${report.totalWords}", "كلمة منطوقة")
                            MiniMetric("${report.estimatedMinutesAtStyle} د", "الزمن المتوقع")
                            MiniMetric("${report.targetMinutes} د", "المستهدف")
                            MiniMetric("${report.quranAndHadithCount}", "شاهد موثّق")
                        }
                        report.tips.forEach { tip ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, tint = semantic.quranBorder, modifier = Modifier.size(15.dp))
                                Text(tip, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        }

        // 4. Saved Offline Audio Library
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GoldSectionDivider(
                    title = "مكتبة التسجيلات المحفوظة (${recordings.size})",
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = playbackSpeed != 1.0f,
                    onClick = {
                        playbackSpeed = when (playbackSpeed) {
                            1.0f -> 1.25f
                            1.25f -> 0.85f
                            else -> 1.0f
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            runCatching {
                                mediaPlayerHolder.value?.let { it.playbackParams = it.playbackParams.setSpeed(playbackSpeed) }
                            }
                        }
                    },
                    label = { Text("${playbackSpeed}x") }
                )
            }
        }

        if (recordings.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = semantic.goldAccent,
                            modifier = Modifier.size(28.dp)
                        )
                        Text("لا توجد تسجيلات محفوظة بعد", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "اضغط «توليد وحفظ WAV» لإنشاء ملف صوتي يمكنك الاستماع إليه وتنزيله ومشاركته دون إنترنت.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(recordings, key = { it.id }) { rec ->
                val active = activePlayerId == rec.id
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = { togglePlayRecording(rec) },
                                color = MaterialTheme.colorScheme.primary,
                                shape = CircleShape,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (active && isPlayingFile) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (active && isPlayingFile) "إيقاف مؤقت" else "تشغيل",
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rec.sermonTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = AmiriFontFamily, fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val (badgeText, badgeBg, badgeFg) = when (rec.sourceEngine) {
                                        "USER_MIC" -> Triple("تسجيل شخصي", semantic.hadithBg, semantic.hadithBorder)
                                        "GEMINI_TTS" -> Triple("Gemini AI", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                        else -> Triple("محلي", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(
                                        color = badgeBg,
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeFg,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = "${rec.scopeLabel} • ${rec.style.labelAr} • ${ArabicTextUtils.formatDurationMmSs(rec.durationSeconds)} • ${maxOf(1, rec.fileSizeBytes / 1024)} KB",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (active) {
                            Slider(
                                value = playPosMs.toFloat().coerceIn(0f, playDurMs.toFloat()),
                                onValueChange = { pos ->
                                    playPosMs = pos.toInt()
                                    runCatching { mediaPlayerHolder.value?.seekTo(pos.toInt()) }
                                },
                                valueRange = 0f..playDurMs.toFloat()
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val isThisAnalyzing = state.isAnalyzingAudio && state.analyzingRecordingId == rec.id
                            OutlinedButton(
                                onClick = {
                                    val targetMins = sermons.firstOrNull { it.id == rec.sermonId }?.durationMinutes
                                        ?: selectedSermon.durationMinutes
                                    onAnalyzeRecording(rec, targetMins)
                                },
                                enabled = !state.isAnalyzingAudio,
                                modifier = Modifier.testTag("analyze_recording_${rec.id}")
                            ) {
                                if (isThisAnalyzing) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                } else {
                                    Icon(Icons.Outlined.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isThisAnalyzing) "جارٍ التقييم..." else "اختبر إلقائي")
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        LocalTtsVoiceRepository.saveToDownloads(context, rec)
                                            .onSuccess { onShowMessage(it) }
                                            .onFailure { onShowMessage(it.localizedMessage ?: "تعذّر الحفظ") }
                                    }
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = "تنزيل إلى مجلد Downloads", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(
                                    onClick = {
                                        LocalTtsVoiceRepository.shareAudioFile(context, rec)
                                            .onFailure { onShowMessage(it.localizedMessage ?: "تعذّرت المشاركة") }
                                    }
                                ) {
                                    Icon(Icons.Outlined.Share, contentDescription = "مشاركة الصوت", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(
                                    onClick = {
                                        if (active) stopAndReleasePlayer()
                                        onDeleteRecording(rec)
                                    }
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف التسجيل", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun MiniMetric(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SelfRecorderCard(
    isRecording: Boolean,
    isPaused: Boolean,
    seconds: Int,
    waveform: List<Float>,
    sermonTitle: String,
    onStartClick: () -> Unit,
    onPauseResumeClick: () -> Unit,
    onStopSaveClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    val semantic = KhatibTheme.colors
    val activeColor = if (isRecording && !isPaused) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isRecording) semantic.hadithBg else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isRecording) 1.5.dp else 1.dp,
            color = if (isRecording) activeColor.copy(alpha = 0.65f) else semantic.goldAccent.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("self_recorder_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = activeColor.copy(alpha = 0.14f),
                        shape = CircleShape,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isRecording) Icons.Rounded.Mic else Icons.Outlined.Mic,
                                contentDescription = "مسجل البروفة الشخصية",
                                tint = activeColor
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "مسجّل البروفة الشخصية (اختبر نفسك)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isRecording) {
                                if (isPaused) "تسجيل موقوف مؤقتاً • $sermonTitle" else "جارٍ التسجيل الآن • $sermonTitle"
                            } else {
                                "سجّل إلقاءك أوفلاين بصيغة M4A ثم اختبره بمدرّب الذكاء الاصطناعي"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (isRecording) {
                    Surface(
                        color = activeColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = ArabicTextUtils.formatDurationMmSs(seconds),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = activeColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (isRecording) {
                val barColor = activeColor
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    val count = maxOf(1, waveform.size)
                    val gap = 4.dp.toPx()
                    val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(3f)
                    val centerY = size.height / 2f
                    waveform.forEachIndexed { idx, amp ->
                        val h = (amp.coerceIn(0.08f, 1f) * size.height).coerceAtLeast(4f)
                        val x = idx * (barW + gap)
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(x, centerY - h / 2f),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPauseResumeClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("recorder_pause_resume_button")
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isPaused) "استئناف" else "إيقاف مؤقت")
                    }
                    Button(
                        onClick = onStopSaveClick,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("recorder_stop_save_button")
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("إنهاء وحفظ")
                    }
                    IconButton(
                        onClick = onCancelClick,
                        modifier = Modifier.testTag("recorder_cancel_button")
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "إلغاء التسجيل", tint = MaterialTheme.colorScheme.error)
                    }
                }
            } else {
                Button(
                    onClick = onStartClick,
                    colors = ButtonDefaults.buttonColors(containerColor = semantic.hadithBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("recorder_start_button")
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ابدأ تسجيل بروفتي الصوتية")
                }
            }
        }
    }
}

@Composable
private fun AiCoachingReportCard(
    isLoading: Boolean,
    report: DeliveryCoachingReport?,
    errorText: String?,
    onDismiss: () -> Unit
) {
    val semantic = KhatibTheme.colors
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (!errorText.isNullOrBlank()) MaterialTheme.colorScheme.errorContainer else semantic.quranBg
        ),
        border = BorderStroke(
            1.dp,
            if (!errorText.isNullOrBlank()) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else semantic.quranBorder.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_coaching_report_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Psychology,
                        contentDescription = null,
                        tint = if (!errorText.isNullOrBlank()) MaterialTheme.colorScheme.error else semantic.quranBorder
                    )
                    Text(
                        text = "تقييم مدرّب الإلقاء الذكي",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (!errorText.isNullOrBlank()) MaterialTheme.colorScheme.onErrorContainer else semantic.quranBorder
                    )
                }
                if (!isLoading) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "إغلاق التقييم")
                    }
                }
            }

            if (isLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                    Text(
                        text = "جارٍ الاستماع لتسجيلك وتحليل السرعة والوضوح والوقفات والنبرة...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            } else if (!errorText.isNullOrBlank()) {
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            } else if (report != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "${report.overallScore} / 100",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                    Text(
                        text = when {
                            report.overallScore >= 88 -> "إلقاء منبري متميز ومؤثّر، بارك الله فيك"
                            report.overallScore >= 75 -> "أداء جيد جداً مع لمسات بسيطة للكمال"
                            else -> "بداية طيبة وتدريب مثمر — راجع التوصيات بالأسفل"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                CoachingLine("السرعة والإيقاع", report.paceFeedback)
                CoachingLine("وضوح المخارج", report.clarityFeedback)
                CoachingLine("الوقفات والتنفّس", report.pausesFeedback)
                CoachingLine("النبرة والخشوع", report.toneFeedback)

                if (report.strengths.isNotEmpty()) {
                    Text("نقاط القوة", style = MaterialTheme.typography.labelLarge, color = semantic.quranBorder)
                    report.strengths.forEach { s ->
                        Text("• $s", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                if (report.improvements.isNotEmpty()) {
                    Text("توصيات للتطوير", style = MaterialTheme.typography.labelLarge, color = semantic.hadithBorder)
                    report.improvements.forEach { s ->
                        Text("• $s", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
private fun CoachingLine(label: String, text: String) {
    if (text.isBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}
