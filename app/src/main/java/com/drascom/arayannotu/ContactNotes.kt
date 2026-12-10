package com.drascom.arayannotu

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds
import androidx.core.content.ContextCompat

data class ContactNote(val name: String, val note: String)

object ContactNotes {

    private fun hasPermission(context: Context) =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    /** Numaradan kişiyi bulur ve notunu döndürür. Not yoksa null. */
    fun forNumber(context: Context, number: String): ContactNote? {
        if (number.isBlank() || !hasPermission(context)) return null
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        val projection = arrayOf(ContactsContract.PhoneLookup._ID, ContactsContract.PhoneLookup.DISPLAY_NAME)
        val cr = context.contentResolver
        cr.query(uri, projection, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val name = c.getString(1).orEmpty()
                val note = notesForContact(context, id)
                if (note != null) return ContactNote(name, note)
            }
        }
        return null
    }

    /** Kişi URI'sinden (rehber seçici) not okur. */
    fun forContactUri(context: Context, contactUri: Uri): ContactNote? {
        if (!hasPermission(context)) return null
        val projection = arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME)
        context.contentResolver.query(contactUri, projection, null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val note = notesForContact(context, c.getLong(0)) ?: return null
                return ContactNote(c.getString(1).orEmpty(), note)
            }
        }
        return null
    }

    /** Tüm raw contact'lardaki notları birleştirir (boş ve tekrarlananlar atılır). */
    private fun notesForContact(context: Context, contactId: Long): String? {
        val notes = LinkedHashSet<String>()
        context.contentResolver.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(CommonDataKinds.Note.NOTE),
            "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
            arrayOf(contactId.toString(), CommonDataKinds.Note.CONTENT_ITEM_TYPE),
            null,
        )?.use { c ->
            while (c.moveToNext()) {
                c.getString(0)?.trim()?.takeIf { it.isNotEmpty() }?.let { notes.add(it) }
            }
        }
        return if (notes.isEmpty()) null else notes.joinToString("\n\n")
    }
}
