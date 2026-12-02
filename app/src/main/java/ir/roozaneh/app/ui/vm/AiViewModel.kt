package ir.roozaneh.app.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.data.ai.AiClient
import ir.roozaneh.app.data.ai.PlannedAction
import ir.roozaneh.app.data.ai.PlanEnvelope
import ir.roozaneh.app.data.local.AiLogEntity
import ir.roozaneh.app.data.local.AiModelEntity
import ir.roozaneh.app.data.local.AiProviderEntity
import ir.roozaneh.app.data.local.AiUsageRow
import ir.roozaneh.app.data.local.HabitEntity
import ir.roozaneh.app.data.local.ProjectEntity
import ir.roozaneh.app.data.local.TaskEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class AiFormState(
    val id: Long = 0,
    val kind: String = "OPENAI",
    val name: String = "OpenAI",
    val baseUrl: String = "https://api.openai.com/v1",
    val models: String = "gpt-4o-mini",
    val apiKey: String = "",
    val hasStoredKey: Boolean = false,
    val testing: Boolean = false
)

data class AiUiState(
    val form: AiFormState = AiFormState(),
    val testing: Boolean = false,
    val testResult: String? = null,
    val planning: Boolean = false,
    val plan: PlanEnvelope? = null,
    val planError: String? = null,
    val pendingPrompt: String = "",
    val applying: Boolean = false,
    val applyingResult: String? = null,
    val models: List<AiModelEntity> = emptyList(),
    val defaultModelId: Long? = null,
    val defaultProviderId: Long? = null,
    val askAnswer: String? = null,
    val asking: Boolean = false
)

class AiViewModel(private val container: AppContainer) : ViewModel() {

    val providers: StateFlow<List<AiProviderEntity>> = container.ai.providers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val logs: StateFlow<List<AiLogEntity>> = container.ai.logs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val usage: StateFlow<List<AiUsageRow>> = container.ai.usage()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _state = MutableStateFlow(AiUiState())
    val state: StateFlow<AiUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = container.settings.settings
            settings.collect { s ->
                _state.update {
                    it.copy(
                        defaultModelId = s.defaultModelId,
                        defaultProviderId = s.defaultProviderId
                    )
                }
            }
        }
        viewModelScope.launch {
            refreshModels()
        }
    }

    fun presets(): List<ir.roozaneh.app.data.ai.ProviderPreset> = AiClient.PRESETS

    fun selectPreset(kind: String) {
        val preset = AiClient.PRESETS.firstOrNull { it.kind == kind } ?: return
        _state.update {
            it.copy(
                form = it.form.copy(
                    kind = preset.kind,
                    name = preset.label,
                    baseUrl = preset.baseUrl,
                    models = preset.models.ifBlank { "" },
                    apiKey = ""
                ),
                testResult = null
            )
        }
    }

    fun editForm(transform: (AiFormState) -> AiFormState) = _state.update { it.copy(form = transform(it.form)) }

    fun newProvider() = _state.update { it.copy(form = AiFormState(), testResult = null) }

    fun loadProvider(provider: AiProviderEntity) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    form = AiFormState(
                        id = provider.id,
                        kind = provider.kind,
                        name = provider.name,
                        baseUrl = provider.baseUrl,
                        models = provider.models,
                        apiKey = "",
                        hasStoredKey = container.ai.hasKey(provider)
                    ),
                    testResult = null
                )
            }
        }
    }

    fun saveProvider(onDone: (Long) -> Unit) {
        viewModelScope.launch {
            val f = _state.value.form
            if (f.name.isBlank() || f.baseUrl.isBlank()) return@launch
            val id = container.ai.saveProvider(
                AiProviderEntity(
                    id = f.id,
                    kind = f.kind,
                    name = f.name.trim(),
                    baseUrl = f.baseUrl.trim(),
                    keyAlias = if (f.id == 0L) "" else "provider_${f.id}",
                    models = f.models
                ),
                apiKey = f.apiKey.ifBlank { null },
                modelIds = f.models.split(',').map { it.trim() }.filter { it.isNotEmpty() }
            )
            refreshModels()
            _state.update { it.copy(form = it.form.copy(id = id, apiKey = "", hasStoredKey = it.form.hasStoredKey || f.apiKey.isNotBlank())) }
            onDone(id)
        }
    }

    fun deleteProvider(id: Long) {
        viewModelScope.launch {
            container.ai.deleteProvider(id)
            _state.update { it.copy(form = AiFormState()) }
        }
    }

    fun testProvider() {
        viewModelScope.launch {
            val f = _state.value.form
            if (f.id == 0L) {
                _state.update { it.copy(testResult = "Save the provider first") }
                return@launch
            }
            if (f.apiKey.isNotBlank()) {
                container.secure.putApiKey("provider_${f.id}", f.apiKey.trim())
            }
            _state.update { it.copy(testing = true, testResult = null) }
            val result = container.ai.testConnection(f.id)
            _state.update {
                it.copy(
                    testing = false,
                    testResult = result.fold(
                        onSuccess = { "✓ $it" },
                        onFailure = { "✗ ${it.message}" }
                    )
                )
            }
        }
    }

    fun testProviderById(providerId: Long, model: String? = null) {
        viewModelScope.launch {
            _state.update { it.copy(testing = true, testResult = null) }
            val result = container.ai.testConnection(providerId, model)
            _state.update {
                it.copy(
                    testing = false,
                    testResult = result.fold(
                        onSuccess = { "✓ $it" },
                        onFailure = { "✗ ${it.message}" }
                    )
                )
            }
        }
    }

    fun refreshModels() {
        viewModelScope.launch {
            val all = container.database.aiDao().allModels()
            _state.update { it.copy(models = all) }
        }
    }

    fun setDefault(providerId: Long, modelId: Long) {
        viewModelScope.launch {
            container.ai.setDefaultModel(providerId, modelId)
            _state.update { it.copy(defaultProviderId = providerId, defaultModelId = modelId) }
        }
    }

    fun setModelPurpose(model: AiModelEntity, purpose: String) {
        viewModelScope.launch {
            container.ai.saveModel(model.copy(purpose = purpose))
            refreshModels()
        }
    }

    fun generatePlan(prompt: String) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _state.update {
                it.copy(planning = true, planError = null, plan = null, pendingPrompt = prompt, applyingResult = null)
            }
            val projects = container.projects.all().map { it.name }
            runCatching { container.ai.plan(prompt, projects) }
                .onSuccess { plan -> _state.update { it.copy(planning = false, plan = plan) } }
                .onFailure { e ->
                    _state.update { it.copy(planning = false, planError = e.message ?: "Unknown error") }
                }
        }
    }

    fun discardPlan() = _state.update { it.copy(plan = null, planError = null, applyingResult = null) }

    /** Applies only actions the user confirmed, through the repositories (never direct DB writes from AI). */
    fun applyPlan(actions: List<PlannedAction>, onDone: () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(applying = true) }
            var created = 0
            val projects = container.projects.all().toMutableList()
            actions.filter { it.isSupported }.forEach { action ->
                when (action.type.uppercase()) {
                    "CREATE_PROJECT" -> {
                        if (projects.none { it.name.equals(action.title, true) }) {
                            val project = ProjectEntity(
                                name = action.title,
                                description = action.description,
                                color = 0xFF6C5CE7
                            )
                            val id = container.projects.save(project)
                            projects.add(project.copy(id = id))
                            created++
                        }
                    }
                    "CREATE_TASK", "ADD_SUBTASK" -> {
                        val projectId = action.project?.let { name ->
                            projects.firstOrNull { it.name.equals(name, true) }?.id
                        }
                        val dueDay = ir.roozaneh.app.data.ai.AiPlanner.normalizeDate(action.dueDate)
                        val minutes = ir.roozaneh.app.data.ai.AiPlanner.normalizeMinutes(action.time)
                        val taskId = container.tasks.save(
                            TaskEntity(
                                title = action.title,
                                notes = action.description,
                                projectId = projectId,
                                priority = action.priority.coerceIn(0, 3),
                                dueDate = dueDay,
                                dueMinutes = minutes,
                                reminderOffset = if (dueDay != null && minutes != null) 0 else null,
                                recurrence = action.recurrence.coerceIn(0, 4)
                            )
                        )
                        action.checklist.forEach { line ->
                            container.tasks.addChecklistItem(taskId, line)
                        }
                        action.subtasks.forEach { sub ->
                            container.database.taskDao().upsert(
                                TaskEntity(title = sub, parentId = taskId, projectId = projectId)
                            )
                        }
                        created++
                    }
                    "CREATE_HABIT" -> {
                        container.habits.save(
                            HabitEntity(
                                name = action.title,
                                description = action.description,
                                daysMask = ir.roozaneh.app.data.ai.AiPlanner.daysMask(action.days),
                                targetPerDay = action.targetPerDay.coerceAtLeast(1)
                            )
                        )
                        created++
                    }
                }
            }
            _state.update {
                it.copy(
                    applying = false,
                    applyingResult = "✓ $created",
                    plan = null
                )
            }
            onDone()
        }
    }

    fun ask(question: String) {
        if (question.isBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(asking = true, askAnswer = null) }
            runCatching { container.ai.ask(question) }
                .onSuccess { answer -> _state.update { it.copy(asking = false, askAnswer = answer) } }
                .onFailure { e -> _state.update { it.copy(asking = false, askAnswer = "✗ ${e.message}") } }
        }
    }

    fun clearLogs() {
        viewModelScope.launch { container.ai.clearLogs() }
    }

    fun todayPlanDay(): Long = LocalDate.now().toEpochDay()
}
