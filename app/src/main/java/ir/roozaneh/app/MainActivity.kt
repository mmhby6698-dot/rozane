package ir.roozaneh.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.AppSettings
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.screens.LockScreen
import ir.roozaneh.app.ui.theme.RoozanehTheme
import ir.roozaneh.app.ui.vm.SettingsViewModel
import ir.roozaneh.app.ui.vm.containerViewModel
import java.util.Locale

class MainActivity : FragmentActivity() {

    companion object {
        const val EXTRA_OPEN_TASK = "open_task_id"
        const val EXTRA_QUICK_ADD = "quick_add"
        const val EXTRA_OPEN_FOCUS = "open_focus"

        /** Task to open from a notification / widget tap; consumed by AppRoot. */
        val openTaskRequest = kotlinx.coroutines.flow.MutableStateFlow<Long?>(null)
        val quickAddRequest = kotlinx.coroutines.flow.MutableStateFlow(false)
        val openFocusRequest = kotlinx.coroutines.flow.MutableStateFlow(false)
    }

    private fun handleIntent(intent: android.content.Intent?) {
        val id = intent?.getLongExtra(EXTRA_OPEN_TASK, 0L) ?: 0L
        if (id > 0) openTaskRequest.value = id
        if (intent?.getBooleanExtra(EXTRA_QUICK_ADD, false) == true) quickAddRequest.value = true
        if (intent?.getBooleanExtra(EXTRA_OPEN_FOCUS, false) == true) openFocusRequest.value = true
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleIntent(intent)
        enableEdgeToEdge()
        val app = application as RoozanehApp
        val container = app.container

        setContent {
            // Wait for the first persisted settings emission so the lock decision and the
            // theme never start from a wrong default.
            val settings by container.settings.settings
                .collectAsStateWithLifecycle<AppSettings?>(initialValue = null)
            val current = settings
            val persian = remember(current?.language) {
                when (current?.language) {
                    "fa" -> true
                    "en" -> false
                    else -> Locale.getDefault().language == "fa"
                }
            }
            val style = ir.roozaneh.app.ui.theme.UiStyle.of(current?.uiStyle)
            val dark = style.forcedDark ?: when (current?.theme) {
                "dark" -> true
                "light" -> false
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }

            RoozanehTheme(
                darkTheme = dark,
                dynamicColor = current?.dynamicColor ?: false,
                accent = current?.accent ?: "violet",
                style = current?.uiStyle ?: "colorful",
                rtl = persian
            ) {
                if (current == null) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {}
                } else {
                    LockGate(container = container, settings = current, persian = persian)
                }
            }
        }
    }
}

@Composable
private fun LockGate(container: AppContainer, settings: AppSettings, persian: Boolean) {
    val vm = containerViewModel(container) { SettingsViewModel(it) }
    var unlocked by rememberSaveable { mutableStateOf(false) }
    // Decided once per launch from the persisted state, so enabling a PIN does not
    // immediately lock the user out of the screen they are configuring.
    val requireLock = remember { settings.pinEnabled && container.secure.hasPin() }
    val activity = LocalContext.current as? FragmentActivity

    val prompt = remember(activity) {
        if (activity == null) null else BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    unlocked = true
                }
            }
        )
    }

    fun requestBiometric() {
        val manager = BiometricManager.from(container.context)
        val can = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        if (prompt == null || can != BiometricManager.BIOMETRIC_SUCCESS) return
        runCatching {
            prompt.authenticate(
                BiometricPrompt.PromptInfo.Builder()
                    .setTitle(t(persian, "باز کردن روزانه", "Unlock Roozaneh"))
                    .setSubtitle(t(persian, "با اثر انگشت تأیید کن", "Confirm with your fingerprint"))
                    .setNegativeButtonText(t(persian, "استفاده از رمز", "Use PIN"))
                    .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                    .build()
            )
        }
    }

    LaunchedEffect(requireLock) {
        if (requireLock && settings.biometricEnabled) requestBiometric()
    }

    if (requireLock && !unlocked) {
        LockScreen(
            persian = persian,
            biometricEnabled = settings.biometricEnabled,
            onVerifyPin = { pin -> vm.verifyPin(pin) },
            onBiometricRequest = { requestBiometric() },
            onUnlocked = { unlocked = true }
        )
    } else if (!settings.onboardingDone) {
        ir.roozaneh.app.ui.screens.OnboardingScreen(persian = persian, onFinish = { vm.setOnboardingDone() })
    } else {
        AppRoot(container = container, settings = settings, persian = persian)
    }
}
