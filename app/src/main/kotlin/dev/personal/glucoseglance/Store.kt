package dev.personal.glucoseglance

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** On-watch storage. Every value is encrypted with a key held in the Android Keystore. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("glucose", Context.MODE_PRIVATE)

    var username by Encrypted("username")
    var password by Encrypted("password")
    var accountId by Encrypted("accountId")
    var sessionId by Encrypted("sessionId")
    private var savedReading by Encrypted("reading")
    private var savedHistory by Encrypted("history")

    /** Last problem, shown in the app. Holds no personal data. */
    var status: String?
        get() = prefs.getString("status", null)
        set(value) = prefs.edit().putString("status", value).apply()

    val signedIn: Boolean get() = username != null && password != null

    var reading: Reading?
        get() {
            val parts = savedReading?.split("|") ?: return null
            if (parts.size != 4) return null
            return Reading(
                parts[0].toIntOrNull() ?: return null,
                parts[1],
                parts[2],
                parts[3].toLongOrNull() ?: return null,
            )
        }
        set(value) {
            savedReading = value?.let { "${it.mgDl}|${it.arrow}|${it.trendWords}|${it.timeMs}" }
        }

    /** Recent values for the graph, oldest first. */
    var history: List<GraphPoint>
        get() = savedHistory.orEmpty().split(";").mapNotNull { entry ->
            val parts = entry.split(",")
            val time = parts[0].toLongOrNull() ?: return@mapNotNull null
            val value = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
            GraphPoint(time, value)
        }
        set(value) {
            savedHistory = value.joinToString(";") { "${it.timeMs},${it.mgDl}" }
        }

    fun clear() = prefs.edit().clear().apply()

    private inner class Encrypted(private val key: String) {
        operator fun getValue(owner: Store, property: kotlin.reflect.KProperty<*>): String? {
            val saved = prefs.getString(key, null) ?: return null
            return try {
                val bytes = Base64.decode(saved, Base64.NO_WRAP)
                val cipher = Cipher.getInstance(TRANSFORMATION)
                val spec = GCMParameterSpec(128, bytes, 0, IV_BYTES)
                cipher.init(Cipher.DECRYPT_MODE, secretKey(), spec)
                String(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES))
            } catch (e: GeneralSecurityException) {
                null
            }
        }

        operator fun setValue(owner: Store, property: kotlin.reflect.KProperty<*>, value: String?) {
            if (value == null) {
                prefs.edit().remove(key).apply()
                return
            }
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey())
            val bytes = cipher.iv + cipher.doFinal(value.toByteArray())
            prefs.edit().putString(key, Base64.encodeToString(bytes, Base64.NO_WRAP)).apply()
        }
    }

    private companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val KEY_NAME = "glucose_glance"

        @Synchronized
        fun secretKey(): SecretKey {
            val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            (keyStore.getKey(KEY_NAME, null) as? SecretKey)?.let { return it }
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            generator.init(
                KeyGenParameterSpec.Builder(
                    KEY_NAME,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build(),
            )
            return generator.generateKey()
        }
    }
}
