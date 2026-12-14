package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.privacy.AppLock
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal fun requiresQuietBoxAuthentication(context: Context): Boolean = AppLock.enabled(context)

internal fun setQuietBoxAuthentication(context: Context, enabled: Boolean): Boolean {
    val saved = AppLock.setEnabled(context, enabled)
    if (saved && enabled) LocalNotificationHelper(context.applicationContext).refreshPresentation()
    return saved
}

@Composable
internal fun observeAppLock(): Boolean = observeLockSetting(AppLock::enabled)

@Composable
internal fun observePinConfigured(): Boolean = observeLockSetting(AppLock::hasPin)

@Composable
private fun observeLockSetting(read: (Context) -> Boolean): Boolean {
    val context = LocalContext.current.applicationContext
    val preferences = AppLock.preferences(context)
    var value by remember(preferences, read) { mutableStateOf(read(context)) }
    DisposableEffect(preferences, read) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> value = read(context) }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return value
}

@Composable
fun AppLockGate(activity: ComponentActivity, redact: Boolean = false, content: @Composable () -> Unit) {
    val enabled = observeAppLock()
    val unlocked by AppLock.unlocked.collectAsStateWithLifecycle()
    DisposableEffect(activity, enabled, redact) {
        if (enabled || redact) activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { }
    }

    if (!enabled || unlocked) content()
    else Surface(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Image(painterResource(R.drawable.ic_quietbox_brand), contentDescription = null, modifier = Modifier.size(64.dp).clip(CircleShape))
            Spacer(Modifier.height(20.dp))
            Column(Modifier.widthIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(stringResource(R.string.privacy_locked_title), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.privacy_locked_summary), color = MaterialTheme.colorScheme.onSurfaceVariant)
                AuthenticatePrivacy(onAuthenticated = AppLock::unlock)
            }
        }
    }
}

@Composable
internal fun PrivacyAuthenticationDialog(onDismiss: () -> Unit, legacyAllowed: Boolean = false,
    onAuthenticated: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn)) {
        Surface(shape = MaterialTheme.shapes.extraLarge) {
            Column(Modifier.imePadding().verticalScroll(rememberScrollState()).padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.privacy_confirm_identity), style = MaterialTheme.typography.headlineSmall)
                AuthenticatePrivacy(legacyAllowed = legacyAllowed, onAuthenticated = onAuthenticated)
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.tutorial_cancel))
                }
            }
        }
    }
}

@Composable
private fun AuthenticatePrivacy(legacyAllowed: Boolean = true, onAuthenticated: () -> Unit) {
    val context = LocalContext.current
    val unlockLabel = stringResource(R.string.privacy_unlock)
    val scope = rememberCoroutineScope()
    val currentSuccess by rememberUpdatedState(onAuthenticated)
    var hasPin by remember { mutableStateOf(AppLock.hasPin(context)) }
    var recover by remember { mutableStateOf(false) }
    var reset by remember { mutableStateOf(false) }
    var secret by remember(recover) { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }
    val biometric = rememberBiometricPrompt()
    val credential = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // Device credential is retained only for customers who have not created a QuietBox PIN.
        if (it.resultCode == Activity.RESULT_OK && !AppLock.hasPin(context)) currentSuccess()
        else error = R.string.privacy_auth_cancelled
    }
    if (reset) {
        PinSetupDialog(onDismiss = { reset = false }, onComplete = {
            hasPin = true
            reset = false
            currentSuccess()
        })
    }

    if (hasPin) {
        OutlinedTextField(
            value = secret,
            onValueChange = {
                secret = if (recover) it.take(48) else pinDigits(it)
                error = null
            },
            label = { Text(stringResource(if (recover) R.string.privacy_recovery_code else R.string.privacy_pin)) },
            singleLine = true,
            enabled = !busy,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = if (recover) KeyboardType.Password else KeyboardType.NumberPassword),
            modifier = Modifier.fillMaxWidth()
        )
        Button(enabled = !busy && (if (recover) secret.length >= 32 else secret.length == 6),
            modifier = Modifier.fillMaxWidth(), onClick = {
                val input = secret
                secret = ""
                busy = true
                scope.launch {
                    try {
                        when (AppLock.verify(context, input, recovery = recover)) {
                            AppLock.Result.VERIFIED -> if (recover) reset = true else currentSuccess()
                            AppLock.Result.INCORRECT -> error = if (recover) R.string.privacy_bad_code else R.string.privacy_bad_pin
                            AppLock.Result.WAIT -> error = R.string.privacy_wait
                            AppLock.Result.UNAVAILABLE -> error = R.string.privacy_auth_unavailable
                        }
                    } finally {
                        busy = false
                    }
                }
            }) { Text(stringResource(if (recover) R.string.privacy_reset_pin else R.string.privacy_unlock)) }
        if (Build.VERSION.SDK_INT >= 28 && AppLock.biometricEnabled(context)) {
            OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = {
                biometric(false, { if (recover) reset = true else currentSuccess() }, { error = R.string.privacy_auth_unavailable })
            }) { Text(stringResource(R.string.privacy_biometrics)) }
        }
        TextButton(onClick = { recover = !recover; error = null }) {
            Text(stringResource(if (recover) R.string.privacy_use_pin else R.string.privacy_forgot_pin))
        }
    } else if (legacyAllowed) {
        Button(modifier = Modifier.fillMaxWidth(), onClick = {
            @Suppress("DEPRECATION")
            val intent = context.getSystemService(KeyguardManager::class.java)
                .createConfirmDeviceCredentialIntent(unlockLabel, null)
            if (intent != null) credential.launch(intent) else error = R.string.privacy_auth_unavailable
        }) { Text(stringResource(R.string.privacy_use_device_credential)) }
    }
    if (!hasPin && !legacyAllowed) {
        Text(stringResource(R.string.privacy_pin_required))
    }
    error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall) }
}

@Composable
internal fun PinSetupDialog(onDismiss: () -> Unit, onComplete: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var recovery by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var share by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = { if (!working && recovery == null) onDismiss() },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn)) {
        Surface(shape = MaterialTheme.shapes.extraLarge) {
            Column(Modifier.imePadding().verticalScroll(rememberScrollState()).padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val code = recovery
                if (code == null) {
                    Text(stringResource(R.string.privacy_new_pin), style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(R.string.privacy_pin_summary), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    listOf(
                        Triple(pin, R.string.privacy_pin, { value: String -> pin = value }),
                        Triple(confirmation, R.string.privacy_confirm_pin, { value: String -> confirmation = value })
                    ).forEach { (value, label, update) ->
                        OutlinedTextField(value, { update(pinDigits(it)) },
                            label = { Text(stringResource(label)) }, singleLine = true, enabled = !working,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    }
                    if (failed) Text(stringResource(R.string.privacy_save_failed), color = MaterialTheme.colorScheme.error)
                    Button(enabled = !working && pin.length == 6 && pin == confirmation, modifier = Modifier.fillMaxWidth(), onClick = {
                        val value = pin
                        working = true
                        scope.launch {
                            try {
                                recovery = AppLock.setPin(context, value)
                                pin = ""
                                confirmation = ""
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                failed = true
                            } finally {
                                working = false
                            }
                        }
                    }) { Text(stringResource(R.string.tutorial_continue)) }
                    TextButton(enabled = !working, onClick = onDismiss) { Text(stringResource(R.string.tutorial_cancel)) }
                } else {
                    Text(stringResource(R.string.privacy_keep_recovery), style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(R.string.privacy_recovery_summary), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
                        Text(code, Modifier.fillMaxWidth().padding(12.dp),
                            style = MaterialTheme.typography.titleMedium.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Ltr))
                    }
                    OutlinedButton(onClick = { share = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.privacy_share_recovery))
                    }
                    Button(onClick = onComplete, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.privacy_recovery_saved))
                    }
                }
            }
        }
    }
    if (share) {
        val code = recovery ?: return
        AlertDialog(onDismissRequest = { share = false },
            title = { Text(stringResource(R.string.privacy_share_recovery)) },
            text = { Text(stringResource(R.string.privacy_share_warning)) },
            confirmButton = { TextButton(onClick = {
                share = false
                val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, resources.getString(R.string.privacy_share_body, code))
                context.startActivity(Intent.createChooser(send, resources.getString(R.string.privacy_share_recovery)))
            }) { Text(stringResource(R.string.privacy_share)) } },
            dismissButton = { TextButton(onClick = { share = false }) { Text(stringResource(R.string.tutorial_cancel)) } },
            properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn))
    }
}

@Composable
internal fun rememberBiometricPrompt(): (Boolean, () -> Unit, () -> Unit) -> Unit {
    val context = LocalContext.current
    var signal by remember { mutableStateOf<CancellationSignal?>(null) }
    DisposableEffect(Unit) { onDispose { signal?.cancel() } }
    return { enroll, success, failure ->
        if (Build.VERSION.SDK_INT < 28) failure()
        else {
            signal?.cancel()
            val cancellation = CancellationSignal()
            signal = cancellation
            if (!runCatching { authenticateBiometrically(context, cancellation, enroll, success, failure) }.isSuccess) failure()
        }
    }
}

@RequiresApi(28)
private fun authenticateBiometrically(
    context: Context, signal: CancellationSignal, enroll: Boolean, success: () -> Unit, failure: () -> Unit
) {
    val executor = ContextCompat.getMainExecutor(context)
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.USE_BIOMETRIC) != PackageManager.PERMISSION_GRANTED) {
        failure()
        return
    }
    val cipher = AppLock.biometricCipher(enroll)
    BiometricPrompt.Builder(context)
        .setTitle(context.getString(R.string.privacy_confirm_identity))
        .setNegativeButton(context.getString(R.string.tutorial_cancel), executor) { _, _ -> failure() }
        .apply { if (Build.VERSION.SDK_INT >= 30) setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG) }
        .build().authenticate(BiometricPrompt.CryptoObject(cipher), signal, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    val authorizedCipher = result?.cryptoObject?.cipher
                    if (authorizedCipher != null && AppLock.finishBiometric(context, authorizedCipher, enroll)) success()
                    else failure()
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) = failure()
            })
}

private fun pinDigits(input: String): String = input.mapNotNull { char ->
    char.digitToIntOrNull()?.digitToChar()
}.take(6).joinToString("")

@Composable
internal fun AppLockSettings() {
    val context = LocalContext.current
    val enabled = observeAppLock()
    val biometric = rememberBiometricPrompt()
    var setup by remember { mutableStateOf(false) }
    var authAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var timeoutMenu by remember { mutableStateOf(false) }
    var timeout by remember { mutableIntStateOf(AppLock.timeout(context)) }
    var feedback by remember { mutableStateOf<Int?>(null) }
    var hasPin by remember { mutableStateOf(AppLock.hasPin(context)) }
    var biometricEnabled by remember { mutableStateOf(AppLock.biometricEnabled(context)) }

    com.example.ui.screens.SettingToggle(
        stringResource(R.string.privacy_app_lock), stringResource(R.string.privacy_app_lock_summary),
        enabled, Icons.Outlined.Lock
    ) { on ->
        if (!hasPin) {
            if (on) setup = true
            else authAction = {
                if (!setQuietBoxAuthentication(context, false)) feedback = R.string.privacy_save_failed
            }
        } else authAction = {
            if (on) AppLock.unlock()
            if (!setQuietBoxAuthentication(context, on)) feedback = R.string.privacy_save_failed
        }
    }
    if (enabled || hasPin) {
        val timeoutLabels = listOf(
            R.string.privacy_timeout_immediate, R.string.privacy_timeout_30s, R.string.privacy_timeout_1m,
            R.string.privacy_timeout_5m, R.string.privacy_timeout_15m, R.string.privacy_timeout_30m,
            R.string.privacy_timeout_1h
        )
        Box {
            OutlinedButton(onClick = { timeoutMenu = true }) {
                Text(stringResource(R.string.privacy_timeout,
                    stringResource(timeoutLabels[AppLock.timeouts.indexOf(timeout)])))
            }
            DropdownMenu(expanded = timeoutMenu, onDismissRequest = { timeoutMenu = false }) {
                AppLock.timeouts.forEachIndexed { index, seconds ->
                    DropdownMenuItem(text = { Text(stringResource(timeoutLabels[index])) }, onClick = {
                        AppLock.setTimeout(context, seconds)
                        timeout = seconds
                        timeoutMenu = false
                    })
                }
            }
        }
        TextButton(onClick = { if (hasPin) authAction = { setup = true } else setup = true }) {
            Text(stringResource(if (hasPin) R.string.privacy_change_pin else R.string.privacy_new_pin))
        }
        if (Build.VERSION.SDK_INT >= 28 && hasPin) {
            TextButton(onClick = {
                authAction = {
                    if (biometricEnabled) {
                        AppLock.disableBiometric(context)
                        biometricEnabled = false
                    } else biometric(true, { biometricEnabled = true }, { feedback = R.string.privacy_auth_unavailable })
                }
            }) {
                Text(stringResource(if (biometricEnabled) R.string.privacy_disable_biometrics else R.string.privacy_enable_biometrics))
            }
        }
    }
    feedback?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
    authAction?.let { action ->
        PrivacyAuthenticationDialog(onDismiss = { authAction = null }, legacyAllowed = !hasPin, onAuthenticated = {
            authAction = null
            action()
        })
    }
    if (setup) PinSetupDialog(onDismiss = { setup = false }, onComplete = {
        setup = false
        if (!hasPin) {
            AppLock.unlock()
            if (!setQuietBoxAuthentication(context, true)) feedback = R.string.privacy_save_failed
        }
        hasPin = AppLock.hasPin(context)
    })
}
