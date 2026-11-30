package com.dvrviewer.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class DvrCredentials(
    val username: String = "admin",
    val password: String = ""
)

@Singleton
class CredentialStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun getCredentials(): DvrCredentials {
        val user = prefs.getString(KEY_USERNAME, "admin") ?: "admin"
        val pass = prefs.getString(KEY_PASSWORD, "") ?: ""
        return DvrCredentials(username = user, password = pass)
    }

    fun saveCredentials(username: String, password: String) {
        prefs.edit()
            .putString(KEY_USERNAME, username)
            .putString(KEY_PASSWORD, password)
            .apply()
    }

    fun clearCredentials() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val FILE_NAME = "dvr_secure_prefs"
        private const val KEY_USERNAME = "dvr_username"
        private const val KEY_PASSWORD = "dvr_password"
    }
}
