package com.sipcore.mobile

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream
import okhttp3.RequestBody.Companion.toRequestBody

object MediaUploadHelper {

    suspend fun uploadVoice(filePath: String): MediaUploadResponse {
        val file = File(filePath)

        if (!file.exists() || file.length() == 0L) {
            throw IllegalArgumentException("Voice file is empty or missing")
        }

        val requestBody =
            file.asRequestBody("audio/mp4".toMediaTypeOrNull())

        val part =
            MultipartBody.Part.createFormData(
                "file",
                file.name.ifBlank { "voice_${System.currentTimeMillis()}.m4a" },
                requestBody
            )

        return ApiClient.api.uploadVoiceNote(part)
    }

    suspend fun uploadAttachment(
        context: Context,
        uri: String
    ): MediaUploadResponse {
        val parsedUri = Uri.parse(uri)

        val mimeType =
            context.contentResolver.getType(parsedUri)
                ?: "application/octet-stream"

        val fileName =
            getFileName(context, parsedUri)
                ?: "attachment_${System.currentTimeMillis()}"

        val file =
            uriToTempFile(
                context = context,
                uri = parsedUri,
                fileName = fileName
            )

        if (!file.exists() || file.length() == 0L) {
            throw IllegalArgumentException("Attachment file is empty or missing")
        }

        val requestBody =
            file.asRequestBody(mimeType.toMediaTypeOrNull())

        val part =
            MultipartBody.Part.createFormData(
                "file",
                file.name,
                requestBody
            )

        return ApiClient.api.uploadAttachment(part)
    }

    suspend fun uploadWorkTaskAttachment(
        context: Context,
        uri: String,
        companyId: Int,
        taskId: String,
        uploadedByExtension: String
    ): WorkTaskAttachmentDto {
        val parsedUri = Uri.parse(uri)

        val mimeType =
            context.contentResolver.getType(parsedUri)
                ?: "application/octet-stream"

        val fileName =
            getFileName(context, parsedUri)
                ?: "workdesk_attachment_${System.currentTimeMillis()}"

        val file =
            uriToTempFile(
                context = context,
                uri = parsedUri,
                fileName = fileName
            )

        if (!file.exists() || file.length() == 0L) {
            throw IllegalArgumentException("WorkDesk attachment file is empty or missing")
        }

        val requestBody =
            file.asRequestBody(mimeType.toMediaTypeOrNull())

        val filePart =
            MultipartBody.Part.createFormData(
                "file",
                file.name,
                requestBody
            )

        val uploadedByPart =
            uploadedByExtension.toRequestBody(
                "text/plain".toMediaTypeOrNull()
            )

        val response =
            ApiClient.api.uploadWorkTaskAttachment(
                companyId = companyId,
                taskId = taskId,
                file = filePart,
                uploadedByExtension = uploadedByPart
            )

        return response.attachment
    }

    private fun uriToTempFile(
        context: Context,
        uri: Uri,
        fileName: String
    ): File {
        val inputStream =
            context.contentResolver.openInputStream(uri)
                ?: throw IllegalArgumentException("Unable to open selected file")

        val safeName =
            fileName.replace("[^a-zA-Z0-9._-]".toRegex(), "_")

        val file =
            File(
                context.cacheDir,
                "upload_${System.currentTimeMillis()}_$safeName"
            )

        FileOutputStream(file).use { output ->
            inputStream.use { input ->
                input.copyTo(output)
            }
        }

        return file
    }

    private fun getFileName(
        context: Context,
        uri: Uri
    ): String? {
        return try {
            context.contentResolver.query(
                uri,
                null,
                null,
                null,
                null
            )?.use { cursor ->
                val index =
                    cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)

                if (index >= 0 && cursor.moveToFirst()) {
                    cursor.getString(index)
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }
}