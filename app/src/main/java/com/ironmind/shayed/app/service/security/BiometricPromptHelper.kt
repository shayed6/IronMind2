package com.ironmind.shayed.app.service.security

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.ironmind.shayed.app.R

object BiometricPromptHelper {

    fun allowedAuthenticators(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            // API 26-29: BIOMETRIC_STRONG or DEVICE_CREDENTIAL throws IllegalArgumentException on API 28-29;
            // BIOMETRIC_WEAK or DEVICE_CREDENTIAL is supported across API < 30.
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        }
    }

    fun checkBiometricAvailability(context: Context): BiometricAvailability {
        val biometricManager = BiometricManager.from(context)
        val result = biometricManager.canAuthenticate(allowedAuthenticators())
        return when (result) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.READY
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NONE_ENROLLED
            else -> {
                // Check biometric-only fallback if device credential query returned unsupported on an OEM ROM
                val biometricOnly = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                when (biometricOnly) {
                    BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.READY
                    BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NONE_ENROLLED
                    else -> BiometricAvailability.UNAVAILABLE
                }
            }
        }
    }

    fun launchBiometricPrompt(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onPromptVisibilityChanged: (Boolean) -> Unit = {},
        onSuccess: () -> Unit,
        onError: (message: String, isCancelled: Boolean) -> Unit
    ) {
        val availability = checkBiometricAvailability(activity)
        if (availability == BiometricAvailability.NONE_ENROLLED) {
            onError(activity.getString(R.string.biometric_setup_required_msg), false)
            return
        }
        if (availability == BiometricAvailability.UNAVAILABLE) {
            onError(activity.getString(R.string.biometric_status_unavailable), false)
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onPromptVisibilityChanged(false)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    onPromptVisibilityChanged(false)
                    when (errorCode) {
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_CANCELED,
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON -> {
                            onError(activity.getString(R.string.biometric_auth_cancelled), true)
                        }
                        BiometricPrompt.ERROR_LOCKOUT,
                        BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> {
                            onError(activity.getString(R.string.biometric_auth_lockout), false)
                        }
                        BiometricPrompt.ERROR_NO_BIOMETRICS,
                        BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL -> {
                            onError(activity.getString(R.string.biometric_setup_required_msg), false)
                        }
                        else -> {
                            val fallback = if (errString.isNotBlank()) {
                                errString.toString()
                            } else {
                                activity.getString(R.string.biometric_auth_failed)
                            }
                            onError(fallback, false)
                        }
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError(activity.getString(R.string.biometric_auth_failed), false)
                }
            }
        )

        onPromptVisibilityChanged(true)
        try {
            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setConfirmationRequired(false)
                .setAllowedAuthenticators(allowedAuthenticators())
                .build()
            prompt.authenticate(promptInfo)
        } catch (_: IllegalArgumentException) {
            // Fallback to biometric-only prompt with explicit cancel button if OEM rejects DEVICE_CREDENTIAL combo
            try {
                val fallbackInfo = BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setConfirmationRequired(false)
                    .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                    .setNegativeButtonText(activity.getString(R.string.biometric_prompt_cancel))
                    .build()
                prompt.authenticate(fallbackInfo)
            } catch (e: Exception) {
                onPromptVisibilityChanged(false)
                onError(activity.getString(R.string.biometric_status_unavailable), false)
            }
        }
    }

    fun openBiometricEnrollSettings(context: Context) {
        val enrollIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                putExtra(
                    Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
        val fallbackIntent = Intent(Settings.ACTION_SECURITY_SETTINGS)

        val target = if (enrollIntent.resolveActivity(context.packageManager) != null) {
            enrollIntent
        } else {
            fallbackIntent
        }
        target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(target) }
    }
}

tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}
