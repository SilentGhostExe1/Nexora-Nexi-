package com.example.core

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ApiException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

data class AuthFailureInfo(
    val message: String,
    val showShaDiagnostic: Boolean = false,
)

object AppSignatureHelper {
    fun getAppSha1(context: Context): String? = getSigningDigest(context, "SHA-1")

    fun getAppSha256(context: Context): String? = getSigningDigest(context, "SHA-256")

    @Suppress("DEPRECATION")
    private fun getSigningDigest(context: Context, algorithm: String): String? {
        return try {
            val pm = context.packageManager
            val pkg = context.packageName
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo ?: return null
                if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
            } else {
                pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES).signatures
            }
            val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return null
            val digest = MessageDigest.getInstance(algorithm).digest(certBytes)
            digest.joinToString(":") { byte -> "%02X".format(byte) }
        } catch (e: Exception) {
            Log.w("AppSignatureHelper", "Unable to read $algorithm signature: ${e.message}")
            null
        }
    }
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private fun hasValidGoogleServicesConfig(context: Context): Boolean {
    val apiKeyResId = context.resources.getIdentifier("google_api_key", "string", context.packageName)
    if (apiKeyResId != 0) {
        val apiKey = runCatching { context.getString(apiKeyResId) }.getOrDefault("")
        if (apiKey.isBlank() || apiKey.contains("SET_GOOGLE_SERVICES_JSON", ignoreCase = true)) {
            return false
        }
    }
    return true
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    if (!hasValidGoogleServicesConfig(context)) {
        onUnauthenticated()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    if (clientId.isBlank()) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    strings: LocalizedStrings,
    onAuthSuccess: () -> Unit,
    onAuthError: (AuthFailureInfo) -> Unit,
    scope: CoroutineScope,
) {
    val activity = context.findActivity() ?: run {
        onAuthError(AuthFailureInfo(strings.authErrorConfigMissing, showShaDiagnostic = false))
        return
    }
    if (!hasValidGoogleServicesConfig(context)) {
        onAuthError(AuthFailureInfo(strings.authErrorConfigMissing, showShaDiagnostic = true))
        return
    }
    val playAvailability = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(activity)
    if (playAvailability != ConnectionResult.SUCCESS) {
        onAuthError(AuthFailureInfo(strings.authErrorPlayServices, showShaDiagnostic = false))
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError(AuthFailureInfo(strings.authErrorConfigMissing, showShaDiagnostic = true))
        return
    }
    if (clientId.isBlank()) {
        onAuthError(AuthFailureInfo(strings.authErrorConfigMissing, showShaDiagnostic = true))
        return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError(AuthFailureInfo(strings.authErrorConfigMissing, showShaDiagnostic = true))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In interrupted or cancelled: ${e.message}", e)
            val detail = (e.message ?: "").lowercase()
            val isShaOrDevError = detail.contains("28444") ||
                detail.contains("developer") ||
                detail.contains("blocked") ||
                detail.contains("config") ||
                detail.contains("10:") ||
                detail.contains("failed")
            onAuthError(
                AuthFailureInfo(
                    message = if (isShaOrDevError) strings.authErrorShaMismatch else strings.authErrorInterrupted,
                    showShaDiagnostic = true,
                )
            )
        } catch (e: NoCredentialException) {
            Log.w("Auth", "NoCredentialException: ${e.message}", e)
            onAuthError(AuthFailureInfo(strings.authErrorNoAccount, showShaDiagnostic = true))
        } catch (e: GetCredentialProviderConfigurationException) {
            Log.e("Auth", "Credential provider config error: ${e.message}", e)
            onAuthError(AuthFailureInfo(strings.authErrorConfigMissing, showShaDiagnostic = true))
        } catch (e: GetCredentialException) {
            Log.e("Auth", "GetCredentialException (${e.type}): ${e.message}", e)
            onAuthError(classifyAuthException(e, strings))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(classifyAuthException(e, strings))
        }
    }
}

private fun classifyAuthException(
    error: Throwable,
    strings: LocalizedStrings,
): AuthFailureInfo {
    val chainText = generateSequence(error) { it.cause }
        .mapNotNull { it.message }
        .joinToString(" | ")
        .lowercase()

    val apiCode = generateSequence(error) { it.cause }
        .filterIsInstance<ApiException>()
        .firstOrNull()
        ?.statusCode

    if (error is FirebaseNetworkException || chainText.contains("network") || chainText.contains("timeout") || apiCode == 7) {
        return AuthFailureInfo(strings.authErrorNetwork, showShaDiagnostic = false)
    }

    if (apiCode == 10 ||
        apiCode == 12500 ||
        chainText.contains("28444") ||
        chainText.contains("developer") ||
        chainText.contains("sha") ||
        chainText.contains("signature") ||
        chainText.contains("client_id") ||
        chainText.contains("unregistered")
    ) {
        return AuthFailureInfo(strings.authErrorShaMismatch, showShaDiagnostic = true)
    }

    if (error is FirebaseAuthException) {
        val detail = "${error.errorCode}: ${error.localizedMessage ?: strings.authErrorConfigMissing}"
        return AuthFailureInfo(detail, showShaDiagnostic = true)
    }

    val fallback = error.localizedMessage?.takeIf { it.isNotBlank() } ?: strings.authErrorInterrupted
    return AuthFailureInfo(fallback, showShaDiagnostic = true)
}

fun performSignOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
