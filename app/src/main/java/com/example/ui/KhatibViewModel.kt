package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.KhatibRepository
import com.example.data.ai.DeliveryCoachingReport
import com.example.data.ai.FirebaseAiCoachAndTranslator
import com.example.data.ai.FirebaseAiSermonAssistant
import com.example.data.ai.SermonTranslationSummary
import com.example.data.ai.TargetTranslationLanguage
import com.example.data.audio.AiVoiceRepository
import com.example.data.audio.FirebaseAiVoiceRepository
import com.example.data.audio.LocalTtsVoiceRepository
import com.example.data.audio.SelfVoiceRecorder
import com.example.data.local.AppDatabase
import com.example.data.local.SeedData
import com.example.domain.Audience
import com.example.domain.Citation
import com.example.domain.CitationType
import com.example.domain.HijriDateInfo
import com.example.domain.LocalSermonComposer
import com.example.domain.MosqueDeliveryLog
import com.example.domain.OutlineItem
import com.example.domain.RepeatAlert
import com.example.domain.SavedAudioRecording
import com.example.domain.SeasonalSuggestion
import com.example.domain.SectionType
import com.example.domain.Sermon
import com.example.domain.SermonStyle
import com.example.domain.VerificationStatus
import com.example.domain.VoiceDeliveryStyle
import com.example.util.ArabicTextUtils
import com.example.util.HijriCalendarUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

enum class MainTab(val labelAr: String) {
    HOME("الرئيسية"),
    ARCHIVE("الأرشيف"),
    COMPOSER("التحضير"),
    AUDIO("الصوت"),
    ENCYCLOPEDIA("الموسوعة")
}

enum class ArchiveFilter(val labelAr: String) {
    ALL("الكل"),
    FAVORITES("المفضّلة"),
    VERIFIED("موثّق"),
    DELIVERED("أُلقيت")
}

enum class EncyclopediaFilter(val labelAr: String) {
    ALL("الكل"),
    QURAN("القرآن"),
    HADITH("الأحاديث")
}

data class ComposerState(
    val topic: String = "",
    val mosqueName: String = "مسجد النور",
    val durationMinutes: Int = 15,
    val style: SermonStyle = SermonStyle.SOFT_PREACHING,
    val audience: Audience = Audience.NEIGHBORHOOD,
    val outlines: List<OutlineItem> = SeedData.outlineSuggestionsFor(""),
    val selectedCitationIds: Set<String> = emptySet(),
    val stage: Int = 1,
    val draftSermon: Sermon? = null,
    val repeatAlert: RepeatAlert? = null,
    val isGeneratingAiDraft: Boolean = false,
    val aiErrorMessage: String? = null
)

data class AudioStudioState(
    val selectedSermonId: String? = null,
    val selectedStyle: VoiceDeliveryStyle = VoiceDeliveryStyle.SOFT_GENTLE,
    val useCloudGeminiTts: Boolean = true,
    val speechRate: Float = VoiceDeliveryStyle.SOFT_GENTLE.speechRate,
    val pitch: Float = VoiceDeliveryStyle.SOFT_GENTLE.pitch,
    val useDiacritics: Boolean = true,
    val sectionFilter: SectionType? = null,
    val isPreviewSpeaking: Boolean = false,
    val isGeneratingFile: Boolean = false,
    val generationProgressText: String? = null,
    val errorMessage: String? = null,
    val lastGeneratedRecordingId: String? = null,
    // مسجّل البروفة الشخصية
    val isRecordingSelf: Boolean = false,
    val isRecordingPaused: Boolean = false,
    val recordingSeconds: Int = 0,
    val recordingAmplitude: Float = 0.08f,
    // مُدرّب الإلقاء بالذكاء الاصطناعي
    val isAnalyzingAudio: Boolean = false,
    val analyzingRecordingId: String? = null,
    val coachingReport: DeliveryCoachingReport? = null,
    val coachingError: String? = null
)

data class TranslationUiState(
    val isLoading: Boolean = false,
    val result: SermonTranslationSummary? = null,
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class KhatibViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("khatib_prefs", Context.MODE_PRIVATE)
    private val repository = KhatibRepository(AppDatabase.getInstance(application))
    val voiceRepository: AiVoiceRepository = LocalTtsVoiceRepository(application)
    private val cloudVoiceRepository = FirebaseAiVoiceRepository(application)
    private val selfRecorder = SelfVoiceRecorder(application)
    private val aiSermonAssistant = FirebaseAiSermonAssistant()
    private val aiCoachTranslator = FirebaseAiCoachAndTranslator()
    private var recordingTimerJob: Job? = null

    val hijriToday: HijriDateInfo = HijriCalendarUtils.getToday()
    val seasonalSuggestions: List<SeasonalSuggestion> = HijriCalendarUtils.getSeasonalSuggestions(hijriToday)

    private val _isDarkMode = MutableStateFlow(prefs.getBoolean("dark_mode", false))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _defaultFontSp = MutableStateFlow(prefs.getFloat("pulpit_font_sp", 22f))
    val defaultFontSp: StateFlow<Float> = _defaultFontSp.asStateFlow()

    private val _currentTab = MutableStateFlow(MainTab.HOME)
    val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

    private val _pulpitSermonId = MutableStateFlow<String?>(null)
    val pulpitSermonId: StateFlow<String?> = _pulpitSermonId.asStateFlow()

    private val _archiveQuery = MutableStateFlow("")
    val archiveQuery: StateFlow<String> = _archiveQuery.asStateFlow()

    private val _archiveFilter = MutableStateFlow(ArchiveFilter.ALL)
    val archiveFilter: StateFlow<ArchiveFilter> = _archiveFilter.asStateFlow()

    private val _encyclopediaQuery = MutableStateFlow("")
    val encyclopediaQuery: StateFlow<String> = _encyclopediaQuery.asStateFlow()

    private val _encyclopediaFilter = MutableStateFlow(EncyclopediaFilter.ALL)
    val encyclopediaFilter: StateFlow<EncyclopediaFilter> = _encyclopediaFilter.asStateFlow()

    private val _composerState = MutableStateFlow(ComposerState())
    val composerState: StateFlow<ComposerState> = _composerState.asStateFlow()

    private val _audioStudioState = MutableStateFlow(AudioStudioState())
    val audioStudioState: StateFlow<AudioStudioState> = _audioStudioState.asStateFlow()

    private val _translationState = MutableStateFlow(TranslationUiState())
    val translationState: StateFlow<TranslationUiState> = _translationState.asStateFlow()

    private val _editingSermon = MutableStateFlow<Sermon?>(null)
    val editingSermon: StateFlow<Sermon?> = _editingSermon.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val allSermons: StateFlow<List<Sermon>> = repository.observeAllSermons()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredArchiveSermons: StateFlow<List<Sermon>> =
        combine(_archiveQuery, _archiveFilter) { q, f -> q to f }
            .flatMapLatest { (query, filter) ->
                repository.searchSermonsFts(query).combine(MutableStateFlow(filter)) { list, activeFilter ->
                    when (activeFilter) {
                        ArchiveFilter.ALL -> list
                        ArchiveFilter.FAVORITES -> list.filter { it.isFavorite }
                        ArchiveFilter.VERIFIED -> list.filter { it.verificationStatus == VerificationStatus.VERIFIED_LOCAL }
                        ArchiveFilter.DELIVERED -> list.filter { it.lastDeliveredAt != null }
                    }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allCitations: StateFlow<List<Citation>> = repository.observeCitations("")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredCitations: StateFlow<List<Citation>> =
        combine(_encyclopediaQuery, _encyclopediaFilter) { q, f -> q to f }
            .flatMapLatest { (query, filter) ->
                repository.observeCitations(query).combine(MutableStateFlow(filter)) { list, activeFilter ->
                    when (activeFilter) {
                        EncyclopediaFilter.ALL -> list
                        EncyclopediaFilter.QURAN -> list.filter { it.type == CitationType.QURAN }
                        EncyclopediaFilter.HADITH -> list.filter { it.type == CitationType.HADITH }
                    }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val mosqueLogs: StateFlow<List<MosqueDeliveryLog>> = repository.observeMosqueLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val audioRecordings: StateFlow<List<SavedAudioRecording>> = repository.observeAudioRecordings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val pendingSyncCount: StateFlow<Int> = repository.observePendingSyncCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val activePulpitSermon: StateFlow<Sermon?> = _pulpitSermonId
        .flatMapLatest { id ->
            if (id == null) MutableStateFlow(null) else repository.observeSermonById(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            checkComposerRepeatAlert()
        }
    }

    override fun onCleared() {
        super.onCleared()
        recordingTimerJob?.cancel()
        selfRecorder.stopSilently()
        voiceRepository.release()
    }

    fun openEditor(sermon: Sermon) {
        _editingSermon.value = sermon
    }

    fun closeEditor() {
        _editingSermon.value = null
    }

    fun saveEditedSermon(updated: Sermon) {
        viewModelScope.launch {
            repository.saveSermon(updated)
            _editingSermon.value = null
            showMessage("تم تحديث الخطبة في الأرشيف المحلي وفهرس البحث")
        }
    }

    fun selectTab(tab: MainTab) {
        _currentTab.value = tab
    }

    fun openPulpit(sermonId: String) {
        _pulpitSermonId.value = sermonId
    }

    fun closePulpit() {
        _pulpitSermonId.value = null
    }

    fun openAudioStudioForSermon(sermonId: String) {
        _audioStudioState.update { it.copy(selectedSermonId = sermonId, errorMessage = null) }
        _pulpitSermonId.value = null
        _currentTab.value = MainTab.AUDIO
    }

    fun toggleDarkMode() {
        val next = !_isDarkMode.value
        _isDarkMode.value = next
        prefs.edit().putBoolean("dark_mode", next).apply()
    }

    fun setDefaultFontSp(size: Float) {
        val clamped = size.coerceIn(16f, 34f)
        _defaultFontSp.value = clamped
        prefs.edit().putFloat("pulpit_font_sp", clamped).apply()
    }

    fun onArchiveQueryChange(query: String) { _archiveQuery.value = query }
    fun onArchiveFilterChange(filter: ArchiveFilter) { _archiveFilter.value = filter }
    fun onEncyclopediaQueryChange(query: String) { _encyclopediaQuery.value = query }
    fun onEncyclopediaFilterChange(filter: EncyclopediaFilter) { _encyclopediaFilter.value = filter }

    fun toggleFavorite(sermon: Sermon) {
        viewModelScope.launch { repository.toggleFavorite(sermon.id, sermon.isFavorite) }
    }

    fun deleteSermon(sermonId: String) {
        viewModelScope.launch {
            repository.deleteSermon(sermonId)
            if (_pulpitSermonId.value == sermonId) _pulpitSermonId.value = null
            showMessage("تم حذف الخطبة من الأرشيف المحلي")
        }
    }

    fun toggleSermonDiacritics(sermon: Sermon) {
        viewModelScope.launch { repository.setDiacriticsEnabled(sermon.id, !sermon.diacriticsEnabled) }
    }

    fun logDelivery(sermon: Sermon, mosqueName: String, reflectionNote: String = "") {
        viewModelScope.launch {
            repository.logDelivery(sermon.id, sermon.title, mosqueName, reflectionNote)
            showMessage("تم تسجيل إلقاء الخطبة في $mosqueName")
        }
    }

    // Audio Studio Actions
    fun selectAudioSermon(sermonId: String) {
        voiceRepository.stopSpeaking()
        _audioStudioState.update { it.copy(selectedSermonId = sermonId, isPreviewSpeaking = false, errorMessage = null) }
    }

    fun selectVoiceStyle(style: VoiceDeliveryStyle) {
        _audioStudioState.update {
            it.copy(
                selectedStyle = style,
                speechRate = style.speechRate,
                pitch = style.pitch,
                errorMessage = null
            )
        }
    }

    fun toggleCloudGeminiTts(useCloud: Boolean) {
        _audioStudioState.update { it.copy(useCloudGeminiTts = useCloud, errorMessage = null) }
    }

    fun updateSpeechRate(rate: Float) {
        _audioStudioState.update { it.copy(speechRate = rate.coerceIn(0.65f, 1.45f)) }
    }

    fun updatePitch(pitch: Float) {
        _audioStudioState.update { it.copy(pitch = pitch.coerceIn(0.75f, 1.3f)) }
    }

    fun toggleAudioDiacritics() {
        _audioStudioState.update { it.copy(useDiacritics = !it.useDiacritics) }
    }

    fun selectAudioSection(sectionType: SectionType?) {
        _audioStudioState.update { it.copy(sectionFilter = sectionType) }
    }

    fun previewSermonAudio(sermon: Sermon) {
        val state = _audioStudioState.value
        if (state.isPreviewSpeaking) {
            voiceRepository.stopSpeaking()
            _audioStudioState.update { it.copy(isPreviewSpeaking = false) }
            return
        }
        val text = LocalTtsVoiceRepository.buildSpokenText(sermon, state.useDiacritics, state.sectionFilter)
        _audioStudioState.update { it.copy(isPreviewSpeaking = true, errorMessage = null) }
        voiceRepository.speakPreview(
            text = text,
            style = state.selectedStyle,
            rate = state.speechRate,
            pitch = state.pitch,
            onStart = { _audioStudioState.update { it.copy(isPreviewSpeaking = true, errorMessage = null) } },
            onDone = { _audioStudioState.update { it.copy(isPreviewSpeaking = false) } },
            onError = { err ->
                _audioStudioState.update { it.copy(isPreviewSpeaking = false, errorMessage = err) }
                showMessage(err)
            }
        )
    }

    fun stopAudioPreview() {
        voiceRepository.stopSpeaking()
        _audioStudioState.update { it.copy(isPreviewSpeaking = false) }
    }

    fun generateAndSaveAudio(sermon: Sermon) {
        val state = _audioStudioState.value
        if (state.isGeneratingFile) return
        voiceRepository.stopSpeaking()
        viewModelScope.launch {
            _audioStudioState.update {
                it.copy(
                    isGeneratingFile = true,
                    isPreviewSpeaking = false,
                    errorMessage = null,
                    generationProgressText = if (state.useCloudGeminiTts) "جارٍ التحضير..." else "جارٍ التسجيل محلياً..."
                )
            }
            val result = if (state.useCloudGeminiTts) {
                cloudVoiceRepository.synthesizeWithGemini(
                    sermon = sermon,
                    style = state.selectedStyle,
                    useDiacritics = state.useDiacritics,
                    sectionFilter = state.sectionFilter,
                    onProgress = { current, total ->
                        _audioStudioState.update {
                            it.copy(generationProgressText = "جارٍ توليد المقطع $current من $total...")
                        }
                    }
                )
            } else {
                voiceRepository.synthesizeToAudioFile(
                    sermon = sermon,
                    style = state.selectedStyle,
                    customRate = state.speechRate,
                    customPitch = state.pitch,
                    useDiacritics = state.useDiacritics,
                    sectionFilter = state.sectionFilter
                )
            }
            result.onSuccess { recording ->
                repository.saveAudioRecording(recording)
                _audioStudioState.update {
                    it.copy(
                        isGeneratingFile = false,
                        generationProgressText = null,
                        lastGeneratedRecordingId = recording.id
                    )
                }
                val engineLabel = if (recording.sourceEngine == "GEMINI_TTS") "Gemini AI" else "محرك الجهاز"
                showMessage("تم توليد وحفظ الصوت ($engineLabel) — ${recording.scopeLabel}")
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "تعذّر توليد الملف الصوتي."
                _audioStudioState.update {
                    it.copy(isGeneratingFile = false, generationProgressText = null, errorMessage = msg)
                }
                showMessage(msg)
            }
        }
    }

    // مسجّل البروفة الشخصية
    fun startSelfRecording() {
        voiceRepository.stopSpeaking()
        val result = selfRecorder.startRecording()
        result.onSuccess {
            _audioStudioState.update {
                it.copy(
                    isRecordingSelf = true,
                    isRecordingPaused = false,
                    recordingSeconds = 0,
                    recordingAmplitude = 0.1f,
                    errorMessage = null
                )
            }
            recordingTimerJob?.cancel()
            recordingTimerJob = viewModelScope.launch {
                var ticks = 0
                while (true) {
                    delay(150L)
                    if (!_audioStudioState.value.isRecordingPaused) {
                        ticks++
                        val amp = selfRecorder.getNormalizedAmplitude()
                        _audioStudioState.update {
                            it.copy(
                                recordingAmplitude = amp,
                                recordingSeconds = if (ticks % 7 == 0) it.recordingSeconds + 1 else it.recordingSeconds
                            )
                        }
                    }
                }
            }
        }.onFailure { err ->
            showMessage("تعذّر بدء التسجيل: ${err.localizedMessage ?: "تحقق من إذن الميكروفون"}")
        }
    }

    fun togglePauseSelfRecording() {
        val paused = _audioStudioState.value.isRecordingPaused
        val ok = if (paused) selfRecorder.resumeRecording() else selfRecorder.pauseRecording()
        if (ok) {
            _audioStudioState.update { it.copy(isRecordingPaused = !paused, recordingAmplitude = 0.08f) }
        }
    }

    fun stopAndSaveSelfRecording(sermon: Sermon) {
        recordingTimerJob?.cancel()
        val style = _audioStudioState.value.selectedStyle
        selfRecorder.stopAndSave(sermon, style).onSuccess { rec ->
            _audioStudioState.update {
                it.copy(
                    isRecordingSelf = false,
                    isRecordingPaused = false,
                    recordingSeconds = 0,
                    recordingAmplitude = 0.08f,
                    lastGeneratedRecordingId = rec.id
                )
            }
            viewModelScope.launch {
                repository.saveAudioRecording(rec)
                showMessage("حُفظ تسجيل البروفة الشخصية — اضغط «اختبر إلقائي» لتحليله بالذكاء الاصطناعي")
            }
        }.onFailure { err ->
            _audioStudioState.update { it.copy(isRecordingSelf = false, isRecordingPaused = false, recordingSeconds = 0) }
            showMessage("تعذّر حفظ التسجيل: ${err.localizedMessage ?: ""}")
        }
    }

    fun cancelSelfRecording() {
        recordingTimerJob?.cancel()
        selfRecorder.stopSilently()
        _audioStudioState.update {
            it.copy(isRecordingSelf = false, isRecordingPaused = false, recordingSeconds = 0, recordingAmplitude = 0.08f)
        }
    }

    fun analyzeRecordingWithAi(recording: SavedAudioRecording, targetMinutes: Int) {
        if (_audioStudioState.value.isAnalyzingAudio) return
        viewModelScope.launch {
            _audioStudioState.update {
                it.copy(
                    isAnalyzingAudio = true,
                    analyzingRecordingId = recording.id,
                    coachingReport = null,
                    coachingError = null
                )
            }
            val result = aiCoachTranslator.analyzeRehearsalAudio(
                audioFile = File(recording.filePath),
                sermonTitle = recording.sermonTitle,
                targetMinutes = targetMinutes
            )
            result.onSuccess { report ->
                _audioStudioState.update {
                    it.copy(isAnalyzingAudio = false, coachingReport = report, coachingError = null)
                }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "تعذّر تحليل التسجيل بالذكاء الاصطناعي."
                _audioStudioState.update {
                    it.copy(isAnalyzingAudio = false, coachingError = msg)
                }
                showMessage(msg)
            }
        }
    }

    fun dismissCoachingReport() {
        _audioStudioState.update { it.copy(coachingReport = null, coachingError = null, analyzingRecordingId = null) }
    }

    fun translateSermon(sermon: Sermon, language: TargetTranslationLanguage) {
        viewModelScope.launch {
            _translationState.value = TranslationUiState(isLoading = true)
            val result = aiCoachTranslator.summarizeAndTranslate(sermon, language)
            result.onSuccess { summary ->
                _translationState.value = TranslationUiState(isLoading = false, result = summary)
            }.onFailure { err ->
                _translationState.value = TranslationUiState(
                    isLoading = false,
                    error = err.localizedMessage ?: "تعذّر توليد الترجمة."
                )
            }
        }
    }

    fun clearTranslation() {
        _translationState.value = TranslationUiState()
    }

    fun deleteAudioRecording(recording: SavedAudioRecording) {
        viewModelScope.launch {
            repository.deleteAudioRecording(recording)
            showMessage("تم حذف التسجيل الصوتي")
        }
    }

    // Composer Actions
    fun startComposerWithTopic(topic: String) {
        _composerState.update {
            it.copy(
                topic = topic,
                outlines = SeedData.outlineSuggestionsFor(topic),
                stage = 1,
                draftSermon = null
            )
        }
        _currentTab.value = MainTab.COMPOSER
        checkComposerRepeatAlert()
    }

    fun updateComposerTopic(topic: String) {
        _composerState.update { it.copy(topic = topic) }
        checkComposerRepeatAlert()
    }

    fun refreshOutlinesForTopic() {
        val currentTopic = _composerState.value.topic
        _composerState.update { it.copy(outlines = SeedData.outlineSuggestionsFor(currentTopic)) }
        showMessage("تم تحديث عناصر الخطبة من القوالب المحلية")
    }

    fun updateComposerMosque(mosque: String) {
        _composerState.update { it.copy(mosqueName = mosque) }
        checkComposerRepeatAlert()
    }

    fun updateComposerDuration(minutes: Int) {
        _composerState.update { it.copy(durationMinutes = minutes.coerceIn(5, 45)) }
    }

    fun updateComposerStyle(style: SermonStyle) {
        _composerState.update { it.copy(style = style) }
    }

    fun updateComposerAudience(audience: Audience) {
        _composerState.update { it.copy(audience = audience) }
    }

    fun toggleOutline(id: String) {
        _composerState.update { state ->
            state.copy(outlines = state.outlines.map { if (it.id == id) it.copy(selected = !it.selected) else it })
        }
    }

    fun addOutline(text: String, isStory: Boolean) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        _composerState.update { state ->
            state.copy(
                outlines = state.outlines + OutlineItem(
                    id = "o_${UUID.randomUUID().toString().take(6)}",
                    text = clean,
                    isStory = isStory,
                    selected = true
                )
            )
        }
    }

    fun removeOutline(id: String) {
        _composerState.update { state ->
            state.copy(outlines = state.outlines.filterNot { it.id == id })
        }
    }

    fun toggleCitationForDraft(citationId: String) {
        _composerState.update { state ->
            val updated = state.selectedCitationIds.toMutableSet()
            if (!updated.add(citationId)) updated.remove(citationId)
            state.copy(selectedCitationIds = updated)
        }
    }

    fun backToOutlineStage() { _composerState.update { it.copy(stage = 1) } }

    fun composeDraftLocally() {
        val state = _composerState.value
        val citations = allCitations.value
        val selected = citations.filter { state.selectedCitationIds.contains(it.id) }
        val draft = LocalSermonComposer.compose(
            topic = state.topic,
            mosqueName = state.mosqueName,
            durationMinutes = state.durationMinutes,
            style = state.style,
            audience = state.audience,
            outlines = state.outlines,
            selectedCitations = selected,
            allCitations = citations
        )
        _composerState.update { it.copy(stage = 2, draftSermon = draft, aiErrorMessage = null) }
    }

    fun composeWithGeminiAi() {
        val state = _composerState.value
        if (state.isGeneratingAiDraft) return
        viewModelScope.launch {
            _composerState.update { it.copy(isGeneratingAiDraft = true, aiErrorMessage = null) }
            val citations = allCitations.value
            val selected = citations.filter { state.selectedCitationIds.contains(it.id) }
            val result = aiSermonAssistant.generateHybridSermon(
                topic = state.topic,
                mosqueName = state.mosqueName,
                durationMinutes = state.durationMinutes,
                style = state.style,
                audience = state.audience,
                outlines = state.outlines,
                selectedCitations = selected,
                allCitations = citations
            )
            result.onSuccess { aiDraft ->
                _composerState.update {
                    it.copy(stage = 2, draftSermon = aiDraft, isGeneratingAiDraft = false, aiErrorMessage = null)
                }
                showMessage("تم توليد مسودة بالذكاء الاصطناعي مع دمج الشواهد المحلية الموثّقة")
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "تعذّر الاتصال بخدمة الذكاء الاصطناعي."
                _composerState.update { it.copy(isGeneratingAiDraft = false, aiErrorMessage = msg) }
                showMessage(msg)
            }
        }
    }

    fun saveDraftToArchive(openInPulpit: Boolean) {
        val draft = _composerState.value.draftSermon ?: return
        viewModelScope.launch {
            repository.saveSermon(draft)
            _composerState.value = ComposerState(mosqueName = draft.mosqueName)
            showMessage("حُفظت الخطبة في الأرشيف المحلي")
            if (openInPulpit) openPulpit(draft.id) else _currentTab.value = MainTab.ARCHIVE
        }
    }

    fun isRecentlyRepeatedInMosque(sermon: Sermon): Boolean {
        val delivered = sermon.lastDeliveredAt ?: return false
        return ArabicTextUtils.daysBetween(delivered) <= 90 && sermon.mosqueName.isNotBlank()
    }

    private fun checkComposerRepeatAlert() {
        val state = _composerState.value
        viewModelScope.launch {
            val alert = repository.checkRepeatAlert(state.topic, state.mosqueName)
            _composerState.update { it.copy(repeatAlert = alert) }
        }
    }

    fun showMessage(text: String) { _message.value = text }
    fun clearMessage() { _message.value = null }
}
