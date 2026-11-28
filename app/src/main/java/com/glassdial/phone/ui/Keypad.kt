package com.glassdial.phone.ui

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Bundle
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassdial.phone.data.ContactsRepo
import com.glassdial.phone.data.Prefs
import com.glassdial.phone.data.SimInfo
import com.glassdial.phone.data.SimRepo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val KEYS = listOf(
    listOf("1" to "", "2" to "ABC", "3" to "DEF"),
    listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
    listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
    listOf("*" to "", "0" to "+", "#" to "")
)

private var toneGen: ToneGenerator? = null
private fun keyTone(digit: Char) {
    try {
        if (toneGen == null) toneGen = ToneGenerator(AudioManager.STREAM_DTMF, 70)
        val tone = when (digit) {
            '1' -> ToneGenerator.TONE_DTMF_1; '2' -> ToneGenerator.TONE_DTMF_2
            '3' -> ToneGenerator.TONE_DTMF_3; '4' -> ToneGenerator.TONE_DTMF_4
            '5' -> ToneGenerator.TONE_DTMF_5; '6' -> ToneGenerator.TONE_DTMF_6
            '7' -> ToneGenerator.TONE_DTMF_7; '8' -> ToneGenerator.TONE_DTMF_8
            '9' -> ToneGenerator.TONE_DTMF_9; '0' -> ToneGenerator.TONE_DTMF_0
            '*' -> ToneGenerator.TONE_DTMF_S; '#' -> ToneGenerator.TONE_DTMF_P
            else -> return
        }
        toneGen?.startTone(tone, 120)
    } catch (_: Exception) {}
}

@SuppressLint("MissingPermission")
fun placeCall(ctx: Context, number: String, handle: PhoneAccountHandle?) {
    val tm = ctx.getSystemService(TelecomManager::class.java) ?: return
    val extras = Bundle()
    if (handle != null) extras.putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, handle)
    try {
        tm.placeCall(Uri.parse("tel:${Uri.encode(number)}"), extras)
    } catch (_: SecurityException) {
        ctx.startActivity(
            android.content.Intent(android.content.Intent.ACTION_CALL, Uri.parse("tel:${Uri.encode(number)}"))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun KeypadScreen(
    prefillNumber: String?,
    onPrefillConsumed: () -> Unit,
    onNavigate: (MainTab) -> Unit
) {
    val ctx = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var digits by remember { mutableStateOf("") }
    val sounds by Prefs.keypadSounds(ctx).collectAsState(initial = true)
    val haptics by Prefs.haptics(ctx).collectAsState(initial = true)
    var contacts by remember { mutableStateOf(emptyList<com.glassdial.phone.data.ContactEntry>()) }
    var sims by remember { mutableStateOf(emptyList<SimInfo>()) }
    val defaultSimId by Prefs.defaultSim(ctx).collectAsState(initial = null)
    var simMenu by remember { mutableStateOf(false) }

    LaunchedEffect(prefillNumber) {
        if (prefillNumber != null) { digits = prefillNumber; onPrefillConsumed() }
    }
    LaunchedEffect(Unit) {
        contacts = ContactsRepo.load(ctx)
        sims = SimRepo.sims(ctx)
    }

    val activeSim = sims.firstOrNull { it.handle?.id == defaultSimId } ?: sims.firstOrNull()
    val matches = remember(digits, contacts) { ContactsRepo.t9Matches(contacts, digits) }

    fun tap(d: Char) {
        if (digits.length < 32) digits += d
        if (sounds) keyTone(d)
        if (haptics) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Spacer(Modifier.height(12.dp))
        TopPills(current = MainTab.KEYPAD, onSelect = onNavigate)

        // Dialed number
        Box(Modifier.fillMaxWidth().padding(top = 34.dp), contentAlignment = Alignment.Center) {
            Text(
                text = digits.ifEmpty { " " },
                fontSize = 40.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
        }

        // T9 / number matches
        if (matches.isNotEmpty() && digits.isNotEmpty()) {
            LazyColumn(
                Modifier.fillMaxWidth().height(150.dp).padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(matches) { ct ->
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 28.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable {
                                digits = ct.phones.first().number.filter { it.isDigit() || it == '+' }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Avatar(ct.photoUri, ct.name, 30.dp, ctx)
                        Spacer(Modifier.width(9.dp))
                        Text(ct.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground)
                        Spacer(Modifier.width(6.dp))
                        Text("· ${ct.phones.first().label}", color = Sub, fontSize = 13.sp)
                    }
                }
            }
        } else {
            Spacer(Modifier.height(30.dp))
        }

        Spacer(Modifier.weight(1f))

        // Digit grid
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 42.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            KEYS.forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    row.forEach { (digit, letters) ->
                        Column(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(Ink)
                                .combinedClickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { tap(digit[0]) },
                                    onLongClick = { if (digit == "0") tap('+') }
                                )
                                .semantics { contentDescription = "key_$digit" },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(digit, color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Normal)
                            if (letters.isNotEmpty()) {
                                Text(letters, color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        // Call row
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 34.dp, end = 34.dp, bottom = 26.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // SIM picker
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { if (sims.size > 1) simMenu = true }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .semantics { contentDescription = "SIM picker" },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.SimCard, null, tint = Ink, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        activeSim?.label?.substringBefore(" · ") ?: "SIM",
                        fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground
                    )
                }
                DropdownMenu(expanded = simMenu, onDismissRequest = { simMenu = false }) {
                    sims.forEach { sim ->
                        DropdownMenuItem(
                            text = { Text(sim.label) },
                            onClick = {
                                scope.launch { Prefs.setDefaultSim(ctx, sim.handle?.id) }
                                simMenu = false
                            }
                        )
                    }
                }
            }

            // Call
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(AccentGreen)
                    .clickable {
                        if (digits.isNotBlank()) placeCall(ctx, digits, activeSim?.handle)
                    }
                    .semantics { contentDescription = "Call" },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.Call, null, tint = Color.White, modifier = Modifier.size(36.dp)) }

            // Backspace
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { if (digits.isNotEmpty()) digits = digits.dropLast(1) },
                        onLongClick = { digits = "" }
                    )
                    .semantics { contentDescription = "Backspace" },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Backspace, null,
                    tint = if (digits.isEmpty()) Sub.copy(alpha = 0.4f) else Ink,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}
