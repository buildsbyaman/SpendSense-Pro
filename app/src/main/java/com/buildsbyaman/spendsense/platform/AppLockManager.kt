package com.buildsbyaman.spendsense.platform

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal

internal fun isDeviceLockConfigured(context: Context): Boolean {
    val keyguard = context.getSystemService(KeyguardManager::class.java) ?: return false
    return keyguard.isDeviceSecure
}

internal fun authenticateWithDevicePrompt(
    context: Context,
    title: String,
    subtitle: String,
    onSuccess: () -> Unit,
    onError: (String?) -> Unit,
    onFallbackCredentialIntent: (Intent) -> Boolean,
): CancellationSignal? {
    val keyguard = context.getSystemService(KeyguardManager::class.java)
    if (keyguard?.isDeviceSecure != true) {
        onError("Set up an Android screen lock before using App lock.")
        return null
    }

    val cancellation = CancellationSignal()
    val builder = BiometricPrompt.Builder(context)
        .setTitle(title)
        .setSubtitle(subtitle)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        builder.setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL,
        )
    } else {
        @Suppress("DEPRECATION")
        builder.setDeviceCredentialAllowed(true)
    }

    val prompt = try {
        builder.build()
    } catch (_: Exception) {
        if (!launchCredentialFallback(keyguard, title, subtitle, onFallbackCredentialIntent)) {
            onError("Couldn’t open Android authentication on this device.")
        }
        return null
    }

    val callback = object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
            onSuccess()
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
            val shouldFallback = errorCode == BiometricPrompt.BIOMETRIC_ERROR_NO_BIOMETRICS ||
                errorCode == BiometricPrompt.BIOMETRIC_ERROR_HW_NOT_PRESENT ||
                errorCode == BiometricPrompt.BIOMETRIC_ERROR_HW_UNAVAILABLE
            if (shouldFallback && launchCredentialFallback(keyguard, title, subtitle, onFallbackCredentialIntent)) {
                return
            }
            val cancelled = errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED ||
                errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED
            val message = if (cancelled) {
                null
            } else {
                errString?.toString()?.takeIf { it.isNotBlank() } ?: "Authentication failed."
            }
            onError(message)
        }
    }

    return try {
        prompt.authenticate(cancellation, context.mainExecutor, callback)
        cancellation
    } catch (_: Exception) {
        if (!launchCredentialFallback(keyguard, title, subtitle, onFallbackCredentialIntent)) {
            onError("Couldn’t open Android authentication on this device.")
        }
        null
    }
}

@Suppress("DEPRECATION")
private fun launchCredentialFallback(
    keyguard: KeyguardManager,
    title: String,
    subtitle: String,
    onFallbackCredentialIntent: (Intent) -> Boolean,
): Boolean {
    val intent = keyguard.createConfirmDeviceCredentialIntent(title, subtitle) ?: return false
    return onFallbackCredentialIntent(intent)
}
