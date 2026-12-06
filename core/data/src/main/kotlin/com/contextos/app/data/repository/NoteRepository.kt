package com.contextos.app.data.repository

import androidx.room.withTransaction
import com.contextos.app.data.db.ContextDatabase
import com.contextos.app.data.db.dao.NoteDao
import com.contextos.app.data.db.entity.NoteEntity
import com.contextos.app.model.OriginDevice
import com.contextos.app.model.SyncState
import com.contextos.app.model.VersionVector
import com.contextos.app.sync.VectorClock
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/**
 * Single write point for `notes` (PLAN.md Fase 3): same invariants as
 * [EntryRepository] — `vc_bump` atomic on every write that changes a
 * phone-owned (`title`, `body`) or shared (`linkedEntryId`, `updatedAt`)
 * field, rows marked `MODIFIED` (§5.4, §5.1).
 */
class NoteRepository(
    private val db: ContextDatabase,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val dao: NoteDao = db.noteDao()

    suspend fun create(note: NoteEntity): NoteEntity {
        val ts = now()
        val withDefaults =
            note.copy(
                id = note.id.ifBlank { UUID.randomUUID().toString() },
                createdAt = if (note.createdAt == 0L) ts else note.createdAt,
                updatedAt = if (note.updatedAt == 0L) ts else note.updatedAt,
                syncState = SyncState.LOCAL,
                lastModified = ts,
                createdBy = DEVICE_TAG,
                versionVector = VectorClock.bump(VersionVector.DEFAULT, OriginDevice.PHONE),
            )
        dao.insert(withDefaults)
        return withDefaults
    }

    suspend fun update(candidate: NoteEntity) {
        db.withTransaction {
            val current =
                checkNotNull(dao.getById(candidate.id)) {
                    "note ${candidate.id} not found"
                }
            val bump = noteNeedsBump(current, candidate)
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

    fun observeAll(): Flow<List<NoteEntity>> = dao.observeAll()

    suspend fun getById(id: String): NoteEntity? = dao.getById(id)

    suspend fun count(): Int = dao.count()

    private fun noteNeedsBump(
        current: NoteEntity,
        candidate: NoteEntity,
    ): Boolean =
        current.title != candidate.title ||
            current.body != candidate.body ||
            current.linkedEntryId != candidate.linkedEntryId ||
            current.updatedAt != candidate.updatedAt
}
