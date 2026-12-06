package com.contextos.app.data.repository

import androidx.room.withTransaction
import com.contextos.app.data.db.ContextDatabase
import com.contextos.app.data.db.dao.EntryDao
import com.contextos.app.data.db.entity.EntryEntity
import com.contextos.app.model.InferenceState
import com.contextos.app.model.OriginDevice
import com.contextos.app.model.SyncState
import com.contextos.app.model.VersionVector
import com.contextos.app.sync.VectorClock
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/**
 * The single write point for `entries` (PLAN.md Fase 3). Enforces the invariants:
 *
 * - **vc_bump atomic** — every write that changes a phone-owned or shared field
 *   bumps `version_vector.phone` inside the same transaction (§5.4);
 * - writes mark the row `MODIFIED` (§5.1);
 * - CAS on `inference_state` (§5.5) is desktop-owned: no bump, no `last_modified`.
 */
class EntryRepository(
    private val db: ContextDatabase,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val dao: EntryDao = db.entryDao()

    /**
     * Creates a local entry. Caller-provided fields are preserved; identity,
     * timestamps, sync metadata and the initial vector clock are decided here
     * (`version_vector.phone = 1`, §5.4 bump-on-create).
     */
    suspend fun create(entry: EntryEntity): EntryEntity {
        val ts = now()
        val withDefaults =
            entry.copy(
                id = entry.id.ifBlank { UUID.randomUUID().toString() },
                createdAt = if (entry.createdAt == 0L) ts else entry.createdAt,
                inferenceState = entry.inferenceState,
                syncState = SyncState.LOCAL,
                lastModified = ts,
                createdBy = DEVICE_TAG,
                versionVector = VectorClock.bump(VersionVector.DEFAULT, OriginDevice.PHONE),
            )
        dao.insert(withDefaults)
        return withDefaults
    }

    /**
     * Updates an entry from the local side. Bumps the clock only when a
     * phone-owned or shared field actually changed (§5.4); desktop-owned
     * mutations pass through unchanged.
     */
    suspend fun update(candidate: EntryEntity) {
        db.withTransaction {
            val current =
                checkNotNull(dao.getById(candidate.id)) {
                    "entry ${candidate.id} not found"
                }
            val bump = entryNeedsBump(current, candidate)
            val synced = if (bump) SyncState.MODIFIED else current.syncState
            val clock =
                if (bump) {
                    VectorClock.bump(current.versionVector, OriginDevice.PHONE)
                } else {
                    current.versionVector
                }
            dao.update(
                candidate.copy(
                    versionVector = clock,
                    lastModified = now(),
                    syncState = synced,
                ),
            )
        }
    }

    /**
     * §5.5 — compare-and-set of the inference state. Returns false when another
     * path owns the transition (`INFERENCE_LOCK_BUSY`). Deliberately does NOT
     * bump the clock: `inference_state` is desktop-owned (§5.4).
     */
    suspend fun casInferenceState(
        id: String,
        expected: InferenceState,
        newState: InferenceState,
    ): Boolean = dao.casInferenceState(id, expected, newState) > 0

    fun observeAll(): Flow<List<EntryEntity>> = dao.observeAll()

    suspend fun getById(id: String): EntryEntity? = dao.getById(id)

    suspend fun count(): Int = dao.count()

    private fun entryNeedsBump(
        current: EntryEntity,
        candidate: EntryEntity,
    ): Boolean =
        current.screenshotPath != candidate.screenshotPath ||
            current.userText != candidate.userText ||
            current.sttTranscript != candidate.sttTranscript ||
            current.audioPath != candidate.audioPath ||
            current.filedBy != candidate.filedBy ||
            current.appContext != candidate.appContext ||
            current.retryCount != candidate.retryCount
}
