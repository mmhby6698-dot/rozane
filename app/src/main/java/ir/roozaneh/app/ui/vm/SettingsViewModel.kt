package ir.roozaneh.app.ui.vm

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.roozaneh.app.RoozanehApp
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.AppSettings
import ir.roozaneh.app.data.local.AiModelEntity
import ir.roozaneh.app.data.local.AiProviderEntity
import ir.roozaneh.app.data.repository.ImportSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(private val container: AppContainer) : ViewModel() {

    val settings: StateFlow<AppSettings> = container.settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val providers: StateFlow<List<AiProviderEntity>> = container.ai.providers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _models = MutableStateFlow<List<AiModelEntity>>(emptyList())
    val models: StateFlow<List<AiModelEntity>> = _models.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    init {
        refreshModels()
    }

    fun refreshModels() {
        viewModelScope.launch {
            _models.value = container.database.aiDao().allModels()
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    fun setLanguage(value: String) {
        viewModelScope.launch { container.settings.setLanguage(value) }
    }

    fun setTheme(value: String) {
        viewModelScope.launch { container.settings.setTheme(value) }
    }

    fun setCalendarJalali(value: Boolean) {
        viewModelScope.launch { container.settings.setCalendarJalali(value) }
    }

    fun setQuickAddNotification(value: Boolean) {
        viewModelScope.launch { container.settings.setQuickAddNotification(value) }
    }

    fun setUiStyle(value: String) {
        viewModelScope.launch { container.settings.setUiStyle(value) }
    }

    fun setAccent(value: String) {
        viewModelScope.launch { container.settings.setAccent(value) }
    }

    fun setDynamicColor(value: Boolean) {
        viewModelScope.launch { container.settings.setDynamicColor(value) }
    }

    fun setAlarmStyle(value: String) {
        viewModelScope.launch { container.settings.setAlarmStyle(value) }
    }

    fun setSnoozeMinutes(value: Int) {
        viewModelScope.launch { container.settings.setSnoozeMinutes(value) }
    }

    fun setDefaultReminderOffset(value: Int) {
        viewModelScope.launch { container.settings.setDefaultReminderOffset(value) }
    }

    fun setFocusMinutes(value: Int) {
        viewModelScope.launch { container.settings.setFocusMinutes(value) }
    }

    fun setBreakMinutes(value: Int) {
        viewModelScope.launch { container.settings.setBreakMinutes(value) }
    }

    fun setOnboardingDone() {
        viewModelScope.launch { container.settings.setOnboardingDone(true) }
    }

    fun setNotifications(value: Boolean) {
        viewModelScope.launch { container.settings.setNotifications(value) }
    }

    fun setDigest(enabled: Boolean) {
        viewModelScope.launch {
            container.settings.setDigest(enabled)
            (container.context as? RoozanehApp)?.scheduleDigest()
        }
    }

    fun setDigestMinutes(minutes: Int) {
        viewModelScope.launch {
            container.settings.setDigestMinutes(minutes)
            (container.context as? RoozanehApp)?.scheduleDigest()
        }
    }

    fun setDefaultModel(providerId: Long, modelId: Long) {
        viewModelScope.launch { container.ai.setDefaultModel(providerId, modelId) }
    }

    fun setPin(pin: String, biometric: Boolean) {
        viewModelScope.launch {
            container.secure.setPin(pin)
            container.settings.setPinEnabled(true)
            container.settings.setBiometric(biometric && container.secure.hasPin())
            _message.value = "✓"
        }
    }

    fun disablePin(pin: String): Boolean {
        return if (container.secure.verifyPin(pin)) {
            container.secure.clearPin()
            viewModelScope.launch {
                container.settings.setPinEnabled(false)
                container.settings.setBiometric(false)
            }
            true
        } else false
    }

    fun verifyPin(pin: String): Boolean = container.secure.verifyPin(pin)

    fun setBiometric(enabled: Boolean) {
        viewModelScope.launch { container.settings.setBiometric(enabled) }
    }

    fun hasPin(): Boolean = container.secure.hasPin()

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            _busy.value = true
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val content = container.backup.export()
                    container.backup.write(uri, content)
                    content.length
                }
            }
            _busy.value = false
            result.onSuccess {
                container.settings.setLastBackup(System.currentTimeMillis())
                _message.value = "✓ ${it / 1024} KB"
            }.onFailure { _message.value = "✗ ${it.message}" }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            _busy.value = true
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val text = container.backup.read(uri)
                    container.backup.import(text).also {
                        container.tasks.rescheduleAll()
                        container.habits.rescheduleReminders()
                    }
                }
            }
            _busy.value = false
            result.onSuccess { summary: ImportSummary ->
                _message.value = if (summary.alreadyImported) "ℹ این پشتیبان قبلاً بازیابی شده است / This backup was already restored"
                else "✓ ${summary.tasks} tasks · ${summary.projects} projects · ${summary.habits} habits"
            }.onFailure { _message.value = "✗ ${it.message}" }
        }
    }
}
