package com.example.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class ContactMatch(
  val id: String,
  val displayName: String,
  val phoneNumber: String,
)

/**
 * Parameterized, permission-aware Contacts query helper for Universal Instant Search.
 * Uses Intent.ACTION_DIAL so zero dangerous CALL_PHONE permission is required.
 */
object ContactSearchHelper {

  fun hasContactsPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
      PackageManager.PERMISSION_GRANTED

  suspend fun searchContacts(
    context: Context,
    query: String,
    limit: Int = 3,
  ): List<ContactMatch> =
    withContext(Dispatchers.IO) {
      val trimmed = query.trim()
      if (trimmed.length < 2 || !hasContactsPermission(context)) return@withContext emptyList()

      val results = mutableListOf<ContactMatch>()
      val seenNumbers = mutableSetOf<String>()
      val projection =
        arrayOf(
          ContactsContract.CommonDataKinds.Phone._ID,
          ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
          ContactsContract.CommonDataKinds.Phone.NUMBER,
        )
      val selection =
        "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ? OR " +
          "${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
      val pattern = "%$trimmed%"

      try {
        context.contentResolver
          .query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            selection,
            arrayOf(pattern, pattern),
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
          )
          ?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone._ID)
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext() && results.size < limit) {
              val id = if (idIdx >= 0) cursor.getString(idIdx) ?: "" else ""
              val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: continue else continue
              val number = if (numIdx >= 0) cursor.getString(numIdx) ?: continue else continue
              val normalized = number.filter { it.isDigit() || it == '+' }
              if (normalized.isNotEmpty() && seenNumbers.add(normalized)) {
                results.add(ContactMatch(id = id, displayName = name, phoneNumber = number))
              }
            }
          }
      } catch (_: SecurityException) {
        return@withContext emptyList()
      }
      results
    }

  fun dialContact(context: Context, phoneNumber: String): Boolean {
    return try {
      val intent =
        Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phoneNumber)}")).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      context.startActivity(intent)
      true
    } catch (_: Exception) {
      false
    }
  }
}
