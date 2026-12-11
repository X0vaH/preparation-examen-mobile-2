package cstjean.mobile2.exemples.security

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "secure_auth_prefs")

class SecureTokenManager(private val context: Context) {

    private val TOKEN_KEY = stringPreferencesKey("encrypted_jwt_token")
    private val aead: Aead

    init {
        AeadConfig.register()
        // Génère ou récupère une clé maîtresse dans l'Android Keystore
        val keysetHandle = AndroidKeysetManager.Builder()
            .withSharedPref(context, "master_keyset", "master_key_preference")
            .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
            .withMasterKeyUri("android-keystore://_androidx_security_master_key_")
            .build()
            .keysetHandle

        aead = keysetHandle.getPrimitive(Aead::class.java)
    }

    val tokenFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        val encryptedBase64 = prefs[TOKEN_KEY] ?: return@map null
        try {
            val cipherText = Base64.decode(encryptedBase64, Base64.DEFAULT)
            val plainText = aead.decrypt(cipherText, null)
            String(plainText, Charsets.UTF_8)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun saveToken(plainToken: String) {
        val cipherText = aead.encrypt(plainToken.toByteArray(Charsets.UTF_8), null)
        val encryptedBase64 = Base64.encodeToString(cipherText, Base64.DEFAULT)
        context.dataStore.edit { prefs ->
            prefs[TOKEN_KEY] = encryptedBase64
        }
    }

    suspend fun clearToken() {
        context.dataStore.edit { prefs ->
            prefs.remove(TOKEN_KEY)
        }
    }
}
