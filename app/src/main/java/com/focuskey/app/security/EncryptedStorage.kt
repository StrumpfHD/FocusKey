package com.focuskey.app.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.nio.ByteBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.focusKeyDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "focuskey_prefs"
)

class SecureFocusStorage(private val context: Context) {

    private val keyAlias = "focuskey_aes_gcm_key"
    private val androidKeyStore = "AndroidKeyStore"
    private val transformation = "AES/GCM/NoPadding"
    private val gcmTagLengthBits = 128

    private object Keys {
        val PAIRED_TAG_ID_ENCRYPTED = stringPreferencesKey("paired_nfc_tag_id_enc")
        val IS_FOCUS_ACTIVE = booleanPreferencesKey("is_focus_active")
        val BLOCKED_PACKAGES = stringSetPreferencesKey("blocked_packages")
        val UNLOCK_UNTIL = longPreferencesKey("unlock_until_timestamp")
    }

    val pairedNfcTagIdFlow: Flow<String?> = context.focusKeyDataStore.data.map { prefs ->
        prefs[Keys.PAIRED_TAG_ID_ENCRYPTED]?.let { decrypt(it) }
    }

    val isFocusActiveFlow: Flow<Boolean> = context.focusKeyDataStore.data.map { prefs ->
        prefs[Keys.IS_FOCUS_ACTIVE] ?: false
    }

    val blockedPackagesFlow: Flow<Set<String>> = context.focusKeyDataStore.data.map { prefs ->
        prefs[Keys.BLOCKED_PACKAGES] ?: emptySet()
    }

    val unlockUntilTimestampFlow: Flow<Long> = context.focusKeyDataStore.data.map { prefs ->
        prefs[Keys.UNLOCK_UNTIL] ?: 0L
    }

    suspend fun setPairedNfcTagId(tagHash: String?) {
        context.focusKeyDataStore.edit { prefs ->
            if (tagHash == null) {
                prefs.remove(Keys.PAIRED_TAG_ID_ENCRYPTED)
            } else {
                prefs[Keys.PAIRED_TAG_ID_ENCRYPTED] = encrypt(tagHash)
            }
        }
    }

    suspend fun setFocusActive(active: Boolean) {
        context.focusKeyDataStore.edit { it[Keys.IS_FOCUS_ACTIVE] = active }
    }

    suspend fun setBlockedPackages(packages: Set<String>) {
        context.focusKeyDataStore.edit { it[Keys.BLOCKED_PACKAGES] = packages.toSet() }
    }

    suspend fun setUnlockUntilTimestamp(timestampMs: Long) {
        context.focusKeyDataStore.edit { it[Keys.UNLOCK_UNTIL] = timestampMs }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(androidKeyStore).apply { load(null) }
        (keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry)?.let {
            return it.secretKey
        }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            androidKeyStore
        )
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()

        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(transformation)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

        val buffer = ByteBuffer.allocate(4 + iv.size + cipherBytes.size)
            .putInt(iv.size)
            .put(iv)
            .put(cipherBytes)

        return Base64.encodeToString(buffer.array(), Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String? {
        return try {
            val raw = Base64.decode(encoded, Base64.NO_WRAP)
            val buffer = ByteBuffer.wrap(raw)
            val ivSize = buffer.int
            if (ivSize <= 0 || ivSize > buffer.remaining()) return null

            val iv = ByteArray(ivSize).also { buffer.get(it) }
            val cipherBytes = ByteArray(buffer.remaining()).also { buffer.get(it) }

            val cipher = Cipher.getInstance(transformation)
            val spec = GCMParameterSpec(gcmTagLengthBits, iv)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), spec)
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }
}