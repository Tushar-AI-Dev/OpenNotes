package com.opennotes.app.engine

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Portable local `.opennotes.zip` backup and restore engine (100% offline, zero cloud lock-in).
 * Bundles `opennotes_db.json` along with `pdfs/`, `images/`, and `voice_memos/`.
 */
class BackupEngine(private val context: Context) {

    private val exportDir: File
        get() = File(context.cacheDir, EXPORT_SUBDIR).apply { if (!exists()) mkdirs() }

    /**
     * Creates a `.opennotes.zip` backup inside `cacheDir/exports/` containing [dbFile] and
     * all existing files under `filesDir/{pdfs,images,voice_memos}/`.
     */
    fun exportBackupZip(
        dbFile: File,
        outputFileName: String = "OpenNotes_Backup_${System.currentTimeMillis()}.opennotes.zip"
    ): File? {
        val safeName = sanitizeZipName(outputFileName)
        val outFile = File(exportDir, safeName)

        return try {
            ZipOutputStream(BufferedOutputStream(FileOutputStream(outFile))).use { zipOut ->
                if (dbFile.exists() && dbFile.isFile) {
                    writeFileToZip(zipOut, dbFile, dbFile.name)
                }

                ASSET_DIRS.forEach { dirName ->
                    val dir = File(context.filesDir, dirName)
                    if (dir.exists() && dir.isDirectory) {
                        dir.walkTopDown()
                            .filter { it.isFile }
                            .forEach { file ->
                                val relPath = file.relativeTo(context.filesDir).path.replace('\\', '/')
                                writeFileToZip(zipOut, file, relPath)
                            }
                    }
                }
            }
            outFile
        } catch (e: Exception) {
            Log.e(TAG, "Failed to export backup zip", e)
            if (outFile.exists()) outFile.delete()
            null
        }
    }

    /**
     * Safely restores a `.opennotes.zip` archive from [uri] into `context.filesDir` and [targetDbFile],
     * validating every entry against Zip-Slip path traversal. Returns the count of restored files.
     */
    fun importBackupZip(uri: Uri, targetDbFile: File): Result<Int> {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return Result.failure(IllegalArgumentException("Cannot open backup stream"))

            val canonicalFilesRoot = context.filesDir.canonicalFile
            var restoredCount = 0

            ZipInputStream(BufferedInputStream(inputStream)).use { zipIn ->
                var entry: ZipEntry? = zipIn.nextEntry
                while (entry != null) {
                    val entryName = entry.name.replace('\\', '/').trimStart('/')
                    if (entryName.isBlank() || entryName.contains("..")) {
                        return Result.failure(SecurityException("Unsafe zip entry: ${entry.name}"))
                    }

                    if (!entry.isDirectory) {
                        val destFile = when {
                            entryName == targetDbFile.name || entryName == DEFAULT_DB_NAME -> targetDbFile
                            ASSET_DIRS.any { entryName.startsWith("$it/") } -> File(context.filesDir, entryName)
                            else -> null
                        }

                        if (destFile != null) {
                            val canonicalDest = destFile.canonicalFile
                            val allowed = canonicalDest == targetDbFile.canonicalFile ||
                                canonicalDest.path.startsWith(canonicalFilesRoot.path + File.separator)
                            if (!allowed) {
                                return Result.failure(SecurityException("Zip-Slip blocked for entry: ${entry.name}"))
                            }
                            destFile.parentFile?.mkdirs()
                            FileOutputStream(destFile).use { out ->
                                zipIn.copyTo(out)
                            }
                            restoredCount++
                        }
                    }

                    zipIn.closeEntry()
                    entry = zipIn.nextEntry
                }
            }

            if (restoredCount == 0) {
                Result.failure(IllegalStateException("Backup archive contained no recognized OpenNotes files"))
            } else {
                Result.success(restoredCount)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to import backup zip from $uri", e)
            Result.failure(e)
        }
    }

    private fun writeFileToZip(zipOut: ZipOutputStream, file: File, entryName: String) {
        zipOut.putNextEntry(ZipEntry(entryName))
        BufferedInputStream(FileInputStream(file)).use { input ->
            input.copyTo(zipOut)
        }
        zipOut.closeEntry()
    }

    private fun sanitizeZipName(raw: String): String {
        val base = raw
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()
            .ifEmpty { "OpenNotes_Backup_${System.currentTimeMillis()}" }
        return if (base.endsWith(".zip", ignoreCase = true)) base else "$base.zip"
    }

    companion object {
        private const val TAG = "BackupEngine"
        private const val EXPORT_SUBDIR = "exports"
        private const val DEFAULT_DB_NAME = "opennotes_db.json"
        private val ASSET_DIRS = listOf("pdfs", "images", "voice_memos")
    }
}
