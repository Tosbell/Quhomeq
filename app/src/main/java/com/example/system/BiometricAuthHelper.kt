package com.example.system

import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat

/**
 * Zero-dependency native Biometric / Device Credential authenticator for protecting hidden apps.
 * Uses Android's built-in BiometricPrompt on API 28+ and falls back cleanly if no device lock is enrolled.
 */
object BiometricAuthHelper {

    fun isDeviceSecured(context: Context): Boolean {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        return km?.isDeviceSecure == true
    }

    fun authenticate(
        context: Context,
        title: String = "Unlock Hidden Apps",
        subtitle: String = "Verify your identity to view hidden apps",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            // Below API 28 without extra androidx.biometric dependency, allow access if unlocked
            onSuccess()
            return
        }

        if (!isDeviceSecured(context)) {
            onSuccess()
            return
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bm = context.getSystemService(BiometricManager::class.java)
                val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
                val canAuth = bm?.canAuthenticate(authenticators) ?: BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED
                if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
                    onSuccess()
                    return
                }
            }

            val builder = BiometricPrompt.Builder(context)
                .setTitle(title)
                .setSubtitle(subtitle)

            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    builder.setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    )
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    @Suppress("DEPRECATION")
                    builder.setDeviceCredentialAllowed(true)
                }
                else -> {
                    builder.setNegativeButton("Cancel", ContextCompat.getMainExecutor(context)) { _, _ ->
                        onError("Authentication cancelled")
                    }
                }
            }

            val prompt = builder.build()
            val cancellationSignal = CancellationSignal()
            DynamicIslandBiometricBridge.onScanning(title = title, subtitle = "Verifying identity…")
            prompt.authenticate(
                cancellationSignal,
                ContextCompat.getMainExecutor(context),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        DynamicIslandBiometricBridge.onVerified(title = title, subtitle = "Verified")
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        val msg = errString?.toString()?.ifBlank { "Authentication cancelled" } ?: "Authentication cancelled"
                        DynamicIslandBiometricBridge.onFailed(title = title, subtitle = msg)
                        onError(msg)
                    }

                    override fun onAuthenticationFailed() {
                        DynamicIslandBiometricBridge.onFailed(title = title, subtitle = "Not recognized · Try again")
                    }
                }
            )
        } catch (_: Throwable) {
            DynamicIslandBiometricBridge.onFailed(title = title, subtitle = "Biometric prompt unavailable")
            onError("Biometric prompt unavailable")
        }
    }
}
