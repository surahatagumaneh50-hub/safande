package com.example.sync

import com.example.data.BackupBundle

enum class SyncConflictResolution(val code: String, val label: String) {
    KEEP_NEWEST("newest", "Keep newest"),
    KEEP_LOCAL("local", "Always keep local"),
    KEEP_CLOUD("cloud", "Always keep cloud");

    companion object {
        fun fromCode(code: String?): SyncConflictResolution =
            entries.firstOrNull { it.code == code } ?: KEEP_NEWEST
    }
}

sealed interface SyncState {
    data object LocalOnly : SyncState
    data class Ready(val accountLabel: String, val lastSyncedAt: Long?) : SyncState
    data object Syncing : SyncState
    data class Error(val message: String) : SyncState
}

data class SyncReport(
    val uploadedCount: Int,
    val downloadedCount: Int,
    val conflictsResolved: Int,
    val syncedAt: Long
)

interface CloudSyncProvider {
    val isConfigured: Boolean
    val state: SyncState
    suspend fun signIn(): Result<String>
    suspend fun signOut()
    suspend fun uploadBackup(bundle: BackupBundle, userConfirmed: Boolean): Result<SyncReport>
    suspend fun downloadBackup(resolution: SyncConflictResolution): Result<BackupBundle>
}

/**
 * Default offline-only provider keeping Room as the sole source of truth until the user
 * connects an optional cloud backup backend. Never uploads data automatically.
 */
class LocalOnlyCloudSyncProvider : CloudSyncProvider {
    override val isConfigured: Boolean = false
    override val state: SyncState = SyncState.LocalOnly

    override suspend fun signIn(): Result<String> = Result.failure(
        IllegalStateException("Cloud backup is optional and not configured yet. Use local JSON backup in Settings.")
    )

    override suspend fun signOut() = Unit

    override suspend fun uploadBackup(bundle: BackupBundle, userConfirmed: Boolean): Result<SyncReport> =
        Result.failure(
            IllegalStateException("No cloud account connected. Documents remain strictly offline on this device.")
        )

    override suspend fun downloadBackup(resolution: SyncConflictResolution): Result<BackupBundle> =
        Result.failure(
            IllegalStateException("No cloud account connected. Use local JSON Restore instead.")
        )
}
