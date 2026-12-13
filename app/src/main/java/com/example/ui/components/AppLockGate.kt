package com.example.ui.components

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.SharedPreferences
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.util.LocalNotificationHelper

private const val LOCK_KEY = "enabled"
private fun lockPrefs(context: Context) =
    context.applicationContext.getSharedPreferences("quietbox_app_lock", Context.MODE_PRIVATE)

internal fun requiresQuietBoxAuthentication(context: Context): Boolean =
    lockPrefs(context).getBoolean(LOCK_KEY, false)

internal fun setQuietBoxAuthentication(context: Context, enabled: Boolean): Boolean {
    val saved = lockPrefs(context).edit().putBoolean(LOCK_KEY, enabled).commit()
    if (saved && enabled) {
        LocalNotificationHelper(context.applicationContext).refreshPresentation()
    }
    return saved
}

@Composable
private fun lockEnabled(context: Context): Boolean {
    val preferences = remember(context) { lockPrefs(context) }
    var enabled by remember(preferences) { mutableStateOf(preferences.getBoolean(LOCK_KEY, false)) }
    DisposableEffect(preferences) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == LOCK_KEY) enabled = preferences.getBoolean(LOCK_KEY, false)
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return enabled
}

@Composable
fun AppLockSettings() {
    val context = LocalContext.current
    val enabled = lockEnabled(context)
    var error by remember { mutableStateOf<String?>(null) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("App lock", style = MaterialTheme.typography.titleMedium)
            Text("Require device authentication after leaving QuietBox. Incoming SMS still work.",
                style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = enabled, onCheckedChange = { value ->
            val secure = context.getSystemService(KeyguardManager::class.java).isDeviceSecure
            if (value && !secure) error = "Set a device PIN, pattern or password first."
            else {
                if (setQuietBoxAuthentication(context, value)) error = null
                else error = "Could not save app lock setting."
            }
        })
    }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}

/** Authentication is delegated to Android; no biometric data or app-specific PIN is stored. */
@Composable
fun AppLockGate(activity: ComponentActivity, redact: Boolean = false, content: @Composable () -> Unit) {
    val enabled = lockEnabled(activity)
    var unlocked by remember { mutableStateOf(false) }
    var authenticating by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var signal by remember { mutableStateOf<CancellationSignal?>(null) }
    val currentEnabled by rememberUpdatedState(enabled)
    val credential = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        authenticating = false
        unlocked = result.resultCode == Activity.RESULT_OK
        if (!unlocked) error = "Authentication was not completed."
    }
    DisposableEffect(activity, enabled, redact) {
        if (enabled || redact) activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { }
    }
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && currentEnabled && !authenticating) unlocked = false
        }
        activity.lifecycle.addObserver(observer)
        onDispose {
            activity.lifecycle.removeObserver(observer)
            signal?.cancel()
        }
    }
    LaunchedEffect(enabled) { if (!enabled) unlocked = false }
    if (!enabled || unlocked) content()
    else Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {
            Text("QuietBox is locked", style = MaterialTheme.typography.headlineSmall)
            Text("Unlock with your device credentials.", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(16.dp))
            Button(enabled = !authenticating, onClick = {
                error = null
                authenticating = true
                try {
                    if (Build.VERSION.SDK_INT >= 30) {
                        val cancellation = CancellationSignal()
                        signal = cancellation
                        authenticate(activity, cancellation, onSuccess = {
                            authenticating = false
                            unlocked = true
                            signal = null
                        }, onError = {
                            authenticating = false
                            error = it
                            signal = null
                        })
                    } else {
                        @Suppress("DEPRECATION")
                        val intent = activity.getSystemService(KeyguardManager::class.java)
                            .createConfirmDeviceCredentialIntent("Unlock QuietBox", null)
                        if (intent == null) {
                            authenticating = false
                            error = "Device credentials are unavailable."
                        } else credential.launch(intent)
                    }
                } catch (_: RuntimeException) {
                    authenticating = false
                    error = "Authentication unavailable. Check your device security settings."
                }
            }) { Text("Unlock") }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}

@RequiresApi(30)
private fun authenticate(activity: ComponentActivity, signal: CancellationSignal,
    onSuccess: () -> Unit, onError: (String) -> Unit) {
    val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL
    BiometricPrompt.Builder(activity).setTitle("Unlock QuietBox")
        .setAllowedAuthenticators(authenticators).build()
        .authenticate(signal, activity.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) = onSuccess()
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) =
                onError(errString?.toString() ?: "Authentication failed.")
        })
}
