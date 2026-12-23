package com.example.ui.screens

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.OfflinePin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.audio.MoshafInfo
import com.example.data.audio.Mp3QuranRepository
import com.example.data.audio.ReciterInfo
import com.example.data.local.QuranMushafData
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.KhatibTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private data class ActiveTrack(
    val reciter: ReciterInfo,
    val moshaf: MoshafInfo,
    val surahId: Int,
    val surahName: String,
    val isOffline: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranRecitersScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val repo = remember(context) { Mp3QuranRepository(context) }
    val scope = rememberCoroutineScope()
    val semantic = KhatibTheme.colors

    BackHandler(onBack = onBack)

    var reciters by remember { mutableStateOf<List<ReciterInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf("الكل") }
    var selectedReciter by remember { mutableStateOf<ReciterInfo?>(null) }
    var selectedMoshaf by remember { mutableStateOf<MoshafInfo?>(null) }
    var showOnlyDownloaded by remember { mutableStateOf(false) }

    var downloadedSet by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var totalStorageBytes by remember { mutableStateOf(0L) }
    val downloadProgress = remember { mutableStateMapOf<String, Float>() }

    // Audio player state
    val mediaPlayer = remember { MediaPlayer() }
    var activeTrack by remember { mutableStateOf<ActiveTrack?>(null) }
    var isPreparing by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentPosMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(0) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }

    fun refreshDownloaded() {
        val r = selectedReciter
        val m = selectedMoshaf
        downloadedSet = if (r != null && m != null) repo.downloadedSurahIds(r.id, m.id) else emptySet()
        totalStorageBytes = repo.totalStorageBytes()
    }

    fun loadReciters(force: Boolean = false) {
        scope.launch {
            isLoading = true
            loadError = null
            repo.fetchReciters(forceRefresh = force).fold(
                onSuccess = { list ->
                    reciters = list
                    if (selectedReciter == null) {
                        val mustafa = list.firstOrNull {
                            it.name.contains("مصطفى") && it.name.contains("إسماعيل")
                        } ?: list.firstOrNull { it.name.contains("مصطفى") } ?: list.firstOrNull()
                        selectedReciter = mustafa
                        selectedMoshaf = mustafa?.moshafs?.firstOrNull()
                    }
                    refreshDownloaded()
                },
                onFailure = { e ->
                    loadError = "تحتاج إلى اتصال بالإنترنت لتحميل قائمة القرّاء لأول مرة."
                }
            )
            isLoading = false
        }
    }

    LaunchedEffect(Unit) { loadReciters(force = false) }
    LaunchedEffect(selectedReciter, selectedMoshaf) { refreshDownloaded() }

    fun playSurah(reciter: ReciterInfo, moshaf: MoshafInfo, surahId: Int) {
        val surahName = repo.surahEntry(surahId)?.nameAr ?: "سورة $surahId"
        val localFile = repo.localSurahFile(reciter.id, moshaf.id, surahId)
        val offline = localFile.exists() && localFile.length() > 10_000L
        val source = if (offline) localFile.absolutePath else moshaf.surahUrl(surahId)

        activeTrack = ActiveTrack(reciter, moshaf, surahId, surahName, offline)
        isPreparing = true
        isPlaying = false
        currentPosMs = 0
        durationMs = 0

        try {
            mediaPlayer.reset()
            mediaPlayer.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            mediaPlayer.setDataSource(source)
            mediaPlayer.setOnPreparedListener { mp ->
                isPreparing = false
                durationMs = mp.duration.coerceAtLeast(0)
                runCatching {
                    mp.playbackParams = PlaybackParams().setSpeed(playbackSpeed)
                }
                mp.start()
                isPlaying = true
            }
            mediaPlayer.setOnCompletionListener {
                isPlaying = false
                val idx = moshaf.surahIds.indexOf(surahId)
                val nextId = moshaf.surahIds.getOrNull(idx + 1)
                if (nextId != null) {
                    playSurah(reciter, moshaf, nextId)
                }
            }
            mediaPlayer.setOnErrorListener { _, _, _ ->
                isPreparing = false
                isPlaying = false
                onShowMessage("تعذّر تشغيل التلاوة — تحقق من الاتصال أو حمّل السورة أولاً.")
                true
            }
            mediaPlayer.prepareAsync()
        } catch (e: Exception) {
            isPreparing = false
            isPlaying = false
            onShowMessage("حدث خطأ أثناء فتح التلاوة.")
        }
    }

    LaunchedEffect(isPlaying, isPreparing) {
        while (isPlaying && !isPreparing) {
            currentPosMs = runCatching { mediaPlayer.currentPosition }.getOrDefault(currentPosMs)
            durationMs = runCatching { mediaPlayer.duration }.getOrDefault(durationMs).coerceAtLeast(0)
            delay(400)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                if (mediaPlayer.isPlaying) mediaPlayer.stop()
                mediaPlayer.release()
            }
        }
    }

    val quickChips = listOf(
        "الكل",
        "مصطفى إسماعيل",
        "مجود",
        "الحصري",
        "المنشاوي",
        "عبد الباسط",
        "مشاري"
    )

    val filteredReciters = remember(reciters, searchQuery, activeFilter) {
        reciters.filter { r ->
            val matchesSearch = searchQuery.isBlank() ||
                r.name.contains(searchQuery.trim()) ||
                r.moshafs.any { it.name.contains(searchQuery.trim()) }
            val matchesChip = when (activeFilter) {
                "الكل" -> true
                "مصطفى إسماعيل" -> r.name.contains("مصطفى") && r.name.contains("سماعيل")
                "مجود" -> r.hasMujawwad
                "الحصري" -> r.name.contains("الحصري")
                "المنشاوي" -> r.name.contains("المنشاوي")
                "عبد الباسط" -> r.name.contains("عبدالباسط") || r.name.contains("عبد الباسط")
                "مشاري" -> r.name.contains("مشاري")
                else -> true
            }
            matchesSearch && matchesChip
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("reciters_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "قرّاء القرآن الكريم",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "مصطفى إسماعيل مجود وباقي القرّاء · تحميل أوفلاين (${formatStorage(totalStorageBytes)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { loadReciters(force = true) },
                        modifier = Modifier.testTag("reciters_refresh_button")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "تحديث قائمة القرّاء")
                    }
                }
            )
        },
        bottomBar = {
            val track = activeTrack
            if (track != null) {
                PlayerMiniDeck(
                    track = track,
                    isPreparing = isPreparing,
                    isPlaying = isPlaying,
                    currentPosMs = currentPosMs,
                    durationMs = durationMs,
                    speed = playbackSpeed,
                    onTogglePlay = {
                        if (!isPreparing) {
                            if (isPlaying) {
                                runCatching { mediaPlayer.pause() }
                                isPlaying = false
                            } else {
                                runCatching { mediaPlayer.start() }
                                isPlaying = true
                            }
                        }
                    },
                    onSeek = { target ->
                        runCatching { mediaPlayer.seekTo(target) }
                        currentPosMs = target
                    },
                    onCycleSpeed = {
                        val next = when {
                            playbackSpeed < 1.1f -> 1.25f
                            playbackSpeed < 1.4f -> 1.5f
                            else -> 1.0f
                        }
                        playbackSpeed = next
                        runCatching {
                            mediaPlayer.playbackParams = PlaybackParams().setSpeed(next)
                        }
                    },
                    onNext = {
                        val idx = track.moshaf.surahIds.indexOf(track.surahId)
                        track.moshaf.surahIds.getOrNull(idx + 1)?.let {
                            playSurah(track.reciter, track.moshaf, it)
                        }
                    },
                    onPrev = {
                        val idx = track.moshaf.surahIds.indexOf(track.surahId)
                        track.moshaf.surahIds.getOrNull(idx - 1)?.let {
                            playSurah(track.reciter, track.moshaf, it)
                        }
                    },
                    onClose = {
                        runCatching {
                            if (mediaPlayer.isPlaying) mediaPlayer.stop()
                            mediaPlayer.reset()
                        }
                        activeTrack = null
                        isPlaying = false
                    }
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Search & filter bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث عن قارئ (مثلاً: مصطفى إسماعيل، المنشاوي...)") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "مسح")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reciters_search_field")
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickChips.forEach { label ->
                        FilterChip(
                            selected = activeFilter == label,
                            onClick = {
                                activeFilter = label
                                val match = reciters.firstOrNull { r ->
                                    when (label) {
                                        "مصطفى إسماعيل" -> r.name.contains("مصطفى") && r.name.contains("سماعيل")
                                        "مجود" -> r.hasMujawwad
                                        "الحصري" -> r.name.contains("الحصري")
                                        "المنشاوي" -> r.name.contains("المنشاوي")
                                        "عبد الباسط" -> r.name.contains("عبدالباسط") || r.name.contains("عبد الباسط")
                                        "مشاري" -> r.name.contains("مشاري")
                                        else -> false
                                    }
                                }
                                if (match != null) {
                                    selectedReciter = match
                                    selectedMoshaf = if (label == "مجود") {
                                        match.moshafs.firstOrNull { it.isMujawwad } ?: match.moshafs.firstOrNull()
                                    } else match.moshafs.firstOrNull()
                                }
                            },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }

            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text("جارٍ تحميل مكتبة القرّاء من mp3quran.net...")
                        }
                    }
                }
            } else if (loadError != null && reciters.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = loadError.orEmpty(),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Button(onClick = { loadReciters(force = true) }) {
                                Text("إعادة المحاولة")
                            }
                        }
                    }
                }
            } else {
                // Horizontal reciter cards
                item {
                    Text(
                        text = "اختر القارئ (${filteredReciters.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        filteredReciters.take(40).forEach { reciter ->
                            val isSelected = selectedReciter?.id == reciter.id
                            Card(
                                onClick = {
                                    selectedReciter = reciter
                                    selectedMoshaf = reciter.moshafs.firstOrNull()
                                },
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) semantic.goldAccent
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.width(170.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Headphones,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        if (reciter.hasMujawwad) {
                                            Surface(
                                                color = semantic.goldAccent.copy(alpha = 0.22f),
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    text = "مجود",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = reciter.name,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${reciter.moshafs.size} رواية/مصحف",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Selected reciter moshaf selector
                val reciter = selectedReciter
                val moshaf = selectedMoshaf
                if (reciter != null && moshaf != null) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            ),
                            border = BorderStroke(1.dp, semantic.goldAccent.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = reciter.name,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = AmiriFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    reciter.moshafs.forEach { m ->
                                        FilterChip(
                                            selected = m.id == moshaf.id,
                                            onClick = { selectedMoshaf = m },
                                            label = { Text("${m.name} (${m.surahIds.size})") }
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "المحملة أوفلاين: ${downloadedSet.size} / ${moshaf.surahIds.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FilterChip(
                                        selected = showOnlyDownloaded,
                                        onClick = { showOnlyDownloaded = !showOnlyDownloaded },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Outlined.OfflinePin,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text("المحملة فقط") }
                                    )
                                }
                            }
                        }
                    }

                    val displayedSurahs = moshaf.surahIds.filter {
                        !showOnlyDownloaded || it in downloadedSet
                    }

                    if (displayedSurahs.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "لم تحمّل أي سورة لهذا القارئ بعد — اضغط أيقونة التحميل بجانب السورة.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(displayedSurahs, key = { "${reciter.id}_${moshaf.id}_$it" }) { surahId ->
                            val surah = QuranMushafData.surahs.find { it.number == surahId }
                            val surahName = surah?.nameAr ?: "سورة $surahId"
                            val isDownloaded = surahId in downloadedSet
                            val key = "${reciter.id}_${moshaf.id}_$surahId"
                            val progress = downloadProgress[key]
                            val isCurrent = activeTrack?.let {
                                it.reciter.id == reciter.id && it.moshaf.id == moshaf.id && it.surahId == surahId
                            } == true

                            SurahAudioRow(
                                surahNumber = surahId,
                                surahName = surahName,
                                subtitle = if (surah != null) {
                                    "${if (surah.isMakki) "مكية" else "مدنية"} · ${surah.ayahCount} آية"
                                } else "",
                                isDownloaded = isDownloaded,
                                isCurrent = isCurrent,
                                isPlaying = isCurrent && isPlaying,
                                progress = progress,
                                onPlay = { playSurah(reciter, moshaf, surahId) },
                                onDownload = {
                                    if (progress != null) return@SurahAudioRow
                                    downloadProgress[key] = 0.01f
                                    scope.launch {
                                        repo.downloadSurah(reciter.id, moshaf, surahId) { p ->
                                            downloadProgress[key] = p
                                        }.fold(
                                            onSuccess = {
                                                downloadProgress.remove(key)
                                                refreshDownloaded()
                                                onShowMessage("تم تحميل سورة $surahName بصوت ${reciter.name} للاستماع دون إنترنت")
                                            },
                                            onFailure = {
                                                downloadProgress.remove(key)
                                                onShowMessage("تعذّر تحميل سورة $surahName — تحقق من الاتصال بالإنترنت.")
                                            }
                                        )
                                    }
                                },
                                onDelete = {
                                    if (repo.deleteDownloadedSurah(reciter.id, moshaf.id, surahId)) {
                                        refreshDownloaded()
                                        onShowMessage("تم حذف ملف سورة $surahName لتوفير المساحة")
                                    }
                                }
                            )
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SurahAudioRow(
    surahNumber: Int,
    surahName: String,
    subtitle: String,
    isDownloaded: Boolean,
    isCurrent: Boolean,
    isPlaying: Boolean,
    progress: Float?,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit
) {
    val semantic = KhatibTheme.colors
    Card(
        onClick = onPlay,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isCurrent) 1.5.dp else 1.dp,
            color = if (isCurrent) semantic.goldAccent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (isCurrent) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primaryContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isPlaying) {
                        Icon(
                            Icons.Rounded.GraphicEq,
                            contentDescription = "قيد التشغيل",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = surahNumber.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isCurrent) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "سورة $surahName",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isDownloaded) {
                            Icon(
                                Icons.Outlined.OfflinePin,
                                contentDescription = "محملة أوفلاين",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = if (isDownloaded) "$subtitle · متاحة بدون إنترنت" else subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (progress != null) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 3.dp
                    )
                } else if (isDownloaded) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "حذف الملف المحلي",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    IconButton(onClick = onDownload) {
                        Icon(
                            Icons.Outlined.CloudDownload,
                            contentDescription = "تحميل السورة أوفلاين",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(onClick = onPlay) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (progress != null) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun PlayerMiniDeck(
    track: ActiveTrack,
    isPreparing: Boolean,
    isPlaying: Boolean,
    currentPosMs: Int,
    durationMs: Int,
    speed: Float,
    onTogglePlay: () -> Unit,
    onSeek: (Int) -> Unit,
    onCycleSpeed: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, KhatibTheme.colors.goldAccent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "سورة ${track.surahName} — ${track.reciter.name}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.moshaf.name} · ${if (track.isOffline) "تشغيل أوفلاين" else "بث مباشر"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Surface(
                    onClick = onCycleSpeed,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "${speed}x",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق المشغل")
                }
            }

            if (durationMs > 0) {
                Slider(
                    value = currentPosMs.coerceIn(0, durationMs).toFloat(),
                    onValueChange = { onSeek(it.toInt()) },
                    valueRange = 0f..durationMs.toFloat(),
                    modifier = Modifier.fillMaxWidth()
                )
            } else if (isPreparing) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(formatMs(currentPosMs), style = MaterialTheme.typography.labelSmall)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onPrev) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "السورة السابقة")
                    }
                    Surface(
                        onClick = onTogglePlay,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isPreparing) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                    IconButton(onClick = onNext) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "السورة التالية")
                    }
                }
                Text(formatMs(durationMs), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

private fun formatMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%02d:%02d".format(min, sec)
}

private fun formatStorage(bytes: Long): String {
    if (bytes < 1024L * 1024L) {
        return "${(bytes / 1024.0).toInt()} ك.ب"
    }
    return "%.1f م.ب".format(bytes / (1024.0 * 1024.0))
}
