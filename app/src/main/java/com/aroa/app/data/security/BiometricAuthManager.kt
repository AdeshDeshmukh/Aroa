package com.aroa.app.data.security

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.aroa.app.R

class BiometricAuthManager(
    private val context: Context
) {

    private val authenticators =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL

    fun usesLegacyDeviceCredential(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.R

    private val keyguardManager: KeyguardManager?
        get() = context.getSystemService(KeyguardManager::class.java)

    fun canAuthenticate(): Boolean {
        return try {
            if (usesLegacyDeviceCredential()) {
                keyguardManager?.isDeviceSecure == true
            } else {
                BiometricManager.from(context).canAuthenticate(authenticators) ==
                    BiometricManager.BIOMETRIC_SUCCESS
            }
        } catch (_: Exception) {
            false
        }
    }

    @Suppress("DEPRECATION")
    fun createLegacyUnlockIntent(): Intent? = keyguardManager?.createConfirmDeviceCredentialIntent(
        context.getString(R.string.biometric_prompt_title),
        context.getString(R.string.biometric_prompt_subtitle)
    )

    fun unavailableMessage(): String = context.getString(R.string.app_lock_unavailable)

    fun createPrompt(
        activity: FragmentActivity,
        onSuccess: () -> Unit,
        onError: (CharSequence) -> Unit
    ): BiometricPrompt = BiometricPrompt(
        activity,
        ContextCompat.getMainExecutor(activity),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                onError(errString)
            }
        }
    )

    fun authenticate(prompt: BiometricPrompt) {
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(context.getString(R.string.biometric_prompt_title))
            .setSubtitle(context.getString(R.string.biometric_prompt_subtitle))
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(promptInfo)
    }
}
