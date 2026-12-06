package com.contextos.app.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.contextos.app.data.db.entity.EntryEntity
import com.contextos.app.data.repository.EntryRepository
import com.contextos.app.model.InferenceState
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * SQLCipher end-to-end on a real device (PLAN.md Fase 3 instrumented gate):
 * encrypted open + CRUD, reopen with the same passphrase, failure with the
 * wrong one. Run via the Gradle Managed Device `api30`.
 */
@RunWith(AndroidJUnit4::class)
class SqlCipherInstrumentedTest {
    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun opensEncryptedCrudsAndReopens() {
        System.loadLibrary("sqlcipher")
        val file = freshDbFile("cipher-crud.db")
        val passphrase = "robin-instrumented-passphrase".toByteArray(Charsets.UTF_8)
        val factory = SupportOpenHelperFactory(passphrase)

        val db =
            Room
                .databaseBuilder(context, ContextDatabase::class.java, file.absolutePath)
                .openHelperFactory(factory)
                .build()
        runBlocking<Unit> {
            val repo = EntryRepository(db, now = { 42L })
            val created = repo.create(entry("first"))
            repo.create(entry("second"))
            repo.count() shouldBe 2
            repo.casInferenceState(created.id, InferenceState.SKIPPED, InferenceState.QUEUED) shouldBe true
        }
        db.close()

        val reopened =
            Room
                .databaseBuilder(context, ContextDatabase::class.java, file.absolutePath)
                .openHelperFactory(factory)
                .build()
        runBlocking<Unit> {
            reopened.entryDao().getAll().map { it.userText } shouldHaveSize (2)
        }
        reopened.close()
    }

    @Test
    fun wrongPassphraseCannotOpenTheDatabase() {
        System.loadLibrary("sqlcipher")
        val file = freshDbFile("cipher-wrong.db")
        val good =
            Room
                .databaseBuilder(context, ContextDatabase::class.java, file.absolutePath)
                .openHelperFactory(SupportOpenHelperFactory("correct".toByteArray()))
                .build()
        runBlocking<Unit> { good.entryDao().count() shouldBe 0 }
        good.close()

        val wrong =
            Room
                .databaseBuilder(context, ContextDatabase::class.java, file.absolutePath)
                .openHelperFactory(SupportOpenHelperFactory("wrong".toByteArray()))
                .build()
        shouldThrowAny {
            runBlocking<Unit> { wrong.entryDao().count() }
        }
        wrong.close()
    }

    private fun freshDbFile(name: String): File {
        val file = context.getDatabasePath(name)
        file.parentFile?.mkdirs()
        listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
            File("${file.absolutePath}$suffix").delete()
        }
        return file
    }

    private fun entry(text: String) =
        EntryEntity(
            id = "",
            createdAt = 0,
            screenshotPath = null,
            userText = text,
            sttTranscript = null,
            audioPath = null,
            aiResponse = null,
            aiModel = null,
            appContext = null,
            inferenceState = InferenceState.SKIPPED,
            lastModified = 0,
            createdBy = "",
        )
}
