package com.glassdial.phone.ui

import android.content.Context
import android.telecom.PhoneAccountHandle
import com.glassdial.phone.data.Prefs
import com.glassdial.phone.data.SimRepo
import kotlinx.coroutines.flow.first

object CallRouter {
    /** Per-contact SIM choice wins; otherwise the global default SIM. */
    suspend fun preferredHandle(ctx: Context, number: String): PhoneAccountHandle? {
        val sims = SimRepo.sims(ctx)
        val perContact = Prefs.simPrefFor(ctx, number).first()
        if (perContact != null) {
            sims.firstOrNull { it.handle?.id == perContact }?.let { return it.handle }
        }
        val def = Prefs.defaultSim(ctx).first()
        if (def != null) {
            sims.firstOrNull { it.handle?.id == def }?.let { return it.handle }
        }
        return sims.firstOrNull()?.handle
    }

    suspend fun dial(ctx: Context, number: String) =
        placeCall(ctx, number, preferredHandle(ctx, number))
}
