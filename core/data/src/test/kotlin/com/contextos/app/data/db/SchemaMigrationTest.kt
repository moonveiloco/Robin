package com.contextos.app.data.db

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Migration scaffold (PLAN.md Fase 3): the exported schema JSON is the source of
 * truth for MigrationTestHelper. At version 1 the test proves the machinery —
 * create from the exported DDL, write, re-open and validate. Every future
 * schema bump adds a Migration + a leg of this test.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class SchemaMigrationTest {
    @get:Rule
    val helper =
        MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            ContextDatabase::class.java,
        )

    @Test
    fun createAtVersion1WriteAndReopenValidated() {
        helper.createDatabase(DB_NAME, 1).use { db ->
            db.execSQL(
                "INSERT INTO app_settings (`key`, value, updated_at, sync_state, " +
                    "last_modified, created_by) VALUES ('k', 'v', 1, 'LOCAL', 1, 'PHONE')",
            )
        }

        helper.runMigrationsAndValidate(DB_NAME, 1, true).use { db ->
            db.query("SELECT value FROM app_settings WHERE `key` = 'k'").use { cursor ->
                cursor.moveToFirst()
                cursor.getString(0) shouldBe "v"
            }
        }
    }

    private companion object {
        const val DB_NAME = "migration-test.db"
    }
}
