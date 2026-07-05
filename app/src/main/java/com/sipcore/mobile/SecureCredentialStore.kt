package com.sipcore.mobile

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

object SecureCredentialStore {

    private const val PREF_NAME = "sipcore_secure_credentials"
    private const val KEY_PASSWORD = "sip_password"

    private fun prefs(context: Context) = EncryptedSharedPreferences.create(
        context.applicationContext,
        PREF_NAME,
        MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun savePassword(context: Context, password: String) {
        prefs(context).edit().putString(KEY_PASSWORD, password).apply()
    }

    fun getPassword(context: Context): String? {
        return prefs(context).getString(KEY_PASSWORD, null)
    }

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
