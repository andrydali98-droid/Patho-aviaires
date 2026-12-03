package com.veto.pathoaviaires.util

import android.content.Context
import android.net.Uri
import com.google.gson.GsonBuilder
import com.veto.pathoaviaires.data.*
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

data class BackupPayload(
    val exportDate: String,
    val signes: List<SigneAppel>,
    val variants: List<Variant>,
    val relations: List<SigneVariantCrossRef>
)

object StorageHelper {

    fun copyUriToInternalStorage(context: Context, uri: Uri): String? {
        return try {
            val imagesDir = File(context.filesDir, "images")
            if (!imagesDir.exists()) imagesDir.mkdirs()

            val fileName = "IMG_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            val destFile = File(imagesDir, fileName)

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            destFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun createTempCameraUri(context: Context): Pair<Uri, File> {
        val imagesDir = File(context.filesDir, "images")
        if (!imagesDir.exists()) imagesDir.mkdirs()
        val file = File(imagesDir, "CAM_${System.currentTimeMillis()}.jpg")
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Pair(uri, file)
    }

    suspend fun exportJsonBackup(context: Context, dao: PathoDao): File {
        val sdf = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.getDefault())
        val payload = BackupPayload(
            exportDate = sdf.format(Date()),
            signes = dao.getAllSignesOnce(),
            variants = dao.getAllVariantsOnce(),
            relations = dao.getAllCrossRefsOnce()
        )
        val gson = GsonBuilder().setPrettyPrinting().create()
        val jsonString = gson.toJson(payload)

        val backupDir = File(context.cacheDir, "backups")
        if (!backupDir.exists()) backupDir.mkdirs()
        val outFile = File(backupDir, "PathoAviaires_Backup_${sdf.format(Date())}.json")
        outFile.writeText(jsonString)
        return outFile
    }
}
