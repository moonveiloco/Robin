package com.contextos.app.di

import com.contextos.app.data.db.DatabaseFactory
import com.contextos.app.data.repository.CollectionRepository
import com.contextos.app.data.repository.EntryRepository
import com.contextos.app.data.repository.NoteRepository
import com.contextos.app.data.repository.SettingsRepository
import com.contextos.app.ui.collections.CollectionDetailViewModel
import com.contextos.app.ui.collections.CollectionsViewModel
import com.contextos.app.ui.journal.EntryDetailViewModel
import com.contextos.app.ui.journal.JournalViewModel
import com.contextos.app.ui.notes.NotesViewModel
import com.contextos.app.ui.settings.AuditLogViewModel
import com.contextos.app.ui.settings.DeveloperLogsViewModel
import com.contextos.app.ui.settings.SettingsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

/** Database binding, isolated so Robolectric/compose tests can swap an in-memory DB. */
val databaseModule =
    module {
        single { DatabaseFactory.open(androidContext()) }
    }

val repositoryModule =
    module {
        single { AppPaths(androidContext().filesDir) }
        single { EntryRepository(get()) }
        single { NoteRepository(get()) }
        single { CollectionRepository(get()) }
        single { SettingsRepository(get()) }
    }

val viewModelModule =
    module {
        viewModel { JournalViewModel(get(), get()) }
        viewModel { EntryDetailViewModel(get(), get(), get(), get()) }
        viewModel { CollectionsViewModel(get()) }
        viewModel { CollectionDetailViewModel(get(), get(), get()) }
        viewModel { NotesViewModel(get()) }
        viewModel { SettingsViewModel(get(), get()) }
        viewModel { AuditLogViewModel(get()) }
        viewModel { DeveloperLogsViewModel(get(), get()) }
    }

/** Composes the production graph; tests replace only [databaseModule]. */
val appModules = listOf(databaseModule, repositoryModule, viewModelModule)
