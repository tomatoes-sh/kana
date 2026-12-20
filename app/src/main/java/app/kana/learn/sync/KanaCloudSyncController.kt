package app.kana.learn.sync

import android.app.Activity
import android.content.Intent
import app.kana.learn.KanaViewModel
import app.kana.learn.audio.FoleySound
import app.kana.learn.audio.HapticCue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Coordinates Google Authentication, non-destructive startup/sign-in merges,
 * debounced background Firestore uploads, manual sync, sign-out, and A17
 * permanent cloud account deletion without bloating KanaViewModel.
 */
class KanaCloudSyncController(
    private val vm: KanaViewModel,
    private val scope: CoroutineScope,
    private val authClient: GoogleAuthClient,
    private val syncService: CloudSyncService,
) {
    private val syncMutex = Mutex()
    private var debounceJob: Job? = null
    private var pendingDeleteReauth: Boolean = false

    private inline fun updateCloudSync(transform: (CloudSyncUiState) -> CloudSyncUiState) {
        vm._uiState.update { prev -> prev.copy(cloudSync = transform(prev.cloudSync)) }
    }

    fun initializeAfterDbReady() {
        val existing = authClient.currentUser() ?: return
        updateCloudSync { it.copy(user = existing, status = SyncStatus.SYNCING, errorMessage = null) }
        scope.launch { pullMergeAndPush(existing, isInitialSignIn = false) }
    }

    fun continueOffline() {
        vm.playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK)
        updateCloudSync { it.copy(errorMessage = null, signInInProgress = false) }
        vm.updateSettings { it.copy(authPromptSeen = true) }
    }

    fun signInWithGoogle(activity: Activity, onLaunchLegacyIntent: (Intent) -> Unit) {
        if (vm._uiState.value.cloudSync.signInInProgress) return
        vm.playFoleyAndHaptic(FoleySound.TICK, HapticCue.SELECT)
        updateCloudSync { it.copy(signInInProgress = true, errorMessage = null) }
        scope.launch {
            val outcome = withContext(Dispatchers.IO) { authClient.signInWithCredentialManager(activity) }
            handleSignInOutcome(outcome, onLaunchLegacyIntent)
        }
    }

    fun handleLegacySignInResult(resultOk: Boolean, data: Intent?) {
        if (!resultOk) {
            updateCloudSync { it.copy(signInInProgress = false, errorMessage = null) }
            return
        }
        scope.launch {
            val outcome = withContext(Dispatchers.IO) { authClient.completeLegacySignInResult(data) }
            handleSignInOutcome(outcome, onLaunchLegacyIntent = {})
        }
    }

    private suspend fun handleSignInOutcome(
        outcome: GoogleSignInOutcome,
        onLaunchLegacyIntent: (Intent) -> Unit,
    ) {
        when (outcome) {
            is GoogleSignInOutcome.SignedIn -> {
                vm.playFoleyAndHaptic(FoleySound.PAID, HapticCue.CORRECT)
                updateCloudSync {
                    it.copy(
                        user = outcome.user,
                        status = SyncStatus.SYNCING,
                        signInInProgress = false,
                        errorMessage = null,
                    )
                }
                pullMergeAndPush(outcome.user, isInitialSignIn = true)
            }
            is GoogleSignInOutcome.NeedsLegacyIntent -> withContext(Dispatchers.Main) {
                onLaunchLegacyIntent(outcome.intent)
            }
            is GoogleSignInOutcome.Canceled -> updateCloudSync {
                it.copy(signInInProgress = false, errorMessage = null)
            }
            is GoogleSignInOutcome.Failure -> {
                vm.playFoleyAndHaptic(FoleySound.BUMP, HapticCue.WRONG)
                updateCloudSync { it.copy(signInInProgress = false, errorMessage = outcome.message) }
            }
        }
    }

    fun scheduleAutoSync(debounceMs: Long = 1500L) {
        val user = vm._uiState.value.cloudSync.user ?: return
        debounceJob?.cancel()
        debounceJob = scope.launch {
            delay(debounceMs)
            uploadCurrentLocalState(user)
        }
    }

    fun syncNow() {
        val user = vm._uiState.value.cloudSync.user ?: return
        vm.playFoleyAndHaptic(FoleySound.TICK, HapticCue.TICK)
        debounceJob?.cancel()
        scope.launch { pullMergeAndPush(user, isInitialSignIn = false) }
    }

    fun flushPendingSync() {
        val user = vm._uiState.value.cloudSync.user ?: return
        if (debounceJob?.isActive == true) {
            debounceJob?.cancel()
            scope.launch { uploadCurrentLocalState(user) }
        }
    }

    fun signOut() {
        val user = vm._uiState.value.cloudSync.user ?: return
        val skipUpload = pendingDeleteReauth
        pendingDeleteReauth = false
        vm.playFoleyAndHaptic(FoleySound.TICK, HapticCue.SELECT)
        debounceJob?.cancel()
        scope.launch {
            if (!skipUpload) uploadCurrentLocalState(user)
            withContext(Dispatchers.IO) { authClient.signOut() }
            updateCloudSync { CloudSyncUiState(user = null, status = SyncStatus.OFFLINE_LOCAL) }
        }
    }

    /** Disconnects cloud sync locally without uploading, so local progress reset never wipes cloud backup. */
    fun disconnectWithoutUpload() {
        debounceJob?.cancel()
        pendingDeleteReauth = false
        if (vm._uiState.value.cloudSync.user == null) return
        updateCloudSync { CloudSyncUiState(user = null, status = SyncStatus.OFFLINE_LOCAL) }
        scope.launch { withContext(Dispatchers.IO) { authClient.signOut() } }
    }

    fun deleteAccountAndCloudData() {
        val user = vm._uiState.value.cloudSync.user ?: return
        if (vm._uiState.value.cloudSync.deleteInProgress) return
        debounceJob?.cancel()
        vm.playFoleyAndHaptic(FoleySound.CLACK, HapticCue.HANKO)
        updateCloudSync { it.copy(deleteInProgress = true, errorMessage = null) }
        scope.launch {
            syncMutex.withLock {
                val fresh = withContext(Dispatchers.IO) { authClient.isRecentLoginFresh() }
                if (!fresh) {
                    pendingDeleteReauth = true
                    updateCloudSync {
                        it.copy(
                            deleteInProgress = false,
                            status = SyncStatus.ERROR,
                            errorMessage = "Sign out and sign back in with Google once, then tap Delete account.",
                        )
                    }
                    return@withLock
                }
                val dataResult = withContext(Dispatchers.IO) { syncService.deleteAllCloudData(user.uid) }
                if (dataResult.isFailure) {
                    updateCloudSync {
                        it.copy(
                            deleteInProgress = false,
                            status = SyncStatus.ERROR,
                            errorMessage = "Could not delete cloud backup right now. Check internet and retry.",
                        )
                    }
                    return@withLock
                }
                val authResult = withContext(Dispatchers.IO) { authClient.deleteCurrentAuthUser() }
                if (authResult.isSuccess) {
                    pendingDeleteReauth = false
                    updateCloudSync { CloudSyncUiState(user = null, status = SyncStatus.OFFLINE_LOCAL) }
                } else {
                    pendingDeleteReauth = true
                    val msg = authResult.exceptionOrNull()?.message
                        ?: "Could not delete Google account link. Sign in again and retry."
                    updateCloudSync { it.copy(deleteInProgress = false, status = SyncStatus.ERROR, errorMessage = msg) }
                }
            }
        }
    }

    fun cancelJobs() {
        debounceJob?.cancel()
    }

    private suspend fun pullMergeAndPush(user: KanaAuthUser, isInitialSignIn: Boolean) {
        syncMutex.withLock {
            updateCloudSync { it.copy(status = SyncStatus.SYNCING, errorMessage = null) }
            val remoteResult = withContext(Dispatchers.IO) { syncService.fetchCloudSnapshot(user.uid) }
            if (remoteResult.isFailure) {
                if (isInitialSignIn) vm.updateSettings { it.copy(authPromptSeen = true) }
                updateCloudSync {
                    it.copy(status = SyncStatus.ERROR, errorMessage = "Signed in, but cloud sync will retry once online.")
                }
                return@withLock
            }

            val remote = remoteResult.getOrNull()
            val mergedToUpload = vm.withDbLock {
                val now = System.currentTimeMillis()
                val local = withContext(Dispatchers.IO) { vm.db.exportSnapshot(now) }
                val finalSnapshot = if (remote == null) {
                    val updatedSettings = local.settings.copy(
                        authPromptSeen = true,
                        settingsUpdatedAt = maxOf(local.settings.settingsUpdatedAt, now),
                    )
                    withContext(Dispatchers.IO) { vm.db.saveSettings(updatedSettings) }
                    local.copy(settings = updatedSettings)
                } else {
                    val merged = CloudSyncMerger.mergeSnapshots(local, remote, now)
                    withContext(Dispatchers.IO) {
                        vm.db.restoreSnapshot(merged)
                        vm.seedInitialDecksIfNeeded()
                    }
                    merged
                }
                vm.refreshFromDbLocked()
                finalSnapshot
            }

            val uploadResult = withContext(Dispatchers.IO) { syncService.uploadCloudSnapshot(user, mergedToUpload) }
            val syncedAt = System.currentTimeMillis()
            uploadResult
                .onSuccess { summary ->
                    updateCloudSync {
                        it.copy(
                            user = user,
                            status = SyncStatus.SYNCED,
                            lastSyncedAtMs = syncedAt,
                            syncedCardCount = summary.srsCardCount,
                            errorMessage = null,
                        )
                    }
                }
                .onFailure {
                    updateCloudSync {
                        it.copy(
                            user = user,
                            status = SyncStatus.ERROR,
                            errorMessage = "Progress saved locally. Cloud sync will retry when online.",
                        )
                    }
                }
        }
    }

    private suspend fun uploadCurrentLocalState(user: KanaAuthUser) {
        syncMutex.withLock {
            updateCloudSync {
                if (it.user?.uid != user.uid) it else it.copy(status = SyncStatus.SYNCING, errorMessage = null)
            }
            val snapshot = vm.withDbLock {
                withContext(Dispatchers.IO) { vm.db.exportSnapshot(System.currentTimeMillis()) }
            }
            val result = withContext(Dispatchers.IO) { syncService.uploadCloudSnapshot(user, snapshot) }
            val syncedAt = System.currentTimeMillis()
            result
                .onSuccess { summary ->
                    updateCloudSync {
                        if (it.user?.uid != user.uid) it
                        else it.copy(
                            status = SyncStatus.SYNCED,
                            lastSyncedAtMs = syncedAt,
                            syncedCardCount = summary.srsCardCount,
                            errorMessage = null,
                        )
                    }
                }
                .onFailure {
                    updateCloudSync {
                        if (it.user?.uid != user.uid) it
                        else it.copy(
                            status = SyncStatus.ERROR,
                            errorMessage = "Offline changes kept on phone. Tap Sync now when online.",
                        )
                    }
                }
        }
    }
}
