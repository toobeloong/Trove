package com.toobeloong.trove.util

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.UUID

object ImageStore {
    private const val DIR = "wardrobe_images"

    fun save(context: Context, uri: Uri): String? = runCatching {
        val dir = File(context.filesDir, DIR).apply { mkdirs() }
        val name = "${UUID.randomUUID()}.jpg"
        val target = File(dir, name)
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        name
    }.getOrNull()

    fun file(context: Context, name: String?): File? {
        if (name.isNullOrBlank()) return null
        return File(File(context.filesDir, DIR), name).takeIf { it.exists() }
    }

    fun readBytes(context: Context, name: String?): ByteArray? {
        val f = file(context, name) ?: return null
        return runCatching { f.readBytes() }.getOrNull()
    }

    fun saveBytes(context: Context, name: String, bytes: ByteArray): Boolean = runCatching {
        if (name.isBlank() || name.contains('/') || name.contains('\\')) return false
        val dir = File(context.filesDir, DIR).apply { mkdirs() }
        val tmp = File(dir, "$name.tmp")
        tmp.writeBytes(bytes)
        tmp.renameTo(File(dir, name))
    }.getOrDefault(false)
}
