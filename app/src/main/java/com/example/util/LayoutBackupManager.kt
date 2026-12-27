package com.example.util

import android.content.Context
import android.net.Uri
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Storage Access Framework helper for zero-permission JSON layout backup export/import.
 */
object LayoutBackupManager {
  private const val MAX_BACKUP_BYTES = 2 * 1024 * 1024 // 2 MB safety cap

  suspend fun writeJsonToUri(context: Context, uri: Uri, json: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      runCatching {
        val stream =
          context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IllegalStateException("Cannot open backup destination.")
        stream.use { out ->
          out.write(json.toByteArray(Charsets.UTF_8))
          out.flush()
        }
      }
    }

  suspend fun readJsonFromUri(context: Context, uri: Uri): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        val stream =
          context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Cannot open backup file.")
        val buffer = ByteArray(4 * 1024)
        val output = ByteArrayOutputStream()
        var total = 0
        stream.use { input ->
          while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > MAX_BACKUP_BYTES) {
              throw IllegalStateException("Backup file is too large.")
            }
            output.write(buffer, 0, read)
          }
        }
        output.toString(Charsets.UTF_8.name())
      }
    }
}
