package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.prayer.CityOption
import com.example.data.prayer.PrayerTimesRepository
import com.example.data.prayer.PrayerTimings
import com.example.notifications.PrayerReminderReceiver
import com.example.notifications.PrayerScheduler
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.KhatibTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerTimesScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val repo = remember(context) { PrayerTimesRepository(context) }
    val scope = rememberCoroutineScope()
    val semantic = KhatibTheme.colors

    BackHandler(onBack = onBack)

    var selectedCity by remember { mutableStateOf(repo.selectedCity()) }
    var timings by remember { mutableStateOf(repo.loadCachedTimings()) }
    var isLoading by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(repo.loadReminderSettings()) }

    var pendingActionAfterPermission by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingActionAfterPermission?.invoke()
            pendingActionAfterPermission = null
        } else {
            onShowMessage("يلزم السماح بالإشعارات لتصلك تنبيهات الأذان والأذكار في موعدها.")
            pendingActionAfterPermission = null
        }
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                action()
            } else {
                pendingActionAfterPermission = action
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            action()
        }
    }

    fun fetchForCity(city: CityOption, rescheduleIfEnabled: Boolean = true) {
        selectedCity = city
        scope.launch {
            isLoading = true
            repo.fetchTimings(city).fold(
                onSuccess = { fresh ->
                    timings = fresh
                    if (rescheduleIfEnabled && settings.adhanEnabled) {
                        PrayerScheduler.scheduleAllPrayers(context, fresh)
                    }
                    onShowMessage("تم تحديث مواقيت ${city.nameAr} بنجاح")
                },
                onFailure = {
                    onShowMessage("تعذّر تحديث المواقيت — يُعرض آخر توقيت محفوظ إن وجد.")
                }
            )
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        if (timings == null || timings?.cityId != selectedCity.id) {
            fetchForCity(selectedCity)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("prayer_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "مواقيت الصلاة والتذكيرات",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "أذان في الموعد · أذكار الصباح والمساء",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { fetchForCity(selectedCity) }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "تحديث المواقيت")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // City selector chips
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Outlined.LocationCity,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "اختر المدينة:",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    repo.cities.forEach { city ->
                        FilterChip(
                            selected = city.id == selectedCity.id,
                            onClick = { fetchForCity(city) },
                            label = { Text(city.nameAr) }
                        )
                    }
                }
            }

            // Next prayer countdown hero card
            val currentTimings = timings
            if (isLoading && currentTimings == null) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (currentTimings != null) {
                val (nextName, remaining) = repo.nextPrayerInfo(currentTimings)
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF0E4D3A), Color(0xFF196B52))
                                    )
                                )
                                .padding(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "الصلاة القادمة — ${currentTimings.cityAr}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFE5F2EC)
                                    )
                                    Text(
                                        text = nextName,
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontFamily = AmiriFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color(0xFFF6E6BE)
                                    )
                                    Text(
                                        text = remaining,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Mosque,
                                    contentDescription = "مسجد",
                                    tint = Color(0xFFDFBE6E),
                                    modifier = Modifier.size(56.dp)
                                )
                            }
                        }
                    }
                }

                // Prayer times list
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrayerRow("الفجر", currentTimings.fajr, Icons.Outlined.WbTwilight, nextName == "الفجر")
                        PrayerRow("الشروق", currentTimings.sunrise, Icons.Outlined.WbSunny, false)
                        PrayerRow("الظهر", currentTimings.dhuhr, Icons.Outlined.WbSunny, nextName == "الظهر")
                        PrayerRow("العصر", currentTimings.asr, Icons.Outlined.WbSunny, nextName == "العصر")
                        PrayerRow("المغرب", currentTimings.maghrib, Icons.Outlined.WbTwilight, nextName == "المغرب")
                        PrayerRow("العشاء", currentTimings.isha, Icons.Rounded.NightsStay, nextName == "العشاء")
                    }
                }
            }

            // Reminder toggles card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, semantic.goldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "تذكيرات الأذان والأذكار التلقائية",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        ReminderToggleRow(
                            title = "تذكير الأذان في الموعد",
                            subtitle = "إشعار عند كل صلاة (الفجر، الظهر، العصر، المغرب، العشاء)",
                            checked = settings.adhanEnabled,
                            testTag = "toggle_adhan_reminder",
                            onCheckedChange = { enable ->
                                if (enable) {
                                    runWithNotificationPermission {
                                        val updated = settings.copy(adhanEnabled = true)
                                        settings = updated
                                        repo.saveReminderSettings(updated)
                                        timings?.let { PrayerScheduler.scheduleAllPrayers(context, it) }
                                        onShowMessage("تم تفعيل تنبيهات الأذان لجميع الصلوات الخمس")
                                    }
                                } else {
                                    val updated = settings.copy(adhanEnabled = false)
                                    settings = updated
                                    repo.saveReminderSettings(updated)
                                    PrayerScheduler.cancelAllPrayers(context)
                                    onShowMessage("تم إيقاف تنبيهات الأذان")
                                }
                            }
                        )

                        ReminderToggleRow(
                            title = "تذكير أذكار الصباح",
                            subtitle = "يومياً الساعة 6:00 صباحاً",
                            checked = settings.morningAdhkarEnabled,
                            testTag = "toggle_morning_adhkar",
                            onCheckedChange = { enable ->
                                if (enable) {
                                    runWithNotificationPermission {
                                        val updated = settings.copy(morningAdhkarEnabled = true)
                                        settings = updated
                                        repo.saveReminderSettings(updated)
                                        PrayerScheduler.scheduleMorningAdhkar(context)
                                        onShowMessage("تم جدولة تذكير أذكار الصباح يومياً الساعة 6:00 ص")
                                    }
                                } else {
                                    val updated = settings.copy(morningAdhkarEnabled = false)
                                    settings = updated
                                    repo.saveReminderSettings(updated)
                                    PrayerScheduler.cancelMorningAdhkar(context)
                                    onShowMessage("تم إيقاف تذكير أذكار الصباح")
                                }
                            }
                        )

                        ReminderToggleRow(
                            title = "تذكير أذكار المساء",
                            subtitle = "يومياً الساعة 5:00 مساءً",
                            checked = settings.eveningAdhkarEnabled,
                            testTag = "toggle_evening_adhkar",
                            onCheckedChange = { enable ->
                                if (enable) {
                                    runWithNotificationPermission {
                                        val updated = settings.copy(eveningAdhkarEnabled = true)
                                        settings = updated
                                        repo.saveReminderSettings(updated)
                                        PrayerScheduler.scheduleEveningAdhkar(context)
                                        onShowMessage("تم جدولة تذكير أذكار المساء يومياً الساعة 5:00 م")
                                    }
                                } else {
                                    val updated = settings.copy(eveningAdhkarEnabled = false)
                                    settings = updated
                                    repo.saveReminderSettings(updated)
                                    PrayerScheduler.cancelEveningAdhkar(context)
                                    onShowMessage("تم إيقاف تذكير أذكار المساء")
                                }
                            }
                        )

                        OutlinedButton(
                            onClick = {
                                runWithNotificationPermission {
                                    val shown = PrayerReminderReceiver.showNotification(
                                        context = context,
                                        id = 4999,
                                        title = "اختبار تذكير الخطيب الذكي",
                                        body = "ما شاء الله! الإشعارات تعمل بنجاح لتنبيهك بمواعيد الأذان والأذكار."
                                    )
                                    onShowMessage(
                                        if (shown) "تم إرسال إشعار تجريبي الآن — تفقد شريط الإشعارات"
                                        else "تعذّر عرض الإشعار — تأكد من تفعيل أذونات الإشعارات للتطبيق."
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("test_prayer_notification_button")
                        ) {
                            Text("اختبار الإشعار الآن")
                        }
                    }
                }
            }

            if (currentTimings == null && !isLoading) {
                item {
                    Button(
                        onClick = { fetchForCity(selectedCity) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("جلب مواقيت الصلاة الآن")
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun PrayerRow(
    name: String,
    time: String,
    icon: ImageVector,
    isNext: Boolean
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isNext) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isNext) 1.5.dp else 1.dp,
            color = if (isNext) KhatibTheme.colors.goldAccent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = name,
                    tint = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = AmiriFontFamily,
                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium
                    )
                )
                if (isNext) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "القادمة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = time,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ReminderToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
