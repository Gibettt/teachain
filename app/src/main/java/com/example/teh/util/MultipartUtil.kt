package com.example.teh.util

import android.content.Context
import android.net.Uri
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream

fun uriToMultipart(
    context: Context,
    uri: Uri,
    partName: String = "file"
): MultipartBody.Part {
    // Copy content ke file sementara
    val inputStream = context.contentResolver.openInputStream(uri)
        ?: throw IllegalArgumentException("Cannot open input stream from uri")

    val tempFile = File.createTempFile("upload_", ".tmp", context.cacheDir)
    FileOutputStream(tempFile).use { output ->
        inputStream.copyTo(output)
    }

    val mediaType = context.contentResolver.getType(uri)?.toMediaTypeOrNull()
    val requestBody = tempFile.asRequestBody(mediaType)

    return MultipartBody.Part.createFormData(
        partName,
        tempFile.name,
        requestBody
    )
}
