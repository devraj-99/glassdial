package com.glassdial.phone.ui.call

import android.os.Build
import android.os.Bundle
import android.telecom.Call
import android.telecom.CallAudioState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassdial.phone.core.CallManager
import com.glassdial.phone.data.ContactsRepo
import com.glassdial.phone.ui.EndRed
import com.glassdial.phone.ui.GlassDialTheme
import com.glassdial.phone.ui.rememberGlassLayer
import com.glassdial.phone.ui.glassLayer
import com.glassdial.phone.ui.glassSurface
import kotlinx.coroutines.delay

class InCallActivity : ComponentActivity() {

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
        val muted by CallManager.muted.collectAsState()
        val route by CallManager.audioRoute.collectAsState()
        var keypadOpen by remember { mutableStateOf(false) }

        val number = call?.details?.handle?.schemeSpecificPart ?: "Unknown"
        val info = remember(number) { ContactsRepo.lookup(this@InCallActivity, number) }
        val hero = rememberCallHero(this, info.contactId)
        val simLabel = call?.details?.accountHandle?.let {
            try {
                getSystemService(android.telecom.TelecomManager::class.java)
                    ?.getPhoneAccount(it)?.label?.toString()
            } catch (_: SecurityException) { null }
        }

        var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(state) {
            while (state == Call.STATE_ACTIVE) {
                delay(1000)
                now = System.currentTimeMillis()
            }
        }
        LaunchedEffect(state) {
            if (state == Call.STATE_DISCONNECTED || state == Call.STATE_DISCONNECTING) finish()
        }

        val connectMs = call?.details?.connectTimeMillis ?: 0L
        val elapsed = if (state == Call.STATE_ACTIVE && connectMs > 0) (now - connectMs) / 1000 else 0L
        val timer = "%d:%02d".format(elapsed / 60, elapsed % 60)

        val backdrop = rememberGlassLayer()
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().glassLayer(backdrop)) {
                CallBackdrop(hero)
                Column(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(top = 96.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        info.name ?: number,
                        fontSize = 32.sp, fontWeight = FontWeight.ExtraBold,
                        color = Color.White, textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 30.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        when (state) {
                            Call.STATE_ACTIVE -> timer
                            Call.STATE_DIALING, Call.STATE_CONNECTING -> "Calling…"
                            Call.STATE_RINGING -> "Ringing…"
                            Call.STATE_HOLDING -> "On hold"
                            else -> ""
                        },
                        fontSize = 24.sp, fontWeight = FontWeight.Light, color = Color.White
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        listOfNotNull(simLabel, if (info.name != null) number else null).joinToString(" · "),
                        fontSize = 13.5.sp, color = Color.White.copy(alpha = 0.7f),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Action grid
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 150.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 46.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    CallAction(Icons.Rounded.MicOff, "Mute", muted, backdrop) { CallManager.toggleMute() }
                    CallAction(Icons.Rounded.Dialpad, "Keypad", keypadOpen, backdrop) { keypadOpen = !keypadOpen }
                    CallAction(Icons.Rounded.VolumeUp, "Speaker", route == CallAudioState.ROUTE_SPEAKER, backdrop) { CallManager.toggleSpeaker() }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 46.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    CallAction(Icons.Rounded.Pause, "Hold", state == Call.STATE_HOLDING, backdrop) { CallManager.toggleHold() }
                    CallAction(Icons.Rounded.Add, "Add call", false, backdrop) {
                        // Real: opens the dialer keypad; telephony holds this call
                        // automatically when the second call is placed.
                        startActivity(
                            android.content.Intent(this@InCallActivity, com.glassdial.phone.MainActivity::class.java)
                                .putExtra("tab", "keypad")
                                .addFlags(android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                        )
                    }
                    // third slot kept empty to mirror the grid rhythm
                    Spacer(Modifier.size(78.dp))
                }
            }

            // End call
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 46.dp)
                    .size(86.dp)
                    .clip(CircleShape)
                    .background(EndRed)
                    .clickable { CallManager.disconnect() }
                    .semantics { contentDescription = "End call" },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.CallEnd, null, tint = Color.White, modifier = Modifier.size(36.dp)) }

            if (keypadOpen) {
                DtmfPad(
                    backdrop = backdrop,
                    onKey = { CallManager.playDtmf(it) },
                    onClose = { keypadOpen = false },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 24.dp)
                )
            }
        }
    }
}

@Composable
private fun CallAction(
    icon: ImageVector,
    label: String,
    active: Boolean,
    backdrop: com.kyant.backdrop.backdrops.LayerBackdrop?,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(78.dp)
                .glassSurface(
                    backdrop, CircleShape, dark = true, blurRadius = 22.dp,
                    tint = if (active) Color.White.copy(alpha = 0.28f) else null
                )
                .clickable(onClick = onClick)
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(28.dp)) }
        Text(label, fontSize = 13.sp, color = Color.White.copy(alpha = 0.75f), fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DtmfPad(
    backdrop: com.kyant.backdrop.backdrops.LayerBackdrop?,
    onKey: (Char) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keys = listOf(
        listOf('1', '2', '3'), listOf('4', '5', '6'),
        listOf('7', '8', '9'), listOf('*', '0', '#')
    )
    Column(
        modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(32.dp))
            .glassSurface(backdrop, androidx.compose.foundation.shape.RoundedCornerShape(32.dp), dark = true, blurRadius = 26.dp)
            .padding(horizontal = 26.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        keys.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { k ->
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .clickable { onKey(k) }
                            .semantics { contentDescription = "dtmf_$k" },
                        contentAlignment = Alignment.Center
                    ) { Text(k.toString(), color = Color.White, fontSize = 24.sp) }
                }
            }
        }
        Text(
            "Hide keypad",
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clickable(onClick = onClose)
                .padding(6.dp)
        )
    }
}
