package com.contextos.app.data.db

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.kotest.matchers.shouldBe
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Keystore-wrapped database passphrase is stable across calls and process
 * time (§10.3): created once, wrapped, unwrapped identically afterwards.
 */
@RunWith(AndroidJUnit4::class)
class DatabaseKeyProviderInstrumentedTest {
    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun passphraseIsStableAcrossCalls() {
        val first = DatabaseKeyProvider.getOrCreate(context)

        first.size shouldBe 32

        val second = DatabaseKeyProvider.getOrCreate(context)
        first.contentEquals(second) shouldBe true
    }
}
