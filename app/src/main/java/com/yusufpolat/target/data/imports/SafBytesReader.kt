package com.yusufpolat.target.data.imports

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import androidx.annotation.RequiresApi
import java.io.FileNotFoundException
import java.io.IOException

/**
 * Storage Access Framework üzerinden bayt okuma (CSV, PDF vb.).
 * Sanal bulut belgeleri için typed asset yolu kullanılır.
 */
internal object SafBytesReader {

    fun readBytes(
        context: Context,
        uri: Uri,
        streamMimeFilters: List<String>,
        validate: (ByteArray) -> ByteArray,
        virtualFileMessage: String,
    ): ByteArray {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
            isVirtualDocument(context, uri)
        ) {
            return readVirtualDocument(resolver, uri, streamMimeFilters, validate, virtualFileMessage)
        }
        try {
            resolver.openInputStream(uri)?.use { stream ->
                val bytes = stream.readBytes()
                if (bytes.isNotEmpty()) return validate(bytes)
            }
        } catch (e: Exception) {
            if (!isVirtualFileError(e)) throw mapReadException(e, virtualFileMessage)
        }
        readViaTypedAsset(resolver, uri, streamMimeFilters)?.let { return validate(it) }
        readViaFileDescriptor(resolver, uri)?.let { return validate(it) }
        throw IOException(virtualFileMessage)
    }

    @RequiresApi(Build.VERSION_CODES.N)
    private fun isVirtualDocument(context: Context, uri: Uri): Boolean {
        if (!DocumentsContract.isDocumentUri(context, uri)) return false
        context.contentResolver.query(
            uri,
            arrayOf(DocumentsContract.Document.COLUMN_FLAGS),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val flags = cursor.getInt(0)
                return (flags and DocumentsContract.Document.FLAG_VIRTUAL_DOCUMENT) != 0
            }
        }
        return false
    }

    @Throws(IOException::class)
    private fun readVirtualDocument(
        resolver: ContentResolver,
        uri: Uri,
        streamMimeFilters: List<String>,
        validate: (ByteArray) -> ByteArray,
        virtualFileMessage: String,
    ): ByteArray {
        readViaTypedAsset(resolver, uri, streamMimeFilters)?.let { return validate(it) }
        throw IOException(virtualFileMessage)
    }

    private fun readViaTypedAsset(
        resolver: ContentResolver,
        uri: Uri,
        streamMimeFilters: List<String>,
    ): ByteArray? {
        for (filter in streamMimeFilters) {
            val streamTypes = resolver.getStreamTypes(uri, filter) ?: continue
            for (mime in streamTypes) {
                try {
                    resolver.openTypedAssetFileDescriptor(uri, mime, null)?.use { afd ->
                        afd.createInputStream()?.use { return it.readBytes() }
                    }
                } catch (_: Exception) {
                }
            }
        }
        return null
    }

    private fun readViaFileDescriptor(resolver: ContentResolver, uri: Uri): ByteArray? {
        return try {
            resolver.openFileDescriptor(uri, "r")?.use { pfd ->
                android.os.ParcelFileDescriptor.AutoCloseInputStream(pfd).use { it.readBytes() }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun isVirtualFileError(e: Exception): Boolean {
        val msg = e.message.orEmpty()
        return msg.contains("virtual", ignoreCase = true) ||
            msg.contains("acc=", ignoreCase = true)
    }

    private fun mapReadException(e: Exception, virtualFileMessage: String): IOException {
        if (isVirtualFileError(e)) return IOException(virtualFileMessage, e)
        return when (e) {
            is FileNotFoundException -> IOException("Dosya bulunamadı veya erişim izni yok", e)
            is IOException -> e
            else -> IOException(e.message ?: "Dosya okunamadı", e)
        }
    }
}
