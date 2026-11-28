package com.glassdial.phone.data

import android.annotation.SuppressLint
import android.content.Context
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager

data class SimInfo(
    val slot: Int,
    val label: String,        // "SIM 1 · Jio"
    val carrier: String,
    val handle: PhoneAccountHandle?
)

object SimRepo {

    @SuppressLint("MissingPermission")
    fun sims(c: Context): List<SimInfo> {
        val tm = c.getSystemService(TelecomManager::class.java) ?: return emptyList()
        val handles = try { tm.callCapablePhoneAccounts.filter {
            try { tm.getPhoneAccount(it)?.isEnabled == true } catch (_: Exception) { false }
        } } catch (_: SecurityException) { emptyList() }

        val subs = try {
            val sm = c.getSystemService(SubscriptionManager::class.java)
            sm?.activeSubscriptionInfoList ?: emptyList()
        } catch (_: SecurityException) { emptyList() }

        if (subs.isNotEmpty()) {
            return subs.sortedBy { it.simSlotIndex }.map { sub ->
                val carrier = sub.carrierName?.toString()?.takeIf { it.isNotBlank() }
                    ?: sub.displayName?.toString() ?: "SIM ${sub.simSlotIndex + 1}"
                val handle = handles.firstOrNull {
                    it.id == sub.subscriptionId.toString() || it.id.endsWith(sub.subscriptionId.toString())
                }
                SimInfo(sub.simSlotIndex, "SIM ${sub.simSlotIndex + 1} · $carrier", carrier, handle)
            }
        }
        // Fallback: derive from phone accounts only
        return handles.mapIndexed { i, h ->
            val label = try { tm.getPhoneAccount(h)?.label?.toString() } catch (_: Exception) { null }
            SimInfo(i, "SIM ${i + 1} · ${label ?: "SIM ${i + 1}"}", label ?: "SIM ${i + 1}", h)
        }
    }
}
