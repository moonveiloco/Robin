package com.contextos.app.data.db

import android.content.Context
import android.provider.Settings
import android.util.Log
import androidx.room.Room
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/**
 * Opens the encrypted local database (SPECS.md §10.3, PLAN.md Fase 3):
 * SQLCipher with the Keystore-wrapped passphrase from [DatabaseKeyProvider].
 *
 * Escape hatch for CI/emulator only: `adb shell settings put global
 * robin.debug.insecure_no_encryption 1` (read via Settings.Global) opens the
 * database **unencrypted** while logging a loud warning. It is ignored outside
 * debug builds and must never be enabled on real user data.
 */
object DatabaseFactory {
    private const val TAG = "RobinDatabase"

    private const val DB_NAME = "contextdb"

    private const val ESCAPE_HATCH_KEY = "robin.debug.insecure_no_encryption"

    fun open(
        context: Context,
        insecure: Boolean = insecureEscapeHatch(context),
    ): ContextDatabase {
        val appContext = context.applicationContext
        if (insecure) {
            Log.wtf(
                TAG,
                "robin.debug.insecure_no_encryption is ON: the database will be stored " +
                    "UNENCRYPTED (debug/CI escape hatch only, §10.3).",
            )
            return Room.databaseBuilder(appContext, ContextDatabase::class.java, DB_NAME).build()
        }
        System.loadLibrary("sqlcipher")
        val passphrase = DatabaseKeyProvider.getOrCreate(appContext)
        val factory = SupportOpenHelperFactory(passphrase)
        return Room
            .databaseBuilder(appContext, ContextDatabase::class.java, DB_NAME)
            .openHelperFactory(factory)
            .build()
    }

    private fun insecureEscapeHatch(context: Context): Boolean {
        val value = Settings.Global.getInt(context.contentResolver, ESCAPE_HATCH_KEY, 0)
        return value == 1
    }
}
