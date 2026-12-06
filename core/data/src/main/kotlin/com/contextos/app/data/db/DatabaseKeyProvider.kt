package com.contextos.app.data.db

import android.content.Context
import android.content.pm.PackageManager
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Supplies the SQLCipher database passphrase (SPECS.md §10.3):
 *
 * - a random 32-byte passphrase is generated once with `SecureRandom`;
 * - it is wrapped (AES/GCM) by a hardware-backed Android Keystore master key
 *   (StrongBox when available) and only the wrapped blob is persisted, in
 *   app-private storage — the passphrase is never written in plaintext and the
 *   master key never leaves the Keystore;
 * - the unwrapped passphrase lives only in memory, just long enough to be
 *   handed to `SupportOpenHelperFactory`.
 *
 * User-facing biometric/PIN gating (§10.3 wording) is a Settings/onboarding
 * concern layered on top of this provider in a later phase; the crypto core
 * does not depend on user interaction so background services can open the DB.
 */
object DatabaseKeyProvider {
    private const val TAG = "RobinDatabaseKey"

    private const val PREFS_FILE = "robin.db.keys"
    private const val PREF_WRAPPED_PASSPHRASE = "db_passphrase_wrapped"
    private const val KEYSTORE_ALIAS = "robin_db_master"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private const val PASSPHRASE_BYTES = 32
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    private const val KEY_SIZE_BITS = 256

    /** Returns the stable database passphrase, creating and wrapping it on first run. */
    fun getOrCreate(context: Context): ByteArray {
        val prefs = context.getSharedPreferences(PREFS_FILE, Context.MODE_PRIVATE)
        val wrapped = prefs.getString(PREF_WRAPPED_PASSPHRASE, null)
        val key = getOrCreateMasterKey(context)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        return if (wrapped == null) {
            val passphrase = ByteArray(PASSPHRASE_BYTES).also { SecureRandom().nextBytes(it) }
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val blob = cipher.iv + cipher.doFinal(passphrase)
            prefs
                .edit()
                .putString(PREF_WRAPPED_PASSPHRASE, Base64.encodeToString(blob, Base64.NO_WRAP))
                .apply()
            passphrase
        } else {
            val blob = Base64.decode(wrapped, Base64.NO_WRAP)
            val iv = blob.copyOfRange(0, GCM_IV_BYTES)
            val payload = blob.copyOfRange(GCM_IV_BYTES, blob.size)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(payload)
        }
    }

    private fun getOrCreateMasterKey(context: Context): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val entry = keyStore.getEntry(KEYSTORE_ALIAS, null)
        if (entry is KeyStore.SecretKeyEntry) return entry.secretKey
        return generateMasterKey(context)
    }

    private fun generateMasterKey(context: Context): SecretKey =
        if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_STRONGBOX_KEYSTORE)) {
            try {
                generateKey(strongBox = true)
            } catch (failure: StrongBoxUnavailableException) {
                Log.w(TAG, "StrongBox unavailable, falling back to the default keystore", failure)
                generateKey(strongBox = false)
            }
        } else {
            generateKey(strongBox = false)
        }

    private fun generateKey(strongBox: Boolean): SecretKey {
        val purposes = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        val builder =
            KeyGenParameterSpec
                .Builder(KEYSTORE_ALIAS, purposes)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
        if (strongBox) builder.setIsStrongBoxBacked(true)
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(builder.build())
        return generator.generateKey()
    }
}
