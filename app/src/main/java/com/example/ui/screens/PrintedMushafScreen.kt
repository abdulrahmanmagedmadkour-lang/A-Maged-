package com.example.ui.screens

import android.content.Context
import android.view.WindowManager
import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.local.QuranMushafData
import com.example.ui.theme.AmiriFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * قارئ المصحف الشريف المطبوع (604 صفحات مصوّرة من مصحف المدينة المنورة)
 * - تقليب صفحات حقيقي من اليمين لليسار
 * - تكبير باللمس (Pinch-to-zoom)
 * - وضع ليلي مريح للعين (عكس ألوان الورق)
 * - حفظ الصفحة أوفلاين + علامة مرجعية + فهرس 114 سورة و 30 جزءاً
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrintedMushafScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("mushaf_prefs", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    var bookmarkedPage by remember { mutableIntStateOf(prefs.getInt("bookmark_page", 1)) }
    val initialPage = remember { prefs.getInt("last_page", bookmarkedPage).coerceIn(1, QuranMushafData.TOTAL_PAGES) }
    var nightFilter by remember { mutableStateOf(prefs.getBoolean("night_filter", false)) }
    var showChrome by remember { mutableStateOf(true) }
    var showIndexSheet by remember { mutableStateOf(false) }
    var isSavingPage by remember { mutableStateOf(false) }
    var savedMarkerVersion by remember { mutableIntStateOf(0) }

    val pagerState = rememberPagerState(
        initialPage = initialPage - 1,
        pageCount = { QuranMushafData.TOTAL_PAGES }
    )
    val currentPage = pagerState.currentPage + 1
    val currentSurah = remember(currentPage) { QuranMushafData.surahForPage(currentPage) }
    val currentJuz = remember(currentPage) { QuranMushafData.juzForPage(currentPage) }

    val mushafDir = remember { File(context.filesDir, "mushaf_pages").apply { mkdirs() } }
    val currentLocalFile = remember(currentPage, savedMarkerVersion) {
        File(mushafDir, "page%03d.png".format(currentPage))
    }
    val isCurrentPageSavedOffline = remember(currentLocalFile, savedMarkerVersion) {
        currentLocalFile.exists() && currentLocalFile.length() > 10_000
    }

    LaunchedEffect(currentPage) {
        prefs.edit().putInt("last_page", currentPage).apply()
    }

    // Keep screen on while reading Quran
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    BackHandler(onBack = onBack)

    val invertColorFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -0.9f, 0f, 0f, 0f, 232f,
                    0f, -0.92f, 0f, 0f, 236f,
                    0f, 0f, -0.88f, 0f, 224f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (nightFilter) Color(0xFF141A18) else Color(0xFFFBF6EA))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { pageIndex ->
            val pageNumber = pageIndex + 1
            var scale by remember(pageNumber) { mutableFloatStateOf(1f) }
            var offsetX by remember(pageNumber) { mutableFloatStateOf(0f) }
            var offsetY by remember(pageNumber) { mutableFloatStateOf(0f) }
            var useFallbackUrl by remember(pageNumber) { mutableStateOf(false) }

            val localFile = remember(pageNumber, savedMarkerVersion) {
                File(mushafDir, "page%03d.png".format(pageNumber))
            }
            val modelData: Any = remember(pageNumber, useFallbackUrl, savedMarkerVersion) {
                if (localFile.exists() && localFile.length() > 10_000) {
                    localFile
                } else if (useFallbackUrl) {
                    QuranMushafData.fallbackPageUrl(pageNumber)
                } else {
                    QuranMushafData.primaryPageUrl(pageNumber)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(pageNumber) {
                        detectTapGestures(
                            onTap = { showChrome = !showChrome },
                            onDoubleTap = {
                                if (scale > 1.1f) {
                                    scale = 1f; offsetX = 0f; offsetY = 0f
                                } else {
                                    scale = 2.1f
                                }
                            }
                        )
                    }
                    .pointerInput(pageNumber) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 3.2f)
                            scale = newScale
                            if (newScale > 1.05f) {
                                offsetX = (offsetX + pan.x).coerceIn(-600f, 600f)
                                offsetY = (offsetY + pan.y).coerceIn(-900f, 900f)
                            } else {
                                offsetX = 0f; offsetY = 0f
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(modelData)
                        .crossfade(true)
                        .build(),
                    contentDescription = "صفحة $pageNumber من المصحف الشريف",
                    contentScale = ContentScale.Fit,
                    colorFilter = if (nightFilter) invertColorFilter else null,
                    onError = {
                        if (!useFallbackUrl && !(localFile.exists() && localFile.length() > 10_000)) {
                            useFallbackUrl = true
                        }
                    },
                    loading = {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "جارٍ تحميل صفحة $pageNumber...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (nightFilter) Color(0xFFE0EAE5) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    error = {
                        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "تعذّر تحميل صفحة $pageNumber من المصحف",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (nightFilter) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "تأكد من الاتصال بالإنترنت أو احفظ الصفحات أوفلاين عند توفر الشبكة.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (nightFilter) Color(0xFFBDC7C2) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(onClick = { useFallbackUrl = !useFallbackUrl }) {
                                    Text("إعادة المحاولة")
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offsetX
                            translationY = offsetY
                        }
                )
            }
        }

        // Top Bar
        AnimatedVisibility(
            visible = showChrome,
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                tonalElevation = 4.dp,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("mushaf_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                        }
                        Column {
                            Text(
                                text = "سورة ${currentSurah.nameAr}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "الجزء $currentJuz • صفحة $currentPage من ${QuranMushafData.TOTAL_PAGES}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (!isSavingPage) {
                                    isSavingPage = true
                                    scope.launch {
                                        val ok = downloadPageOffline(currentPage, currentLocalFile)
                                        isSavingPage = false
                                        if (ok) {
                                            savedMarkerVersion++
                                            onShowMessage("حُفظت صفحة $currentPage على جهازك للقراءة أوفلاين")
                                        } else {
                                            onShowMessage("تعذّر حفظ الصفحة — تحقق من الاتصال بالإنترنت")
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.testTag("mushaf_save_page_button")
                        ) {
                            if (isSavingPage) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Icon(
                                    imageVector = if (isCurrentPageSavedOffline) Icons.Outlined.DownloadDone else Icons.Outlined.Download,
                                    contentDescription = "حفظ الصفحة أوفلاين",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                bookmarkedPage = currentPage
                                prefs.edit().putInt("bookmark_page", currentPage).apply()
                                onShowMessage("وُضعت علامة عند صفحة $currentPage (سورة ${currentSurah.nameAr})")
                            }
                        ) {
                            Icon(
                                imageVector = if (bookmarkedPage == currentPage) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "حفظ علامة مرجعية",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = {
                            nightFilter = !nightFilter
                            prefs.edit().putBoolean("night_filter", nightFilter).apply()
                        }) {
                            Icon(
                                imageVector = if (nightFilter) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = "الوضع الليلي للمصحف"
                            )
                        }
                        IconButton(
                            onClick = { showIndexSheet = true },
                            modifier = Modifier.testTag("mushaf_index_button")
                        ) {
                            Icon(Icons.Outlined.MenuBook, contentDescription = "فهرس السور والأجزاء")
                        }
                    }
                }
            }
        }

        // Bottom quick hint & jump bar
        AnimatedVisibility(
            visible = showChrome,
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage((bookmarkedPage - 1).coerceIn(0, QuranMushafData.TOTAL_PAGES - 1))
                            }
                        },
                        label = { Text("الذهاب للعلامة ($bookmarkedPage)") }
                    )
                    Text(
                        text = if (isCurrentPageSavedOffline) "متاحة أوفلاين ✓" else "اسحب يميناً/يساراً • كبّر بالإصبعين",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showIndexSheet) {
        var search by remember { mutableStateOf("") }
        var pageJumpText by remember { mutableStateOf(currentPage.toString()) }
        val filteredSurahs = remember(search) {
            if (search.isBlank()) QuranMushafData.surahs
            else QuranMushafData.surahs.filter { it.nameAr.contains(search.trim()) || it.number.toString() == search.trim() }
        }

        ModalBottomSheet(onDismissRequest = { showIndexSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "فهرس المصحف المطبوع",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily, fontWeight = FontWeight.Bold)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = pageJumpText,
                        onValueChange = { pageJumpText = it.filter(Char::isDigit).take(3) },
                        label = { Text("رقم الصفحة (1–604)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val p = (pageJumpText.toIntOrNull() ?: 1).coerceIn(1, QuranMushafData.TOTAL_PAGES)
                            showIndexSheet = false
                            scope.launch { pagerState.scrollToPage(p - 1) }
                        },
                        modifier = Modifier.height(52.dp)
                    ) { Text("انتقال") }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items((1..30).toList()) { juz ->
                        FilterChip(
                            selected = currentJuz == juz,
                            onClick = {
                                val p = QuranMushafData.juzStartPages[juz - 1]
                                showIndexSheet = false
                                scope.launch { pagerState.scrollToPage(p - 1) }
                            },
                            label = { Text("جزء $juz") }
                        )
                    }
                }

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("ابحث عن سورة...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredSurahs, key = { it.number }) { s ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                            border = if (currentSurah.number == s.number) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showIndexSheet = false
                                    scope.launch { pagerState.scrollToPage(s.startPage - 1) }
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "${s.number}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "سورة ${s.nameAr}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily, fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "${if (s.isMakki) "مكية" else "مدنية"} • ${s.ayahCount} آية",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "ص ${s.startPage}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private suspend fun downloadPageOffline(page: Int, targetFile: File): Boolean = withContext(Dispatchers.IO) {
    val urls = listOf(QuranMushafData.primaryPageUrl(page), QuranMushafData.fallbackPageUrl(page))
    for (u in urls) {
        try {
            val conn = (URL(u).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12_000
                readTimeout = 20_000
                requestMethod = "GET"
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { input ->
                    targetFile.outputStream().use { out -> input.copyTo(out) }
                }
                if (targetFile.length() > 10_000) return@withContext true
            }
        } catch (_: Exception) {
            // Try fallback
        }
    }
    false
}
