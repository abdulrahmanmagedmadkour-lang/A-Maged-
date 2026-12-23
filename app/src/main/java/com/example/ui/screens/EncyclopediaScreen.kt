package com.example.ui.screens

import android.content.Intent
import android.provider.CalendarContract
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.cloud.GoogleSignInButton
import com.example.domain.Citation
import com.example.domain.CitationType
import com.example.ui.CloudSyncUiState
import com.example.ui.EncyclopediaFilter
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GoldSectionDivider
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.KhatibTheme
import com.example.util.QuoteCardExporter

@Composable
fun EncyclopediaScreen(
    query: String,
    activeFilter: EncyclopediaFilter,
    citations: List<Citation>,
    isDarkMode: Boolean,
    defaultFontSp: Float,
    pendingSyncCount: Int,
    signedInEmail: String?,
    cloudSermonsCount: Int?,
    cloudSyncUiState: CloudSyncUiState?,
    onAuthSuccess: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFilterChange: (EncyclopediaFilter) -> Unit,
    onToggleDarkMode: () -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onAddCitationToDraft: (Citation) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val semantic = KhatibTheme.colors

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "الموسوعة المحلية الموثّقة",
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = AmiriFontFamily),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "آيات قرآنية وأحاديث معتمدة محفوظة على جهازك 100% دون إنترنت",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("encyclopedia_search_input"),
                placeholder = { Text("ابحث باللفظ أو الموضوع أو السورة...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "بحث", tint = MaterialTheme.colorScheme.primary) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "مسح البحث")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EncyclopediaFilter.entries.forEach { f ->
                    FilterChip(
                        selected = activeFilter == f,
                        onClick = { onFilterChange(f) },
                        label = { Text(f.labelAr) }
                    )
                }
            }
        }

        if (citations.isEmpty()) {
            item {
                EmptyStateView(
                    title = "لا توجد نصوص مطابقة",
                    subtitle = "جرّب البحث بكلمة أخرى دون تشكيل."
                )
            }
        } else {
            items(citations, key = { it.id }) { cit ->
                val isQuran = cit.type == CitationType.QURAN
                val bg = if (isQuran) semantic.quranBg else semantic.hadithBg
                val border = if (isQuran) semantic.quranBorder else semantic.hadithBorder

                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = bg),
                    border = BorderStroke(1.dp, border.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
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
                                color = border.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = "نص موثّق",
                                        tint = border,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${cit.type.labelAr} • ${cit.authenticityGrade}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = border
                                    )
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        val quote = if (isQuran) "﴿ ${cit.literalText} ﴾" else "« ${cit.literalText} »"
                                        val badge = if (isQuran) "قبس قرآني" else "قبس نبوي"
                                        QuoteCardExporter.createAndShareQuoteCard(
                                            context = context,
                                            badgeLabel = badge,
                                            quoteText = quote,
                                            referenceText = "${cit.reference} • ${cit.authenticityGrade}"
                                        ).onFailure {
                                            onShowMessage("تعذّر إنشاء البطاقة: ${it.localizedMessage ?: ""}")
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Image,
                                        contentDescription = "بطاقة قبس مصوّرة",
                                        tint = border,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val formatted = if (isQuran) {
                                            "﴿ ${cit.literalText} ﴾ [${cit.reference}]"
                                        } else {
                                            "« ${cit.literalText} » [${cit.reference}]"
                                        }
                                        clipboard.setText(AnnotatedString(formatted))
                                        onShowMessage("نُسخ النص الشرعي بالتشكيل والمصدر")
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = "نسخ النص",
                                        tint = border,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(onClick = { onAddCitationToDraft(cit) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddCircleOutline,
                                        contentDescription = "إضافة لمسودة الخطبة",
                                        tint = border,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (isQuran) "﴿ ${cit.literalText} ﴾" else "« ${cit.literalText} »",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = AmiriFontFamily,
                                lineHeight = MaterialTheme.typography.headlineMedium.lineHeight
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = cit.reference,
                                style = MaterialTheme.typography.labelMedium,
                                color = border
                            )
                            Text(
                                text = cit.topic,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Settings & Offline Integrity Card
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GoldSectionDivider(title = "إعدادات القراءة والعمل المحلي")

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text("الوضع الليلي للمنبر", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (isDarkMode) "مفعّل (داكن مريح للعين)" else "وضع ورقي دافئ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = isDarkMode,
                            onCheckedChange = { onToggleDarkMode() },
                            modifier = Modifier.testTag("settings_dark_mode_switch")
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("حجم الخط الافتراضي على المنبر", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${defaultFontSp.toInt()} pt",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = defaultFontSp,
                            onValueChange = onFontSizeChange,
                            valueRange = 16f..34f
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_INSERT).apply {
                                    data = CalendarContract.Events.CONTENT_URI
                                    putExtra(CalendarContract.Events.TITLE, "مراجعة خطبة الجمعة — الخطيب الذكي")
                                    putExtra(CalendarContract.Events.DESCRIPTION, "مراجعة الخطبة وتحميل الصوت قبل صلاة الجمعة.")
                                    putExtra(CalendarContract.Events.RRULE, "FREQ=WEEKLY;BYDAY=TH")
                                }
                                context.startActivity(intent)
                            }.onFailure {
                                onShowMessage("لم يُعثر على تطبيق تقويم متوافق لإضافة التذكير.")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("thursday_reminder_button")
                    ) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("إضافة تذكير ليلة الخميس")
                    }

                    // Cloud Sync Card (Google Sign-In + Firestore Enterprise)
                    Surface(
                        color = if (signedInEmail != null) semantic.quranBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (signedInEmail != null) semantic.quranBorder.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cloud_sync_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (signedInEmail != null) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                                    contentDescription = "حالة المزامنة السحابية",
                                    tint = if (signedInEmail != null) semantic.quranBorder else MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "المزامنة السحابية بين الأجهزة",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (signedInEmail != null) {
                                            "متصل بحساب: $signedInEmail"
                                        } else {
                                            "اختيارية تماماً — التطبيق يعمل 100% أوفلاين دون تسجيل دخول"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (signedInEmail == null) {
                                GoogleSignInButton(
                                    onAuthSuccess = onAuthSuccess,
                                    onAuthError = onShowMessage
                                )
                            } else {
                                val countLabel = cloudSermonsCount?.let { "$it خطبة محفوظة سحابياً" } ?: "جارٍ قراءة السحابة..."
                                Text(
                                    text = "$countLabel • المعلّق محلياً: $pendingSyncCount",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = semantic.quranBorder
                                )
                                cloudSyncUiState?.errorMessage?.let { err ->
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onSyncNow,
                                        enabled = cloudSyncUiState?.isSyncing != true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("cloud_sync_now_button")
                                    ) {
                                        if (cloudSyncUiState?.isSyncing == true) {
                                            CircularProgressIndicator(
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("جارٍ المزامنة...")
                                        } else {
                                            Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("مزامنة الآن")
                                        }
                                    }
                                    TextButton(
                                        onClick = onSignOut,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("cloud_sign_out_button")
                                    ) {
                                        Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("خروج")
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "الأمانة العلمية والخصوصية: خطبك محفوظة محلياً على جهازك أولاً، وعند تفعيل المزامنة تُعزل بياناتك بحساب Google الخاص بك فقط عبر قواعد Firestore آمنة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
