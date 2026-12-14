package com.livesub.core.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

enum class ApiKeySlot(val prefKey: String) {
    OPENAI("api_key_openai"),
    GOOGLE_CLOUD("api_key_google_cloud"),
    DEEPL("api_key_deepl")
}

@Singleton
class SecureKeyStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "livesub_secure_keys",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun getKey(slot: ApiKeySlot): String = prefs.getString(slot.prefKey, "").orEmpty()

    fun setKey(slot: ApiKeySlot, value: String) {
        prefs.edit().putString(slot.prefKey, value.trim()).apply()
    }
}
