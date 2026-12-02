package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AgentFlowDatabase
import com.example.data.local.ExecutionLogEntity
import com.example.data.local.WebhookEndpointEntity
import com.example.data.local.WebhookPlatform
import com.example.data.network.AutomationExecutionResponse
import com.example.data.preferences.RunnerSettings
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.AgentFlowRepository
import com.example.util.LanguageManager
import com.example.util.isValidHttpUrl
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ExecutionUiState {
    data object Idle : ExecutionUiState
    data class Running(val elapsedSeconds: Double) : ExecutionUiState
    data class Completed(val response: AutomationExecutionResponse) : ExecutionUiState
    data class ValidationError(val messageResId: Int) : ExecutionUiState
}

data class ConsoleDraftState(
    val taskText: String = "",
    val targetText: String = "https://example.com",
    val selectedLanguageTag: String = LanguageManager.currentLanguageTag(),
    val showPayloadPreview: Boolean = false,
    val executionState: ExecutionUiState = ExecutionUiState.Idle,
)

data class AgentFlowMainUiState(
    val draft: ConsoleDraftState = ConsoleDraftState(),
    val endpoints: List<WebhookEndpointEntity> = emptyList(),
    val activeEndpoint: WebhookEndpointEntity? = null,
    val settings: RunnerSettings = RunnerSettings(),
    val logs: List<ExecutionLogEntity> = emptyList(),
    val searchQuery: String = "",
) {
    val filteredLogs: List<ExecutionLogEntity>
        get() {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) return logs
            return logs.filter { log ->
                log.task.lowercase().contains(q) ||
                    log.targetUrl.lowercase().contains(q) ||
                    log.endpointName.lowercase().contains(q) ||
                    log.responseBody.lowercase().contains(q)
            }
        }
}

class AgentFlowViewModel(
    private val repository: AgentFlowRepository,
) : ViewModel() {

    private val _draft = MutableStateFlow(ConsoleDraftState())
    private val _searchQuery = MutableStateFlow("")
    private var timerJob: Job? = null

    val uiState: StateFlow<AgentFlowMainUiState> = combine(
        _draft,
        repository.endpoints,
        repository.activeEndpoint,
        repository.runnerSettings,
        repository.executionLogs,
        _searchQuery,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        AgentFlowMainUiState(
            draft = values[0] as ConsoleDraftState,
            endpoints = values[1] as List<WebhookEndpointEntity>,
            activeEndpoint = values[2] as WebhookEndpointEntity?,
            settings = values[3] as RunnerSettings,
            logs = values[4] as List<ExecutionLogEntity>,
            searchQuery = values[5] as String,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AgentFlowMainUiState(),
    )

    private val _selectedLogForDetail = MutableStateFlow<ExecutionLogEntity?>(null)
    val selectedLogForDetail: StateFlow<ExecutionLogEntity?> = _selectedLogForDetail.asStateFlow()

    fun onTaskChanged(value: String) {
        _draft.update { current ->
            val clearedError = if (current.executionState is ExecutionUiState.ValidationError) {
                ExecutionUiState.Idle
            } else {
                current.executionState
            }
            current.copy(taskText = value, executionState = clearedError)
        }
    }

    fun onTargetChanged(value: String) {
        _draft.update { it.copy(targetText = value) }
    }

    fun togglePayloadPreview() {
        _draft.update { it.copy(showPayloadPreview = !it.showPayloadPreview) }
    }

    fun selectLanguage(languageTag: String) {
        _draft.update { it.copy(selectedLanguageTag = languageTag) }
        LanguageManager.applyLanguage(languageTag)
    }

    fun syncCurrentLanguageTag() {
        val current = LanguageManager.currentLanguageTag()
        _draft.update { it.copy(selectedLanguageTag = current) }
    }

    fun previewPayloadJson(): String {
        val state = uiState.value
        return repository.previewPayloadJson(
            userId = state.settings.userId,
            task = state.draft.taskText.trim(),
            targetUrlOrApp = state.draft.targetText.trim(),
            languageTag = state.draft.selectedLanguageTag,
        )
    }

    fun runAutomation(emptyTaskErrRes: Int, noWebhookErrRes: Int) {
        val state = uiState.value
        val task = state.draft.taskText.trim()
        val target = state.draft.targetText.trim()
        val endpoint = state.activeEndpoint

        if (task.isEmpty()) {
            _draft.update { it.copy(executionState = ExecutionUiState.ValidationError(emptyTaskErrRes)) }
            return
        }
        if (endpoint == null || !isValidHttpUrl(endpoint.url)) {
            _draft.update { it.copy(executionState = ExecutionUiState.ValidationError(noWebhookErrRes)) }
            return
        }

        timerJob?.cancel()
        _draft.update { it.copy(executionState = ExecutionUiState.Running(0.0)) }

        timerJob = viewModelScope.launch {
            var tenths = 0
            while (true) {
                delay(100L)
                tenths += 1
                _draft.update { current ->
                    if (current.executionState is ExecutionUiState.Running) {
                        current.copy(executionState = ExecutionUiState.Running(tenths / 10.0))
                    } else {
                        current
                    }
                }
            }
        }

        viewModelScope.launch {
            val response = repository.executeAndLog(
                endpoint = endpoint,
                userId = state.settings.userId,
                task = task,
                targetUrlOrApp = target,
                languageTag = state.draft.selectedLanguageTag,
                timeoutSeconds = state.settings.timeoutSeconds,
            )
            timerJob?.cancel()
            _draft.update { it.copy(executionState = ExecutionUiState.Completed(response)) }
        }
    }

    fun saveQuickWebhook(url: String, defaultName: String = "Primary Webhook") {
        val trimmed = url.trim()
        if (!isValidHttpUrl(trimmed)) return
        viewModelScope.launch {
            repository.saveEndpoint(
                endpoint = WebhookEndpointEntity(
                    name = defaultName,
                    platform = inferPlatform(trimmed).name,
                    url = trimmed,
                    isActive = true,
                ),
                makeActive = true,
            )
            _draft.update { current ->
                if (current.executionState is ExecutionUiState.ValidationError) {
                    current.copy(executionState = ExecutionUiState.Idle)
                } else {
                    current
                }
            }
        }
    }

    fun saveEndpoint(
        id: Long,
        name: String,
        platform: WebhookPlatform,
        url: String,
        authHeaderName: String,
        authHeaderValue: String,
        makeActive: Boolean,
    ) {
        viewModelScope.launch {
            repository.saveEndpoint(
                endpoint = WebhookEndpointEntity(
                    id = id,
                    name = name.trim().ifBlank { "${platform.displayName} Webhook" },
                    platform = platform.name,
                    url = url.trim(),
                    authHeaderName = authHeaderName.trim(),
                    authHeaderValue = authHeaderValue.trim(),
                    isActive = makeActive,
                ),
                makeActive = makeActive,
            )
        }
    }

    fun activateEndpoint(id: Long) {
        viewModelScope.launch {
            repository.activateEndpoint(id)
        }
    }

    fun deleteEndpoint(id: Long) {
        viewModelScope.launch {
            repository.deleteEndpoint(id)
        }
    }

    fun updateRunnerSettings(userId: String, timeoutSeconds: Int, prettyJson: Boolean) {
        viewModelScope.launch {
            repository.updateRunnerSettings(userId, timeoutSeconds, prettyJson)
        }
    }

    fun togglePrettyJson() {
        val next = !uiState.value.settings.prettyJson
        viewModelScope.launch {
            repository.setPrettyJson(next)
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun inspectLog(log: ExecutionLogEntity?) {
        _selectedLogForDetail.value = log
    }

    fun loadLogIntoConsole(log: ExecutionLogEntity) {
        _draft.update {
            it.copy(
                taskText = log.task,
                targetText = log.targetUrl,
                executionState = ExecutionUiState.Idle,
            )
        }
        _selectedLogForDetail.value = null
    }

    fun deleteLog(id: Long) {
        viewModelScope.launch {
            repository.deleteLog(id)
            if (_selectedLogForDetail.value?.id == id) {
                _selectedLogForDetail.value = null
            }
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            repository.clearAllLogs()
            _selectedLogForDetail.value = null
        }
    }

    private fun inferPlatform(url: String): WebhookPlatform {
        val lower = url.lowercase()
        return when {
            "n8n" in lower -> WebhookPlatform.N8N
            "dify" in lower -> WebhookPlatform.DIFY
            "make.com" in lower || "integromat" in lower -> WebhookPlatform.MAKE
            "fastapi" in lower || ":8000" in lower -> WebhookPlatform.FASTAPI
            else -> WebhookPlatform.CUSTOM
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = AgentFlowDatabase.getInstance(context.applicationContext)
            val prefs = UserPreferencesRepository(context.applicationContext)
            val repo = AgentFlowRepository(db.agentFlowDao(), prefs)
            return AgentFlowViewModel(repo) as T
        }
    }
}
