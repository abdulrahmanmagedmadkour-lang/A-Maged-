package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.HijriDateInfo
import com.example.domain.SeasonalSuggestion
import com.example.domain.Sermon
import com.example.ui.components.GoldSectionDivider
import com.example.ui.components.OfflineStatusPill
import com.example.ui.components.SermonCard
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.KhatibTheme

enum class HubDestination {
    MUSHAF,
    ADHKAR,
    RECITERS,
    PRAYER_TIMES,
    MILLIONAIRE,
    MENTOR
}

@Composable
fun HomeScreen(
    hijriToday: HijriDateInfo,
    suggestions: List<SeasonalSuggestion>,
    sermons: List<Sermon>,
    citationsCount: Int,
    pendingSyncCount: Int,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onNewSermon: () -> Unit,
    onStartFromSuggestion: (String) -> Unit,
    onOpenSermon: (String) -> Unit,
    onToggleFavorite: (Sermon) -> Unit,
    onOpenArchive: () -> Unit,
    onOpenEncyclopedia: () -> Unit,
    onOpenHubFeature: (HubDestination) -> Unit,
    isRecentlyRepeated: (Sermon) -> Boolean,
    modifier: Modifier = Modifier
) {
    val semantic = KhatibTheme.colors

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "الخطيب الذكي",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "رفيق المنبر والتحضير العلمي الموثّق",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OfflineStatusPill()
                    IconButton(
                        onClick = onToggleDarkMode,
                        modifier = Modifier.testTag("theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = if (isDarkMode) "تفعيل الوضع الورقي الدافئ" else "تفعيل الوضع الليلي",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        // Hero Banner with generated emerald/gold architectural image
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_khatib_hero_1798006984362),
                        contentDescription = "خلفية معمارية إسلامية هادئة",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Deep emerald scrim for crisp Arabic readability in both Light & Dark modes
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xD90E4D3A),
                                        Color(0xAA0E4D3A),
                                        Color(0x330E4D3A)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = Color(0x33DFBE6E),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CalendarToday,
                                        contentDescription = "التاريخ الهجري",
                                        tint = Color(0xFFF6E6BE),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = hijriToday.formattedAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFF6E6BE)
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = hijriToday.gregorianFormattedAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE6EFEA)
                            )
                            Text(
                                text = "خطبة الجمعة القادمة\nجاهزة في راحة يدك",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = AmiriFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                        }

                        Surface(
                            onClick = onNewSermon,
                            color = Color(0xFFDFBE6E),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.testTag("hero_new_sermon_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "تحضير خطبة جديدة",
                                    tint = Color(0xFF281D03),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "تحضير خطبة جديدة",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFF281D03)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Local Offline Stats Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(
                    value = sermons.size.toString(),
                    label = "خطب بالأرشيف",
                    icon = Icons.Outlined.AutoStories,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenArchive
                )
                StatCard(
                    value = citationsCount.toString(),
                    label = "نصوص موثّقة",
                    icon = Icons.Rounded.Verified,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenEncyclopedia
                )
                StatCard(
                    value = pendingSyncCount.toString(),
                    label = "بانتظار مزامنة",
                    icon = Icons.Outlined.Sync,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenArchive
                )
            }
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    title = "تحضير أوفلاين",
                    subtitle = "قوالب وبنك عناصر",
                    icon = Icons.Outlined.EditNote,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = onNewSermon,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_compose_tile")
                )
                val firstSermon = sermons.firstOrNull()
                QuickActionTile(
                    title = "وضع المنبر",
                    subtitle = firstSermon?.title ?: "قراءة ومؤقت ذكي",
                    icon = Icons.Rounded.MenuBook,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = {
                        if (firstSermon != null) onOpenSermon(firstSermon.id) else onNewSermon()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_pulpit_tile")
                )
            }
        }

        // Islamic Hub 2x3 Grid (Comprehensive companion for every Muslim & young Khatib)
        item {
            GoldSectionDivider(title = "بوابة المسلم والخطيب الشاب")
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HubFeatureCard(
                        title = "المصحف المطبوع",
                        subtitle = "604 صفحات مصوّرة",
                        icon = Icons.Rounded.MenuBook,
                        onClick = { onOpenHubFeature(HubDestination.MUSHAF) },
                        testTag = "hub_mushaf_card",
                        modifier = Modifier.weight(1f)
                    )
                    HubFeatureCard(
                        title = "حصن المسلم",
                        subtitle = "الأذكار والمسبحة",
                        icon = Icons.Rounded.VolunteerActivism,
                        onClick = { onOpenHubFeature(HubDestination.ADHKAR) },
                        testTag = "hub_adhkar_card",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HubFeatureCard(
                        title = "القرّاء والتحميل",
                        subtitle = "مصطفى إسماعيل مجود",
                        icon = Icons.Outlined.Headphones,
                        onClick = { onOpenHubFeature(HubDestination.RECITERS) },
                        testTag = "hub_reciters_card",
                        modifier = Modifier.weight(1f)
                    )
                    HubFeatureCard(
                        title = "مواقيت والأذان",
                        subtitle = "تذكير الصلاة والأذكار",
                        icon = Icons.Outlined.NotificationsActive,
                        onClick = { onOpenHubFeature(HubDestination.PRAYER_TIMES) },
                        testTag = "hub_prayer_card",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HubFeatureCard(
                        title = "من سيربح المليون",
                        subtitle = "مسابقة إسلامية شيّقة",
                        icon = Icons.Outlined.EmojiEvents,
                        onClick = { onOpenHubFeature(HubDestination.MILLIONAIRE) },
                        testTag = "hub_millionaire_card",
                        modifier = Modifier.weight(1f)
                    )
                    HubFeatureCard(
                        title = "مساعد الخطيب AI",
                        subtitle = "مرشدك مع Gemini",
                        icon = Icons.Outlined.AutoAwesome,
                        onClick = { onOpenHubFeature(HubDestination.MENTOR) },
                        testTag = "hub_mentor_card",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Seasonal Hijri suggestions
        item {
            GoldSectionDivider(title = "مقترحات الموسم (${hijriToday.monthNameAr})")
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(suggestions) { item ->
                    Card(
                        onClick = { onStartFromSuggestion(item.suggestedTopic) },
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, semantic.goldAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .width(235.dp)
                            .testTag("seasonal_suggestion_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = item.tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.subtitle,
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

        // Recent sermons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GoldSectionDivider(
                    title = "أحدث خطبك في الأرشيف",
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "عرض الكل",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenArchive)
                        .padding(horizontal = 8.dp, vertical = 12.dp)
                )
            }
        }

        items(sermons.take(3), key = { it.id }) { sermon ->
            SermonCard(
                sermon = sermon,
                onOpen = { onOpenSermon(sermon.id) },
                onToggleFavorite = { onToggleFavorite(sermon) },
                showRepeatWarning = isRecentlyRepeated(sermon)
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun StatCard(
    value: String,
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = containerColor,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(contentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColor,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HubFeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val semantic = KhatibTheme.colors
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, semantic.goldAccent.copy(alpha = 0.45f)),
        modifier = modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

