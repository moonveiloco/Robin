package com.contextos.app.data.db

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
internal data class SchemaFile(
    val formatVersion: Int,
    val database: DatabaseSchema,
)

@Serializable
internal data class DatabaseSchema(
    val version: Int,
    val identityHash: String,
    val entities: List<EntitySchema> = emptyList(),
)

@Serializable
internal data class EntitySchema(
    val tableName: String,
    val fields: List<FieldSchema> = emptyList(),
    val primaryKey: PrimaryKeySchema = PrimaryKeySchema(),
    val foreignKeys: List<ForeignKeySchema> = emptyList(),
)

@Serializable
internal data class FieldSchema(
    val columnName: String,
    val affinity: String,
    val notNull: Boolean = false,
    val defaultValue: String? = null,
)

@Serializable
internal data class PrimaryKeySchema(
    val columnNames: List<String> = emptyList(),
    val autoGenerate: Boolean = false,
)

@Serializable
internal data class ForeignKeySchema(
    val table: String,
    val onDelete: String,
    val onUpdate: String,
    val columns: List<String> = emptyList(),
    val referencedColumns: List<String> = emptyList(),
)

@Serializable
internal data class FkSpec(
    val table: String,
    val column: String,
    val parent: String,
    val onDelete: String,
)

private const val SCHEMA_JSON_PATH = "schemas/com.contextos.app.data.db.ContextDatabase/1.json"

private const val MAX_PARENT_DIRS = 5

/**
 * Sanity check of the compiled Room schema (schemas/…/1.json) against SPECS.md §5.0/§5.1.
 * The exported JSON is the compiled truth of the entities, so this verifies the full
 * DDL without an Android runtime — Robolectric arrives in Fase 3 for real DB behavior.
 */
class SchemaSanityTest :
    FunSpec({

        val schema =
            Json { ignoreUnknownKeys = true }
                .decodeFromString<SchemaFile>(loadSchemaJson())

        test("Room version is 1 (migration counter, distinct from SCHEMA_VERSION)") {
            schema.database.version shouldBe 1
        }

        test("all §5.0 tables exist with their exact column sets") {
            val actual =
                schema.database.entities
                    .associate { entity -> entity.tableName to entity.fields.map { it.columnName }.toSet() }
            actual.size shouldBe expectedColumns.size
            expectedColumns.forEach { (table, columns) ->
                withClue("table `$table`") {
                    actual[table] shouldBe columns
                }
            }
        }

        test("sync columns follow §5.1, with the three documented exceptions") {
            val noCreatedBy = setOf("entry_collection_xref", "audit_log", "nudge_feedback")
            expectedColumns.keys.forEach { table ->
                val entity = schema.byTable(table)
                withClue("table `$table`") {
                    entity.field("sync_state") shouldBe
                        FieldSchema("sync_state", "TEXT", notNull = true, defaultValue = "'LOCAL'")
                    entity.field("last_modified").affinity shouldBe "INTEGER"
                    if (table in noCreatedBy) {
                        entity.fields.none { it.columnName == "created_by" } shouldBe true
                    } else {
                        entity.field("created_by").affinity shouldBe "TEXT"
                    }
                }
            }
            schema.byTable("nudge_feedback").field("updated_by").affinity shouldBe "TEXT"
        }

        test("version_vector lives only on entries, notes and nudge_feedback") {
            val tablesWithVector =
                schema.database.entities
                    .filter { entity -> entity.fields.any { it.columnName == "version_vector" } }
                    .map { it.tableName }
                    .toSet()
            tablesWithVector shouldBe setOf("entries", "notes", "nudge_feedback")
        }

        test("primary keys match §5.0 (composite on the xref)") {
            schema.database.entities.associate { it.tableName to it.primaryKey.columnNames } shouldBe
                expectedPrimaryKeys
        }

        test("foreign keys match §5.0 (CASCADE safety nets, SET NULL for notes)") {
            val actual =
                schema.database.entities
                    .flatMap { entity ->
                        entity.foreignKeys.flatMap { fk ->
                            fk.columns.map { column -> FkSpec(entity.tableName, column, fk.table, fk.onDelete) }
                        }
                    }.toSet()
            actual shouldBe expectedForeignKeys
        }

        test("the §5.0 SQL defaults are exported into the schema") {
            expectedDefaults.forEach { (table, columns) ->
                withClue("table `$table`") {
                    columns.forEach { (column, expected) ->
                        schema.byTable(table).field(column).defaultValue shouldBe expected
                    }
                }
            }
        }

        test("affinities follow §5.0 (spot check)") {
            val entries = schema.byTable("entries")
            entries.field("created_at").affinity shouldBe "INTEGER"
            entries.field("screenshot_cropped").affinity shouldBe "INTEGER"
            entries.field("inference_state").affinity shouldBe "TEXT"
            entries.field("filed_by").affinity shouldBe "TEXT"
            val xref = schema.byTable("entry_collection_xref")
            xref.field("tombstone").affinity shouldBe "INTEGER"
            xref.field("assigned_by").affinity shouldBe "TEXT"
        }
    })

private fun SchemaFile.byTable(table: String): EntitySchema = database.entities.single { it.tableName == table }

private fun EntitySchema.field(column: String): FieldSchema = fields.single { it.columnName == column }

private fun loadSchemaJson(): String {
    val candidates =
        buildList {
            var dir = File(System.getProperty("user.dir"))
            repeat(MAX_PARENT_DIRS + 1) {
                add(File(dir, SCHEMA_JSON_PATH))
                add(File(dir, "core/data/$SCHEMA_JSON_PATH"))
                dir = dir.parentFile ?: return@repeat
            }
        }
    val file =
        candidates.firstOrNull { it.isFile }
            ?: error("schema JSON not found — run `./gradlew :core:data:assembleDebug` first")
    return file.readText()
}

private val expectedColumns: Map<String, Set<String>> =
    mapOf(
        "entries" to
            setOf(
                "id",
                "created_at",
                "screenshot_path",
                "screenshot_cropped",
                "user_text",
                "stt_transcript",
                "audio_path",
                "ai_response",
                "ai_model",
                "app_context",
                "inference_state",
                "retry_count",
                "is_guest",
                "filed_by",
                "sync_state",
                "last_modified",
                "created_by",
                "version_vector",
            ),
        "collections" to
            setOf(
                "id",
                "name",
                "description",
                "ai_context_hint",
                "color",
                "icon",
                "created_at",
                "smart_filing_enabled",
                "nudge_enabled",
                "nudge_schedule",
                "sync_state",
                "last_modified",
                "created_by",
            ),
        "entry_collection_xref" to
            setOf(
                "entry_id",
                "collection_id",
                "assigned_at",
                "assigned_by",
                "tombstone",
                "sync_state",
                "last_modified",
            ),
        "notes" to
            setOf(
                "id",
                "created_at",
                "updated_at",
                "title",
                "body",
                "linked_entry_id",
                "sync_state",
                "last_modified",
                "created_by",
                "version_vector",
            ),
        "tool_calls" to
            setOf(
                "id",
                "entry_id",
                "called_at",
                "tool_name",
                "input_json",
                "validation_ok",
                "requires_approval",
                "approved_by_user",
                "approved_at",
                "execution_ok",
                "error_message",
                "sync_state",
                "last_modified",
                "created_by",
            ),
        "nudge_results" to
            setOf(
                "id",
                "collection_id",
                "generated_at",
                "nudge_text",
                "nudge_text_hash",
                "was_shown",
                "was_dismissed",
                "related_entry_ids",
                "sync_state",
                "last_modified",
                "created_by",
            ),
        "nudge_feedback" to
            setOf(
                "nudge_id",
                "was_shown",
                "shown_at",
                "was_dismissed",
                "dismissed_at",
                "updated_by",
                "version_vector",
                "sync_state",
                "last_modified",
            ),
        "audit_log" to
            setOf(
                "id",
                "ts",
                "event_type",
                "detail",
                "origin_device",
                "sync_state",
                "last_modified",
            ),
        "app_settings" to
            setOf(
                "key",
                "value",
                "updated_at",
                "sync_state",
                "last_modified",
                "created_by",
            ),
    )

private val expectedPrimaryKeys: Map<String, List<String>> =
    mapOf(
        "entries" to listOf("id"),
        "collections" to listOf("id"),
        "entry_collection_xref" to listOf("entry_id", "collection_id", "assigned_by"),
        "notes" to listOf("id"),
        "tool_calls" to listOf("id"),
        "nudge_results" to listOf("id"),
        "nudge_feedback" to listOf("nudge_id"),
        "audit_log" to listOf("id"),
        "app_settings" to listOf("key"),
    )

private val expectedForeignKeys: Set<FkSpec> =
    setOf(
        FkSpec("entry_collection_xref", "entry_id", "entries", "CASCADE"),
        FkSpec("entry_collection_xref", "collection_id", "collections", "CASCADE"),
        FkSpec("notes", "linked_entry_id", "entries", "SET NULL"),
        FkSpec("tool_calls", "entry_id", "entries", "CASCADE"),
        FkSpec("nudge_results", "collection_id", "collections", "CASCADE"),
        FkSpec("nudge_feedback", "nudge_id", "nudge_results", "CASCADE"),
    )

private val expectedDefaults: Map<String, Map<String, String>> =
    mapOf(
        "entries" to
            mapOf(
                "screenshot_cropped" to "0",
                "retry_count" to "0",
                "is_guest" to "0",
                "filed_by" to "'USER'",
                "sync_state" to "'LOCAL'",
                "version_vector" to """'{"phone":0,"desktop":0}'""",
            ),
        "collections" to
            mapOf(
                "smart_filing_enabled" to "0",
                "nudge_enabled" to "0",
                "sync_state" to "'LOCAL'",
            ),
        "entry_collection_xref" to
            mapOf(
                "tombstone" to "0",
                "sync_state" to "'LOCAL'",
            ),
        "notes" to
            mapOf(
                "sync_state" to "'LOCAL'",
                "version_vector" to """'{"phone":0,"desktop":0}'""",
            ),
        "tool_calls" to
            mapOf(
                "requires_approval" to "0",
                "sync_state" to "'LOCAL'",
            ),
        "nudge_results" to
            mapOf(
                "was_shown" to "0",
                "was_dismissed" to "0",
                "sync_state" to "'LOCAL'",
            ),
        "nudge_feedback" to
            mapOf(
                "was_shown" to "0",
                "was_dismissed" to "0",
                "version_vector" to """'{"phone":0,"desktop":0}'""",
                "sync_state" to "'LOCAL'",
            ),
        "audit_log" to
            mapOf(
                "sync_state" to "'LOCAL'",
            ),
        "app_settings" to
            mapOf(
                "sync_state" to "'LOCAL'",
            ),
    )
