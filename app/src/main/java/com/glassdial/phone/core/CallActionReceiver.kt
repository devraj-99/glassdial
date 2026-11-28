package com.glassdial.phone.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ANSWER -> CallManager.answer()
            DECLINE -> CallManager.reject()
            HANGUP -> CallManager.disconnect()
        }
        RingingController.stop(context)
    }

    companion object {
        const val ANSWER = "com.glassdial.phone.ACTION_ANSWER"
        const val DECLINE = "com.glassdial.phone.ACTION_DECLINE"
        const val HANGUP = "com.glassdial.phone.ACTION_HANGUP"
    }
}
