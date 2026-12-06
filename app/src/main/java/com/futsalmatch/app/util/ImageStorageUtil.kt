package com.futsalmatch.app.util

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/**
 * Utilitas pengelolaan file foto/logo tim di penyimpanan internal aplikasi (`filesDir/team_photos`).
 * Dilengkapi fungsi pembersihan otomatis agar file foto lama tidak menumpuk di memori perangkat.
 */
object ImageStorageUtil {
    private const val PHOTO_DIR_NAME = "team_photos"

    // Menyalin gambar terpilih dari galeri ke folder internal aplikasi dan mengembalikan path file-nya
    fun copyUriToFilesDir(context: Context, uri: Uri): String? {
        return try {
            val dir = File(context.filesDir, PHOTO_DIR_NAME)
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "team_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            }
            file.absolutePath
        } catch (e: Exception) {
            null
        }
    }

    // Menghapus file foto lama secara aman jika berada di dalam folder internal team_photos
    fun deletePhotoFile(context: Context, photoPath: String?) {
        if (photoPath.isNullOrBlank()) return
        try {
            val photoDir = File(context.filesDir, PHOTO_DIR_NAME).canonicalPath
            val targetFile = File(photoPath)
            if (targetFile.exists() && targetFile.canonicalPath.startsWith(photoDir)) {
                targetFile.delete()
            }
        } catch (_: Exception) {
            // Abaikan error penghapusan agar tidak mengganggu alur utama penyimpanan profil
        }
    }
}
