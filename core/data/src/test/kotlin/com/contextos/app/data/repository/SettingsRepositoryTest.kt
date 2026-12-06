package com.contextos.app.data.repository

import android.content.Context
import androidx.room.Room
import com.contextos.app.data.db.ContextDatabase
import com.contextos.app.data.db.SettingsKeys
import com.contextos.app.model.OriginDevice
import com.contextos.app.model.SyncState
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class SettingsRepositoryTest {
    private lateinit var db: ContextDatabase
    private lateinit var repo: SettingsRepository

    private var clock = 0L

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication() as Context
        db = Room.inMemoryDatabaseBuilder(context, ContextDatabase::class.java).build()
        repo = SettingsRepository(db, now = { ++clock })
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun settingsRoundTrip() =
        runBlocking<Unit> {
            repo.get(SettingsKeys.GUEST_MODE_DEFAULT) shouldBe null

            repo.set(SettingsKeys.GUEST_MODE_DEFAULT, "true")

            repo.get(SettingsKeys.GUEST_MODE_DEFAULT) shouldBe "true"
            val observed = repo.observe(SettingsKeys.GUEST_MODE_DEFAULT).first()!!
            observed.value shouldBe "true"
            observed.createdBy shouldBe "PHONE"
            observed.syncState shouldBe SyncState.MODIFIED
        }

    @Test
    fun auditLogIsAppendOnlyAndNewestFirst() =
        runBlocking<Unit> {
            repo.audit("CAPTURE_SAVED", "one")
            repo.audit("ENTRY_UPDATED")

            repo.auditCount() shouldBe 2
            val recent = repo.observeAudit(10).first()
            recent.size shouldBe 2
            recent.first().eventType shouldBe "ENTRY_UPDATED"
            recent.first().ts shouldBe 2
            recent.last().eventType shouldBe "CAPTURE_SAVED"
            recent.first().originDevice shouldBe OriginDevice.PHONE
        }
}
