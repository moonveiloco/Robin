package com.contextos.app.data.db

import android.content.Context
import androidx.room.Room
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * §10.3 escape hatch (`robin.debug.insecure_no_encryption`): opens the database
 * unencrypted, logging a loud warning. Only reachable in debug builds; tested
 * here by injecting the flag into [DatabaseFactory.open].
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class DatabaseFactoryEscapeHatchTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication() as Context
    }

    @Test
    fun opensUnencryptedAndUsableWhenFlagIsSet() =
        runBlocking<Unit> {
            val db = DatabaseFactory.open(context, insecure = true)

            try {
                db.entryDao().count() shouldBe 0
            } finally {
                db.close()
            }
        }

    @Test
    fun inMemoryBuilderPathStillWorksForRepositoryTests() {
        val db = Room.inMemoryDatabaseBuilder(context, ContextDatabase::class.java).build()
        try {
            db.entryDao() shouldBe db.entryDao()
        } finally {
            db.close()
        }
    }
}
