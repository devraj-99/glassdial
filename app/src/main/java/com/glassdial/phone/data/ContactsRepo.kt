package com.glassdial.phone.data

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PhoneEntry(val number: String, val label: String)
data class ContactEntry(
    val id: Long,
    val name: String,
    val photoUri: String?,
    val starred: Boolean,
    val phones: List<PhoneEntry>
)

object ContactsRepo {

    private var cache: List<ContactEntry>? = null

    suspend fun load(c: Context, force: Boolean = false): List<ContactEntry> = withContext(Dispatchers.IO) {
        if (!force) cache?.let { return@withContext it }
        val cr = c.contentResolver
        val phonesByContact = HashMap<Long, MutableList<PhoneEntry>>()
        cr.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.TYPE,
                ContactsContract.CommonDataKinds.Phone.LABEL
            ), null, null, null
        )?.use { cur ->
            while (cur.moveToNext()) {
                val cid = cur.getLong(0)
                val num = cur.getString(1) ?: continue
                val type = cur.getInt(2)
                val label = ContactsContract.CommonDataKinds.Phone.getTypeLabel(
                    c.resources, type, cur.getString(3)
                ).toString()
                phonesByContact.getOrPut(cid) { mutableListOf() }.add(PhoneEntry(num, label))
            }
        }
        val out = ArrayList<ContactEntry>()
        cr.query(
            ContactsContract.Contacts.CONTENT_URI,
            arrayOf(
                ContactsContract.Contacts._ID,
                ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
                ContactsContract.Contacts.PHOTO_THUMBNAIL_URI,
                ContactsContract.Contacts.STARRED,
                ContactsContract.Contacts.HAS_PHONE_NUMBER
            ),
            "${ContactsContract.Contacts.HAS_PHONE_NUMBER} = 1", null,
            "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} COLLATE LOCALIZED ASC"
        )?.use { cur ->
            while (cur.moveToNext()) {
                val id = cur.getLong(0)
                val name = cur.getString(1) ?: continue
                val phones = phonesByContact[id] ?: continue
                out.add(ContactEntry(id, name, cur.getString(2), cur.getInt(3) == 1, phones))
            }
        }
        cache = out
        out
    }

    fun invalidate() { cache = null }

    /** Look up the contact for a phone number (used for incoming callers). */
    data class CallerInfo(val name: String?, val photoUri: String?, val contactId: Long?)

    fun lookup(c: Context, number: String): CallerInfo {
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        c.contentResolver.query(
            uri,
            arrayOf(
                ContactsContract.PhoneLookup.DISPLAY_NAME,
                ContactsContract.PhoneLookup.PHOTO_URI,
                ContactsContract.PhoneLookup._ID
            ), null, null, null
        )?.use { cur ->
            if (cur.moveToFirst()) return CallerInfo(cur.getString(0), cur.getString(1), cur.getLong(2))
        }
        // Fallback: trailing-digit match, for callers whose network sends the
        // number without the country code (or with it) vs how it was saved.
        val digits = number.filter { it.isDigit() }
        if (digits.length >= 7) {
            val tail = digits.takeLast(10)
            c.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID
                ),
                ContactsContract.CommonDataKinds.Phone.NUMBER + " LIKE ?",
                arrayOf("%$tail"), null
            )?.use { cur ->
                if (cur.moveToFirst()) return CallerInfo(cur.getString(0), cur.getString(1), cur.getLong(2))
            }
        }
        return CallerInfo(null, null, null)
    }

    fun hasContact(c: Context, number: String): Boolean {
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        c.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null)?.use {
            return it.moveToFirst()
        }
        return false
    }

    // ---- T9 search ----
    private val T9 = mapOf(
        '2' to "ABC", '3' to "DEF", '4' to "GHI", '5' to "JKL",
        '6' to "MNO", '7' to "PQRS", '8' to "TUV", '9' to "WXYZ"
    )

    private fun toT9(s: String): String = buildString {
        for (ch in s.uppercase()) {
            val digit = T9.entries.firstOrNull { ch in it.value }?.key
            if (digit != null) append(digit) else if (ch.isDigit()) append(ch)
        }
    }

    /** Contacts whose name T9-pattern or number contains the dialed digits. */
    fun t9Matches(all: List<ContactEntry>, digits: String, limit: Int = 6): List<ContactEntry> {
        if (digits.length < 2) return emptyList()
        val d = digits.filter { it.isDigit() }
        if (d.isEmpty()) return emptyList()
        return all.filter { ct ->
            ct.phones.any { it.number.filter(Char::isDigit).contains(d) } ||
                toT9(ct.name.filter { !it.isWhitespace() }).startsWith(d)
        }.take(limit)
    }

    fun search(all: List<ContactEntry>, query: String): List<ContactEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return all
        return all.filter { ct ->
            ct.name.lowercase().contains(q) || ct.phones.any { it.number.contains(q) }
        }
    }
}
