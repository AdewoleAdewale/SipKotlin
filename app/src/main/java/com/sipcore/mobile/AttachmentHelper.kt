package com.sipcore.mobile

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri

object AttachmentHelper {

    fun open(context: Context, uriText: String) {
        try {
            val uri = uriText.toUri()

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "*/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            context.startActivity(
                Intent.createChooser(intent, "Open attachment")
            )
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
    }
}