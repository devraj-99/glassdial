package com.glassdial.phone.ui.call

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.Call
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassdial.phone.core.CallManager
import com.glassdial.phone.core.ReminderReceiver
import com.glassdial.phone.core.RingingController
import com.glassdial.phone.data.ContactsRepo
import com.glassdial.phone.data.Prefs
import com.glassdial.phone.ui.AccentGreen
import com.glassdial.phone.ui.GlassDialTheme
import com.glassdial.phone.ui.rememberGlassLayer
import com.glassdial.phone.ui.glassLayer
import com.glassdial.phone.ui.glassSurface

class IncomingCallActivity : ComponentActivity() {

    override fun onResume() {
        super.onResume()
        (com.glassdial.phone.core.CallManager.service as? com.glassdial.phone.core.GlassInCallService)
            ?.dismissNotification()
    }

    override fun onPause() {
        super.onPause()
        if (com.glassdial.phone.core.CallManager.call.value != null) {
            (com.glassdial.phone.core.CallManager.service as? com.glassdial.phone.core.GlassInCallService)
                ?.repostNotification()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        setContent { GlassDialTheme(dark = true) { Screen() } }
    }

    @Composable
    fun Screen() {
        val state by CallManager.state.collectAsState()
        val call by CallManager.call.collectAsState()
        val templates by Prefs.smsTemplates(this).collectAsState(initial = Prefs.DEFAULT_TEMPLATES)
        var smsPicker by remember { mutableStateOf(false) }

        val number = call?.details?.handle?.schemeSpecificPart ?: "Unknown"
        val info = remember(number) { ContactsRepo.lookup(this@IncomingCallActivity, number) }
        val hero = rememberCallHero(this, info.contactId)
        val simLabel = call?.details?.accountHandle?.let {
            try {
                getSystemService(android.telecom.TelecomManager::class.java)
                    ?.getPhoneAccount(it)?.label?.toString()
            } catch (_: SecurityException) { null }
        }

        // Leave this screen when the call is answered or ended.
        LaunchedEffect(state) {
            when (state) {
                Call.STATE_ACTIVE, Call.STATE_DIALING, Call.STATE_CONNECTING -> {
                    RingingController.stop(this@IncomingCallActivity)
                    startActivity(Intent(this@IncomingCallActivity, InCallActivity::class.java))
                    finish()
                }
                Call.STATE_DISCONNECTED, Call.STATE_DISCONNECTING -> {
                    RingingController.stop(this@IncomingCallActivity)
                    finish()
                }
            }
        }

        val backdrop = rememberGlassLayer()
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().glassLayer(backdrop)) {
                CallBackdrop(hero)
                Column(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(top = 90.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        info.name ?: number,
                        fontSize = 34.sp, fontWeight = FontWeight.ExtraBold,
                        color = Color.White, textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 30.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        listOfNotNull("Mobile", number.takeIf { info.name != null }, simLabel)
                            .joinToString(" · "),
                        fontSize = 16.sp, color = Color.White.copy(alpha = 0.75f)
                    )
                }
            }

            // Rings + answer/decline
            Box(
                Modifier.fillMaxWidth().height(340.dp).align(Alignment.Center),
                contentAlignment = Alignment.Center
            ) {
                RippleRings(Modifier.fillMaxSize())
                Box(
                    Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(AccentGreen)
                        .clickable { CallManager.answer() }
                        .semantics { contentDescription = "Answer" },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Call, null, tint = Color.White, modifier = Modifier.size(40.dp)) }
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 26.dp, bottom = 40.dp)
                        .size(56.dp)
                        .glassSurface(backdrop, CircleShape, dark = true, blurRadius = 22.dp)
                        .clickable { CallManager.reject() }
                        .semantics { contentDescription = "Decline" },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.CallEnd, null, tint = Color.White, modifier = Modifier.size(22.dp)) }
            }

            // Bottom pills
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 56.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                BottomPill(
                    icon = { Icon(Icons.Rounded.AccessTime, null, tint = androidx.compose.ui.graphics.Color(0xFF111111), modifier = Modifier.size(17.dp)) },
                    label = "Remind me"
                ) {
                    ReminderReceiver.schedule(this@IncomingCallActivity, info.name ?: number, number)
                    CallManager.reject()
                }
                BottomPill(
                    icon = { Icon(Icons.AutoMirrored.Rounded.Message, null, tint = androidx.compose.ui.graphics.Color(0xFF111111), modifier = Modifier.size(17.dp)) },
                    label = "Message"
                ) { smsPicker = !smsPicker }
            }

            if (smsPicker) {
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 130.dp, start = 40.dp, end = 40.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White)
                        .padding(8.dp)
                ) {
                    templates.forEach { t ->
                        Text(
                            t,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    CallManager.reject(t)
                                    smsPicker = false
                                }
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            color = androidx.compose.ui.graphics.Color(0xFF111111),
                            fontSize = 15.sp, fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomPill(icon: @Composable () -> Unit, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(26.dp))
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(horizontal = 26.dp, vertical = 15.dp)
            .semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(Modifier.width(9.dp))
        Text(label, color = androidx.compose.ui.graphics.Color(0xFF111111), fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}
