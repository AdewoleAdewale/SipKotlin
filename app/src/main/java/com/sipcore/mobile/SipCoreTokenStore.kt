package com.sipcore.mobile

import android.content.Context
import androidx.core.content.edit

object SipCoreTokenStore {

    private const val PREF = "sipcore_token_store"
    private const val FCM_TOKEN = "fcm_token"

    fun saveToken(context: Context, token: String) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit {
                putString(FCM_TOKEN, token)
            }
    }

    fun getToken(context: Context): String {
        return context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(FCM_TOKEN, "") ?: ""
    }
}