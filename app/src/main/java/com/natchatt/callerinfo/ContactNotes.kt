package com.natchatt.callerinfo

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.time.MonthDay
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Banner'da gösterilecek içerik. [rows] yalnızca seçili ve dolu bilgi alanlarını, [BannerField] sırasıyla içerir. */
data class BannerContent(
    val name: String?,
    val photo: Bitmap?,
    val rows: List<Pair<BannerField, String>>,
)

object ContactNotes {

    private fun hasPermission(context: Context) =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    /** Numaradan kişiyi bulur; gösterilecek bir şey yoksa null. Ana thread dışında çağrılmalı. */
    fun forNumber(context: Context, number: String, settings: CallerSettings): BannerContent? {
        if (number.isBlank() || !hasPermission(context)) return null
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        val projection = arrayOf(
            ContactsContract.PhoneLookup._ID,
            ContactsContract.PhoneLookup.DISPLAY_NAME,
            ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI,
            ContactsContract.PhoneLookup.TYPE,
            ContactsContract.PhoneLookup.LABEL,
        )
        context.contentResolver.query(uri, projection, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val phoneLabel = if (c.isNull(3)) null else
                    CommonDataKinds.Phone.getTypeLabel(context.resources, c.getInt(3), c.getString(4)).toString()
                build(context, settings, c.getLong(0), c.getString(1), c.getString(2), phoneLabel)
                    ?.let { return it }
            }
        }
        return null
    }

    /** Kişi URI'sinden (rehber seçici) içerik oluşturur. */
    fun forContactUri(context: Context, contactUri: Uri, settings: CallerSettings): BannerContent? {
        if (!hasPermission(context)) return null
        val projection = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.DISPLAY_NAME,
            ContactsContract.Contacts.PHOTO_THUMBNAIL_URI,
        )
        context.contentResolver.query(contactUri, projection, null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                return build(context, settings, c.getLong(0), c.getString(1), c.getString(2), null)
            }
        }
        return null
    }

    private fun build(
        context: Context,
        settings: CallerSettings,
        contactId: Long,
        displayName: String?,
        photoUri: String?,
        lookupPhoneLabel: String?,
    ): BannerContent? {
        val fields = settings.fields
        // Yalnızca seçili alanlar okunur; "yalnızca notu olanlar" açıksa not koşul için gerekir.
        val needed = fields.filterTo(mutableSetOf()) { it.isInfo }
        if (settings.onlyWithNote) needed += BannerField.NOTE
        val data = readData(context, contactId, needed)
        if (lookupPhoneLabel != null) data[BannerField.PHONE_LABEL] = linkedSetOf(lookupPhoneLabel)

        if (settings.onlyWithNote && data[BannerField.NOTE].isNullOrEmpty()) return null

        val rows = BannerField.entries
            .filter { it.isInfo && it in fields }
            .mapNotNull { f ->
                val values = data[f]?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                f to values.joinToString(if (f == BannerField.NOTE) "\n\n" else ", ")
            }
        // Hiçbir seçili bilgi alanı dolu değilse banner gösterilmez (ad/fotoğraf tek başına yetmez).
        if (rows.isEmpty()) return null

        val name = displayName?.trim()?.takeIf { BannerField.NAME in fields && it.isNotEmpty() }
        val photo = if (BannerField.PHOTO in fields && !photoUri.isNullOrEmpty()) loadPhoto(context, photoUri) else null
        return BannerContent(name, photo, rows)
    }

    private fun loadPhoto(context: Context, uri: String): Bitmap? = try {
        context.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it) }
    } catch (_: Exception) {
        null
    }

    private fun mimeType(field: BannerField): String? = when (field) {
        BannerField.PHOTO, BannerField.NAME -> null // kişi sorgusundan gelir
        BannerField.NOTE -> CommonDataKinds.Note.CONTENT_ITEM_TYPE
        BannerField.COMPANY, BannerField.JOB_TITLE -> CommonDataKinds.Organization.CONTENT_ITEM_TYPE
        BannerField.NICKNAME -> CommonDataKinds.Nickname.CONTENT_ITEM_TYPE
        BannerField.GROUPS -> CommonDataKinds.GroupMembership.CONTENT_ITEM_TYPE
        BannerField.EMAIL -> CommonDataKinds.Email.CONTENT_ITEM_TYPE
        BannerField.ADDRESS -> CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE
        BannerField.BIRTHDAY -> CommonDataKinds.Event.CONTENT_ITEM_TYPE
        BannerField.WEBSITE -> CommonDataKinds.Website.CONTENT_ITEM_TYPE
        BannerField.RELATION -> CommonDataKinds.Relation.CONTENT_ITEM_TYPE
        BannerField.PHONE_LABEL -> CommonDataKinds.Phone.CONTENT_ITEM_TYPE
    }

    /** Kişinin tüm raw contact'larından yalnızca [needed] alanlarını toplar (boş ve tekrarlananlar atılır). */
    private fun readData(
        context: Context,
        contactId: Long,
        needed: Set<BannerField>,
    ): MutableMap<BannerField, LinkedHashSet<String>> {
        val out = LinkedHashMap<BannerField, LinkedHashSet<String>>()
        val mimeTypes = needed.mapNotNull(::mimeType).distinct()
        if (mimeTypes.isEmpty()) return out
        fun add(f: BannerField, v: String?) {
            v?.trim()?.takeIf { it.isNotEmpty() }?.let { out.getOrPut(f) { LinkedHashSet() }.add(it) }
        }
        val groupIds = LinkedHashSet<Long>()
        val phoneLabels = LinkedHashSet<String>()
        val res = context.resources
        val d = ContactsContract.Data.DATA1
        context.contentResolver.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(ContactsContract.Data.MIMETYPE, d, ContactsContract.Data.DATA2, ContactsContract.Data.DATA3, ContactsContract.Data.DATA4),
            "${ContactsContract.Data.CONTACT_ID} = ? AND " +
                "${ContactsContract.Data.MIMETYPE} IN (${mimeTypes.joinToString(",") { "?" }})",
            arrayOf(contactId.toString(), *mimeTypes.toTypedArray()),
            null,
        )?.use { c ->
            while (c.moveToNext()) {
                val v1 = c.getString(1)
                when (c.getString(0)) {
                    CommonDataKinds.Note.CONTENT_ITEM_TYPE -> add(BannerField.NOTE, v1)
                    CommonDataKinds.Organization.CONTENT_ITEM_TYPE -> {
                        add(BannerField.COMPANY, v1) // COMPANY = DATA1
                        add(BannerField.JOB_TITLE, c.getString(4)) // TITLE = DATA4
                    }
                    CommonDataKinds.Nickname.CONTENT_ITEM_TYPE -> add(BannerField.NICKNAME, v1)
                    CommonDataKinds.GroupMembership.CONTENT_ITEM_TYPE -> v1?.toLongOrNull()?.let { groupIds.add(it) }
                    CommonDataKinds.Email.CONTENT_ITEM_TYPE -> add(BannerField.EMAIL, v1)
                    CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE ->
                        add(BannerField.ADDRESS, v1?.replace(Regex("\\s*\\n\\s*"), ", "))
                    CommonDataKinds.Event.CONTENT_ITEM_TYPE ->
                        if (!c.isNull(2) && c.getInt(2) == CommonDataKinds.Event.TYPE_BIRTHDAY) {
                            add(BannerField.BIRTHDAY, formatDate(v1))
                        }
                    CommonDataKinds.Website.CONTENT_ITEM_TYPE -> add(BannerField.WEBSITE, v1)
                    CommonDataKinds.Relation.CONTENT_ITEM_TYPE -> {
                        val name = v1?.trim()
                        if (!name.isNullOrEmpty()) {
                            val type = if (c.isNull(2)) null else
                                CommonDataKinds.Relation.getTypeLabel(res, c.getInt(2), c.getString(3))?.toString()
                            add(BannerField.RELATION, if (type.isNullOrBlank()) name else "$name ($type)")
                        }
                    }
                    CommonDataKinds.Phone.CONTENT_ITEM_TYPE ->
                        if (!c.isNull(2)) {
                            CommonDataKinds.Phone.getTypeLabel(res, c.getInt(2), c.getString(3))
                                ?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { phoneLabels.add(it) }
                        }
                }
            }
        }
        groupTitles(context, groupIds).forEach { add(BannerField.GROUPS, it) }
        // Rehber seçicide numara bilinmediğinden kişinin ilk numara etiketi kullanılır.
        phoneLabels.firstOrNull()?.let { add(BannerField.PHONE_LABEL, it) }
        return out
    }

    /** Kullanıcı gruplarının adları; sistem grupları ("My Contacts", "Starred" vb.) atlanır. */
    private fun groupTitles(context: Context, ids: Set<Long>): List<String> {
        if (ids.isEmpty()) return emptyList()
        val titles = ArrayList<String>()
        context.contentResolver.query(
            ContactsContract.Groups.CONTENT_URI,
            arrayOf(
                ContactsContract.Groups.TITLE,
                ContactsContract.Groups.SYSTEM_ID,
                ContactsContract.Groups.AUTO_ADD,
                ContactsContract.Groups.FAVORITES,
            ),
            "${ContactsContract.Groups._ID} IN (${ids.joinToString(",")})",
            null,
            null,
        )?.use { c ->
            while (c.moveToNext()) {
                val system = !c.isNull(1) || (!c.isNull(2) && c.getInt(2) != 0) || (!c.isNull(3) && c.getInt(3) != 0)
                if (system) continue
                c.getString(0)?.trim()?.takeIf { it.isNotEmpty() }?.let { titles.add(it) }
            }
        }
        return titles
    }

    private fun formatDate(raw: String?): String? {
        val s = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val locale = Locale.getDefault()
        return try {
            if (s.startsWith("--")) {
                MonthDay.parse(s).atYear(2000).format(DateTimeFormatter.ofPattern("d MMMM", locale))
            } else {
                LocalDate.parse(s.take(10)).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))
            }
        } catch (_: Exception) {
            s
        }
    }
}
