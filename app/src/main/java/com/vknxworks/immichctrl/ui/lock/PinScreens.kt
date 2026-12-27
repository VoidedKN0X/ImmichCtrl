package com.vknxworks.immichctrl.ui.lock

import androidx.compose.ui.text.style.TextOverflow
import com.vknxworks.immichctrl.ui.theme.pulseBackground
import com.vknxworks.immichctrl.ui.theme.CtrlType
import com.vknxworks.immichctrl.ui.theme.CtrlColors
import com.vknxworks.immichctrl.ui.components.CtrlLabel
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.em
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.border
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.vknxworks.immichctrl.container
import com.vknxworks.immichctrl.data.lock.LockVault
import com.vknxworks.immichctrl.data.security.AppLock
import com.vknxworks.immichctrl.data.security.PinRequest
import com.vknxworks.immichctrl.data.security.SecureScreen
import com.vknxworks.immichctrl.ui.components.ConfirmDialog
import com.vknxworks.immichctrl.ui.components.CtrlAlertDialog
import com.vknxworks.immichctrl.ui.components.PillButton
import com.vknxworks.immichctrl.ui.components.findActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import com.vknxworks.immichctrl.R

/**
 * Waits until the app is really back on screen: resumed, with its window focused. A prompt asked for earlier
 * (while the app is still coming back from the background) is dropped by the system, on some phones without
 * any answer, which used to leave fingerprint unlock not working until the app was closed.
 */
private suspend fun awaitOnScreen(lifecycle: Lifecycle, windowInfo: WindowInfo) {
    lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.RESUMED) }
    snapshotFlow { windowInfo.isWindowFocused }.first { it }
}

/** Updated from the old app lock (the phone's screen lock): confirm once, then choose a PIN. */
@Composable
fun LegacyLockScreen() {
    val context = LocalContext.current
    val c = context.container
    fun unlock() { context.findActivity()?.let { c.appLock.unlockLegacy(it) } }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val windowInfo = LocalWindowInfo.current
    // Asked on every lock and every time you come back, once the app is really on screen.
    LaunchedEffect(c.appLock.lockCount, c.appLock.returns) {
        awaitOnScreen(lifecycle, windowInfo)
        unlock()
    }
    LockCover {
        Column(
            Modifier.widthIn(max = 360.dp).padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            LockBadge()
            CtrlLabel("VKNXWorks · Ctrl", Modifier.padding(top = 12.dp))
            Text(stringResource(R.string.lock_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(
                stringResource(R.string.lock_legacy_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            PillButton(stringResource(R.string.lock_unlock), onClick = ::unlock)
        }
    }
}

/** Covers the app, keeps it out of screenshots and swallows touches. */
@Composable
private fun LockCover(content: @Composable () -> Unit) {
    val activity = LocalContext.current.findActivity()
    // Nothing behind the cover may end up in a screenshot or screen recording.
    SecureScreen()
    // No other app's floating window over the lock or PIN pad, and no reading it by apps that aren't accessibility tools.
    com.vknxworks.immichctrl.data.security.GuardedScreen(sensitive = true)
    BackHandler { activity?.moveTaskToBack(true) }
    Box(
        Modifier
            .fillMaxSize()
            .pulseBackground()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun LockBadge() {
    Box(
        Modifier.size(72.dp).clip(RoundedCornerShape(24.dp)).background(CtrlColors.Accent),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Outlined.Lock, null, Modifier.size(30.dp), tint = CtrlColors.OnAccent) }
}

/** The lock screen: PIN pad, fingerprint, and "Forgot PIN?"; or choosing a PIN again after its key was lost. */
@Composable
fun PinLockScreen() {
    val c = LocalContext.current.container
    val renewing = c.appLock.renewing
    if (renewing == null) {
        LockedScreen()
        return
    }
    PinSetupScreen(
        vault = c.vault,
        title = stringResource(R.string.lock_renew_title),
        intro = stringResource(if (renewing == AppLock.Renew.RESET) R.string.lock_renew_intro_reset else R.string.lock_renew_intro, LockVault.PIN_MIN),
        verifyCurrent = false,
        cancellable = false,
        onDone = { pin ->
            if (renewing == AppLock.Renew.RESET) c.replaceLostLock(pin)
            else check(withContext(Dispatchers.Default) { c.vault.changePin(pin) }) { "locked" }
            // Locked while the PIN was being saved: the new PIN counts, and it is asked for now.
            if (c.vault.isOpen) c.appLock.unlocked() else c.appLock.lock()
        },
        onCancel = {},
    )
}

@Composable
private fun LockedScreen() {
    val context = LocalContext.current
    val texts = androidx.compose.ui.platform.LocalResources.current
    val c = context.container
    val lock = c.appLock
    val vault = c.vault
    val activity = context.findActivity()
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val shake = remember { Animatable(0f) }
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    var lockout by remember { mutableLongStateOf(vault.lockoutRemaining()) }
    var forgetting by remember { mutableStateOf(false) }
    // The key behind the PIN can't be used, so no PIN opens this lock; the app's own data is still there.
    var keyLost by remember { mutableStateOf(vault.pinKeyLost) }
    var tryPin by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf(false) }
    // The fingerprint was asked for and can't open it either.
    var fingerprintFailed by remember { mutableStateOf(false) }
    var resetting by remember { mutableStateOf(false) }
    val bioAvailable = remember(lock.lockCount, lock.returns) { vault.biometricEnabled && lock.biometricAvailable() && !vault.pinRequired() }

    LaunchedEffect(lockout > 0) {
        while (lockout > 0) {
            delay(500)
            lockout = vault.lockoutRemaining()
        }
    }

    fun askFingerprint() {
        val a = activity ?: return
        // Leaving the app (Back on the first screen, swiped away) can lock it on the way out: no prompt then.
        if (a.isFinishing || a.isDestroyed) return
        val cipher = runCatching { vault.biometricUnlockCipher() }.getOrNull() ?: run {
            message = when {
                vault.fingerprintsChanged -> texts.getString(if (vault.pinKeyLost) R.string.lock_lost_fingerprint_changed else R.string.lock_fingerprint_changed)
                vault.pinKeyLost -> texts.getString(R.string.lock_lost_fingerprint_failed)
                else -> message
            }
            if (vault.pinKeyLost) fingerprintFailed = true
            return
        }
        lock.biometricPrompt(a, texts.getString(R.string.lock_fingerprint_title), cipher, subtitle = texts.getString(R.string.lock_fingerprint_subtitle), onError = { message = it }) { unlocked ->
            when {
                !vault.unlockWithBiometric(unlocked) -> {
                    message = texts.getString(if (vault.pinKeyLost) R.string.lock_lost_fingerprint_failed else R.string.lock_fingerprint_failed)
                    if (vault.pinKeyLost) fingerprintFailed = true
                }
                vault.pinKeyLost -> lock.renewing = AppLock.Renew.FINGERPRINT
                else -> scope.launch { lock.unlocked() }
            }
        }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val windowInfo = LocalWindowInfo.current
    // Offered on every lock and every time you come back to the lock screen, once the app is really on screen.
    LaunchedEffect(lock.lockCount, lock.returns) {
        // Asked of the secure hardware itself, before any PIN: a phone update can make the key behind it useless.
        keyLost = withContext(Dispatchers.Default) { vault.checkPinKey() } == LockVault.PinKey.Lost
        if (keyLost || !bioAvailable) return@LaunchedEffect
        awaitOnScreen(lifecycle, windowInfo)
        askFingerprint()
    }

    fun submit() {
        if (checking || lockout > 0 || pin.length < LockVault.PIN_MIN) return
        val entered = pin
        checking = true
        scope.launch {
            // Slow on purpose (it makes guessing slow too), so off the main thread.
            val result = withContext(Dispatchers.Default) { vault.unlockWithPin(entered) }
            pin = ""
            if (result == LockVault.PinResult.Ok) {
                lock.unlocked()
                checking = false
                return@launch
            }
            keyLost = withContext(Dispatchers.Default) { vault.checkPinKey() } == LockVault.PinKey.Lost
            checking = false
            if (keyLost || result == LockVault.PinResult.NotTried) tryPin = false
            if (result == LockVault.PinResult.NotTried) {
                message = if (keyLost) null else texts.getString(R.string.lock_no_answer)
            } else {
                lockout = vault.lockoutRemaining()
                message = if (keyLost) null else texts.getString(R.string.lock_wrong_pin)
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                for (x in listOf(18f, -14f, 10f, -6f, 0f)) shake.animateTo(x, tween(45))
            }
        }
    }

    LockCover {
        if (keyLost && !tryPin) {
            val fingerprint = vault.biometricEnabled && lock.biometricAvailable()
            val ownerKnown = remember(lock.returns) { lock.screenLockSet() }
            KeyLost(
                message = stringResource(R.string.lock_key_lost) + " " + stringResource(
                    when {
                        fingerprint && !fingerprintFailed -> R.string.lock_key_lost_fingerprint
                        ownerKnown -> R.string.lock_key_lost_reset
                        else -> R.string.lock_key_lost_forgot
                    },
                ),
                error = message,
            ) {
                if (fingerprint) {
                    PillButton(
                        stringResource(R.string.lock_use_fingerprint),
                        onClick = { message = null; askFingerprint() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                TextButton(
                    enabled = !asking,
                    onClick = {
                        asking = true
                        message = null
                        scope.launch {
                            keyLost = withContext(Dispatchers.Default) { vault.checkPinKey() } == LockVault.PinKey.Lost
                            asking = false
                            if (keyLost) message = texts.getString(R.string.lock_key_still_lost)
                        }
                    },
                ) { Text(stringResource(R.string.lock_try_again), color = CtrlColors.AccentText) }
                TextButton(onClick = { message = null; tryPin = true }) { Text(stringResource(R.string.lock_try_pin), color = CtrlColors.AccentText) }
                // Only when the fingerprint doesn't do: these two lose something.
                if (!fingerprint || fingerprintFailed) {
                    if (ownerKnown) TextButton(onClick = { resetting = true }) { Text(stringResource(R.string.lock_reset_keep), color = CtrlColors.Muted) }
                    else TextButton(onClick = { forgetting = true }) { Text(stringResource(R.string.lock_forgot), color = CtrlColors.Muted) }
                }
            }
        } else PinPad(
            title = stringResource(R.string.lock_title),
            message = when {
                lockout > 0 -> stringResource(R.string.lock_too_many, ((lockout + 999) / 1000).toInt())
                message != null -> message!!
                vault.biometricEnabled && vault.pinRequired() -> stringResource(R.string.lock_pin_due)
                else -> stringResource(R.string.lock_enter_pin)
            },
            isError = lockout > 0 || message != null,
            pin = pin,
            shake = shake.value,
            checking = checking,
            enabled = lockout == 0L && !checking,
            onDigit = { d ->
                if (pin.length < LockVault.PIN_MAX) {
                    message = null
                    pin += d
                    if (pin.length == vault.pinLength) submit()
                }
            },
            onBackspace = { pin = pin.dropLast(1) },
            onConfirm = ::submit,
            showConfirm = pin.length >= LockVault.PIN_MIN && pin.length != vault.pinLength,
            onFingerprint = if (bioAvailable) ({ askFingerprint() }) else null,
        ) {
            // With the PIN's key lost, this would erase what can still be kept.
            if (keyLost) TextButton(onClick = { message = null; tryPin = false }) { Text(stringResource(R.string.lock_cancel), color = CtrlColors.Muted) }
            else TextButton(onClick = { forgetting = true }) { Text(stringResource(R.string.lock_forgot), color = CtrlColors.Muted) }
        }
    }
    if (resetting) {
        CtrlAlertDialog(
            onDismissRequest = { resetting = false },
            title = { Text(stringResource(R.string.lock_reset_keep)) },
            text = { Text(stringResource(R.string.lock_reset_keep_body), Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = {
                TextButton(onClick = {
                    resetting = false
                    val a = activity
                    // Only the phone's owner may do this. The screen lock may have been taken off meanwhile; then nobody confirms it.
                    if (a != null && !a.isFinishing && !a.isDestroyed && lock.screenLockSet()) {
                        lock.screenLockAuthenticate(a, onCancel = {}) { error ->
                            if (error == null) lock.renewing = AppLock.Renew.RESET else message = error
                        }
                    }
                }) { Text(stringResource(R.string.lock_reset_keep_confirm)) }
            },
            dismissButton = { TextButton(onClick = { resetting = false }) { Text(stringResource(R.string.lock_cancel)) } },
        )
    }
    if (forgetting) {
        ConfirmDialog(
            stringResource(R.string.lock_forgot_title),
            stringResource(R.string.lock_forgot_body),
            stringResource(R.string.lock_forgot_confirm),
            onDismiss = { forgetting = false },
        ) {
            forgetting = false
            val a = activity
            if (!lock.screenLockSet()) {
                // No screen lock on the phone to confirm with: reset as before.
                c.forgetEverything()
            } else if (a != null && !a.isFinishing && !a.isDestroyed) {
                // Only the phone's owner may reset it: confirm with the phone's own screen lock first.
                lock.screenLockAuthenticate(a, onCancel = {}) { error ->
                    if (error == null) c.forgetEverything() else message = error
                }
            }
        }
    }
}

/** Instead of the digits when the phone can't use the key behind the PIN. Scrolls when it doesn't fit. */
@Composable
private fun KeyLost(message: String, error: String?, actions: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(32.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LockBadge()
            CtrlLabel("VKNXWorks · Ctrl")
            Text(stringResource(R.string.lock_title), style = MaterialTheme.typography.headlineMedium, color = CtrlColors.Text, textAlign = TextAlign.Center)
            Text(message, style = MaterialTheme.typography.bodyMedium, color = CtrlColors.Muted, textAlign = TextAlign.Center)
            if (error != null) Text(error, style = MaterialTheme.typography.bodyMedium, color = CtrlColors.Error, textAlign = TextAlign.Center)
            actions()
        }
    }
}

/** Shows the PIN screen asked for in [com.vknxworks.immichctrl.data.security.AppLock.request], if any. */
@Composable
fun PinRequestScreen(request: PinRequest) {
    val context = LocalContext.current
    val texts = LocalResources.current
    val c = context.container
    val lock = c.appLock
    when (request) {
        PinRequest.ENABLE -> PinSetupScreen(
            vault = c.vault,
            title = stringResource(R.string.lock_choose_title),
            intro = stringResource(R.string.lock_choose_intro, LockVault.PIN_MIN),
            verifyCurrent = false,
            cancellable = true,
            onDone = { pin -> c.enableLock(pin); lock.request = null },
            onCancel = { lock.request = null },
        )
        PinRequest.CHANGE -> PinSetupScreen(
            vault = c.vault,
            title = stringResource(R.string.lock_change_title),
            intro = stringResource(R.string.lock_change_intro, LockVault.PIN_MIN),
            verifyCurrent = true,
            cancellable = true,
            onDone = { pin ->
                // Locked meanwhile: the old PIN stays, and saying nothing would look as if the new one counts.
                check(withContext(Dispatchers.Default) { c.vault.changePin(pin) }) { "locked" }
                lock.request = null
            },
            onCancel = { lock.request = null },
        )
        PinRequest.DISABLE -> PinSetupScreen(
            vault = c.vault,
            title = stringResource(R.string.lock_disable_title),
            intro = stringResource(R.string.lock_disable_intro),
            verifyCurrent = true,
            verifyOnly = true,
            cancellable = true,
            onDone = { c.disableLock(); lock.request = null },
            onCancel = { lock.request = null },
        )
        // With the PIN first: an app left open must not let somebody else's finger in for good.
        PinRequest.FINGERPRINT -> PinSetupScreen(
            vault = c.vault,
            title = stringResource(R.string.lock_fingerprint_enable_title),
            intro = "",
            verifyCurrent = true,
            verifyOnly = true,
            cancellable = true,
            checkPin = c.vault::allowFingerprint,
            failed = R.string.lock_fingerprint_setup_failed,
            onDone = {
                // A fresh key each time, bound to the fingerprints the phone knows now.
                val cipher = checkNotNull(withContext(Dispatchers.Default) { c.vault.biometricEnrolCipher() })
                lock.biometricPrompt(
                    checkNotNull(context.findActivity()), texts.getString(R.string.lock_fingerprint_enable_title), cipher,
                    subtitle = texts.getString(R.string.lock_fingerprint_enable_subtitle),
                    onError = { if (it != null) Toast.makeText(context, it, Toast.LENGTH_LONG).show() },
                ) { unlocked ->
                    if (!c.vault.finishBiometricEnrol(unlocked)) Toast.makeText(context, R.string.lock_fingerprint_setup_failed, Toast.LENGTH_SHORT).show()
                }
                lock.request = null
            },
            onCancel = { lock.request = null },
        )
    }
}

/** Shown once after updating from the old app lock: a PIN has to be chosen before going on. */
@Composable
fun MandatoryPinScreen() {
    val c = LocalContext.current.container
    PinSetupScreen(
        vault = c.vault,
        title = stringResource(R.string.lock_choose_title),
        intro = stringResource(R.string.lock_migrate_intro),
        verifyCurrent = false,
        cancellable = false,
        onDone = { pin -> c.enableLock(pin) },
        onCancel = {},
    )
}

/**
 * Choosing a PIN (twice), changing it (current, then new twice) or confirming it, to turn the lock off or the fingerprint
 * on. [onDone] runs in a coroutine; when it fails, the page stays and says [failed]. While a PIN is checked or saved, Back
 * and Cancel do nothing: it would go on underneath, and count.
 */
@Composable
private fun PinSetupScreen(
    vault: LockVault,
    title: String,
    intro: String,
    verifyCurrent: Boolean,
    cancellable: Boolean,
    onDone: suspend (String) -> Unit,
    onCancel: () -> Unit,
    verifyOnly: Boolean = false,
    checkPin: (String) -> LockVault.PinResult = vault::unlockWithPin,
    failed: Int = if (verifyOnly) R.string.lock_off_failed else R.string.lock_save_failed,
) {
    val activity = LocalContext.current.findActivity()
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val shake = remember { Animatable(0f) }
    // 0 = current PIN, 1 = new PIN, 2 = repeat new PIN
    var step by remember { mutableIntStateOf(if (verifyCurrent) 0 else 1) }
    var pin by remember { mutableStateOf("") }
    var first by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    // Only checking the current PIN waits; choosing a new one after the lock was opened another way does not.
    var lockout by remember { mutableLongStateOf(if (verifyCurrent) vault.lockoutRemaining() else 0L) }

    LaunchedEffect(lockout > 0) {
        while (lockout > 0) {
            delay(500)
            lockout = vault.lockoutRemaining()
        }
    }

    BackHandler {
        if (busy) return@BackHandler
        if (cancellable) onCancel() else activity?.moveTaskToBack(true)
    }

    fun wrong(text: Int) {
        message = text
        pin = ""
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch { for (x in listOf(18f, -14f, 10f, -6f, 0f)) shake.animateTo(x, tween(45)) }
    }

    fun finish(newPin: String) {
        busy = true
        saving = true
        scope.launch {
            runCatching { onDone(newPin) }.onFailure {
                busy = false
                saving = false
                wrong(failed)
            }
        }
    }

    fun next() {
        if (busy || lockout > 0) return
        when (step) {
            0 -> {
                if (pin.length < LockVault.PIN_MIN) return
                val entered = pin
                busy = true
                scope.launch {
                    val result = withContext(Dispatchers.Default) { checkPin(entered) }
                    busy = false
                    if (result == LockVault.PinResult.Ok) {
                        pin = ""
                        message = null
                        if (verifyOnly) finish(entered) else step = 1
                    } else {
                        lockout = vault.lockoutRemaining()
                        wrong(if (result == LockVault.PinResult.NotTried) R.string.lock_no_answer else R.string.lock_wrong_pin)
                    }
                }
            }
            1 -> {
                if (pin.length < LockVault.PIN_MIN) return
                if (pin.toSet().size == 1 || "0123456789012".contains(pin) || "9876543210987".contains(pin)) {
                    wrong(R.string.lock_too_easy)
                    return
                }
                first = pin
                pin = ""
                message = null
                step = 2
            }
            else -> {
                if (pin != first) {
                    first = ""
                    step = 1
                    wrong(R.string.lock_mismatch)
                    return
                }
                finish(pin)
            }
        }
    }

    LockCover {
        PinPad(
            title = title,
            message = when {
                saving -> stringResource(R.string.lock_saving)
                lockout > 0 -> stringResource(R.string.lock_too_many, ((lockout + 999) / 1000).toInt())
                message != null -> stringResource(message!!)
                step == 0 -> stringResource(R.string.lock_current_pin)
                step == 1 -> intro
                else -> stringResource(R.string.lock_repeat_pin)
            },
            isError = !saving && (lockout > 0 || message != null),
            pin = pin,
            shake = shake.value,
            checking = busy,
            enabled = !busy && lockout == 0L,
            onDigit = { d -> if (pin.length < LockVault.PIN_MAX) { message = null; pin += d } },
            onBackspace = { pin = pin.dropLast(1) },
            onConfirm = ::next,
            showConfirm = pin.length >= LockVault.PIN_MIN,
            confirmLabel = stringResource(if (step == 2 || (step == 0 && verifyOnly)) R.string.lock_done else R.string.lock_next),
        ) {
            if (cancellable) TextButton(onClick = onCancel, enabled = !busy) { Text(stringResource(R.string.lock_cancel), color = CtrlColors.Muted) }
        }
    }
}

@Composable
private fun PinPad(
    title: String,
    message: String,
    isError: Boolean,
    pin: String,
    shake: Float,
    checking: Boolean,
    enabled: Boolean,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onConfirm: () -> Unit,
    showConfirm: Boolean,
    confirmLabel: String = stringResource(R.string.lock_ok),
    onFingerprint: (() -> Unit)? = null,
    bottom: @Composable () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    fun digit(d: Char) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onDigit(d)
    }
    BoxWithConstraints(Modifier.fillMaxSize().systemBarsPadding()) {
        // Low and wide (the phone on its side): the digits next to the dots, or they would be below the edge.
        val low = maxHeight < 480.dp && maxWidth > maxHeight
        val gap = if (low) 8.dp else 12.dp
        val head: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
                if (!low) {
                    Spacer(Modifier.height(48.dp))
                    LockBadge()
                    Spacer(Modifier.height(28.dp))
                }
                CtrlLabel("VKNXWorks · Ctrl")
                Spacer(Modifier.height(8.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 36.sp, lineHeight = 40.sp, letterSpacing = (-0.035).em),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isError) CtrlColors.Error else CtrlColors.Muted,
                    textAlign = TextAlign.Center,
                    minLines = 2,
                    modifier = Modifier.widthIn(max = 340.dp).keepsHeight(),
                )
                Spacer(Modifier.height(28.dp))
                Box(Modifier.height(20.dp).offset { IntOffset(shake.roundToInt(), 0) }, contentAlignment = Alignment.Center) {
                    if (checking) CircularProgressIndicator(Modifier.size(20.dp), color = CtrlColors.AccentText, strokeWidth = 2.dp)
                    else Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        repeat(maxOf(pin.length, LockVault.PIN_MIN)) { i ->
                            val shape = RoundedCornerShape(5.dp)
                            Box(
                                Modifier.size(14.dp).clip(shape)
                                    .then(if (i < pin.length) Modifier.background(CtrlColors.Accent) else Modifier.border(2.dp, CtrlColors.PinEmpty, shape)),
                            )
                        }
                    }
                }
            }
        }
        val keys: @Composable () -> Unit = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Column(Modifier.widthIn(max = 360.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
                    listOf("123", "456", "789").forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            row.forEach { d -> DigitKey(d.toString(), enabled, Modifier.weight(1f)) { digit(d) } }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        // Left: fingerprint when it's on, otherwise OK / Next once enough digits are in.
                        val keyMod = Modifier.weight(1f)
                        when {
                            onFingerprint != null && !showConfirm -> PadKey(
                                keyMod,
                                enabled = true,
                                border = CtrlColors.AccentText,
                                container = Color.Transparent,
                                label = stringResource(R.string.lock_use_fingerprint),
                                onClick = onFingerprint,
                            ) { Icon(Icons.Outlined.Fingerprint, null, Modifier.size(26.dp), tint = CtrlColors.AccentText) }
                            else -> PadKey(
                                keyMod,
                                enabled = enabled && showConfirm,
                                border = if (enabled && showConfirm) CtrlColors.Accent else Color.Transparent,
                                container = if (enabled && showConfirm) CtrlColors.Accent else Color.Transparent,
                                label = confirmLabel,
                                onClick = onConfirm,
                            ) {
                                if (showConfirm) Text(confirmLabel.uppercase(), style = CtrlType.Label.copy(fontWeight = FontWeight.SemiBold), color = CtrlColors.OnAccent, maxLines = 1, overflow = TextOverflow.Ellipsis, autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = (CtrlType.Label.copy(fontWeight = FontWeight.SemiBold)).fontSize * 0.6f, maxFontSize = (CtrlType.Label.copy(fontWeight = FontWeight.SemiBold)).fontSize, stepSize = 1.sp))
                            }
                        }
                        DigitKey("0", enabled, Modifier.weight(1f)) { digit('0') }
                        PadKey(
                            Modifier.weight(1f),
                            enabled = enabled && pin.isNotEmpty(),
                            border = Color.Transparent,
                            container = Color.Transparent,
                            label = stringResource(R.string.lock_delete),
                            onClick = onBackspace,
                        ) { Icon(Icons.AutoMirrored.Outlined.Backspace, null, Modifier.size(24.dp), tint = CtrlColors.Muted) }
                    }
                    // Both a fingerprint and an OK key: OK gets its own row so neither goes missing.
                    if (onFingerprint != null && showConfirm) {
                        PillButton(confirmLabel, onClick = onConfirm, enabled = enabled, modifier = Modifier.fillMaxWidth())
                    }
                }
                Spacer(Modifier.height(if (low) 4.dp else 16.dp))
                bottom()
            }
        }
        if (low) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp), contentAlignment = Alignment.Center) { head(Modifier.fillMaxWidth()) }
                Box(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    CompositionLocalProvider(LocalKeyHeight provides 56.dp) { keys() }
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                head(Modifier)
                Spacer(Modifier.height(44.dp))
                keys()
            }
        }
    }
}

/** As tall as the tallest it was at this width: a long message that goes away at the first digit doesn't move the keys under your finger. */
@Composable
internal fun Modifier.keepsHeight(): Modifier {
    val was = remember { TallestAtWidth() }
    return layout { content, room ->
        val p = content.measure(room)
        layout(p.width, was.with(room.maxWidth, p.height)) { p.place(0, 0) }
    }
}

internal class TallestAtWidth {
    private var width = -1
    private var height = 0

    fun with(atWidth: Int, tall: Int): Int {
        height = if (atWidth == width) maxOf(height, tall) else tall
        width = atWidth
        return height
    }
}

/** How tall the keys are: lower when the phone is on its side. */
private val LocalKeyHeight = compositionLocalOf { 68.dp }

/** A keypad key: 68dp tall, 22dp corners. */
@Composable
private fun PadKey(
    modifier: Modifier,
    enabled: Boolean,
    border: Color,
    container: Color,
    label: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .height(LocalKeyHeight.current)
            .background(container, shape)
            .border(1.dp, border, shape)
            // After the background: drawn inside the clip, it was gone once a pressed key had been disabled and enabled again.
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun DigitKey(label: String, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .height(LocalKeyHeight.current)
            .background(CtrlColors.Surface, shape)
            .border(1.dp, CtrlColors.CardBorder, shape)
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = CtrlType.Mono.copy(fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.Medium),
            color = if (enabled) CtrlColors.Text else CtrlColors.Stopped,
        )
    }
}

/** After "Forgot PIN?": a server couldn't be told that this phone signed out, so it can still list it. */
@Composable
fun NotSignedOutNotice() {
    if (!com.vknxworks.immichctrl.data.lock.LockReset.notice) return
    val context = LocalContext.current
    com.vknxworks.immichctrl.ui.components.CtrlAlertDialog(
        onDismissRequest = { com.vknxworks.immichctrl.data.lock.LockReset.closeNotice(context) },
        title = { Text(stringResource(R.string.lock_reset_server_title)) },
        text = { Text(stringResource(R.string.lock_reset_server_body), Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = { com.vknxworks.immichctrl.data.lock.LockReset.closeNotice(context) }) { Text(stringResource(R.string.lock_ok)) } },
    )
}
