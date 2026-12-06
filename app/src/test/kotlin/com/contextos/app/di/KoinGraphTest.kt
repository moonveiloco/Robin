package com.contextos.app.di

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.contextos.app.ui.collections.CollectionsViewModel
import com.contextos.app.ui.journal.JournalViewModel
import com.contextos.app.ui.notes.NotesViewModel
import com.contextos.app.ui.settings.AuditLogViewModel
import com.contextos.app.ui.settings.DeveloperLogsViewModel
import com.contextos.app.ui.settings.SettingsViewModel
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Graph-integrity check (PLAN.md Fase 4): starts the production Koin graph with
 * an in-memory database and resolves every ViewModel that does not need
 * navigation arguments — catches missing bindings (like the AppPaths one that
 * crashed Settings on a real device) without a hand-built test double.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = android.app.Application::class)
class KoinGraphTest {

    @Test
    fun productionGraphResolvesEveryStandaloneViewModel() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val koin =
            startKoin {
                androidContext(context)
                modules(inMemoryDatabaseModule, repositoryModule, viewModelModule)
            }.koin

        try {
            assertNotNull(koin.get<JournalViewModel>())
            assertNotNull(koin.get<CollectionsViewModel>())
            assertNotNull(koin.get<NotesViewModel>())
            assertNotNull(koin.get<SettingsViewModel>())
            assertNotNull(koin.get<AuditLogViewModel>())
            assertNotNull(koin.get<DeveloperLogsViewModel>())
        } finally {
            stopKoin()
        }
    }
}
