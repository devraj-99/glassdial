package com.glassdial.phone.core

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import androidx.core.app.NotificationCompat
import com.glassdial.phone.App
import com.glassdial.phone.data.ContactsRepo
import com.glassdial.phone.ui.call.InCallActivity
import com.glassdial.phone.ui.call.IncomingCallActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class GlassInCallService : InCallService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val stateCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            if (state == Call.STATE_RINGING || state == Call.STATE_DISCONNECTED) return
            postCallNotification(call)
            if (state == Call.STATE_ACTIVE) RingingController.stop(this@GlassInCallService)
        }
    }

    /** Re-post the call notification (used when the call UI goes to background). */
    fun repostNotification() {
        CallManager.call.value?.let { postCallNotification(it) }
    }

    /** Dismiss the heads-up while our full-screen call UI is in front. */
    fun dismissNotification() {
        getSystemService(NotificationManager::class.java)?.cancel(NOTIF_ID)
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallManager.onCallAdded(call, this)
        call.registerCallback(stateCallback)
        when (call.state) {
            Call.STATE_RINGING -> {
                scope.launch { RingingController.start(this@GlassInCallService) }
                showCallUi(ringing = true)
            }
            Call.STATE_DIALING, Call.STATE_CONNECTING, Call.STATE_ACTIVE -> {
                showCallUi(ringing = false)
            }
            else -> Unit
        }
        postCallNotification(call)
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        call.unregisterCallback(stateCallback)
        if (call.state == Call.STATE_RINGING || CallManager.state.value == Call.STATE_RINGING) {
            RingingController.stop(this)
        }
        RingingController.stop(this)
        CallManager.onCallRemoved(call)
        getSystemService(NotificationManager::class.java)?.cancel(NOTIF_ID)
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        super.onCallAudioStateChanged(audioState)
        CallManager.onAudioStateChanged(audioState)
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun showCallUi(ringing: Boolean) {
        val cls = if (ringing) IncomingCallActivity::class.java else InCallActivity::class.java
        val i = Intent(this, cls).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { startActivity(i) } catch (_: Exception) { /* full-screen notification covers it */ }
    }

    private fun pi(action: String): PendingIntent {
        val i = Intent(this, CallActionReceiver::class.java).setAction(action)
            .setPackage(packageName)
        return PendingIntent.getBroadcast(
            this, action.hashCode(), i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun postCallNotification(call: Call) {
        val ringing = call.state == Call.STATE_RINGING
        val content = Intent(this, if (ringing) IncomingCallActivity::class.java else InCallActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val fullScreen = PendingIntent.getActivity(
            this, 1, content, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val number = call.details?.handle?.schemeSpecificPart
        val caller = number?.let { ContactsRepo.lookup(this, it).name } ?: number ?: "Unknown"
        val b = NotificationCompat.Builder(this, App.CHAN_CALLS)
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setContentTitle(caller)
            .setContentText(if (ringing) "Incoming call" else "Ongoing call")
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullScreen, true)
            .setContentIntent(fullScreen)
        if (ringing) {
            b.addAction(0, "Decline", pi(CallActionReceiver.DECLINE))
            b.addAction(0, "Answer", pi(CallActionReceiver.ANSWER))
        } else {
            b.addAction(0, "Hang up", pi(CallActionReceiver.HANGUP))
        }
        val nm = getSystemService(NotificationManager::class.java)
        nm?.notify(NOTIF_ID, b.build())
    }

    companion object { const val NOTIF_ID = 41 }
}
