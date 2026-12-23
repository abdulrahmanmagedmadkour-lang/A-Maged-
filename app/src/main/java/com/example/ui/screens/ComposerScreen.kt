package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.Audience
import com.example.domain.BlockKind
import com.example.domain.Citation
import com.example.domain.CitationType
import com.example.domain.SermonStyle
import com.example.ui.ComposerState
import com.example.ui.components.GoldSectionDivider
import com.example.ui.components.VerificationBadge
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.KhatibTheme

@Composable
fun ComposerScreen(
    state: ComposerState,
    allCitations: List<Citation>,
    onTopicChange: (String) -> Unit,
    onRefreshOutlines: () -> Unit,
    onMosqueChange: (String) -> Unit,
    onDurationChange: (Int) -> Unit,
    onStyleChange: (SermonStyle) -> Unit,
    onAudienceChange: (Audience) -> Unit,
    onToggleOutline: (String) -> Unit,
    onAddOutline: (String, Boolean) -> Unit,
    onRemoveOutline: (String) -> Unit,
    onToggleCitation: (String) -> Unit,
    onComposeLocally: () -> Unit,
    onComposeWithAi: () -> Unit,
    onBackToStage1: () -> Unit,
    onSaveDraft: (openInPulpit: Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var newOutlineText by remember { mutableStateOf("") }
    var newOutlineIsStory by remember { mutableStateOf(false) }

    // الإملاء الصوتي العربي بدون طلب صلاحية RECORD_AUDIO (مع fallback يدوي أوفلاين)
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim()
            if (!spoken.isNullOrBlank()) {
                onTopicChange(spoken)
                onRefreshOutlines()
            }
        }
    }

    if (state.stage == 2 && state.draftSermon != null) {
        val draft = state.draftSermon
        val semantic = KhatibTheme.colors
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onBackToStage1) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع لتعديل العناصر")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تعديل العناصر")
                    }
                    VerificationBadge(draft.verificationStatus)
                }
                Text(
                    text = draft.title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = AmiriFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "تقدير زمن الإلقاء: ${draft.estimatedReadingMinutes()} د (${draft.estimatedWordCount()} كلمة) • المستهدف: ${draft.durationMinutes} د • ${draft.style.labelAr}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(draft.sections, key = { it.order }) { sec ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GoldSectionDivider(title = sec.title)
                        sec.blocks.forEach { b ->
                            when (b.kind) {
                                BlockKind.QURAN -> Surface(
                                    color = semantic.quranBg,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, semantic.quranBorder.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = "﴿ ${b.text} ﴾",
                                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = AmiriFontFamily),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${b.reference.orEmpty()} • موثّق من القاعدة المحلية",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = semantic.quranBorder
                                        )
                                    }
                                }
                                BlockKind.HADITH -> Surface(
                                    color = semantic.hadithBg,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, semantic.hadithBorder.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = "« ${b.text} »",
                                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = AmiriFontFamily),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${b.reference.orEmpty()} • ${b.authenticityGrade.orEmpty()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = semantic.hadithBorder
                                        )
                                    }
                                }
                                BlockKind.SPEAKER_NOTE -> Surface(
                                    color = semantic.noteBg,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "ملاحظة لا تُقرأ: ${b.text}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantic.noteBorder,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                                BlockKind.PROSE -> Text(
                                    text = b.text,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = AmiriFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSaveDraft(false) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("save_draft_button")
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ بالأرشيف")
                    }
                    Button(
                        onClick = { onSaveDraft(true) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("save_and_open_pulpit_button")
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ وفتح المنبر")
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "تحضير الخطبة (أوفلاين)",
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = AmiriFontFamily),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "بنك العناصر والقصص أولاً، ثم تركيب الخطبة بفصل كامل بين المتن والنصوص الشرعية الموثّقة",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Topic & Voice Dictation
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
                    GoldSectionDivider(title = "1. الموضوع والمسجد")
                    OutlinedTextField(
                        value = state.topic,
                        onValueChange = onTopicChange,
                        label = { Text("عنوان أو موضوع الخطبة") },
                        placeholder = { Text("مثال: الصبر والفرج، أمانة الكلمة، بر الوالدين") },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar")
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, "تحدث بموضوع الخطبة")
                                        }
                                        voiceLauncher.launch(intent)
                                    }.onFailure {
                                        onShowMessage("الإملاء الصوتي غير متوفر حالياً — يمكنك الكتابة يدوياً دون إنترنت.")
                                    }
                                },
                                modifier = Modifier.testTag("voice_dictation_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Mic,
                                    contentDescription = "إملاء صوتي عربي",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("composer_topic_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )

                    OutlinedTextField(
                        value = state.mosqueName,
                        onValueChange = onMosqueChange,
                        label = { Text("اسم المسجد (لفحص عدم التكرار)") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Mosque,
                                contentDescription = "المسجد",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("composer_mosque_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )

                    AnimatedVisibility(visible = state.repeatAlert != null) {
                        state.repeatAlert?.let { alert ->
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = "تنبيه تكرار",
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "تنبيه عدم التكرار: أُلقيت خطبة قريبة «${alert.sermonTitle}» في ${alert.mosqueName} منذ ${alert.daysAgo} يوماً (${alert.hijriDate}).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Duration, Style, Audience
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GoldSectionDivider(title = "2. المدة والأسلوب والجمهور")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(10, 15, 20).forEach { min ->
                            FilterChip(
                                selected = state.durationMinutes == min,
                                onClick = { onDurationChange(min) },
                                label = { Text("$min دقيقة") }
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "${state.durationMinutes} د",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = state.durationMinutes.toFloat(),
                        onValueChange = { onDurationChange(it.toInt()) },
                        valueRange = 8f..35f
                    )

                    Text("أسلوب الخطبة", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SermonStyle.entries) { st ->
                            FilterChip(
                                selected = state.style == st,
                                onClick = { onStyleChange(st) },
                                label = { Text(st.labelAr) }
                            )
                        }
                    }
                    Text(
                        text = state.style.descriptionAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text("الجمهور والمكان", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(Audience.entries) { aud ->
                            FilterChip(
                                selected = state.audience == aud,
                                onClick = { onAudienceChange(aud) },
                                label = { Text(aud.labelAr) }
                            )
                        }
                    }
                }
            }
        }

        // Outline & Story Bank
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GoldSectionDivider(
                            title = "3. بنك العناصر والقصص",
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onRefreshOutlines) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "اقتراح عناصر من القوالب",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    state.outlines.forEach { item ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.selected,
                                    onCheckedChange = { onToggleOutline(item.id) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (item.isStory) {
                                        Text(
                                            text = "موقف / قصة مقترحة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                                IconButton(onClick = { onRemoveOutline(item.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "حذف العنصر",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newOutlineText,
                            onValueChange = { newOutlineText = it },
                            placeholder = { Text("أضف عنصراً أو قصة...") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = newOutlineIsStory,
                            onClick = { newOutlineIsStory = !newOutlineIsStory },
                            label = { Text("قصة") }
                        )
                        IconButton(
                            onClick = {
                                onAddOutline(newOutlineText, newOutlineIsStory)
                                newOutlineText = ""
                            },
                            modifier = Modifier.testTag("add_outline_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "إضافة عنصر",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Verified Citations Picker
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GoldSectionDivider(title = "4. اختيار شواهد موثّقة (${state.selectedCitationIds.size})")
                    Text(
                        text = "إن لم تختر، سيختار المحرك المحلي أنسب الآيات والأحاديث حرفياً من الموسوعة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(allCitations.filter { it.id != "q_ahzab_56" }) { cit ->
                            val selected = state.selectedCitationIds.contains(cit.id)
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleCitation(cit.id) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                label = {
                                    Text(
                                        text = if (cit.type == CitationType.QURAN) cit.reference else cit.topic,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            AnimatedVisibility(visible = !state.aiErrorMessage.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Text(
                        text = state.aiErrorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onComposeWithAi,
                    enabled = !state.isGeneratingAiDraft,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("compose_gemini_ai_button")
                ) {
                    if (state.isGeneratingAiDraft) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("جارٍ الصياغة بـ Gemini AI...")
                    } else {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "توليد ذكي بـ Gemini AI (مع شواهد موثّقة)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
                OutlinedButton(
                    onClick = onComposeLocally,
                    enabled = !state.isGeneratingAiDraft,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("compose_local_button")
                ) {
                    Text(
                        text = "تركيب فوري من القوالب المحلية (أوفلاين)",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
