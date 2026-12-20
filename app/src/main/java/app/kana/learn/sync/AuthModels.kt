package app.kana.learn.sync

data class KanaAuthUser(
    val uid: String,
    val displayName: String,
    val email: String,
    val photoUrl: String? = null,
) {
    val avatarInitial: String
        get() = (displayName.firstOrNull() ?: email.firstOrNull() ?: 'K').uppercaseChar().toString()
}

enum class SyncStatus {
    OFFLINE_LOCAL,
    SYNCING,
    SYNCED,
    ERROR,
}

data class CloudSyncUiState(
    val user: KanaAuthUser? = null,
    val status: SyncStatus = SyncStatus.OFFLINE_LOCAL,
    val lastSyncedAtMs: Long? = null,
    val syncedCardCount: Int = 0,
    val errorMessage: String? = null,
    val signInInProgress: Boolean = false,
    val deleteInProgress: Boolean = false,
) {
    val isSignedIn: Boolean
        get() = user != null
}
