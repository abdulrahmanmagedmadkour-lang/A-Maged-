package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.HisnAlMuslimBank
import com.example.ui.components.GoldSectionDivider
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.KhatibTheme
import com.example.util.QuoteCardExporter

/**
 * شاشة حصن المسلم والأذكار الكاملة (100% أوفلاين)
 * مع عداد تسبيح تفاعلي بالاهتزاز، ومشاركة بطاقة قبس PNG، ومسبحة حرة.
 */
@Composable
fun AdhkarScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    val semantic = KhatibTheme.colors

    var selectedCategoryId by remember { mutableStateOf("morning") }
    val counts = remember { mutableStateMapOf<String, Int>() }
    var freeTasbih by remember { mutableIntStateOf(0) }

    val filtered = remember(selectedCategoryId) {
        HisnAlMuslimBank.items.filter { it.categoryId == selectedCategoryId }
    }
    val completedInCat = filtered.count { (counts[it.id] ?: 0) >= it.repeatCount }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("adhkar_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                    Column {
                        Text(
                            text = "حصن المسلم والأذكار",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "أُنجز $completedInCat من ${filtered.size} في هذا القسم",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = {
                    filtered.forEach { counts[it.id] = 0 }
                    onShowMessage("تم تصفير عدادات هذا القسم")
                }) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "تصفير القسم")
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(HisnAlMuslimBank.categories, key = { it.id }) { cat ->
                FilterChip(
                    selected = selectedCategoryId == cat.id,
                    onClick = { selectedCategoryId = cat.id },
                    label = { Text(cat.titleAr) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filtered, key = { it.id }) { item ->
                val done = (counts[item.id] ?: 0).coerceAtMost(item.repeatCount)
                val isComplete = done >= item.repeatCount
                val progress = done.toFloat() / item.repeatCount.toFloat()

                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = if (isComplete) semantic.quranBg else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isComplete) semantic.quranBorder.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (!isComplete) {
                                counts[item.id] = done + 1
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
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
                            Surface(
                                color = if (isComplete) semantic.quranBorder.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isComplete) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "مكتمل", tint = semantic.quranBorder, modifier = Modifier.size(14.dp))
                                    }
                                    Text(
                                        text = "$done / ${item.repeatCount}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isComplete) semantic.quranBorder else MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = {
                                    QuoteCardExporter.createAndShareQuoteCard(
                                        context = context,
                                        badgeLabel = HisnAlMuslimBank.categories.firstOrNull { it.id == item.categoryId }?.titleAr ?: "ذكر مأثور",
                                        quoteText = item.textAr,
                                        referenceText = item.sourceAr
                                    ).onFailure { onShowMessage("تعذّر إنشاء البطاقة") }
                                }) {
                                    Icon(Icons.Outlined.Image, contentDescription = "مشاركة كبطاقة مصوّرة", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = {
                                    clipboard.setText(AnnotatedString("${item.textAr}\n(${item.sourceAr})"))
                                    onShowMessage("تم نسخ الذكر")
                                }) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ الذكر", modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        Text(
                            text = item.textAr,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = AmiriFontFamily,
                                lineHeight = MaterialTheme.typography.headlineMedium.lineHeight
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (item.virtueAr.isNotBlank()) {
                            Text(
                                text = "الفضل: ${item.virtueAr}",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.hadithBorder
                            )
                        }
                        Text(
                            text = item.sourceAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            color = if (isComplete) semantic.quranBorder else MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }
                }
            }

            // Free Electronic Tasbih
            item {
                Spacer(modifier = Modifier.height(6.dp))
                GoldSectionDivider(title = "المسبحة الإلكترونية الحرة")
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable {
                                    freeTasbih++
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$freeTasbih",
                                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Text("اضغط على الدائرة للتسبيح", style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { freeTasbih = 0 }) {
                            Text("تصفير المسبحة")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
