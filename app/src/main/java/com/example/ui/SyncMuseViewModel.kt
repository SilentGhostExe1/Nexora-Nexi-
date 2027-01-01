package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AgentNotificationHelper
import com.example.core.AgentPrefs
import com.example.core.AgentWorkScheduler
import com.example.core.AppLanguage
import com.example.core.AppReleaseInfo
import com.example.core.AppUpdateService
import com.example.core.DevCloudService
import com.example.core.GoogleWorkspaceService
import com.example.core.UpdateCheckOutcome
import com.example.data.AgentAccentKey
import com.example.data.AgentMission
import com.example.data.AgentMode
import com.example.data.AgentRole
import com.example.data.AgentStatus
import com.example.data.AiMediaCommand
import com.example.data.CHAT_CHANNEL_GROUP
import com.example.data.CHAT_CHANNEL_MAIN
import com.example.data.ChatMessage
import com.example.data.CodeSnippet
import com.example.data.DevPlatform
import com.example.data.DevPlatformConnection
import com.example.data.ExternalActionTarget
import com.example.data.MeetingSession
import com.example.data.MissionDurationMode
import com.example.data.MissionStatus
import com.example.data.MissionStepEntry
import com.example.data.MissionStepState
import com.example.data.PendingActionDraft
import com.example.data.agentChannelId
import com.example.data.encodeMissionSteps
import com.example.data.Project
import com.example.data.ProjectAccent
import com.example.data.ProjectTask
import com.example.data.SnippetLanguage
import com.example.data.SpeedProfile
import com.example.data.SubAgent
import com.example.data.SyncMuseAiService
import com.example.data.SyncMuseRepository
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.data.UserProfile
import com.example.data.WorkspaceEmail
import com.example.data.WorkspaceEvent
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import android.os.SystemClock
import com.example.core.BufferConfig
import com.example.core.BufferService
import com.example.core.MediaCreatorEngine
import com.example.core.ShareUtils
import com.example.core.WebhookConfig
import com.example.core.WebhookService
import com.example.core.stringsFor
import com.example.data.AiGeneratedTask
import com.example.data.ExternalLlmFallbackClient
import com.example.data.GeneratedMediaAsset
import com.example.data.MediaAspectRatio
import com.example.data.MediaAssetType
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

sealed interface DataState<out T> {
    data object Loading : DataState<Nothing>
    data class Success<T>(val data: T) : DataState<T>
    data class Error(val message: String) : DataState<Nothing>
}

enum class AgentStep {
    READING_CONTEXT,
    THINKING,
    WRITING,
}

data class StreamMetrics(
    val firstTokenMs: Long,
    val elapsedMs: Long,
    val tokensPerSec: Int,
)

data class PendingTaskApproval(
    val tasks: List<AiGeneratedTask> = emptyList(),
    val isLoading: Boolean = false,
)

data class LiveChatExecutionState(
    val agentName: String = "Nexora Nexi",
    val startedAtMs: Long = 0L,
    val thoughtStartedAtMs: Long = 0L,
    val thoughtDurationMs: Long = 0L,
    val steps: List<MissionStepEntry> = emptyList(),
)

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data class Thinking(val step: AgentStep = AgentStep.THINKING) : AiStreamState
    data class Streaming(val text: String, val firstTokenMs: Long = 0L) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

sealed interface MediaCreationState {
    data object Idle : MediaCreationState
    data class Generating(val stepText: String, val progress: Float) : MediaCreationState
    data class Error(val message: String) : MediaCreationState
}

enum class AppTab {
    HOME,
    ACTIVITY,
    AGENTS,
    DUET,
    MEDIA,
    TASKS,
    CODE,
    VISIO,
    APPS,
    SETTINGS,
}

@OptIn(ExperimentalCoroutinesApi::class)
class SyncMuseViewModel(
    private val appContext: Context,
    private val repository: SyncMuseRepository,
    private val aiService: SyncMuseAiService,
    private val currentUserId: String,
    private val initialDisplayName: String,
) : ViewModel() {

    private val _activeTab = MutableStateFlow(AppTab.HOME)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _language = MutableStateFlow(AppLanguage.FR)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(true)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _selectedProjectId = MutableStateFlow<String?>(null)
    val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

    private val _duetContextEnabled = MutableStateFlow(true)
    val duetContextEnabled: StateFlow<Boolean> = _duetContextEnabled.asStateFlow()

    private val _agentMode = MutableStateFlow(AgentMode.DUET)
    val agentMode: StateFlow<AgentMode> = _agentMode.asStateFlow()

    private val _activeChatChannel = MutableStateFlow(CHAT_CHANNEL_MAIN)
    val activeChatChannel: StateFlow<String> = _activeChatChannel.asStateFlow()

    private val _duetAiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val duetAiState: StateFlow<AiStreamState> = _duetAiState.asStateFlow()

    private val _codeAiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val codeAiState: StateFlow<AiStreamState> = _codeAiState.asStateFlow()

    private val _isGeneratingTasks = MutableStateFlow(false)
    val isGeneratingTasks: StateFlow<Boolean> = _isGeneratingTasks.asStateFlow()

    private val _isSummarizingMeeting = MutableStateFlow(false)
    val isSummarizingMeeting: StateFlow<Boolean> = _isSummarizingMeeting.asStateFlow()

    private val _lastStreamMetrics = MutableStateFlow<StreamMetrics?>(null)
    val lastStreamMetrics: StateFlow<StreamMetrics?> = _lastStreamMetrics.asStateFlow()

    private val _liveChatExecution = MutableStateFlow<LiveChatExecutionState?>(null)
    val liveChatExecution: StateFlow<LiveChatExecutionState?> = _liveChatExecution.asStateFlow()

    private val _pendingTaskApproval = MutableStateFlow<PendingTaskApproval?>(null)
    val pendingTaskApproval: StateFlow<PendingTaskApproval?> = _pendingTaskApproval.asStateFlow()

    private val _pendingActionDraft = MutableStateFlow<PendingActionDraft?>(null)
    val pendingActionDraft: StateFlow<PendingActionDraft?> = _pendingActionDraft.asStateFlow()

    private val _googleAccessToken = MutableStateFlow<String?>(null)
    val googleAccessToken: StateFlow<String?> = _googleAccessToken.asStateFlow()

    private val _recentEmails = MutableStateFlow<List<WorkspaceEmail>>(emptyList())
    val recentEmails: StateFlow<List<WorkspaceEmail>> = _recentEmails.asStateFlow()

    private val _upcomingEvents = MutableStateFlow<List<WorkspaceEvent>>(emptyList())
    val upcomingEvents: StateFlow<List<WorkspaceEvent>> = _upcomingEvents.asStateFlow()

    private val _isWorkspaceBusy = MutableStateFlow(false)
    val isWorkspaceBusy: StateFlow<Boolean> = _isWorkspaceBusy.asStateFlow()

    private val _speedProfile = MutableStateFlow(SpeedProfile.BALANCED)
    val speedProfile: StateFlow<SpeedProfile> = _speedProfile.asStateFlow()

    private val _isWatchEnabled = MutableStateFlow(false)
    val isWatchEnabled: StateFlow<Boolean> = _isWatchEnabled.asStateFlow()

    private val _isSpawningAgents = MutableStateFlow(false)
    val isSpawningAgents: StateFlow<Boolean> = _isSpawningAgents.asStateFlow()

    private val _preselectedMissionAgentId = MutableStateFlow<String?>(null)
    val preselectedMissionAgentId: StateFlow<String?> = _preselectedMissionAgentId.asStateFlow()

    private val _openCreateAgentInitially = MutableStateFlow(false)
    val openCreateAgentInitially: StateFlow<Boolean> = _openCreateAgentInitially.asStateFlow()

    private val _autoSpawnAgentsEnabled = MutableStateFlow(AgentPrefs.isAutoSpawnEnabled(appContext))
    val autoSpawnAgentsEnabled: StateFlow<Boolean> = _autoSpawnAgentsEnabled.asStateFlow()

    private val _recentlySpawnedAgents = MutableStateFlow<List<SubAgent>>(emptyList())
    val recentlySpawnedAgents: StateFlow<List<SubAgent>> = _recentlySpawnedAgents.asStateFlow()

    private val _devConnections = MutableStateFlow<Map<DevPlatform, DevPlatformConnection>>(
        DevCloudService.loadInitialConnections(appContext, "")
    )
    val devConnections: StateFlow<Map<DevPlatform, DevPlatformConnection>> = _devConnections.asStateFlow()

    private val _busyDevPlatform = MutableStateFlow<DevPlatform?>(null)
    val busyDevPlatform: StateFlow<DevPlatform?> = _busyDevPlatform.asStateFlow()

    private val _homeBriefing = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val homeBriefing: StateFlow<AiStreamState> = _homeBriefing.asStateFlow()

    private val _mediaAssets = MutableStateFlow<List<GeneratedMediaAsset>>(
        MediaCreatorEngine.loadAssets(appContext)
    )
    val mediaAssets: StateFlow<List<GeneratedMediaAsset>> = _mediaAssets.asStateFlow()

    private val _mediaCreationState = MutableStateFlow<MediaCreationState>(MediaCreationState.Idle)
    val mediaCreationState: StateFlow<MediaCreationState> = _mediaCreationState.asStateFlow()

    private val _lastCreatedMedia = MutableStateFlow<GeneratedMediaAsset?>(null)
    val lastCreatedMedia: StateFlow<GeneratedMediaAsset?> = _lastCreatedMedia.asStateFlow()

    private val _webhookConfig = MutableStateFlow(WebhookService.loadConfig(appContext))
    val webhookConfig: StateFlow<WebhookConfig> = _webhookConfig.asStateFlow()

    private val _isWebhookBusy = MutableStateFlow(false)
    val isWebhookBusy: StateFlow<Boolean> = _isWebhookBusy.asStateFlow()

    private val _bufferConfig = MutableStateFlow(BufferService.loadConfig(appContext))
    val bufferConfig: StateFlow<BufferConfig> = _bufferConfig.asStateFlow()

    private val _isBufferBusy = MutableStateFlow(false)
    val isBufferBusy: StateFlow<Boolean> = _isBufferBusy.asStateFlow()

    private val _availableUpdate = MutableStateFlow<AppReleaseInfo?>(null)
    val availableUpdate: StateFlow<AppReleaseInfo?> = _availableUpdate.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private val _isCheckingUpdates = MutableStateFlow(false)
    val isCheckingUpdates: StateFlow<Boolean> = _isCheckingUpdates.asStateFlow()

    private val _updateNotificationsEnabled = MutableStateFlow(
        AppUpdateService.isUpdateNotificationsEnabled(appContext)
    )
    val updateNotificationsEnabled: StateFlow<Boolean> = _updateNotificationsEnabled.asStateFlow()

    private val _updateStatusMessage = MutableStateFlow<String?>(null)
    val updateStatusMessage: StateFlow<String?> = _updateStatusMessage.asStateFlow()

    private val _configuredUpdateRepo = MutableStateFlow(AppUpdateService.getConfiguredRepo(appContext))
    val configuredUpdateRepo: StateFlow<String> = _configuredUpdateRepo.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _crossSpaceContext = MutableStateFlow("")
    private var lastCrossSpaceFetchMs: Long = 0L

    private var profileHydrated = false
    private var autoWorkspaceAttempted = false
    private var duetJob: Job? = null
    private var briefingJob: Job? = null
    private var mediaJob: Job? = null
    private var lastPartialDuetText: String = ""

    val profileState: StateFlow<UserProfile?> = repository.observeProfile(currentUserId)
        .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Profile listener error", firestoreError ?: error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val projectsState: StateFlow<DataState<List<Project>>> = repository.observeProjects(currentUserId)
        .map<List<Project>, DataState<List<Project>>> { DataState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Projects stream error", root)
            emit(DataState.Error(root.message ?: "Failed to load projects"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataState.Loading)

    val tasksState: StateFlow<DataState<List<ProjectTask>>> = _selectedProjectId
        .flatMapLatest { projectId ->
            if (projectId.isNullOrBlank()) {
                flowOf(DataState.Success(emptyList()))
            } else {
                repository.observeTasks(currentUserId, projectId)
                    .map<List<ProjectTask>, DataState<List<ProjectTask>>> { DataState.Success(it) }
                    .catch { error ->
                        val firestoreError = unwrapFirestoreException(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        Log.w(TAG, "Tasks stream error", root)
                        emit(DataState.Error(root.message ?: "Failed to load tasks"))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataState.Loading)

    val snippetsState: StateFlow<DataState<List<CodeSnippet>>> = _selectedProjectId
        .flatMapLatest { projectId ->
            if (projectId.isNullOrBlank()) {
                flowOf(DataState.Success(emptyList()))
            } else {
                repository.observeSnippets(currentUserId, projectId)
                    .map<List<CodeSnippet>, DataState<List<CodeSnippet>>> { DataState.Success(it) }
                    .catch { error ->
                        val firestoreError = unwrapFirestoreException(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        Log.w(TAG, "Snippets stream error", root)
                        emit(DataState.Error(root.message ?: "Failed to load snippets"))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataState.Loading)

    val messagesState: StateFlow<DataState<List<ChatMessage>>> = _selectedProjectId
        .flatMapLatest { projectId ->
            if (projectId.isNullOrBlank()) {
                flowOf(DataState.Success(emptyList()))
            } else {
                repository.observeMessages(currentUserId, projectId)
                    .map<List<ChatMessage>, DataState<List<ChatMessage>>> { DataState.Success(it) }
                    .catch { error ->
                        val firestoreError = unwrapFirestoreException(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        Log.w(TAG, "Messages stream error", root)
                        emit(DataState.Error(root.message ?: "Failed to load messages"))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataState.Loading)

    val meetingsState: StateFlow<DataState<List<MeetingSession>>> = _selectedProjectId
        .flatMapLatest { projectId ->
            if (projectId.isNullOrBlank()) {
                flowOf(DataState.Success(emptyList()))
            } else {
                repository.observeMeetings(currentUserId, projectId)
                    .map<List<MeetingSession>, DataState<List<MeetingSession>>> { DataState.Success(it) }
                    .catch { error ->
                        val firestoreError = unwrapFirestoreException(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        Log.w(TAG, "Meetings stream error", root)
                        emit(DataState.Error(root.message ?: "Failed to load meetings"))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataState.Loading)

    val agentsState: StateFlow<DataState<List<SubAgent>>> = _selectedProjectId
        .flatMapLatest { projectId ->
            if (projectId.isNullOrBlank()) {
                flowOf(DataState.Success(emptyList()))
            } else {
                repository.observeAgents(currentUserId, projectId)
                    .map<List<SubAgent>, DataState<List<SubAgent>>> { DataState.Success(it) }
                    .catch { error ->
                        val firestoreError = unwrapFirestoreException(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        Log.w(TAG, "Agents stream error", root)
                        emit(DataState.Error(root.message ?: "Failed to load agents"))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataState.Loading)

    val missionsState: StateFlow<DataState<List<AgentMission>>> = _selectedProjectId
        .flatMapLatest { projectId ->
            if (projectId.isNullOrBlank()) {
                flowOf(DataState.Success(emptyList()))
            } else {
                repository.observeMissions(currentUserId, projectId)
                    .map<List<AgentMission>, DataState<List<AgentMission>>> { DataState.Success(it) }
                    .catch { error ->
                        val firestoreError = unwrapFirestoreException(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        Log.w(TAG, "Missions stream error", root)
                        emit(DataState.Error(root.message ?: "Failed to load missions"))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataState.Loading)

    init {
        viewModelScope.launch {
            profileState.collect { profile ->
                if (profile != null && !profileHydrated) {
                    profileHydrated = true
                    _language.value = AppLanguage.fromCode(profile.language)
                    _isDarkTheme.value = profile.themeMode != "light"
                }
            }
        }
        viewModelScope.launch {
            projectsState.collect { state ->
                if (state is DataState.Success) {
                    val projects = state.data
                    if (projects.isEmpty() && !autoWorkspaceAttempted) {
                        autoWorkspaceAttempted = true
                        val defaultName = stringsFor(_language.value).defaultWorkspaceName
                        createProject(defaultName, "", ProjectAccent.TEAL)
                    } else {
                        val current = _selectedProjectId.value
                        if (current == null || projects.none { it.id == current }) {
                            _selectedProjectId.value = projects.firstOrNull()?.id
                        }
                        if (projects.size > 1) {
                            refreshCrossSpaceSnapshot(force = false)
                        } else {
                            _crossSpaceContext.value = ""
                        }
                    }
                }
            }
        }
        if (_updateNotificationsEnabled.value) {
            checkForUpdates(manual = false)
        }
    }

    private suspend fun refreshCrossSpaceSnapshot(force: Boolean) {
        val projects = (projectsState.value as? DataState.Success)?.data.orEmpty()
        val activeId = _selectedProjectId.value.orEmpty()
        if (projects.size <= 1 || activeId.isBlank()) {
            _crossSpaceContext.value = ""
            return
        }
        val now = System.currentTimeMillis()
        if (!force && _crossSpaceContext.value.isNotBlank() && now - lastCrossSpaceFetchMs < 15_000L) {
            return
        }
        val fetched = runCatching {
            withTimeoutOrNull(1400L) {
                repository.fetchCrossSpaceContextSnapshot(
                    userId = currentUserId,
                    activeProjectId = activeId,
                    projects = projects,
                )
            }
        }.getOrNull()
        if (fetched != null) {
            _crossSpaceContext.value = fetched
            lastCrossSpaceFetchMs = System.currentTimeMillis()
        }
    }

    private fun isExplicitAgentCreationRequest(prompt: String): Boolean {
        val normalized = prompt.trim().lowercase()
        if (normalized.isBlank()) return false
        val antiIntent = Regex(
            """\b(pourquoi|por\s+qu[ée]|why|stop|arr[êe]te|arrete|ne\s+cr[ée]e\s+pas|don['’]t\s+create|do\s+not\s+create|no\s+crees|mentionn?e[rs]?|as\s+cr[ée]{1,2}|created\s+an\s+agent|spawned)\b""",
            RegexOption.IGNORE_CASE,
        )
        if (antiIntent.containsMatchIn(normalized)) return false

        val verbBeforeNoun = Regex(
            """\b(cr[ée]e[rz]?|cr[ée]er|ajoute[rz]?|ajouter|g[ée]n[èe]re[rz]?|g[ée]n[ée]rer|recrute[rz]?|recruter|fabrique[rz]?|fais[- ]moi|create|add|spawn|build|recruit|generate|crear|añadir|generar|reclutar)\b.{0,40}\b(agents?|sous-?agents?|[ée]quipe|team|equipo|sp[ée]cialistes?|specialists?|bots?)\b""",
            RegexOption.IGNORE_CASE,
        )
        val adjectiveBeforeNoun = Regex(
            """\b(nouveau|nouvel|nouvelle|new|nuevo|nueva)\s+(sous-?)?(agents?|[ée]quipe|team|equipo|sp[ée]cialistes?|specialists?|bots?)\b""",
            RegexOption.IGNORE_CASE,
        )
        return verbBeforeNoun.containsMatchIn(normalized) || adjectiveBeforeNoun.containsMatchIn(normalized)
    }

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    fun setTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun selectProject(projectId: String) {
        stopDuetGeneration(emitNotice = false)
        briefingJob?.cancel()
        _selectedProjectId.value = projectId
        _activeChatChannel.value = CHAT_CHANNEL_MAIN
        _duetAiState.value = AiStreamState.Idle
        _codeAiState.value = AiStreamState.Idle
        _homeBriefing.value = AiStreamState.Idle
        _pendingTaskApproval.value = null
        _lastStreamMetrics.value = null
        lastCrossSpaceFetchMs = 0L
        viewModelScope.launch { refreshCrossSpaceSnapshot(force = true) }
    }

    fun selectChatChannel(channelId: String) {
        if (_activeChatChannel.value == channelId) return
        stopDuetGeneration(emitNotice = false)
        _duetAiState.value = AiStreamState.Idle
        _pendingTaskApproval.value = null
        _lastStreamMetrics.value = null
        _activeChatChannel.value = channelId
    }

    fun openGroupChat() {
        stopDuetGeneration(emitNotice = false)
        _duetAiState.value = AiStreamState.Idle
        _pendingTaskApproval.value = null
        _activeChatChannel.value = CHAT_CHANNEL_GROUP
        _activeTab.value = AppTab.DUET
    }

    fun openSearchDestination(tab: AppTab, channelId: String? = null) {
        if (tab == AppTab.DUET && channelId != null) {
            selectChatChannel(channelId)
        }
        _activeTab.value = tab
    }

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
        profileHydrated = true
        viewModelScope.launch {
            repository.updateLanguage(lang.code)
        }
    }

    fun toggleTheme() {
        val nextDark = !_isDarkTheme.value
        _isDarkTheme.value = nextDark
        profileHydrated = true
        viewModelScope.launch {
            repository.updateThemeMode(if (nextDark) "dark" else "light")
        }
    }

    fun toggleDuetContext() {
        _duetContextEnabled.value = !_duetContextEnabled.value
    }

    fun setAgentMode(mode: AgentMode) {
        _agentMode.value = mode
    }

    fun askDuetWithContext(prompt: String, mode: AgentMode = AgentMode.DUET) {
        _activeChatChannel.value = CHAT_CHANNEL_MAIN
        _agentMode.value = mode
        _activeTab.value = AppTab.DUET
        sendDuetMessage(prompt)
    }

    fun clearCodeAiState() {
        _codeAiState.value = AiStreamState.Idle
    }

    fun clearDuetAiState() {
        _duetAiState.value = AiStreamState.Idle
    }

    fun createProject(name: String, description: String, accent: ProjectAccent) {
        viewModelScope.launch {
            repository.ensureOrUpdateProfile(
                displayName = initialDisplayName,
                language = _language.value.code,
                themeMode = if (_isDarkTheme.value) "dark" else "light",
            )
            repository.createProject(name, description, accent)
                .onSuccess { newId ->
                    _selectedProjectId.value = newId
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Failed to create project")
                }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Failed to delete project")
                }
        }
    }

    // --- DUET AI AGENT ---
    fun stopDuetGeneration(emitNotice: Boolean = true) {
        val activeJob = duetJob ?: return
        duetJob = null
        val partial = lastPartialDuetText.trim()
        val projectId = _selectedProjectId.value
        val activeChannel = _activeChatChannel.value
        val subAgents = (agentsState.value as? DataState.Success)?.data.orEmpty()
        val privateAgent = if (activeChannel.startsWith("agent_")) {
            val id = activeChannel.removePrefix("agent_")
            subAgents.firstOrNull { it.id == id }
        } else null
        activeJob.cancel()
        _duetAiState.value = AiStreamState.Idle
        if (emitNotice && projectId != null && partial.length >= 12) {
            viewModelScope.launch {
                val codeBlock = aiService.extractFirstCodeBlock(partial, "duet_partial")
                repository.addChatMessage(
                    projectId = projectId,
                    role = "model",
                    content = partial,
                    channelId = activeChannel,
                    senderAgentId = privateAgent?.id.orEmpty(),
                    senderAgentName = privateAgent?.name ?: "Nexora Nexi",
                    senderAccentKey = privateAgent?.accentKey ?: "cyan",
                    suggestedCode = codeBlock,
                )
            }
        }
        lastPartialDuetText = ""
        if (emitNotice) {
            _events.tryEmit(stringsFor(_language.value).generationStoppedMsg)
        }
    }

    fun regenerateLastReply() {
        val activeChannel = _activeChatChannel.value
        val messages = (messagesState.value as? DataState.Success)?.data.orEmpty()
            .filter { it.channelId.ifBlank { CHAT_CHANNEL_MAIN } == activeChannel }
        val lastUserPrompt = messages.lastOrNull { it.role == "user" }?.content?.trim()
        if (!lastUserPrompt.isNullOrBlank()) {
            sendDuetMessage(lastUserPrompt, skipPersistUser = true)
        }
    }

    fun sendDuetMessage(prompt: String, skipPersistUser: Boolean = false) {
        val projectId = _selectedProjectId.value ?: run {
            _events.tryEmit(stringsFor(_language.value).noProjectsSubtitle)
            return
        }
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return

        duetJob?.cancel()
        lastPartialDuetText = ""

        val activeChannel = _activeChatChannel.value
        val allMessages = (messagesState.value as? DataState.Success)?.data.orEmpty()
        val channelHistory = allMessages.filter {
            it.channelId.ifBlank { CHAT_CHANNEL_MAIN } == activeChannel
        }
        val project = (projectsState.value as? DataState.Success)?.data?.firstOrNull { it.id == projectId }
        val tasks = (tasksState.value as? DataState.Success)?.data.orEmpty()
        val snippets = (snippetsState.value as? DataState.Success)?.data.orEmpty()
        val meetings = (meetingsState.value as? DataState.Success)?.data.orEmpty()
        val subAgents = (agentsState.value as? DataState.Success)?.data.orEmpty()
        val missions = (missionsState.value as? DataState.Success)?.data.orEmpty()
        val privateAgent = if (activeChannel.startsWith("agent_")) {
            val id = activeChannel.removePrefix("agent_")
            subAgents.firstOrNull { it.id == id }
        } else null
        val allowExplicitSpawn = _autoSpawnAgentsEnabled.value && isExplicitAgentCreationRequest(cleanPrompt)

        fun buildSyncedProjectContext(): String? {
            if (!_duetContextEnabled.value || project == null) return null
            return buildString {
                appendLine("Active Workspace: ${project.name}")
                if (project.description.isNotBlank()) appendLine("Description: ${project.description}")
                if (subAgents.isNotEmpty()) {
                    appendLine("Active Sub-Agents (${subAgents.size}):")
                    subAgents.take(10).forEach {
                        val taskNote = it.currentTask.takeIf { t -> t.isNotBlank() }?.let { t -> " -> $t" }.orEmpty()
                        appendLine("- ${it.name} [${it.roleTitle}] (${it.status}$taskNote)")
                    }
                }
                if (missions.isNotEmpty()) {
                    appendLine("Active & Recent Missions (${missions.size}):")
                    missions.take(8).forEach { m ->
                        val step = m.currentStep.take(100)
                        val resultSnippet = m.result.replace("\n", " ").trim().take(140)
                        appendLine("- [${m.status} ${m.progress}%] ${m.agentName}: ${m.title}${if (step.isNotBlank()) " · $step" else ""}")
                        if (resultSnippet.isNotBlank()) {
                            appendLine("  Output: $resultSnippet")
                        }
                    }
                }
                val otherChannelMessages = allMessages
                    .filter { it.channelId.ifBlank { CHAT_CHANNEL_MAIN } != activeChannel }
                    .takeLast(14)
                if (otherChannelMessages.isNotEmpty()) {
                    appendLine("Synchronized Feed From Other Chats in This Workspace (${otherChannelMessages.size}):")
                    otherChannelMessages.forEach { msg ->
                        val ch = msg.channelId.ifBlank { CHAT_CHANNEL_MAIN }
                        val chLabel = when {
                            ch == CHAT_CHANNEL_MAIN -> "Main Chat"
                            ch == CHAT_CHANNEL_GROUP -> "Group Chat"
                            ch.startsWith("agent_") -> {
                                val aId = ch.removePrefix("agent_")
                                val aName = subAgents.firstOrNull { it.id == aId }?.name ?: aId
                                "DM · $aName"
                            }
                            else -> ch
                        }
                        val who = if (msg.role == "user") "User" else msg.senderAgentName.ifBlank { "Nexora Nexi" }
                        val preview = msg.content.replace("\n", " ").trim().take(180)
                        if (preview.isNotBlank()) {
                            appendLine("- [$chLabel] $who: $preview")
                        }
                    }
                }
                val crossSpace = _crossSpaceContext.value
                if (crossSpace.isNotBlank()) {
                    appendLine("Other Workspaces Live Sync:")
                    appendLine(crossSpace)
                }
                val connectedDevs = _devConnections.value.values.filter { it.isConnected }
                if (connectedDevs.isNotEmpty()) {
                    appendLine("Connected Dev Cloud Platforms:")
                    connectedDevs.forEach { conn ->
                        val itemsPreview = conn.items.take(3).joinToString(", ") { it.title }
                        appendLine("- ${conn.platform.displayName}${if (itemsPreview.isNotBlank()) " ($itemsPreview)" else ""}")
                    }
                }
                if (tasks.isNotEmpty()) {
                    appendLine("Open tasks (${tasks.size}):")
                    tasks.take(10).forEach {
                        appendLine("- [${it.status}] ${it.title} (${it.priority})")
                    }
                }
                if (snippets.isNotEmpty()) {
                    appendLine("Shared code snippets (${snippets.size}):")
                    snippets.take(6).forEach {
                        appendLine("- ${it.title} (${it.language})")
                    }
                }
                if (meetings.isNotEmpty()) {
                    appendLine("Recent sessions (${meetings.size}):")
                    meetings.take(4).forEach {
                        appendLine("- ${it.title} [${it.status}]")
                    }
                }
            }
        }

        duetJob = viewModelScope.launch {
            if (_duetContextEnabled.value) {
                refreshCrossSpaceSnapshot(force = false)
            }
            val projectContext = buildSyncedProjectContext()
            val startedAt = SystemClock.elapsedRealtime()
            val wallStartedAtMs = System.currentTimeMillis()
            var firstTokenMs = 0L
            val activeSpeakerName = when {
                activeChannel == CHAT_CHANNEL_GROUP -> stringsFor(_language.value).chatGroupChannel
                privateAgent != null -> privateAgent.name
                else -> "Nexora Nexi"
            }
            val s = stringsFor(_language.value)
            val initSteps = buildList {
                if (projectContext != null) {
                    add(MissionStepEntry(MissionStepState.DONE, s.stepReadingContext, 1L))
                }
                add(MissionStepEntry(MissionStepState.RUNNING, s.stepThinking))
                add(MissionStepEntry(MissionStepState.PENDING, s.stepWriting))
            }
            _liveChatExecution.value = LiveChatExecutionState(
                agentName = activeSpeakerName,
                startedAtMs = wallStartedAtMs,
                thoughtStartedAtMs = wallStartedAtMs,
                thoughtDurationMs = 0L,
                steps = initSteps,
            )

            _duetAiState.value = AiStreamState.Thinking(
                if (projectContext != null) AgentStep.READING_CONTEXT else AgentStep.THINKING
            )
            if (!skipPersistUser) {
                repository.addChatMessage(
                    projectId = projectId,
                    role = "user",
                    content = cleanPrompt,
                    channelId = activeChannel,
                    senderAgentId = "",
                    senderAgentName = "User",
                    senderAccentKey = "cyan",
                ).onFailure { e ->
                    Log.w(TAG, "Could not persist user prompt", e)
                }
            }
            _duetAiState.value = AiStreamState.Thinking(AgentStep.THINKING)

            fun markStreamingStarted(firstMs: Long) {
                val cur = _liveChatExecution.value ?: return
                val thoughtMs = if (cur.thoughtDurationMs > 0L) cur.thoughtDurationMs else firstMs.coerceAtLeast(1000L)
                val updated = cur.steps.map { st ->
                    when (st.label) {
                        s.stepThinking -> st.copy(
                            state = MissionStepState.DONE,
                            durationSec = (thoughtMs / 1000L).coerceAtLeast(1L),
                        )
                        s.stepWriting -> st.copy(state = MissionStepState.RUNNING)
                        else -> st
                    }
                }
                _liveChatExecution.value = cur.copy(
                    thoughtDurationMs = thoughtMs,
                    steps = updated,
                )
            }

            fun buildFinalTrace(totalElapsedMs: Long, extraSteps: List<MissionStepEntry> = emptyList()): Pair<Long, String> {
                val cur = _liveChatExecution.value
                val thoughtMs = cur?.thoughtDurationMs?.takeIf { it > 0L }
                    ?: firstTokenMs.takeIf { it > 0L }
                    ?: (totalElapsedMs / 2L).coerceAtLeast(500L)
                val writeSec = ((totalElapsedMs - thoughtMs).coerceAtLeast(1000L) / 1000L).coerceAtLeast(1L)
                val baseSteps = (cur?.steps ?: initSteps).map { st ->
                    when (st.label) {
                        s.stepThinking -> st.copy(
                            state = MissionStepState.DONE,
                            durationSec = (thoughtMs / 1000L).coerceAtLeast(1L),
                        )
                        s.stepWriting -> st.copy(state = MissionStepState.DONE, durationSec = writeSec)
                        else -> st.copy(state = MissionStepState.DONE)
                    }
                } + extraSteps
                return thoughtMs to encodeMissionSteps(baseSteps)
            }

            try {
                when {
                    activeChannel == CHAT_CHANNEL_GROUP && subAgents.any { AgentStatus.fromRaw(it.status) != AgentStatus.PAUSED } -> {
                        val turns = aiService.generateGroupChatReplies(
                            agents = subAgents,
                            historyMessages = channelHistory,
                            userPrompt = cleanPrompt,
                            language = _language.value,
                            projectContext = projectContext,
                        )
                        val totalElapsedMs = (SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(1L)
                        if (turns.isEmpty()) {
                            _duetAiState.value = AiStreamState.Error("Empty response from agent team.")
                        } else {
                            val totalChars = turns.sumOf { it.reply.length }.coerceAtLeast(1)
                            val approxTokens = (totalChars / 4.0).coerceAtLeast(1.0)
                            _lastStreamMetrics.value = StreamMetrics(
                                firstTokenMs = totalElapsedMs,
                                elapsedMs = totalElapsedMs,
                                tokensPerSec = (approxTokens / (totalElapsedMs / 1000.0).coerceAtLeast(0.2)).toInt().coerceAtLeast(1),
                            )
                            val (thoughtMs, traceText) = buildFinalTrace(totalElapsedMs)
                            var queuedGroupMedia: Pair<String, AiMediaCommand>? = null
                            turns.forEachIndexed { idx, turn ->
                                val (cleanTurnReply, turnMediaCmd) = aiService.parseMediaCommandBlock(turn.reply)
                                val displayReply = cleanTurnReply.ifBlank { turn.reply }
                                if (turnMediaCmd != null && queuedGroupMedia == null) {
                                    queuedGroupMedia = turn.agentId to turnMediaCmd
                                }
                                val codeBlock = aiService.extractFirstCodeBlock(displayReply, cleanPrompt)
                                repository.addChatMessage(
                                    projectId = projectId,
                                    role = "model",
                                    content = displayReply,
                                    channelId = CHAT_CHANNEL_GROUP,
                                    senderAgentId = turn.agentId,
                                    senderAgentName = turn.agentName,
                                    senderAccentKey = turn.accentKey,
                                    suggestedCode = codeBlock,
                                    durationMs = if (idx == turns.lastIndex) totalElapsedMs else 0L,
                                    thoughtDurationMs = if (idx == turns.lastIndex) thoughtMs else 0L,
                                    traceSteps = if (idx == turns.lastIndex) traceText else "",
                                ).onFailure { e ->
                                    _events.tryEmit(e.localizedMessage ?: "Failed to save group reply")
                                }
                            }
                            _duetAiState.value = AiStreamState.Idle
                            queuedGroupMedia?.let { (speakerAgentId, cmd) ->
                                generateMediaAsset(
                                    type = cmd.type,
                                    title = cmd.title,
                                    prompt = cmd.prompt,
                                    aspectRatio = cmd.aspectRatio,
                                    agentId = speakerAgentId,
                                    referenceUri = null,
                                    publishTarget = cmd.publishTarget,
                                    publishCaption = cmd.caption,
                                )
                            }
                        }
                    }

                    privateAgent != null -> {
                        val reply = aiService.streamPrivateAgentReply(
                            agent = privateAgent,
                            historyMessages = channelHistory,
                            userPrompt = cleanPrompt,
                            language = _language.value,
                            projectContext = projectContext,
                            speedProfile = _speedProfile.value,
                            onDelta = { partial ->
                                val visible = aiService.stripPendingAgentsBlock(partial)
                                if (firstTokenMs == 0L && visible.isNotBlank()) {
                                    firstTokenMs = (SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(1L)
                                    markStreamingStarted(firstTokenMs)
                                }
                                lastPartialDuetText = visible
                                if (visible.isNotBlank()) {
                                    _duetAiState.value = AiStreamState.Streaming(visible, firstTokenMs)
                                }
                            }
                        )
                        val totalElapsedMs = (SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(1L)
                        val (noMissionText, missionCmd) = aiService.parseMissionCommandBlock(reply)
                        val (cleanReply, mediaCmd) = aiService.parseMediaCommandBlock(noMissionText)
                        val finalDisplayReply = cleanReply.ifBlank { noMissionText.ifBlank { reply.trim() } }
                        if (finalDisplayReply.isNotBlank()) {
                            val approxTokens = (finalDisplayReply.length / 4.0).coerceAtLeast(1.0)
                            val generationSec = ((totalElapsedMs - firstTokenMs).coerceAtLeast(150L)) / 1000.0
                            _lastStreamMetrics.value = StreamMetrics(
                                firstTokenMs = firstTokenMs,
                                elapsedMs = totalElapsedMs,
                                tokensPerSec = (approxTokens / generationSec).toInt().coerceAtLeast(1),
                            )
                            val extra = buildList {
                                if (mediaCmd != null) add(MissionStepEntry(MissionStepState.DONE, "${s.navMedia}: ${mediaCmd.title}"))
                                if (missionCmd != null) add(MissionStepEntry(MissionStepState.DONE, "${s.missionDurationLabel}: ${missionCmd.title}"))
                            }
                            val (thoughtMs, traceText) = buildFinalTrace(totalElapsedMs, extra)
                            val codeBlock = aiService.extractFirstCodeBlock(finalDisplayReply, cleanPrompt)
                            repository.addChatMessage(
                                projectId = projectId,
                                role = "model",
                                content = finalDisplayReply,
                                channelId = activeChannel,
                                senderAgentId = privateAgent.id,
                                senderAgentName = privateAgent.name,
                                senderAccentKey = privateAgent.accentKey,
                                suggestedCode = codeBlock,
                                durationMs = totalElapsedMs,
                                thoughtDurationMs = thoughtMs,
                                traceSteps = traceText,
                            ).onFailure { e ->
                                _events.tryEmit(e.localizedMessage ?: "Failed to save agent reply")
                            }
                            _duetAiState.value = AiStreamState.Idle

                            if (missionCmd != null) {
                                launchMission(
                                    title = missionCmd.title,
                                    prompt = missionCmd.prompt,
                                    agentId = privateAgent.id,
                                    agentName = privateAgent.name,
                                    runInBackground = true,
                                    speedProfile = _speedProfile.value,
                                    switchToActivity = false,
                                    durationMode = missionCmd.durationMode,
                                    targetHours = missionCmd.targetHours,
                                )
                            }
                            if (mediaCmd != null) {
                                generateMediaAsset(
                                    type = mediaCmd.type,
                                    title = mediaCmd.title,
                                    prompt = mediaCmd.prompt,
                                    aspectRatio = mediaCmd.aspectRatio,
                                    agentId = privateAgent.id,
                                    referenceUri = null,
                                    publishTarget = mediaCmd.publishTarget,
                                    publishCaption = mediaCmd.caption,
                                )
                            }
                        } else {
                            _duetAiState.value = AiStreamState.Error("Empty response from ${privateAgent.name}.")
                        }
                    }

                    else -> {
                        val reply = aiService.streamDuetReply(
                            historyMessages = channelHistory,
                            userPrompt = cleanPrompt,
                            language = _language.value,
                            projectContext = projectContext,
                            agentMode = _agentMode.value,
                            speedProfile = _speedProfile.value,
                            autoSpawnEnabled = allowExplicitSpawn,
                            onDelta = { partial ->
                                val visible = aiService.stripPendingAgentsBlock(partial)
                                if (firstTokenMs == 0L && visible.isNotBlank()) {
                                    firstTokenMs = (SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(1L)
                                    markStreamingStarted(firstTokenMs)
                                }
                                lastPartialDuetText = visible
                                if (visible.isNotBlank()) {
                                    _duetAiState.value = AiStreamState.Streaming(visible, firstTokenMs)
                                }
                            }
                        )
                        val totalElapsedMs = (SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(1L)
                        val (noAgentsText, autoBlueprints) = aiService.parseAutonomousAgentsBlock(reply)
                        val (noMissionText, missionCmd) = aiService.parseMissionCommandBlock(noAgentsText)
                        val (cleanReply, mediaCmd) = aiService.parseMediaCommandBlock(noMissionText)
                        val finalDisplayReply = cleanReply.ifBlank { noMissionText.ifBlank { noAgentsText.ifBlank { reply.trim() } } }
                        if (finalDisplayReply.isNotBlank()) {
                            val approxTokens = (finalDisplayReply.length / 4.0).coerceAtLeast(1.0)
                            val generationSec = ((totalElapsedMs - firstTokenMs).coerceAtLeast(150L)) / 1000.0
                            _lastStreamMetrics.value = StreamMetrics(
                                firstTokenMs = firstTokenMs,
                                elapsedMs = totalElapsedMs,
                                tokensPerSec = (approxTokens / generationSec).toInt().coerceAtLeast(1),
                            )
                            val extra = buildList {
                                if (allowExplicitSpawn && autoBlueprints.isNotEmpty()) {
                                    add(MissionStepEntry(MissionStepState.DONE, s.autoSpawnCreatedMsg(autoBlueprints.size, autoBlueprints.joinToString(", ") { it.name })))
                                }
                                if (mediaCmd != null) add(MissionStepEntry(MissionStepState.DONE, "${s.navMedia}: ${mediaCmd.title}"))
                                if (missionCmd != null) add(MissionStepEntry(MissionStepState.DONE, "${s.missionDurationLabel}: ${missionCmd.title}"))
                            }
                            val (thoughtMs, traceText) = buildFinalTrace(totalElapsedMs, extra)
                            val codeBlock = aiService.extractFirstCodeBlock(finalDisplayReply, cleanPrompt)
                            repository.addChatMessage(
                                projectId = projectId,
                                role = "model",
                                content = finalDisplayReply,
                                channelId = activeChannel,
                                senderAgentId = "",
                                senderAgentName = "Nexora Nexi",
                                senderAccentKey = "cyan",
                                suggestedCode = codeBlock,
                                durationMs = totalElapsedMs,
                                thoughtDurationMs = thoughtMs,
                                traceSteps = traceText,
                            ).onFailure { e ->
                                _events.tryEmit(ExternalLlmFallbackClient.sanitizeErrorSummary(e, _language.value))
                            }
                            _duetAiState.value = AiStreamState.Idle

                            if (allowExplicitSpawn && autoBlueprints.isNotEmpty()) {
                                autoCreateSpawnedAgents(projectId, autoBlueprints)
                            }
                            if (missionCmd != null) {
                                val matchedByName = subAgents.firstOrNull {
                                    missionCmd.agentName.isNotBlank() && it.name.equals(missionCmd.agentName, ignoreCase = true)
                                }
                                launchMission(
                                    title = missionCmd.title,
                                    prompt = missionCmd.prompt,
                                    agentId = matchedByName?.id.orEmpty(),
                                    agentName = matchedByName?.name ?: "Nexora Nexi",
                                    runInBackground = true,
                                    speedProfile = _speedProfile.value,
                                    switchToActivity = false,
                                    durationMode = missionCmd.durationMode,
                                    targetHours = missionCmd.targetHours,
                                )
                            }
                            if (mediaCmd != null) {
                                generateMediaAsset(
                                    type = mediaCmd.type,
                                    title = mediaCmd.title,
                                    prompt = mediaCmd.prompt,
                                    aspectRatio = mediaCmd.aspectRatio,
                                    agentId = "",
                                    referenceUri = null,
                                    publishTarget = mediaCmd.publishTarget,
                                    publishCaption = mediaCmd.caption,
                                )
                            }
                        } else {
                            _duetAiState.value = AiStreamState.Error("Empty response from Nexora Nexi AI.")
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Duet AI timed out", e)
                _duetAiState.value = AiStreamState.Error(ExternalLlmFallbackClient.sanitizeErrorSummary(e, _language.value))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Duet AI failed", e)
                _duetAiState.value = AiStreamState.Error(ExternalLlmFallbackClient.sanitizeErrorSummary(e, _language.value))
            } finally {
                _liveChatExecution.value = null
                lastPartialDuetText = ""
                duetJob = null
            }
        }
    }

    /**
     * Muse-style Human-in-the-Loop flow: extracts candidate tasks and shows them
     * inside an interactive approval card before writing anything to Firestore.
     */
    fun requestTaskApproval(sourceText: String) {
        val projectId = _selectedProjectId.value ?: return
        val projectName = (projectsState.value as? DataState.Success)
            ?.data?.firstOrNull { it.id == projectId }?.name.orEmpty()
        viewModelScope.launch {
            _pendingTaskApproval.value = PendingTaskApproval(isLoading = true)
            try {
                val candidates = aiService.generateTasks(
                    goal = sourceText.take(1200).trim(),
                    projectName = projectName,
                    language = _language.value,
                )
                if (candidates.isEmpty()) {
                    _pendingTaskApproval.value = null
                    _events.tryEmit(stringsFor(_language.value).tasksEmptyTitle)
                } else {
                    _pendingTaskApproval.value = PendingTaskApproval(tasks = candidates, isLoading = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Task preview failed", e)
                _pendingTaskApproval.value = null
                _events.tryEmit(ExternalLlmFallbackClient.sanitizeErrorSummary(e, _language.value))
            }
        }
    }

    fun approvePendingTasks(selectedIndices: Set<Int>, msgFormatter: (Int) -> String) {
        val projectId = _selectedProjectId.value ?: return
        val pending = _pendingTaskApproval.value ?: return
        val chosen = pending.tasks.filterIndexed { index, _ -> index in selectedIndices }
        _pendingTaskApproval.value = null
        if (chosen.isEmpty()) return
        viewModelScope.launch {
            var created = 0
            chosen.forEach { task ->
                repository.createTask(
                    projectId = projectId,
                    title = task.title,
                    description = task.description,
                    priority = task.priority,
                    assignee = "Nexora Nexi AI",
                ).onSuccess { created++ }
            }
            if (created > 0) {
                _events.tryEmit(msgFormatter(created))
            }
        }
    }

    fun dismissPendingTasks() {
        _pendingTaskApproval.value = null
    }

    // --- GOOGLE WORKSPACE (LEVEL 2) & EXTERNAL APP ACTIONS (LEVEL 1) ---
    fun setGoogleAccessToken(token: String) {
        _googleAccessToken.value = token
        _events.tryEmit(stringsFor(_language.value).appsGoogleAuthorized)
        loadRecentEmails()
        loadUpcomingEvents()
    }

    fun loadRecentEmails() {
        val token = _googleAccessToken.value ?: return
        viewModelScope.launch {
            _isWorkspaceBusy.value = true
            GoogleWorkspaceService.fetchRecentEmails(token)
                .onSuccess { _recentEmails.value = it }
                .onFailure { e ->
                    Log.w(TAG, "Gmail fetch failed", e)
                    if (e.message?.contains("401") == true || e.message?.contains("403") == true) {
                        _googleAccessToken.value = null
                        _events.tryEmit(stringsFor(_language.value).appsReauthNeeded)
                    } else {
                        _events.tryEmit(e.localizedMessage ?: "Gmail error")
                    }
                }
            _isWorkspaceBusy.value = false
        }
    }

    fun loadUpcomingEvents() {
        val token = _googleAccessToken.value ?: return
        viewModelScope.launch {
            _isWorkspaceBusy.value = true
            GoogleWorkspaceService.fetchUpcomingEvents(token)
                .onSuccess { _upcomingEvents.value = it }
                .onFailure { e ->
                    Log.w(TAG, "Calendar fetch failed", e)
                    if (e.message?.contains("401") == true || e.message?.contains("403") == true) {
                        _googleAccessToken.value = null
                        _events.tryEmit(stringsFor(_language.value).appsReauthNeeded)
                    } else {
                        _events.tryEmit(e.localizedMessage ?: "Calendar error")
                    }
                }
            _isWorkspaceBusy.value = false
        }
    }

    fun draftExternalAction(sourceContent: String, target: ExternalActionTarget, switchToChat: Boolean = true) {
        val projectId = _selectedProjectId.value
        val projectName = (projectsState.value as? DataState.Success)
            ?.data?.firstOrNull { it.id == projectId }?.name.orEmpty()
        if (switchToChat) _activeTab.value = AppTab.DUET
        viewModelScope.launch {
            _pendingActionDraft.value = PendingActionDraft(target = target, isLoading = true)
            try {
                val draft = aiService.draftExternalAction(
                    sourceContent = sourceContent,
                    target = target,
                    language = _language.value,
                    projectName = projectName,
                )
                _pendingActionDraft.value = draft
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Draft action failed", e)
                _pendingActionDraft.value = null
                _events.tryEmit(e.localizedMessage ?: "Failed to draft message")
            }
        }
    }

    fun openManualActionDraft(draft: PendingActionDraft, switchToChat: Boolean = true) {
        if (switchToChat) _activeTab.value = AppTab.DUET
        _pendingActionDraft.value = draft
    }

    fun dismissPendingActionDraft() {
        _pendingActionDraft.value = null
    }

    fun sendApprovedGmail(to: String, subject: String, body: String) {
        val token = _googleAccessToken.value ?: run {
            _events.tryEmit(stringsFor(_language.value).appsReauthNeeded)
            return
        }
        viewModelScope.launch {
            _isWorkspaceBusy.value = true
            GoogleWorkspaceService.sendEmail(token, to, subject, body)
                .onSuccess {
                    _pendingActionDraft.value = null
                    _events.tryEmit(stringsFor(_language.value).appsEmailSent)
                }
                .onFailure { e ->
                    Log.w(TAG, "Gmail send failed", e)
                    if (e.message?.contains("401") == true || e.message?.contains("403") == true) {
                        _googleAccessToken.value = null
                        _events.tryEmit(stringsFor(_language.value).appsReauthNeeded)
                    } else {
                        _events.tryEmit(e.localizedMessage ?: "Failed to send email")
                    }
                }
            _isWorkspaceBusy.value = false
        }
    }

    fun createApprovedCalendarEvent(
        title: String,
        description: String,
        startOffsetHours: Int,
        durationMinutes: Int,
    ) {
        val token = _googleAccessToken.value ?: run {
            _events.tryEmit(stringsFor(_language.value).appsReauthNeeded)
            return
        }
        viewModelScope.launch {
            _isWorkspaceBusy.value = true
            GoogleWorkspaceService.createCalendarEvent(
                accessToken = token,
                summary = title,
                description = description,
                startOffsetHours = startOffsetHours,
                durationMinutes = durationMinutes,
            ).onSuccess { event ->
                _pendingActionDraft.value = null
                _upcomingEvents.value = listOf(event) + _upcomingEvents.value
                _events.tryEmit(stringsFor(_language.value).appsEventCreated)
            }.onFailure { e ->
                Log.w(TAG, "Calendar create failed", e)
                if (e.message?.contains("401") == true || e.message?.contains("403") == true) {
                    _googleAccessToken.value = null
                    _events.tryEmit(stringsFor(_language.value).appsReauthNeeded)
                } else {
                    _events.tryEmit(e.localizedMessage ?: "Failed to create event")
                }
            }
            _isWorkspaceBusy.value = false
        }
    }

    fun summarizeEmailsInChat() {
        val emails = _recentEmails.value
        if (emails.isEmpty()) return
        val digest = buildString {
            appendLine("Summarize these recent Gmail messages and suggest priority replies:")
            emails.forEachIndexed { idx, mail ->
                appendLine("${idx + 1}. From: ${mail.from} | Subject: ${mail.subject} | Snippet: ${mail.snippet}")
            }
        }
        _agentMode.value = AgentMode.BRIEF
        _activeTab.value = AppTab.DUET
        sendDuetMessage(digest)
    }

    fun clearChatHistory(channelId: String? = _activeChatChannel.value) {
        val projectId = _selectedProjectId.value ?: return
        stopDuetGeneration(emitNotice = false)
        _pendingTaskApproval.value = null
        _lastStreamMetrics.value = null
        viewModelScope.launch {
            repository.clearChatHistory(projectId, channelId)
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Failed to clear chat")
                }
        }
    }

    fun saveSuggestedCode(title: String, language: String, code: String, successMessage: String) {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            repository.createSnippet(
                projectId = projectId,
                title = title,
                language = SnippetLanguage.fromLabel(language),
                code = code,
                description = "Nexora Nexi Duet",
            ).onSuccess {
                _events.tryEmit(successMessage)
            }.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: "Failed to save snippet")
            }
        }
    }

    // --- TASKS ---
    fun createTask(title: String, description: String, priority: TaskPriority, assignee: String) {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            repository.createTask(projectId, title, description, priority, assignee)
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Failed to create task")
                }
        }
    }

    fun updateTask(
        taskId: String,
        title: String,
        description: String,
        status: TaskStatus,
        priority: TaskPriority,
        assignee: String,
    ) {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            repository.updateTask(projectId, taskId, title, description, status, priority, assignee)
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Failed to update task")
                }
        }
    }

    fun cycleTaskStatus(task: ProjectTask) {
        val projectId = _selectedProjectId.value ?: return
        val nextStatus = TaskStatus.fromRaw(task.status).next()
        viewModelScope.launch {
            repository.updateTaskStatus(projectId, task.id, nextStatus)
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Failed to update status")
                }
        }
    }

    fun deleteTask(taskId: String) {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            repository.deleteTask(projectId, taskId)
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Failed to delete task")
                }
        }
    }

    fun generateTasksWithAi(goal: String, msgFormatter: (Int) -> String) {
        val projectId = _selectedProjectId.value ?: return
        val projectName = (projectsState.value as? DataState.Success)
            ?.data?.firstOrNull { it.id == projectId }?.name.orEmpty()
        viewModelScope.launch {
            _isGeneratingTasks.value = true
            try {
                val generated = aiService.generateTasks(
                    goal = goal.trim(),
                    projectName = projectName,
                    language = _language.value,
                )
                var created = 0
                generated.forEach { task ->
                    repository.createTask(
                        projectId = projectId,
                        title = task.title,
                        description = task.description,
                        priority = task.priority,
                        assignee = "Nexora Nexi AI",
                    ).onSuccess { created++ }
                }
                if (created > 0) {
                    _events.tryEmit(msgFormatter(created))
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Task generation timed out", e)
                _events.tryEmit("AI task generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Task generation failed", e)
                _events.tryEmit(e.localizedMessage ?: "Task generation failed.")
            } finally {
                _isGeneratingTasks.value = false
            }
        }
    }

    // --- CODE SNIPPETS ---
    fun createSnippet(title: String, language: SnippetLanguage, code: String, description: String) {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            repository.createSnippet(projectId, title, language, code, description)
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Failed to save snippet")
                }
        }
    }

    fun updateSnippet(
        snippetId: String,
        title: String,
        language: SnippetLanguage,
        code: String,
        description: String,
    ) {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            repository.updateSnippet(projectId, snippetId, title, language, code, description)
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Failed to update snippet")
                }
        }
    }

    fun deleteSnippet(snippetId: String) {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            repository.deleteSnippet(projectId, snippetId)
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Failed to delete snippet")
                }
        }
    }

    fun runCodeAiAction(snippet: CodeSnippet, action: String) {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            _codeAiState.value = AiStreamState.Thinking(AgentStep.THINKING)
            try {
                val result = aiService.streamCodeAction(
                    snippet = snippet,
                    action = action,
                    language = _language.value,
                    onDelta = { partial ->
                        _codeAiState.value = AiStreamState.Streaming(partial)
                    }
                )
                if (result.isNotBlank()) {
                    repository.saveSnippetAiReview(projectId, snippet.id, result)
                    _codeAiState.value = AiStreamState.Streaming(result)
                } else {
                    _codeAiState.value = AiStreamState.Error("Empty response from AI.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Code AI timed out", e)
                _codeAiState.value = AiStreamState.Error("Analysis timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Code AI failed", e)
                _codeAiState.value = AiStreamState.Error(e.localizedMessage ?: "Code analysis failed.")
            }
        }
    }

    // --- MEETINGS / VISIO ---
    fun createMeeting(title: String, onCreated: (String) -> Unit = {}) {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            repository.createMeeting(projectId, title)
                .onSuccess { id -> onCreated(id) }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Failed to create meeting")
                }
        }
    }

    fun saveMeetingNotes(meetingId: String, notes: String, successMsg: String) {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            repository.updateMeetingNotes(projectId, meetingId, notes)
                .onSuccess { _events.tryEmit(successMsg) }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Failed to save notes")
                }
        }
    }

    fun endMeeting(meetingId: String) {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            repository.endMeeting(projectId, meetingId)
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Failed to end meeting")
                }
        }
    }

    fun deleteMeeting(meetingId: String) {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            repository.deleteMeeting(projectId, meetingId)
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Failed to delete meeting")
                }
        }
    }

    fun summarizeMeetingAndExtractTasks(
        meeting: MeetingSession,
        notesOverride: String,
        msgFormatter: (Int) -> String,
    ) {
        val projectId = _selectedProjectId.value ?: return
        val content = notesOverride.trim().ifBlank { meeting.notes.trim() }
        if (content.isEmpty()) return
        viewModelScope.launch {
            _isSummarizingMeeting.value = true
            try {
                if (meeting.status == "ACTIVE") {
                    repository.updateMeetingNotes(projectId, meeting.id, content)
                }
                val digest = aiService.summarizeMeeting(
                    meetingTitle = meeting.title,
                    notes = content,
                    language = _language.value,
                )
                if (digest.summary.isNotBlank()) {
                    repository.saveMeetingSummary(projectId, meeting.id, digest.summary)
                }
                var created = 0
                digest.tasks.forEach { task ->
                    repository.createTask(
                        projectId = projectId,
                        title = task.title,
                        description = task.description,
                        priority = task.priority,
                        assignee = "Visio AI",
                    ).onSuccess { created++ }
                }
                _events.tryEmit(msgFormatter(created))
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Meeting summary timed out", e)
                _events.tryEmit("AI summary timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Meeting summary failed", e)
                _events.tryEmit(e.localizedMessage ?: "Meeting summary failed.")
            } finally {
                _isSummarizingMeeting.value = false
            }
        }
    }

    // --- SPEED PROFILE, MULTI-AGENTS & BACKGROUND MISSIONS ---
    fun setSpeedProfile(profile: SpeedProfile) {
        _speedProfile.value = profile
    }

    fun cycleSpeedProfile() {
        _speedProfile.value = when (_speedProfile.value) {
            SpeedProfile.FAST -> SpeedProfile.BALANCED
            SpeedProfile.BALANCED -> SpeedProfile.DEEP
            SpeedProfile.DEEP -> SpeedProfile.FAST
        }
    }

    fun generateHomeBriefing() {
        val projectId = _selectedProjectId.value ?: return
        val project = (projectsState.value as? DataState.Success)?.data?.firstOrNull { it.id == projectId } ?: return
        val tasks = (tasksState.value as? DataState.Success)?.data.orEmpty()
        val missions = (missionsState.value as? DataState.Success)?.data.orEmpty()
        val agents = (agentsState.value as? DataState.Success)?.data.orEmpty()
        val emails = _recentEmails.value
        val events = _upcomingEvents.value

        val snapshot = buildString {
            appendLine("Tasks (${tasks.size}):")
            tasks.take(8).forEach { appendLine("- [${it.status}] ${it.title} (${it.priority})") }
            appendLine("Missions (${missions.size}):")
            missions.take(6).forEach { appendLine("- [${it.status} ${it.progress}%] ${it.title} (${it.agentName})") }
            appendLine("Agents (${agents.size + 1}): Nexora Nexi + ${agents.joinToString(", ") { "${it.name}(${it.roleTitle})" }}")
            val crossSpace = _crossSpaceContext.value
            if (crossSpace.isNotBlank()) {
                appendLine("Other Workspaces:")
                appendLine(crossSpace.take(800))
            }
            if (emails.isNotEmpty()) {
                appendLine("Unread/Recent Emails (${emails.size}): ${emails.take(3).joinToString(" | ") { it.subject }}")
            }
            if (events.isNotEmpty()) {
                appendLine("Upcoming Events (${events.size}): ${events.take(3).joinToString(" | ") { "${it.summary} @ ${it.startText}" }}")
            }
        }

        briefingJob?.cancel()
        briefingJob = viewModelScope.launch {
            _homeBriefing.value = AiStreamState.Thinking(AgentStep.READING_CONTEXT)
            try {
                val final = aiService.streamHomeBriefing(
                    projectName = project.name,
                    language = _language.value,
                    snapshotContext = snapshot,
                    onDelta = { partial ->
                        if (partial.isNotBlank()) {
                            _homeBriefing.value = AiStreamState.Streaming(partial)
                        }
                    },
                )
                if (final.isNotBlank()) {
                    _homeBriefing.value = AiStreamState.Streaming(final.trim())
                } else {
                    _homeBriefing.value = AiStreamState.Idle
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Home briefing failed", e)
                _homeBriefing.value = AiStreamState.Error(ExternalLlmFallbackClient.sanitizeErrorSummary(e, _language.value))
            }
        }
    }

    fun dismissHomeBriefing() {
        briefingJob?.cancel()
        _homeBriefing.value = AiStreamState.Idle
    }

    fun toggleAutoSpawnAgents(enabled: Boolean) {
        _autoSpawnAgentsEnabled.value = enabled
        AgentPrefs.setAutoSpawnEnabled(appContext, enabled)
    }

    fun dismissRecentlySpawnedAgents() {
        _recentlySpawnedAgents.value = emptyList()
    }

    private suspend fun autoCreateSpawnedAgents(
        projectId: String,
        blueprints: List<com.example.data.AiSpawnedAgentBlueprint>,
    ) {
        val existingNames = (agentsState.value as? DataState.Success)
            ?.data.orEmpty()
            .map { it.name.trim().lowercase() }
            .toMutableSet()
        val createdAgents = mutableListOf<SubAgent>()

        blueprints.forEach { bp ->
            val key = bp.name.trim().lowercase()
            if (key in existingNames) return@forEach
            existingNames.add(key)
            repository.createAgent(
                projectId = projectId,
                name = bp.name,
                role = bp.role,
                roleTitle = bp.roleTitle,
                instructions = bp.instructions,
                accent = bp.accentKey,
            ).onSuccess { newAgentId ->
                createdAgents.add(
                    SubAgent(
                        id = newAgentId,
                        userId = currentUserId,
                        projectId = projectId,
                        name = bp.name,
                        role = bp.role.raw,
                        roleTitle = bp.roleTitle,
                        instructions = bp.instructions,
                        accentKey = bp.accentKey.key,
                        status = AgentStatus.IDLE.raw,
                    )
                )
                if (bp.suggestedMissionTitle.isNotBlank() && bp.suggestedMissionPrompt.isNotBlank()) {
                    repository.createMission(
                        projectId = projectId,
                        agentId = newAgentId,
                        agentName = bp.name,
                        title = bp.suggestedMissionTitle,
                        prompt = bp.suggestedMissionPrompt,
                        runInBackground = true,
                        speedProfile = _speedProfile.value,
                        initialLog = stringsFor(_language.value).missionQueued,
                    ).onSuccess { missionId ->
                        AgentWorkScheduler.enqueueMission(
                            context = appContext,
                            userId = currentUserId,
                            projectId = projectId,
                            missionId = missionId,
                            agentId = newAgentId,
                            agentName = bp.name,
                            agentRole = bp.role.raw,
                            agentInstructions = bp.instructions,
                            title = bp.suggestedMissionTitle,
                            prompt = bp.suggestedMissionPrompt,
                            languageCode = _language.value.code,
                            speedProfile = _speedProfile.value,
                        )
                    }
                }
            }
        }

        if (createdAgents.isNotEmpty()) {
            _recentlySpawnedAgents.value = createdAgents
            val namesSummary = createdAgents.joinToString(", ") { "${it.name} (${it.roleTitle})" }
            _events.tryEmit(stringsFor(_language.value).autoSpawnCreatedMsg(createdAgents.size, namesSummary))
        }
    }

    // --- DEV CLOUD PLATFORMS (GitHub, Supabase, Vercel, Cloudflare, Firebase) ---
    fun hydrateDevConnections(userEmail: String) {
        _devConnections.value = DevCloudService.loadInitialConnections(appContext, userEmail)
    }

    fun connectDevPlatform(platform: DevPlatform, token: String, secondary: String, userEmail: String = "") {
        viewModelScope.launch {
            _busyDevPlatform.value = platform
            DevCloudService.saveCredentials(appContext, platform, token, secondary)
            DevCloudService.refreshPlatform(appContext, platform, userEmail)
                .onSuccess { conn ->
                    _devConnections.value = _devConnections.value + (platform to conn)
                    _events.tryEmit(stringsFor(_language.value).appsDevSyncedMsg(platform.displayName))
                }
                .onFailure { e ->
                    // Keep saved state updated so user can see error clearly and adjust token
                    _devConnections.value = _devConnections.value + (platform to DevPlatformConnection(
                        platform = platform,
                        isConnected = false,
                        secondaryValue = secondary.trim(),
                        statusNote = e.localizedMessage?.take(120) ?: "Erreur de connexion",
                    ))
                    _events.tryEmit(e.localizedMessage ?: "Failed to connect ${platform.displayName}")
                }
            _busyDevPlatform.value = null
        }
    }

    fun refreshDevPlatform(platform: DevPlatform, userEmail: String = "") {
        viewModelScope.launch {
            _busyDevPlatform.value = platform
            DevCloudService.refreshPlatform(appContext, platform, userEmail)
                .onSuccess { conn ->
                    _devConnections.value = _devConnections.value + (platform to conn)
                    _events.tryEmit(stringsFor(_language.value).appsDevSyncedMsg(platform.displayName))
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Failed to sync ${platform.displayName}")
                }
            _busyDevPlatform.value = null
        }
    }

    fun disconnectDevPlatform(platform: DevPlatform) {
        if (platform == DevPlatform.FIREBASE) return
        DevCloudService.clearCredentials(appContext, platform)
        _devConnections.value = _devConnections.value + (platform to DevPlatformConnection(platform = platform))
        _events.tryEmit(stringsFor(_language.value).appsDevDisconnectedMsg(platform.displayName))
    }

    fun summarizeDevPlatformInChat(platform: DevPlatform) {
        val conn = _devConnections.value[platform] ?: return
        val digest = buildString {
            appendLine("Analyze my connected ${platform.displayName} workspace and suggest high-impact improvements or next tasks:")
            if (conn.statusNote.isNotBlank()) appendLine("Status: ${conn.statusNote}")
            if (conn.items.isNotEmpty()) {
                conn.items.forEach { item ->
                    appendLine("- ${item.title} [${item.badge}]: ${item.subtitle}")
                }
            }
        }
        _agentMode.value = AgentMode.CODE
        _activeTab.value = AppTab.DUET
        sendDuetMessage(digest)
    }

    fun createApprovedGitHubIssue(repoSlug: String, title: String, body: String) {
        viewModelScope.launch {
            _isWorkspaceBusy.value = true
            val fallbackRepo = _devConnections.value[DevPlatform.GITHUB]?.secondaryValue.orEmpty()
            val targetRepo = repoSlug.trim().ifBlank { fallbackRepo }
            DevCloudService.createGitHubIssue(appContext, targetRepo, title, body)
                .onSuccess { url ->
                    _pendingActionDraft.value = null
                    _events.tryEmit("${stringsFor(_language.value).appsIssueCreated} $url")
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Failed to create GitHub issue")
                }
            _isWorkspaceBusy.value = false
        }
    }

    fun toggleAutonomousWatch(enabled: Boolean) {
        val projectId = _selectedProjectId.value ?: return
        _isWatchEnabled.value = enabled
        AgentWorkScheduler.setAutonomousWatchEnabled(
            context = appContext,
            enabled = enabled,
            userId = currentUserId,
            projectId = projectId,
            languageCode = _language.value.code,
        )
    }

    fun openAgentCreatorFromHome() {
        _openCreateAgentInitially.value = true
        _activeTab.value = AppTab.AGENTS
    }

    fun clearOpenCreateAgent() {
        _openCreateAgentInitially.value = false
    }

    fun openMissionLauncherForAgent(agentId: String) {
        _preselectedMissionAgentId.value = agentId
        _activeTab.value = AppTab.ACTIVITY
    }

    fun clearPreselectedMissionAgent() {
        _preselectedMissionAgentId.value = null
    }

    fun chatWithSubAgent(agent: SubAgent) {
        stopDuetGeneration(emitNotice = false)
        _duetAiState.value = AiStreamState.Idle
        _pendingTaskApproval.value = null
        _lastStreamMetrics.value = null
        _agentMode.value = when (AgentRole.fromRaw(agent.role)) {
            AgentRole.CODE -> AgentMode.CODE
            AgentRole.PLANNER -> AgentMode.PLAN
            AgentRole.WRITER, AgentRole.SOCIAL -> AgentMode.BRIEF
            else -> AgentMode.DUET
        }
        _activeChatChannel.value = agentChannelId(agent.id)
        _activeTab.value = AppTab.DUET
    }

    fun createAgent(
        name: String,
        role: AgentRole,
        roleTitle: String,
        instructions: String,
        accent: AgentAccentKey,
    ) {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            repository.createAgent(projectId, name, role, roleTitle, instructions, accent)
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Failed to create agent")
                }
        }
    }

    fun updateAgent(
        agentId: String,
        name: String,
        role: AgentRole,
        roleTitle: String,
        instructions: String,
        accent: AgentAccentKey,
    ) {
        val projectId = _selectedProjectId.value ?: return
        viewModelScope.launch {
            repository.updateAgent(projectId, agentId, name, role, roleTitle, instructions, accent)
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Failed to update agent")
                }
        }
    }

    fun toggleAgentPause(agent: SubAgent) {
        val projectId = _selectedProjectId.value ?: return
        val next = if (AgentStatus.fromRaw(agent.status) == AgentStatus.PAUSED) AgentStatus.IDLE else AgentStatus.PAUSED
        viewModelScope.launch {
            repository.updateAgentStatus(projectId, agent.id, next, "")
        }
    }

    fun deleteAgent(agentId: String) {
        val projectId = _selectedProjectId.value ?: return
        if (_activeChatChannel.value == agentChannelId(agentId)) {
            _activeChatChannel.value = CHAT_CHANNEL_MAIN
        }
        viewModelScope.launch {
            repository.deleteAgent(projectId, agentId)
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Failed to delete agent")
                }
        }
    }

    fun spawnTeamWithAi(goal: String, autoSwitchToAgents: Boolean = false) {
        val projectId = _selectedProjectId.value ?: return
        val existing = (agentsState.value as? DataState.Success)?.data.orEmpty().map { it.name }
        if (autoSwitchToAgents) _activeTab.value = AppTab.AGENTS
        viewModelScope.launch {
            _isSpawningAgents.value = true
            try {
                val blueprints = aiService.spawnAgentTeam(
                    goal = goal.trim(),
                    existingAgentNames = existing,
                    language = _language.value,
                )
                var created = 0
                blueprints.forEach { bp ->
                    repository.createAgent(
                        projectId = projectId,
                        name = bp.name,
                        role = bp.role,
                        roleTitle = bp.roleTitle,
                        instructions = bp.instructions,
                        accent = bp.accentKey,
                    ).onSuccess { agentId ->
                        created++
                        if (bp.suggestedMissionTitle.isNotBlank() && bp.suggestedMissionPrompt.isNotBlank()) {
                            repository.createMission(
                                projectId = projectId,
                                agentId = agentId,
                                agentName = bp.name,
                                title = bp.suggestedMissionTitle,
                                prompt = bp.suggestedMissionPrompt,
                                runInBackground = true,
                                speedProfile = _speedProfile.value,
                                initialLog = stringsFor(_language.value).missionQueued,
                            ).onSuccess { missionId ->
                                AgentWorkScheduler.enqueueMission(
                                    context = appContext,
                                    userId = currentUserId,
                                    projectId = projectId,
                                    missionId = missionId,
                                    agentId = agentId,
                                    agentName = bp.name,
                                    agentRole = bp.role.raw,
                                    agentInstructions = bp.instructions,
                                    title = bp.suggestedMissionTitle,
                                    prompt = bp.suggestedMissionPrompt,
                                    languageCode = _language.value.code,
                                    speedProfile = _speedProfile.value,
                                )
                            }
                        }
                    }
                }
                if (created > 0) {
                    _events.tryEmit(stringsFor(_language.value).agentsSpawnedMsg(created))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Spawn team failed", e)
                _events.tryEmit(ExternalLlmFallbackClient.sanitizeErrorSummary(e, _language.value))
            } finally {
                _isSpawningAgents.value = false
            }
        }
    }

    fun launchMission(
        title: String,
        prompt: String,
        agentId: String,
        agentName: String,
        runInBackground: Boolean,
        speedProfile: SpeedProfile,
        switchToActivity: Boolean = true,
        durationMode: MissionDurationMode = MissionDurationMode.STANDARD,
        targetHours: Int = durationMode.defaultHours,
    ) {
        val projectId = _selectedProjectId.value ?: return
        val agents = (agentsState.value as? DataState.Success)?.data.orEmpty()
        val matchedAgent = agents.firstOrNull { it.id == agentId }
        val finalName = matchedAgent?.name ?: agentName.ifBlank { "Nexora Nexi" }
        val finalRole = matchedAgent?.role ?: "CUSTOM"
        val finalInstructions = matchedAgent?.instructions.orEmpty()
        val finalAccent = matchedAgent?.accentKey ?: "cyan"
        val effectiveHours = if (durationMode == MissionDurationMode.STANDARD) 0 else targetHours.coerceIn(1, 24)
        val totalCycles = when (durationMode) {
            MissionDurationMode.STANDARD -> 1
            MissionDurationMode.MULTI_HOURS -> (effectiveHours * 2).coerceIn(3, 6)
            MissionDurationMode.OVERNIGHT -> effectiveHours.coerceIn(5, 10)
        }
        val effectiveBg = runInBackground || durationMode != MissionDurationMode.STANDARD
        if (switchToActivity) _activeTab.value = AppTab.ACTIVITY

        viewModelScope.launch {
            val s = stringsFor(_language.value)
            val initLog = s.missionQueued
            val nowMs = System.currentTimeMillis()
            repository.createMission(
                projectId = projectId,
                agentId = agentId,
                agentName = finalName,
                title = title,
                prompt = prompt,
                runInBackground = effectiveBg,
                speedProfile = speedProfile,
                initialLog = initLog,
                durationMode = durationMode,
                targetHours = effectiveHours,
                totalCycles = totalCycles,
                startedAtMs = nowMs,
            ).onSuccess { missionId ->
                val targetChannel = if (agentId.isNotBlank()) agentChannelId(agentId) else CHAT_CHANNEL_MAIN
                val queuedReport = when (_language.value) {
                    AppLanguage.FR -> "📌 **Rapport · Mission planifiée**\n**$title** (${if (totalCycles > 1) "$totalCycles cycles · ~${effectiveHours}h" else "Exécution directe"}). Je vous enverrai un compte rendu à chaque étape."
                    AppLanguage.ES -> "📌 **Informe · Misión programada**\n**$title** (${if (totalCycles > 1) "$totalCycles ciclos · ~${effectiveHours}h" else "Ejecución directa"}). Enviaré un informe en cada etapa."
                    AppLanguage.EN -> "📌 **Report · Mission Queued**\n**$title** (${if (totalCycles > 1) "$totalCycles cycles · ~${effectiveHours}h" else "Single-pass"}). I will post progress reports as work advances."
                }
                repository.addChatMessage(
                    projectId = projectId,
                    role = "model",
                    content = queuedReport,
                    channelId = targetChannel,
                    senderAgentId = agentId,
                    senderAgentName = finalName,
                    senderAccentKey = finalAccent,
                )
                if (effectiveBg) {
                    AgentWorkScheduler.enqueueMission(
                        context = appContext,
                        userId = currentUserId,
                        projectId = projectId,
                        missionId = missionId,
                        agentId = agentId,
                        agentName = finalName,
                        agentRole = finalRole,
                        agentInstructions = finalInstructions,
                        title = title,
                        prompt = prompt,
                        languageCode = _language.value.code,
                        speedProfile = speedProfile,
                        durationMode = durationMode,
                        targetHours = effectiveHours,
                        totalCycles = totalCycles,
                    )
                    if (durationMode != MissionDurationMode.STANDARD) {
                        _events.tryEmit(s.missionOvernightStartedMsg(effectiveHours))
                    } else {
                        _events.tryEmit(s.missionDispatchedMsg)
                    }
                }
            }.onFailure { e ->
                _events.tryEmit(ExternalLlmFallbackClient.sanitizeErrorSummary(e, _language.value))
            }
        }
    }

    fun runMissionInBackground(mission: AgentMission) {
        val projectId = _selectedProjectId.value ?: return
        val agents = (agentsState.value as? DataState.Success)?.data.orEmpty()
        val matched = agents.firstOrNull { it.id == mission.agentId }
        val durationMode = MissionDurationMode.fromRaw(mission.durationMode)
        val totalCycles = mission.totalCycles.coerceIn(1, 12)
        AgentWorkScheduler.enqueueMission(
            context = appContext,
            userId = currentUserId,
            projectId = projectId,
            missionId = mission.id,
            agentId = mission.agentId,
            agentName = mission.agentName,
            agentRole = matched?.role ?: "CUSTOM",
            agentInstructions = matched?.instructions.orEmpty(),
            title = mission.title,
            prompt = mission.prompt,
            languageCode = _language.value.code,
            speedProfile = SpeedProfile.fromRaw(mission.speedProfile),
            durationMode = durationMode,
            targetHours = mission.targetHours,
            totalCycles = totalCycles,
        )
        _events.tryEmit(stringsFor(_language.value).missionDispatchedMsg)
    }

    fun advanceMissionCycleNow(mission: AgentMission) {
        runMissionInBackground(mission)
    }

    fun pauseMission(mission: AgentMission) {
        val projectId = _selectedProjectId.value ?: return
        AgentWorkScheduler.cancelMissionWork(appContext, mission.id)
        viewModelScope.launch {
            repository.updateMissionState(
                projectId = projectId,
                missionId = mission.id,
                status = MissionStatus.PAUSED,
                progress = mission.progress,
                currentStep = stringsFor(_language.value).missionPaused,
                logs = mission.logs,
            )
            if (mission.agentId.isNotBlank()) {
                repository.updateAgentStatus(projectId, mission.agentId, AgentStatus.IDLE, "")
            }
        }
    }

    fun deleteMission(missionId: String) {
        val projectId = _selectedProjectId.value ?: return
        AgentWorkScheduler.cancelMissionWork(appContext, missionId)
        viewModelScope.launch {
            repository.deleteMission(projectId, missionId)
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Failed to delete mission")
                }
        }
    }

    fun extractTasksFromMission(mission: AgentMission) {
        if (mission.result.isBlank()) return
        _activeTab.value = AppTab.DUET
        requestTaskApproval("${mission.title}\n\n${mission.result}")
    }

    fun saveMissionCode(mission: AgentMission, successMessage: String) {
        val extracted = aiService.extractFirstCodeBlock(mission.result, mission.title) ?: return
        saveSuggestedCode(extracted.title, extracted.language, extracted.code, successMessage)
    }

    fun discussMissionWithAgent(mission: AgentMission) {
        val agents = (agentsState.value as? DataState.Success)?.data.orEmpty()
        val matched = agents.firstOrNull { it.id == mission.agentId }
        val targetChannel = if (matched != null) agentChannelId(matched.id) else CHAT_CHANNEL_MAIN
        selectChatChannel(targetChannel)
        _activeTab.value = AppTab.DUET
        val prompt = when (_language.value) {
            AppLanguage.FR -> "Suite à ta mission « ${mission.title} », résume la meilleure action immédiate."
            AppLanguage.ES -> "Sobre tu misión « ${mission.title} », dime el mejor paso inmediato."
            AppLanguage.EN -> "Based on your mission \"${mission.title}\", what is the sharpest immediate next step?"
        }
        sendDuetMessage("$prompt\n\nContexte:\n${mission.result.take(900)}")
    }

    // --- MEDIA STUDIO (AI IMAGES & MP4 VIDEO REELS) ---
    fun generateMediaAsset(
        type: MediaAssetType,
        title: String,
        prompt: String,
        aspectRatio: MediaAspectRatio,
        agentId: String,
        referenceUri: String? = null,
        attachToPendingDraft: Boolean = false,
        publishTarget: ExternalActionTarget? = null,
        publishCaption: String = "",
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return
        val agents = (agentsState.value as? DataState.Success)?.data.orEmpty()
        val matched = agents.firstOrNull { it.id == agentId }
        val agentName = matched?.name ?: "Nexora Nexi"
        val agentRoleContext = if (matched != null) {
            listOf(matched.roleTitle, matched.instructions.take(180)).filter { it.isNotBlank() }.joinToString(" - ")
        } else ""

        mediaJob?.cancel()
        mediaJob = viewModelScope.launch {
            val s = stringsFor(_language.value)
            _mediaCreationState.value = MediaCreationState.Generating(
                stepText = if (type == MediaAssetType.VIDEO) s.mediaGeneratingVideo else s.mediaGeneratingImage,
                progress = 0.08f,
            )
            try {
                val refBitmap = if (!referenceUri.isNullOrBlank()) {
                    ShareUtils.decodeSampledBitmap(appContext, referenceUri, 1024)
                } else null

                val created = if (type == MediaAssetType.VIDEO) {
                    _mediaCreationState.value = MediaCreationState.Generating("Storyboard IA…", 0.12f)
                    val scenes = aiService.generateVideoStoryboardScenes(
                        topicPrompt = cleanPrompt,
                        agentName = agentName,
                        agentRole = agentRoleContext,
                        language = _language.value,
                    )
                    MediaCreatorEngine.generateVideoReelAsset(
                        context = appContext,
                        title = title,
                        prompt = cleanPrompt,
                        scenes = scenes,
                        aspectRatio = aspectRatio,
                        agentName = agentName,
                        agentRoleContext = agentRoleContext,
                        referenceBitmap = refBitmap,
                        onProgress = { label, frac ->
                            _mediaCreationState.value = MediaCreationState.Generating(label, frac)
                        },
                    )
                } else {
                    MediaCreatorEngine.generateImageAsset(
                        context = appContext,
                        title = title,
                        prompt = cleanPrompt,
                        aspectRatio = aspectRatio,
                        agentName = agentName,
                        agentRoleContext = agentRoleContext,
                        referenceBitmap = refBitmap,
                        onProgress = { label, frac ->
                            _mediaCreationState.value = MediaCreationState.Generating(label, frac)
                        },
                    )
                }

                _mediaAssets.value = MediaCreatorEngine.loadAssets(appContext)
                _lastCreatedMedia.value = created
                _mediaCreationState.value = MediaCreationState.Idle
                if (attachToPendingDraft) {
                    _pendingActionDraft.value = _pendingActionDraft.value?.copy(
                        attachmentUri = created.filePath,
                        attachmentMime = created.mimeType,
                        attachmentLabel = created.title,
                    )
                } else if (publishTarget != null) {
                    val cleanCaption = publishCaption.trim()
                    if (cleanCaption.isNotEmpty()) {
                        _activeTab.value = AppTab.DUET
                        _pendingActionDraft.value = PendingActionDraft(
                            target = publishTarget,
                            subject = created.title,
                            body = cleanCaption,
                            attachmentUri = created.filePath,
                            attachmentMime = created.mimeType,
                            attachmentLabel = created.title,
                        )
                    } else {
                        draftExternalActionWithMedia(created, publishTarget)
                    }
                }
                _events.tryEmit("${s.mediaReadyBanner}: ${created.title}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Media generation failed", e)
                val msg = e.localizedMessage ?: "Media creation failed."
                _mediaCreationState.value = MediaCreationState.Error(msg)
                _events.tryEmit(msg)
            }
        }
    }

    fun deleteMediaAsset(assetId: String) {
        _mediaAssets.value = MediaCreatorEngine.deleteAsset(appContext, assetId)
        if (_lastCreatedMedia.value?.id == assetId) {
            _lastCreatedMedia.value = null
        }
    }

    fun dismissMediaCreationError() {
        if (_mediaCreationState.value is MediaCreationState.Error) {
            _mediaCreationState.value = MediaCreationState.Idle
        }
    }

    fun dismissLastCreatedMediaBanner() {
        _lastCreatedMedia.value = null
    }

    fun attachUriToPendingDraft(uriString: String?, mime: String?, label: String) {
        val current = _pendingActionDraft.value ?: return
        _pendingActionDraft.value = current.copy(
            attachmentUri = uriString,
            attachmentMime = mime,
            attachmentLabel = label,
        )
    }

    fun draftExternalActionWithMedia(asset: GeneratedMediaAsset, target: ExternalActionTarget) {
        val projectId = _selectedProjectId.value
        val projectName = (projectsState.value as? DataState.Success)
            ?.data?.firstOrNull { it.id == projectId }?.name.orEmpty()
        _activeTab.value = AppTab.DUET
        viewModelScope.launch {
            _pendingActionDraft.value = PendingActionDraft(
                target = target,
                isLoading = true,
                attachmentUri = asset.filePath,
                attachmentMime = asset.mimeType,
                attachmentLabel = asset.title,
            )
            try {
                val baseDraft = aiService.draftExternalAction(
                    sourceContent = "Write a compelling post/caption for this ${asset.type.raw.lowercase()}: ${asset.title}. Concept: ${asset.prompt}",
                    target = target,
                    language = _language.value,
                    projectName = projectName,
                )
                _pendingActionDraft.value = baseDraft.copy(
                    attachmentUri = asset.filePath,
                    attachmentMime = asset.mimeType,
                    attachmentLabel = asset.title,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Draft media action failed", e)
                _pendingActionDraft.value = PendingActionDraft(
                    target = target,
                    subject = asset.title,
                    body = asset.prompt,
                    attachmentUri = asset.filePath,
                    attachmentMime = asset.mimeType,
                    attachmentLabel = asset.title,
                )
            }
        }
    }

    // --- WEBHOOK AUTOMATION (n8n / Make / Zapier) ---
    fun saveWebhookConfig(url: String, secret: String, label: String) {
        WebhookService.saveConfig(appContext, url, secret, label)
            .onSuccess { cfg ->
                _webhookConfig.value = cfg
                _events.tryEmit(stringsFor(_language.value).webhookSavedMsg)
            }
            .onFailure {
                _events.tryEmit(stringsFor(_language.value).webhookUrlError)
            }
    }

    fun clearWebhookConfig() {
        WebhookService.clearConfig(appContext)
        _webhookConfig.value = WebhookConfig()
    }

    fun testWebhookConnection() {
        viewModelScope.launch {
            _isWebhookBusy.value = true
            WebhookService.triggerWebhookPost(
                context = appContext,
                targetName = "test",
                subject = "Nexora Nexi Webhook Ping",
                body = "Automation connection verified from Nexora Nexi.",
                agentName = "Nexora Nexi",
            ).onSuccess { status ->
                _events.tryEmit(stringsFor(_language.value).webhookSentMsg(status))
            }.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: stringsFor(_language.value).webhookUrlError)
            }
            _isWebhookBusy.value = false
        }
    }

    fun sendApprovedWebhook(
        subject: String,
        body: String,
        attachmentUri: String?,
        attachmentMime: String?,
    ) {
        viewModelScope.launch {
            _isWorkspaceBusy.value = true
            WebhookService.triggerWebhookPost(
                context = appContext,
                targetName = "webhook",
                subject = subject,
                body = body,
                agentName = "Nexora Nexi",
                mediaUriString = attachmentUri,
                mediaMime = attachmentMime,
            ).onSuccess { status ->
                _pendingActionDraft.value = null
                _events.tryEmit(stringsFor(_language.value).webhookSentMsg(status))
            }.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: stringsFor(_language.value).webhookUrlError)
            }
            _isWorkspaceBusy.value = false
        }
    }

    // --- BUFFER MULTI-CHANNEL SCHEDULER ---
    fun connectBuffer(token: String) {
        viewModelScope.launch {
            _isBufferBusy.value = true
            BufferService.connectAndSyncChannels(appContext, token)
                .onSuccess { cfg ->
                    _bufferConfig.value = cfg
                    _events.tryEmit(stringsFor(_language.value).bufferSavedMsg)
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Buffer error")
                }
            _isBufferBusy.value = false
        }
    }

    fun refreshBufferChannels() {
        viewModelScope.launch {
            _isBufferBusy.value = true
            BufferService.refreshChannels(appContext)
                .onSuccess { cfg ->
                    _bufferConfig.value = cfg
                    _events.tryEmit(stringsFor(_language.value).bufferSavedMsg)
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "Buffer error")
                }
            _isBufferBusy.value = false
        }
    }

    fun disconnectBuffer() {
        BufferService.disconnect(appContext)
        _bufferConfig.value = BufferConfig()
    }

    fun sendApprovedBuffer(channelIds: List<String>, text: String, shareNow: Boolean) {
        viewModelScope.launch {
            _isWorkspaceBusy.value = true
            BufferService.publishToBuffer(
                context = appContext,
                channelIds = channelIds,
                text = text,
                shareNow = shareNow,
            ).onSuccess { count ->
                _pendingActionDraft.value = null
                _events.tryEmit(stringsFor(_language.value).bufferScheduledMsg(count))
            }.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: "Buffer error")
            }
            _isWorkspaceBusy.value = false
        }
    }

    // --- APP UPDATES & NOTIFICATIONS ---
    fun setUpdateNotificationsEnabled(enabled: Boolean) {
        AppUpdateService.setUpdateNotificationsEnabled(appContext, enabled)
        _updateNotificationsEnabled.value = enabled
        if (enabled) {
            checkForUpdates(manual = false)
        }
    }

    fun saveUpdateRepoSlug(slug: String) {
        AppUpdateService.setConfiguredRepo(appContext, slug)
        _configuredUpdateRepo.value = AppUpdateService.getConfiguredRepo(appContext)
        _updateStatusMessage.value = null
    }

    fun checkForUpdates(manual: Boolean) {
        if (_isCheckingUpdates.value) return
        viewModelScope.launch {
            _isCheckingUpdates.value = true
            if (manual) _updateStatusMessage.value = null
            val outcome = AppUpdateService.checkForLatestRelease(
                context = appContext,
                ignoreSkipped = manual,
            )
            val strings = stringsFor(_language.value)
            when (outcome) {
                is UpdateCheckOutcome.Available -> {
                    _availableUpdate.value = outcome.release
                    _updateStatusMessage.value = strings.updateNewVersionLabel(outcome.release.tagName)
                    if (manual || _updateNotificationsEnabled.value) {
                        _showUpdateDialog.value = true
                    }
                    if (_updateNotificationsEnabled.value &&
                        (manual || AppUpdateService.getLastNotifiedVersion(appContext) != outcome.release.versionName)
                    ) {
                        AppUpdateService.setLastNotifiedVersion(appContext, outcome.release.versionName)
                        AgentNotificationHelper.showAppUpdateAvailable(
                            context = appContext,
                            title = strings.updateAvailableTitle,
                            body = "${strings.updateNewVersionLabel(outcome.release.tagName)} · ${strings.updateChoicePrompt}",
                        )
                    }
                }
                UpdateCheckOutcome.UpToDate -> {
                    _availableUpdate.value = null
                    if (manual) {
                        _updateStatusMessage.value = strings.settingsUpToDateMsg
                        _events.tryEmit(strings.settingsUpToDateMsg)
                    }
                }
                UpdateCheckOutcome.RepoNotConfigured -> {
                    if (manual) {
                        _updateStatusMessage.value = strings.settingsUpdateRepoNotSet
                    }
                }
                is UpdateCheckOutcome.Error -> {
                    if (manual) {
                        _updateStatusMessage.value = strings.settingsUpdateErrorMsg
                        _events.tryEmit(strings.settingsUpdateErrorMsg)
                    }
                }
            }
            _isCheckingUpdates.value = false
        }
    }

    fun openUpdateDialogIfAvailable() {
        if (_availableUpdate.value != null) {
            _showUpdateDialog.value = true
        } else {
            checkForUpdates(manual = true)
        }
    }

    fun dismissUpdateDialog() {
        _showUpdateDialog.value = false
    }

    fun skipAvailableUpdate() {
        val version = _availableUpdate.value?.versionName
        if (!version.isNullOrBlank()) {
            AppUpdateService.setSkippedVersion(appContext, version)
        }
        _showUpdateDialog.value = false
        _availableUpdate.value = null
    }

    private companion object {
        const val TAG = "SyncMuseVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
