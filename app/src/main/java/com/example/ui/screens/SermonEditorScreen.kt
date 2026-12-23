package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.OpeningDuaBank
import com.example.domain.BlockKind
import com.example.domain.SectionType
import com.example.domain.Sermon
import com.example.domain.SermonBlock
import com.example.domain.VerificationStatus
import com.example.ui.components.GoldSectionDivider
import com.example.ui.theme.AmiriFontFamily
import com.example.util.ArabicTextUtils

/**
 * محرر كامل للخطبة المحفوظة: تعديل العنوان والمسجد والمدة وكل فقرة وملاحظة هامشية،
 * مع تدوير المقدمات والأدعية لتجنّب التكرار اللفظي بين الجُمَع.
 */
@Composable
fun SermonEditorScreen(
    sermon: Sermon,
    onSave: (Sermon) -> Unit,
    onCancel: () -> Unit
) {
    var title by remember(sermon.id) { mutableStateOf(sermon.title) }
    var topic by remember(sermon.id) { mutableStateOf(sermon.topic) }
    var mosque by remember(sermon.id) { mutableStateOf(sermon.mosqueName) }
    var duration by remember(sermon.id) { mutableIntStateOf(sermon.durationMinutes) }
    var sections by remember(sermon.id) { mutableStateOf(sermon.sections) }

    BackHandler(onBack = onCancel)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "إلغاء")
                    }
                    Text(
                        text = "تحرير الخطبة",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily, fontWeight = FontWeight.Bold)
                    )
                }
                Button(
                    onClick = {
                        val plainAll = sections.flatMap { it.blocks }.joinToString(" ") { it.textPlain }
                        val updated = sermon.copy(
                            title = title.trim().ifBlank { sermon.title },
                            topic = topic.trim().ifBlank { sermon.topic },
                            mosqueName = mosque.trim().ifBlank { sermon.mosqueName },
                            durationMinutes = duration.coerceIn(5, 60),
                            sections = sections,
                            pronunciationAlerts = ArabicTextUtils.detectPronunciationAlerts(plainAll),
                            updatedAt = System.currentTimeMillis()
                        )
                        onSave(updated)
                    },
                    modifier = Modifier.testTag("editor_save_button")
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حفظ")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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
                        GoldSectionDivider(title = "البيانات الأساسية")
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("عنوان الخطبة") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = topic,
                            onValueChange = { topic = it },
                            label = { Text("الموضوع") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = mosque,
                                onValueChange = { mosque = it },
                                label = { Text("المسجد") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = duration.toString(),
                                onValueChange = { duration = it.toIntOrNull()?.coerceIn(1, 60) ?: duration },
                                label = { Text("المدة (د)") },
                                singleLine = true,
                                modifier = Modifier.width(96.dp)
                            )
                        }
                    }
                }
            }

            // Rotating Openings & Duas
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
                        GoldSectionDivider(title = "تدوير المقدمة والدعاء (منع التكرار اللفظي)")
                        Text("استبدال المقدمة بضغطة زر:", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(OpeningDuaBank.openings) { (label, text) ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        sections = sections.map { sec ->
                                            if (sec.type == SectionType.INTRO) {
                                                val newBlock = SermonBlock(
                                                    kind = BlockKind.PROSE,
                                                    text = text,
                                                    textPlain = ArabicTextUtils.stripDiacritics(text),
                                                    verificationBadge = VerificationStatus.VERIFIED_LOCAL,
                                                    readAloud = true
                                                )
                                                val keepNotes = sec.blocks.filter { it.kind == BlockKind.SPEAKER_NOTE }
                                                sec.copy(blocks = listOf(newBlock) + keepNotes)
                                            } else sec
                                        }
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }

                        Text("استبدال الدعاء الختامي:", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(OpeningDuaBank.duas) { (label, text) ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        sections = sections.map { sec ->
                                            if (sec.type == SectionType.DUA) {
                                                val newBlock = SermonBlock(
                                                    kind = BlockKind.PROSE,
                                                    text = text,
                                                    textPlain = ArabicTextUtils.stripDiacritics(text),
                                                    verificationBadge = VerificationStatus.VERIFIED_LOCAL,
                                                    readAloud = true
                                                )
                                                val keepNotes = sec.blocks.filter { it.kind == BlockKind.SPEAKER_NOTE }
                                                sec.copy(blocks = listOf(newBlock) + keepNotes)
                                            } else sec
                                        }
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            }

            // Editable sections
            itemsIndexed(sections) { sIdx, sec ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GoldSectionDivider(title = sec.title)
                        sec.blocks.forEachIndexed { bIdx, b ->
                            val isCitation = b.kind == BlockKind.QURAN || b.kind == BlockKind.HADITH
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isCitation) "${b.kind.labelAr} (${b.reference.orEmpty()}) — نص موثّق" else b.kind.labelAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (b.kind == BlockKind.SPEAKER_NOTE) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                                    )
                                    IconButton(
                                        onClick = {
                                            sections = sections.mapIndexed { idx, cur ->
                                                if (idx == sIdx) cur.copy(blocks = cur.blocks.filterIndexed { bi, _ -> bi != bIdx }) else cur
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "حذف الفقرة",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (isCitation) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = b.text,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = AmiriFontFamily),
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                } else {
                                    OutlinedTextField(
                                        value = b.text,
                                        onValueChange = { updatedText ->
                                            sections = sections.mapIndexed { idx, cur ->
                                                if (idx == sIdx) {
                                                    cur.copy(
                                                        blocks = cur.blocks.mapIndexed { bi, cb ->
                                                            if (bi == bIdx) cb.copy(
                                                                text = updatedText,
                                                                textPlain = ArabicTextUtils.stripDiacritics(updatedText)
                                                            ) else cb
                                                        }
                                                    )
                                                } else cur
                                            }
                                        },
                                        minLines = 2,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    sections = sections.mapIndexed { idx, cur ->
                                        if (idx == sIdx) cur.copy(
                                            blocks = cur.blocks + SermonBlock(
                                                kind = BlockKind.PROSE,
                                                text = "",
                                                textPlain = "",
                                                verificationBadge = VerificationStatus.NEEDS_REVIEW,
                                                readAloud = true
                                            )
                                        ) else cur
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("فقرة متن")
                            }
                            OutlinedButton(
                                onClick = {
                                    sections = sections.mapIndexed { idx, cur ->
                                        if (idx == sIdx) cur.copy(
                                            blocks = cur.blocks + SermonBlock(
                                                kind = BlockKind.SPEAKER_NOTE,
                                                text = "",
                                                textPlain = "",
                                                verificationBadge = VerificationStatus.VERIFIED_LOCAL,
                                                readAloud = false
                                            )
                                        ) else cur
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.AddComment, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ملاحظة")
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}
