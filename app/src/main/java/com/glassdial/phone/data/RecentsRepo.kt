package com.glassdial.phone.data

import android.annotation.SuppressLint
import android.content.Context
import android.provider.CallLog
import android.telecom.TelecomManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RecentEntry(
    val number: String,
    val name: String?,
    val photoUri: String?,
    val type: Int,          // CallLog.Calls.INCOMING_TYPE etc
    val lastTime: Long,
    val count: Int,
    val durationSec: Long,
    val simLabel: String?,
    val label: String?      // "Mobile" from cached name? we use contact label
)

object RecentsRepo {

    @SuppressLint("MissingPermission")
    suspend fun load(c: Context): List<RecentEntry> = withContext(Dispatchers.IO) {
        val out = ArrayList<RecentEntry>()
        val tm = c.getSystemService(TelecomManager::class.java)
        val proj = arrayOf(
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.CACHED_PHOTO_URI,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
            CallLog.Calls.PHONE_ACCOUNT_ID
        )
        c.contentResolver.query(
            CallLog.Calls.CONTENT_URI, proj, null, null,
            "${CallLog.Calls.DATE} DESC"
        )?.use { cur ->
            var n = 0
            while (cur.moveToNext() && n < 300) {
                n++
                val number = cur.getString(0) ?: continue
                var name = cur.getString(1)
                val photo = cur.getString(2)
                val type = cur.getInt(3)
                val date = cur.getLong(4)
                val dur = cur.getLong(5)
                val accId = cur.getString(6)
                var sim: String? = null
                if (accId != null) {
                    sim = try {
                        tm?.callCapablePhoneAccounts?.firstOrNull { it.id == accId }?.let {
                            tm.getPhoneAccount(it)?.label?.toString()
                        }
                    } catch (_: SecurityException) { null }
                }
                if (name == null) {
                    val info = ContactsRepo.lookup(c, number)
                    name = info.name
                }
                // Group consecutive same-number same-type rows
                val last = out.lastOrNull()
                if (last != null && last.number == number && last.type == type) {
                    out[out.lastIndex] = last.copy(count = last.count + 1)
                } else {
                    out.add(RecentEntry(number, name, photo, type, date, 1, dur, sim, null))
                }
            }
        }
        out
    }
}

fun formatAgo(t: Long, now: Long = System.currentTimeMillis()): String {
    val diff = now - t
    val mins = diff / 60000
    return when {
        mins < 1 -> "Just now"
        mins < 60 -> "$mins min${if (mins == 1L) "" else "s"} ago"
        mins < 1440 -> "${mins / 60} hr ago"
        mins < 2880 -> "Yesterday"
        else -> {
            val fmt = java.text.SimpleDateFormat("d MMM", java.util.Locale.getDefault())
            fmt.format(java.util.Date(t))
        }
    }
}
