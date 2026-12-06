package com.contextos.app.di

import androidx.room.Room
import com.contextos.app.data.db.ContextDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** Test-only: same graph as production but backed by an in-memory Room database. */
val inMemoryDatabaseModule =
    module {
        single<ContextDatabase> {
            Room
                .inMemoryDatabaseBuilder(
                    androidContext(),
                    ContextDatabase::class.java,
                ).build()
        }
    }
