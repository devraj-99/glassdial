package com.glassdial.phone.core

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import com.glassdial.phone.data.BlockedDb
import com.glassdial.phone.data.ContactsRepo
import com.glassdial.phone.data.Prefs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class GlassScreeningService : CallScreeningService() {

    override fun onScreenCall(details: Call.Details) {
        val number = details.handle?.schemeSpecificPart
        if (number.isNullOrBlank() || details.callDirection != Call.Details.DIRECTION_INCOMING) {
            respondToCall(details, allow())
            return
        }
        val digits = number.filter(Char::isDigit)
        val blocked = runBlocking {
            BlockedDb.get(this@GlassScreeningService).dao().numbers()
        }
        val isBlocked = blocked.any { b ->
            val bd = b.filter(Char::isDigit)
            bd.isNotEmpty() && (digits.endsWith(bd) || bd.endsWith(digits))
        }
        if (isBlocked) {
            respondToCall(
                details, CallResponse.Builder()
                    .setDisallowCall(true)
                    .setRejectCall(true)
                    .setSkipCallLog(false)
                    .setSkipNotification(true)
                    .build()
            )
            return
        }
        val silenceUnknown = runBlocking { Prefs.silenceUnknown(this@GlassScreeningService).first() }
        if (silenceUnknown && Build.VERSION.SDK_INT >= 29 && !ContactsRepo.hasContact(this, number)) {
            respondToCall(details, CallResponse.Builder().setSilenceCall(true).build())
            return
        }
        respondToCall(details, allow())
    }

    private fun allow(): CallResponse = CallResponse.Builder().build()
}
