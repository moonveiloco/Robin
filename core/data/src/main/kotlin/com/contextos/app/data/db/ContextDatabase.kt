package com.contextos.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.contextos.app.data.db.dao.AppSettingsDao
import com.contextos.app.data.db.dao.AuditLogDao
import com.contextos.app.data.db.dao.CollectionDao
import com.contextos.app.data.db.dao.EntryCollectionXrefDao
import com.contextos.app.data.db.dao.EntryDao
import com.contextos.app.data.db.dao.NoteDao
import com.contextos.app.data.db.dao.NudgeFeedbackDao
import com.contextos.app.data.db.dao.NudgeResultDao
import com.contextos.app.data.db.dao.ToolCallDao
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
 * SPECS.md §5.0 — the complete local schema, encrypted via SQLCipher
 * (see [DatabaseFactory]). `version` is the Room migration counter (starts at 1);
 * the logical schema version is [com.contextos.app.model.Protocol.SCHEMA_VERSION].
 *
 * Migration strategy: schema JSON is exported per version and committed
 * (`schemas/`); every bump ships a `Migration` object in `addMigrations` and is
 * covered by MigrationTestHelper (unit + instrumented). No destructive fallback.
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
abstract class ContextDatabase : RoomDatabase() {
    abstract fun entryDao(): EntryDao

    abstract fun collectionDao(): CollectionDao

    abstract fun entryCollectionXrefDao(): EntryCollectionXrefDao

    abstract fun noteDao(): NoteDao

    abstract fun toolCallDao(): ToolCallDao

    abstract fun nudgeResultDao(): NudgeResultDao

    abstract fun nudgeFeedbackDao(): NudgeFeedbackDao

    abstract fun auditLogDao(): AuditLogDao

    abstract fun appSettingsDao(): AppSettingsDao
}
