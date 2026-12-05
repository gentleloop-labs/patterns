package com.maskedsyntax.patterns.ui.shell

import android.app.KeyguardManager
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.LocalActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.l10n.StringTable
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.l10n

/**
 * `_PrivacyScreen` from lib/mobile/main_shell.dart. Covers the app whenever it isn't in the
 * foreground (so recents show no entries), and with App Lock on, keeps it covered after a
 * real backgrounding until the person authenticates with biometrics or the device
 * credential. It fails closed: no error ever unlocks or turns App Lock off.
 */
@Composable
fun AppLockGate(container: AppContainer, content: @Composable () -> Unit) {
    val activity = LocalActivity.current as FragmentActivity
    val strings = LocalStrings.current
    val lockEnabled by rememberUpdatedState(container.settings.appLockEnabled)
    var lifecycleCovered by remember { mutableStateOf(false) }
    var didBackground by remember { mutableStateOf(false) }
    var authInProgress by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun authenticate() {
        if (authInProgress || !lockEnabled) return
        authInProgress = true
        message = null
        // The resume that follows the prompt must not re-trigger it: clear the flag a frame later.
        fun finish() = Handler(Looper.getMainLooper()).post { authInProgress = false }
        if (!deviceCanAuthenticate(activity)) {
            message = strings.string("appLockNeedsDeviceLock")
            finish()
            return
        }
        val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                container.locked = false
                finish()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                message = unlockErrorMessage(errorCode, strings)
                finish()
            }
        })
        try {
            prompt.authenticate(
                BiometricPrompt.PromptInfo.Builder()
                    .setTitle(strings.string("appTitle"))
                    .setSubtitle(strings.string("appUnlockReason"))
                    .setAllowedAuthenticators(BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
                    .build(),
            )
        } catch (_: Exception) {
            message = strings.string("appUnlockFailed")
            finish()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            // The prompt itself pauses the activity; ignore that, or it would loop.
            if (authInProgress) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    val shouldReauth = didBackground
                    lifecycleCovered = false
                    didBackground = false
                    if (shouldReauth && container.locked && lockEnabled) authenticate()
                }
                Lifecycle.Event.ON_PAUSE -> lifecycleCovered = true
                Lifecycle.Event.ON_STOP -> {
                    lifecycleCovered = true
                    // A rotation isn't a backgrounding.
                    if (!activity.isChangingConfigurations) {
                        didBackground = true
                        if (lockEnabled) container.locked = true
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // First frame: a locked app asks straight away.
    LaunchedEffect(Unit) { if (container.locked && lockEnabled) authenticate() }
    // Turning App Lock off in Settings (which authenticates first) clears the cover.
    LaunchedEffect(lockEnabled) { if (!lockEnabled) container.locked = false }

    val covered = lifecycleCovered || (container.locked && lockEnabled)
    Box(Modifier.fillMaxSize()) {
        content()
        AnimatedVisibility(covered, enter = fadeIn(tween(120)), exit = fadeOut(tween(120))) {
            PrivacyCover(
                showUnlock = container.locked && !lifecycleCovered,
                busy = authInProgress,
                message = if (lifecycleCovered) null else message,
                onUnlock = ::authenticate,
            )
        }
    }
}

@Composable
private fun PrivacyCover(showUnlock: Boolean, busy: Boolean, message: String?, onUnlock: () -> Unit) {
    // A full surface: it also swallows touches and hides the content from TalkBack.
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        ) {
            val label = l10n("privacyScreenLabel")
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(96.dp).semantics { contentDescription = label },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_lock), null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
                }
            }
            if (showUnlock) {
                Button(onClick = onUnlock, enabled = !busy) {
                    Text(l10n(if (busy) "unlockingAction" else "unlockAction"))
                }
            }
            if (message != null) {
                Text(
                    message,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

/** local_auth's `isDeviceSupported`: a secure lock screen or usable biometrics. */
private fun deviceCanAuthenticate(activity: FragmentActivity): Boolean =
    BiometricManager.from(activity).canAuthenticate(BIOMETRIC_WEAK or DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS ||
        activity.getSystemService(KeyguardManager::class.java).isDeviceSecure

/** Flutter's LocalAuthExceptionCode handling: cancellations say nothing; nothing unlocks. */
internal fun unlockErrorMessage(errorCode: Int, strings: StringTable): String? = when (errorCode) {
    BiometricPrompt.ERROR_USER_CANCELED, BiometricPrompt.ERROR_CANCELED,
    BiometricPrompt.ERROR_NEGATIVE_BUTTON, BiometricPrompt.ERROR_TIMEOUT -> null
    BiometricPrompt.ERROR_LOCKOUT -> strings.string("settingsText", "key" to "appLockTemporaryLockout")
    BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> strings.string("settingsText", "key" to "appLockBiometricLockout")
    BiometricPrompt.ERROR_HW_UNAVAILABLE -> strings.string("appLockTemporarilyUnavailable")
    BiometricPrompt.ERROR_NO_BIOMETRICS, BiometricPrompt.ERROR_HW_NOT_PRESENT,
    BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL -> strings.string("appLockNeedsDeviceLock")
    else -> strings.string("appUnlockFailed")
}
