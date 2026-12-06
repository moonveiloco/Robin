package com.contextos.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.contextos.app.data.db.entity.AppSettingEntity
import com.contextos.app.data.db.entity.AuditLogEntity
import com.contextos.app.data.db.entity.CollectionEntity
import com.contextos.app.data.db.entity.EntryCollectionXrefEntity
import com.contextos.app.data.db.entity.EntryEntity
import com.contextos.app.data.db.entity.NoteEntity
import com.contextos.app.data.db.entity.NudgeFeedbackEntity
import com.contextos.app.data.db.entity.NudgeResultEntity
import com.contextos.app.data.db.entity.ToolCallEntity

/**
 * SPECS.md §5.0 — the complete local schema, encrypted via SQLCipher from Fase 3.
 * `version` is the Room migration counter (starts at 1); the logical schema
 * version is [com.contextos.app.model.Protocol.SCHEMA_VERSION]. DAOs arrive with
 * Fase 3 (PLAN.md).
 */
@Database(
    entities = [
        EntryEntity::class,
        CollectionEntity::class,
        EntryCollectionXrefEntity::class,
        NoteEntity::class,
        ToolCallEntity::class,
        NudgeResultEntity::class,
        NudgeFeedbackEntity::class,
        AuditLogEntity::class,
        AppSettingEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class ContextDatabase : RoomDatabase()
