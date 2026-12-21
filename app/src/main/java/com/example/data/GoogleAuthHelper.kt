package com.example.data

import android.app.Activity
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Holds the short-lived Google OAuth access token strictly in process memory.
 * Never persisted to Room, SharedPreferences, files, or logs.
 */
object GoogleTokenHolder {
    @Volatile
    private var accessToken: String? = null

    fun setToken(token: String?) {
        accessToken = token?.takeIf { it.isNotBlank() }
    }

    fun getToken(): String? = accessToken

    fun hasToken(): Boolean = !accessToken.isNullOrBlank()

    fun clear() {
        accessToken = null
    }
}

sealed class GoogleAuthOutcome {
    data class Authorized(val accessToken: String) : GoogleAuthOutcome()
    data class NeedsConsent(val intentSender: android.content.IntentSender) : GoogleAuthOutcome()
    data class Failed(val message: String) : GoogleAuthOutcome()
}

/**
 * Modern Google Identity AuthorizationClient helper.
 * Requests least-privilege scopes for profile + per-app Drive files + Google Sheets API v4.
 */
object GoogleAuthHelper {

    val REQUIRED_SCOPES: List<Scope> = listOf(
        Scope("openid"),
        Scope("https://www.googleapis.com/auth/userinfo.email"),
        Scope("https://www.googleapis.com/auth/userinfo.profile"),
        Scope("https://www.googleapis.com/auth/spreadsheets"),
        Scope("https://www.googleapis.com/auth/drive.file")
    )

    fun buildAuthorizationRequest(): AuthorizationRequest {
        return AuthorizationRequest.builder()
            .setRequestedScopes(REQUIRED_SCOPES)
            .build()
    }

    suspend fun authorize(activity: Activity): GoogleAuthOutcome {
        return try {
            val result = suspendCancellableCoroutine<AuthorizationResult> { cont ->
                Identity.getAuthorizationClient(activity)
                    .authorize(buildAuthorizationRequest())
                    .addOnSuccessListener { res -> if (cont.isActive) cont.resume(res) }
                    .addOnFailureListener { err -> if (cont.isActive) cont.resumeWithException(err) }
            }
            extractOutcome(result)
        } catch (e: ApiException) {
            GoogleAuthOutcome.Failed(formatApiException(e))
        } catch (e: Exception) {
            GoogleAuthOutcome.Failed(e.message ?: "Google sign-in could not start on this device")
        }
    }

    fun parseConsentResult(context: Context, data: Intent?): GoogleAuthOutcome {
        return try {
            val result = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            extractOutcome(result)
        } catch (e: ApiException) {
            GoogleAuthOutcome.Failed(formatApiException(e))
        } catch (e: Exception) {
            GoogleAuthOutcome.Failed(e.message ?: "Google authorization was cancelled")
        }
    }

    fun clearCachedToken(@Suppress("UNUSED_PARAMETER") context: Context) {
        GoogleTokenHolder.clear()
    }

    private fun extractOutcome(result: AuthorizationResult): GoogleAuthOutcome {
        val token = result.accessToken
        return when {
            result.hasResolution() && result.pendingIntent != null -> {
                GoogleAuthOutcome.NeedsConsent(result.pendingIntent!!.intentSender)
            }
            !token.isNullOrBlank() -> {
                GoogleTokenHolder.setToken(token)
                GoogleAuthOutcome.Authorized(token)
            }
            else -> GoogleAuthOutcome.Failed("Google did not return an access token. Please try again.")
        }
    }

    private fun formatApiException(e: ApiException): String {
        return when (e.statusCode) {
            10 -> "Google Sign-In configuration mismatch (check Android package SHA-1 in Google Cloud OAuth settings)."
            12501 -> "Google sign-in was cancelled."
            7 -> "No internet connection. Please check your network and try again."
            else -> "Google authorization failed (code ${e.statusCode}). Make sure a Google account is signed in on this device."
        }
    }
}
