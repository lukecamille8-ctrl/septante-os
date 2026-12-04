/*
 * Copyright (C) 2026 The FlorisBoard Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.patrickgold.florisboard.app.account

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class SeptanteSession(val email: String, val accessToken: String)

class SecureSeptanteSessionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "septante_secure_account",
        Context.MODE_PRIVATE,
    )

    fun save(session: SeptanteSession) {
        val ivAndCiphertext = encrypt(session.accessToken.toByteArray(Charsets.UTF_8))
        prefs.edit()
            .putString(KEY_EMAIL, session.email)
            .putString(KEY_CIPHERTEXT, Base64.getEncoder().encodeToString(ivAndCiphertext))
            .apply()
    }

    fun read(): SeptanteSession? {
        val email = prefs.getString(KEY_EMAIL, null) ?: return null
        val encoded = prefs.getString(KEY_CIPHERTEXT, null) ?: return null
        val plaintext = try {
            decrypt(Base64.getDecoder().decode(encoded))
        } catch (_: Exception) {
            clear()
            null
        } ?: return null
        return SeptanteSession(email, plaintext.toString(Charsets.UTF_8))
    }

    fun clear() {
        prefs.edit().remove(KEY_EMAIL).remove(KEY_CIPHERTEXT).apply()
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setUserAuthenticationRequired(false)
                .build(),
        )
        return generator.generateKey()
    }

    private fun encrypt(plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)
        return iv + ciphertext
    }

    private fun decrypt(ivAndCiphertext: ByteArray): ByteArray {
        val ivLength = 12
        val iv = ivAndCiphertext.copyOfRange(0, ivLength)
        val ciphertext = ivAndCiphertext.copyOfRange(ivLength, ivAndCiphertext.size)
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(ciphertext)
    }

    companion object {
        private const val KEY_ALIAS = "septante_account_session"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val AES_GCM = "AES/GCM/NoPadding"
        private const val KEY_EMAIL = "email"
        private const val KEY_CIPHERTEXT = "ciphertext"
    }
}
