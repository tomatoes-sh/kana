package app.kana.learn.sync

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await

sealed class GoogleSignInOutcome {
    data class SignedIn(val user: KanaAuthUser) : GoogleSignInOutcome()
    data object Canceled : GoogleSignInOutcome()
    data class NeedsLegacyIntent(val intent: Intent) : GoogleSignInOutcome()
    data class Failure(val message: String) : GoogleSignInOutcome()
}

/**
 * Handles Google Sign-In via Android Credential Manager (primary) with automatic
 * legacy GoogleSignInClient fallback for MIUI / Android 10-12 devices lacking
 * Credential Manager providers.
 */
class GoogleAuthClient(private val appContext: Context) {

    fun isFirebaseReady(): Boolean = runCatching {
        FirebaseApp.getApps(appContext).isNotEmpty()
    }.getOrDefault(false)

    fun currentUser(): KanaAuthUser? {
        if (!isFirebaseReady()) return null
        return runCatching { FirebaseAuth.getInstance().currentUser?.toKanaUser() }.getOrNull()
    }

    fun resolveWebClientId(): String? {
        val resId = appContext.resources.getIdentifier(
            "default_web_client_id",
            "string",
            appContext.packageName,
        )
        if (resId == 0) return null
        return runCatching { appContext.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    suspend fun signInWithCredentialManager(activity: Activity): GoogleSignInOutcome {
        if (!isFirebaseReady()) {
            return GoogleSignInOutcome.Failure("Cloud sync is not configured in this build.")
        }
        val webClientId = resolveWebClientId()
            ?: return GoogleSignInOutcome.Failure("Google sign-in client ID is missing.")

        val credentialManager = CredentialManager.create(activity)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(false)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return try {
            val response = credentialManager.getCredential(context = activity, request = request)
            val cred = response.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleToken = GoogleIdTokenCredential.createFrom(cred.data)
                exchangeGoogleIdToken(googleToken.idToken)
            } else {
                GoogleSignInOutcome.Failure("Could not read Google account token. Try again.")
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInOutcome.Canceled
        } catch (_: GetCredentialProviderConfigurationException) {
            buildLegacyFallback(activity, webClientId)
        } catch (_: NoCredentialException) {
            buildLegacyFallback(activity, webClientId)
        } catch (e: GetCredentialException) {
            val msg = e.message.orEmpty()
            if (msg.contains("provider", ignoreCase = true) || msg.contains("no credential", ignoreCase = true)) {
                buildLegacyFallback(activity, webClientId)
            } else {
                GoogleSignInOutcome.Failure("Could not connect to Google. Check internet or continue offline.")
            }
        } catch (_: Exception) {
            GoogleSignInOutcome.Failure("Could not connect to Google. Check internet or continue offline.")
        }
    }

    @Suppress("DEPRECATION")
    private fun buildLegacyFallback(activity: Activity, webClientId: String): GoogleSignInOutcome {
        return runCatching {
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(webClientId)
                .requestEmail()
                .build()
            val client = GoogleSignIn.getClient(activity, gso)
            GoogleSignInOutcome.NeedsLegacyIntent(client.signInIntent)
        }.getOrElse {
            GoogleSignInOutcome.Failure("Google Play services could not open sign-in on this phone.")
        }
    }

    @Suppress("DEPRECATION")
    suspend fun completeLegacySignInResult(data: Intent?): GoogleSignInOutcome {
        if (!isFirebaseReady()) {
            return GoogleSignInOutcome.Failure("Cloud sync is not configured in this build.")
        }
        return try {
            val account = GoogleSignIn.getSignedInAccountFromIntent(data).getResult(ApiException::class.java)
            val idToken = account.idToken
            if (idToken.isNullOrBlank()) {
                GoogleSignInOutcome.Failure("Google did not return an ID token. Try again.")
            } else {
                exchangeGoogleIdToken(idToken)
            }
        } catch (e: ApiException) {
            if (e.statusCode == 12501 || e.statusCode == 16) {
                GoogleSignInOutcome.Canceled
            } else {
                GoogleSignInOutcome.Failure("Google sign-in failed (code ${e.statusCode}). Check internet and retry.")
            }
        } catch (_: Exception) {
            GoogleSignInOutcome.Failure("Could not complete Google sign-in. Try again.")
        }
    }

    private suspend fun exchangeGoogleIdToken(idToken: String): GoogleSignInOutcome {
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = FirebaseAuth.getInstance().signInWithCredential(credential).await()
            val user = authResult.user?.toKanaUser()
                ?: return GoogleSignInOutcome.Failure("Sign-in succeeded, but no user profile was returned.")
            GoogleSignInOutcome.SignedIn(user)
        } catch (_: Exception) {
            GoogleSignInOutcome.Failure("Could not authenticate with Firebase. Check internet and retry.")
        }
    }

    @Suppress("DEPRECATION")
    suspend fun signOut() {
        if (!isFirebaseReady()) return
        runCatching { FirebaseAuth.getInstance().signOut() }
        runCatching {
            CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
        }
        runCatching {
            val webClientId = resolveWebClientId()
            if (webClientId != null) {
                val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestIdToken(webClientId)
                    .requestEmail()
                    .build()
                GoogleSignIn.getClient(appContext, gso).signOut().await()
            }
        }
    }

    /**
     * Checks whether the current Firebase ID token auth timestamp is recent enough for
     * sensitive operations (`user.delete()`) so Firestore data is never wiped before
     * verifying deletion eligibility.
     */
    suspend fun isRecentLoginFresh(maxAgeMs: Long = 4L * 60L * 1000L): Boolean {
        if (!isFirebaseReady()) return true
        val user = FirebaseAuth.getInstance().currentUser ?: return false
        return runCatching {
            val authSec = user.getIdToken(false).await().authTimestamp
            val authMs = authSec * 1000L
            authMs > 0L && (System.currentTimeMillis() - authMs) <= maxAgeMs
        }.getOrDefault(false)
    }

    suspend fun deleteCurrentAuthUser(): Result<Unit> {
        if (!isFirebaseReady()) return Result.success(Unit)
        val user = FirebaseAuth.getInstance().currentUser ?: return Result.success(Unit)
        return try {
            user.delete().await()
            runCatching {
                CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
            }
            Result.success(Unit)
        } catch (_: FirebaseAuthRecentLoginRequiredException) {
            Result.failure(IllegalStateException("Please sign out and sign back in once, then delete your account."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun FirebaseUser.toKanaUser(): KanaAuthUser = KanaAuthUser(
        uid = uid,
        displayName = displayName?.trim().orEmpty().ifBlank { email?.substringBefore('@') ?: "Learner" },
        email = email?.trim().orEmpty(),
        photoUrl = photoUrl?.toString()?.takeIf { it.startsWith("https://") || it.startsWith("http://") },
    )
}
