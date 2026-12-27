package com.womenshield.app.utils

import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

object HashUtils {
    fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun sha256File(file: File): String {
        if (!file.exists()) return sha256("${file.name}-${System.currentTimeMillis()}")
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { fis ->
                val buffer = ByteArray(8192)
                var read: Int
                while (fis.read(buffer).also { read = it } != -1) {
                    digest.update(buffer, 0, read)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            sha256("${file.absolutePath}-${file.length()}")
        }
    }

    fun shortHash(fullHash: String): String {
        return if (fullHash.length > 16) "${fullHash.take(8)}…${fullHash.takeLast(6)}" else fullHash
    }
}
