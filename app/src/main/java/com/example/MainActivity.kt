package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.cloud.FirestoreSyncRepository
import com.example.data.cloud.attemptAutoSignIn
import com.example.data.cloud.authStateFlow
import com.example.data.cloud.signOutFromGoogle
import com.example.data.local.AppDatabase
import com.example.ui.CloudListState
import com.example.ui.CloudSyncUiState
import com.example.ui.CloudSyncViewModel
import com.example.ui.KhatibViewModel
import com.example.ui.MainTab
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.ArchiveScreen
import com.example.ui.screens.AudioStudioScreen
import com.example.ui.screens.ComposerScreen
import com.example.ui.screens.EncyclopediaScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HubDestination
import com.example.ui.screens.IslamicMillionaireScreen
import com.example.ui.screens.KhatibMentorScreen
import com.example.ui.screens.PrayerTimesScreen
import com.example.ui.screens.PrintedMushafScreen
import com.example.ui.screens.PulpitModeScreen
import com.example.ui.screens.QuranRecitersScreen
import com.example.ui.screens.SermonEditorScreen
import com.example.ui.theme.AlKhatibTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // تهيئة App Check قبل إنشاء الواجهة أو ViewModels أو أي عملية Firebase
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val vm: KhatibViewModel = viewModel()
            val isDarkMode by vm.isDarkMode.collectAsStateWithLifecycle()

            AlKhatibTheme(darkTheme = isDarkMode) {
                AlKhatibApp(viewModel = vm)
            }
        }
    }
}

@Composable
private fun AlKhatibApp(viewModel: KhatibViewModel) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val allSermons by viewModel.allSermons.collectAsStateWithLifecycle()
    val archiveSermons by viewModel.filteredArchiveSermons.collectAsStateWithLifecycle()
    val archiveQuery by viewModel.archiveQuery.collectAsStateWithLifecycle()
    val archiveFilter by viewModel.archiveFilter.collectAsStateWithLifecycle()
    val mosqueLogs by viewModel.mosqueLogs.collectAsStateWithLifecycle()
    val allCitations by viewModel.allCitations.collectAsStateWithLifecycle()
    val filteredCitations by viewModel.filteredCitations.collectAsStateWithLifecycle()
    val encQuery by viewModel.encyclopediaQuery.collectAsStateWithLifecycle()
    val encFilter by viewModel.encyclopediaFilter.collectAsStateWithLifecycle()
    val composerState by viewModel.composerState.collectAsStateWithLifecycle()
    val audioState by viewModel.audioStudioState.collectAsStateWithLifecycle()
    val audioRecordings by viewModel.audioRecordings.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val defaultFontSp by viewModel.defaultFontSp.collectAsStateWithLifecycle()
    val activePulpitSermon by viewModel.activePulpitSermon.collectAsStateWithLifecycle()
    val editingSermon by viewModel.editingSermon.collectAsStateWithLifecycle()
    val translationState by viewModel.translationState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    // Quiet silent auto sign-in attempt on startup if a Google account is already authorized
    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope
        )
    }

    var activeHub by remember { mutableStateOf<HubDestination?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        val text = message
        if (!text.isNullOrBlank()) {
            snackbarHostState.showSnackbar(text)
            viewModel.clearMessage()
        }
    }

    val selectedHub = activeHub
    if (selectedHub != null) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (selectedHub) {
                HubDestination.MUSHAF -> PrintedMushafScreen(
                    onBack = { activeHub = null },
                    onShowMessage = viewModel::showMessage
                )
                HubDestination.ADHKAR -> AdhkarScreen(
                    onBack = { activeHub = null },
                    onShowMessage = viewModel::showMessage
                )
                HubDestination.RECITERS -> QuranRecitersScreen(
                    onBack = { activeHub = null },
                    onShowMessage = viewModel::showMessage
                )
                HubDestination.PRAYER_TIMES -> PrayerTimesScreen(
                    onBack = { activeHub = null },
                    onShowMessage = viewModel::showMessage
                )
                HubDestination.MILLIONAIRE -> IslamicMillionaireScreen(
                    onBack = { activeHub = null },
                    onShowMessage = viewModel::showMessage
                )
                HubDestination.MENTOR -> KhatibMentorScreen(
                    onBack = { activeHub = null },
                    onShowMessage = viewModel::showMessage
                )
            }
            SnackbarHost(hostState = snackbarHostState)
        }
        return
    }

    val currentEditing = editingSermon
    if (currentEditing != null) {
        Box(modifier = Modifier.fillMaxSize()) {
            SermonEditorScreen(
                sermon = currentEditing,
                onSave = viewModel::saveEditedSermon,
                onCancel = viewModel::closeEditor
            )
            SnackbarHost(hostState = snackbarHostState)
        }
        return
    }

    val pulpitSermon = activePulpitSermon
    if (pulpitSermon != null) {
        Box(modifier = Modifier.fillMaxSize()) {
            PulpitModeScreen(
                sermon = pulpitSermon,
                allCitations = allCitations,
                isDarkMode = isDarkMode,
                initialFontSp = defaultFontSp,
                onToggleDarkMode = viewModel::toggleDarkMode,
                onToggleDiacritics = { viewModel.toggleSermonDiacritics(pulpitSermon) },
                onToggleFavorite = { viewModel.toggleFavorite(pulpitSermon) },
                onEditSermon = { viewModel.openEditor(pulpitSermon) },
                onOpenAudioStudio = { viewModel.openAudioStudioForSermon(pulpitSermon.id) },
                translationState = translationState,
                onTranslate = { lang -> viewModel.translateSermon(pulpitSermon, lang) },
                onClearTranslation = viewModel::clearTranslation,
                onLogDelivery = { mosque, note -> viewModel.logDelivery(pulpitSermon, mosque, note) },
                onDeleteSermon = { viewModel.deleteSermon(pulpitSermon.id) },
                onBack = viewModel::closePulpit,
                onShowMessage = viewModel::showMessage
            )
            SnackbarHost(hostState = snackbarHostState)
        }
        return
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                MainTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    val (activeIcon, inactiveIcon) = when (tab) {
                        MainTab.HOME -> Icons.Rounded.Home to Icons.Outlined.Home
                        MainTab.ARCHIVE -> Icons.Rounded.AutoStories to Icons.Outlined.AutoStories
                        MainTab.COMPOSER -> Icons.Rounded.EditNote to Icons.Outlined.EditNote
                        MainTab.AUDIO -> Icons.Rounded.GraphicEq to Icons.Outlined.GraphicEq
                        MainTab.ENCYCLOPEDIA -> Icons.Rounded.MenuBook to Icons.Outlined.MenuBook
                    }
                    NavigationBarItem(
                        selected = selected,
                        onClick = { viewModel.selectTab(tab) },
                        icon = {
                            Icon(
                                imageVector = if (selected) activeIcon else inactiveIcon,
                                contentDescription = tab.labelAr
                            )
                        },
                        label = { Text(tab.labelAr, style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Crossfade(
            targetState = currentTab,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            label = "main_tab_crossfade"
        ) { tab ->
            when (tab) {
                MainTab.HOME -> HomeScreen(
                    hijriToday = viewModel.hijriToday,
                    suggestions = viewModel.seasonalSuggestions,
                    sermons = allSermons,
                    citationsCount = allCitations.size,
                    pendingSyncCount = pendingSyncCount,
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = viewModel::toggleDarkMode,
                    onNewSermon = { viewModel.selectTab(MainTab.COMPOSER) },
                    onStartFromSuggestion = { topic -> viewModel.startComposerWithTopic(topic) },
                    onOpenSermon = viewModel::openPulpit,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onOpenArchive = { viewModel.selectTab(MainTab.ARCHIVE) },
                    onOpenEncyclopedia = { viewModel.selectTab(MainTab.ENCYCLOPEDIA) },
                    onOpenHubFeature = { dest -> activeHub = dest },
                    isRecentlyRepeated = viewModel::isRecentlyRepeatedInMosque
                )

                MainTab.ARCHIVE -> ArchiveScreen(
                    query = archiveQuery,
                    activeFilter = archiveFilter,
                    sermons = archiveSermons,
                    mosqueLogs = mosqueLogs,
                    onQueryChange = viewModel::onArchiveQueryChange,
                    onFilterChange = viewModel::onArchiveFilterChange,
                    onOpenSermon = viewModel::openPulpit,
                    onToggleFavorite = viewModel::toggleFavorite,
                    isRecentlyRepeated = viewModel::isRecentlyRepeatedInMosque
                )

                MainTab.COMPOSER -> ComposerScreen(
                    state = composerState,
                    allCitations = allCitations,
                    onTopicChange = viewModel::updateComposerTopic,
                    onRefreshOutlines = viewModel::refreshOutlinesForTopic,
                    onMosqueChange = viewModel::updateComposerMosque,
                    onDurationChange = viewModel::updateComposerDuration,
                    onStyleChange = viewModel::updateComposerStyle,
                    onAudienceChange = viewModel::updateComposerAudience,
                    onToggleOutline = viewModel::toggleOutline,
                    onAddOutline = viewModel::addOutline,
                    onRemoveOutline = viewModel::removeOutline,
                    onToggleCitation = viewModel::toggleCitationForDraft,
                    onComposeLocally = viewModel::composeDraftLocally,
                    onComposeWithAi = viewModel::composeWithGeminiAi,
                    onBackToStage1 = viewModel::backToOutlineStage,
                    onSaveDraft = viewModel::saveDraftToArchive,
                    onShowMessage = viewModel::showMessage
                )

                MainTab.AUDIO -> AudioStudioScreen(
                    state = audioState,
                    sermons = allSermons,
                    recordings = audioRecordings,
                    onSelectSermon = viewModel::selectAudioSermon,
                    onSelectStyle = viewModel::selectVoiceStyle,
                    onToggleCloudTts = viewModel::toggleCloudGeminiTts,
                    onRateChange = viewModel::updateSpeechRate,
                    onPitchChange = viewModel::updatePitch,
                    onToggleDiacritics = viewModel::toggleAudioDiacritics,
                    onSelectSection = viewModel::selectAudioSection,
                    onPreviewSpeak = viewModel::previewSermonAudio,
                    onGenerateAndSave = viewModel::generateAndSaveAudio,
                    onDeleteRecording = viewModel::deleteAudioRecording,
                    onStartSelfRecording = viewModel::startSelfRecording,
                    onTogglePauseRecording = viewModel::togglePauseSelfRecording,
                    onStopAndSaveRecording = viewModel::stopAndSaveSelfRecording,
                    onCancelRecording = viewModel::cancelSelfRecording,
                    onAnalyzeRecording = viewModel::analyzeRecordingWithAi,
                    onDismissCoachingReport = viewModel::dismissCoachingReport,
                    onShowMessage = viewModel::showMessage
                )

                MainTab.ENCYCLOPEDIA -> {
                    val authedUser = currentUser
                    if (authedUser == null) {
                        EncyclopediaScreen(
                            query = encQuery,
                            activeFilter = encFilter,
                            citations = filteredCitations,
                            isDarkMode = isDarkMode,
                            defaultFontSp = defaultFontSp,
                            pendingSyncCount = pendingSyncCount,
                            signedInEmail = null,
                            cloudSermonsCount = null,
                            cloudSyncUiState = null,
                            onAuthSuccess = {
                                viewModel.showMessage("تم تسجيل الدخول بحساب Google — يمكنك الآن مزامنة خطبك سحابياً")
                            },
                            onSyncNow = {},
                            onSignOut = {},
                            onQueryChange = viewModel::onEncyclopediaQueryChange,
                            onFilterChange = viewModel::onEncyclopediaFilterChange,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onFontSizeChange = viewModel::setDefaultFontSp,
                            onAddCitationToDraft = { cit ->
                                viewModel.toggleCitationForDraft(cit.id)
                                viewModel.showMessage("أُضيف النص إلى مسودة التحضير")
                            },
                            onShowMessage = viewModel::showMessage
                        )
                    } else {
                        key(authedUser.uid) {
                            val syncVm: CloudSyncViewModel = viewModel(
                                key = authedUser.uid,
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY]) {
                                            "APPLICATION_KEY missing from CreationExtras"
                                        }
                                        val databaseId = app.getString(R.string.firestore_database_id)
                                        val firestore = FirebaseFirestore.getInstance(databaseId)
                                        val repo = FirestoreSyncRepository(
                                            firestore = firestore,
                                            localDb = AppDatabase.getInstance(app)
                                        )
                                        CloudSyncViewModel(repo, authedUser.uid)
                                    }
                                }
                            )
                            val cloudState by syncVm.cloudSermonsState.collectAsStateWithLifecycle()
                            val syncUiState by syncVm.syncUiState.collectAsStateWithLifecycle()
                            val cloudCount = (cloudState as? CloudListState.Success)?.data?.size
                            val effectiveUiState = if (cloudState is CloudListState.Error && syncUiState.errorMessage == null) {
                                CloudSyncUiState(
                                    isSyncing = syncUiState.isSyncing,
                                    errorMessage = (cloudState as CloudListState.Error).message
                                )
                            } else {
                                syncUiState
                            }
                            EncyclopediaScreen(
                                query = encQuery,
                                activeFilter = encFilter,
                                citations = filteredCitations,
                                isDarkMode = isDarkMode,
                                defaultFontSp = defaultFontSp,
                                pendingSyncCount = pendingSyncCount,
                                signedInEmail = authedUser.email ?: authedUser.displayName ?: authedUser.uid,
                                cloudSermonsCount = cloudCount,
                                cloudSyncUiState = effectiveUiState,
                                onAuthSuccess = {},
                                onSyncNow = { syncVm.syncNow { viewModel.showMessage(it) } },
                                onSignOut = {
                                    signOutFromGoogle(credentialManager, scope) {
                                        viewModel.showMessage("تم تسجيل الخروج — بياناتك المحلية محفوظة بالكامل")
                                    }
                                },
                                onQueryChange = viewModel::onEncyclopediaQueryChange,
                                onFilterChange = viewModel::onEncyclopediaFilterChange,
                                onToggleDarkMode = viewModel::toggleDarkMode,
                                onFontSizeChange = viewModel::setDefaultFontSp,
                                onAddCitationToDraft = { cit ->
                                    viewModel.toggleCitationForDraft(cit.id)
                                    viewModel.showMessage("أُضيف النص إلى مسودة التحضير")
                                },
                                onShowMessage = viewModel::showMessage
                            )
                        }
                    }
                }
            }
        }
    }
}
