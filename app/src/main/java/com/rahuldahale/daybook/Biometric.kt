package com.rahuldahale.daybook

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object Biometric {
    private const val AUTH = BiometricManager.Authenticators.BIOMETRIC_STRONG

    /** True when this phone has a usable fingerprint (or face) enrolled. */
    fun available(a: FragmentActivity): Boolean =
        BiometricManager.from(a).canAuthenticate(AUTH) == BiometricManager.BIOMETRIC_SUCCESS

    /** Shows the system fingerprint sheet. The PIN stays available if the user cancels. */
    fun prompt(a: FragmentActivity, title: String, onOk: () -> Unit) {
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onOk()
        }
        val prompt = BiometricPrompt(a, ContextCompat.getMainExecutor(a), callback)
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle("Daybook")
            .setAllowedAuthenticators(AUTH)
            .setNegativeButtonText("Use PIN")
            .build()
        prompt.authenticate(info)
    }
}
