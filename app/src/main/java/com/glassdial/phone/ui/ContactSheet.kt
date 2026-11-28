package com.glassdial.phone.ui

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassdial.phone.data.BlockedDb
import com.glassdial.phone.data.BlockedNumber
import com.glassdial.phone.data.ContactEntry
import com.glassdial.phone.data.ContactsRepo
import com.glassdial.phone.data.Prefs
import com.glassdial.phone.data.SimRepo
import kotlinx.coroutines.launch

/** Bottom sheet for a saved contact. */
@Composable
fun ContactSheet(contact: ContactEntry, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    SheetBody(
        title = contact.name,
        numbers = contact.phones.map { it.number },
        labels = contact.phones.map { it.label },
        photoUri = contact.photoUri,
        starred = contact.starred,
        contactId = contact.id,
        onDismiss = onDismiss
    )
}

/** Bottom sheet for a number from recents (contact may or may not exist). */
@Composable
fun NumberSheet(number: String, name: String?, photoUri: String?, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val info = remember(number) { ContactsRepo.lookup(ctx, number) }
    SheetBody(
        title = name ?: info.name ?: number,
        numbers = listOf(number),
        labels = listOf("Mobile"),
        photoUri = photoUri ?: info.photoUri,
        starred = false,
        contactId = info.contactId,
        onDismiss = onDismiss
    )
}

@Composable
private fun SheetBody(
    title: String,
    numbers: List<String>,
    labels: List<String>,
    photoUri: String?,
    starred: Boolean,
    contactId: Long?,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var isStarred by remember { mutableStateOf(starred) }
    var simDialog by remember { mutableStateOf(false) }
    var ringtoneName by remember { mutableStateOf("Default") }
    val ringtone by Prefs.ringtoneUri(ctx).collectAsState(initial = null)

    val ringtonePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val uri = res.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            scope.launch { Prefs.setRingtoneUri(ctx, uri?.toString()) }
            ringtoneName = uri?.let { RingtoneManager.getRingtone(ctx, it)?.getTitle(ctx) } ?: "Default"
        }
    }

    Column(Modifier.fillMaxWidth().padding(start = 26.dp, end = 26.dp, bottom = 34.dp)) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(photoUri, title, 62.dp, ctx)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(4.dp))
                Text("${numbers.first()} · ${labels.first()}", fontSize = 13.sp, color = Sub)
            }
        }
        Spacer(Modifier.height(24.dp))

        // Action row
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            SheetAction(Icons.Rounded.Call, "Call", AccentGreen) {
                scope.launch { CallRouter.dial(ctx, numbers.first()) }
                onDismiss()
            }
            SheetAction(Icons.AutoMirrored.Rounded.Message, "Message", Ink) {
                ctx.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("sms:${Uri.encode(numbers.first())}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                onDismiss()
            }
            SheetAction(
                if (isStarred) Icons.Rounded.Star else Icons.Rounded.StarBorder, "Favorite",
                if (isStarred) Color(0xFFF5A623) else Ink
            ) {
                contactId?.let { id ->
                    val cv = ContentValues().apply {
                        put(ContactsContract.Contacts.STARRED, if (isStarred) 0 else 1)
                    }
                    try {
                        ctx.contentResolver.update(
                            ContactsContract.Contacts.CONTENT_URI, cv,
                            "${ContactsContract.Contacts._ID} = ?",
                            arrayOf(id.toString())
                        )
                        isStarred = !isStarred
                        ContactsRepo.invalidate()
                    } catch (_: SecurityException) {}
                }
            }
            SheetAction(Icons.Rounded.Share, "Share", Ink) {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "$title: ${numbers.joinToString(", ")}")
                }
                ctx.startActivity(Intent.createChooser(share, "Share contact").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
        Spacer(Modifier.height(20.dp))

        // Detail rows
        SheetRow(Icons.Rounded.SimCard, "SIM preference", simPrefLabel(ctx, numbers.first())) {
            simDialog = true
        }
        SheetRow(Icons.Rounded.Notifications, "Ringtone", ringtone?.let {
            RingtoneManager.getRingtone(ctx, Uri.parse(it))?.getTitle(ctx)
        } ?: "Default") {
            ringtonePicker.launch(
                Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
                    putExtra(
                        RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                        ringtone?.let { Uri.parse(it) }
                    )
                }
            )
        }
        SheetRow(Icons.Rounded.Block, "Block ${if (contactId != null) "contact" else "number"}", "", danger = true) {
            scope.launch {
                val dao = BlockedDb.get(ctx).dao()
                numbers.forEach { dao.add(BlockedNumber(number = it, label = title)) }
            }
            onDismiss()
        }
    }

    if (simDialog) {
        val sims = remember { SimRepo.sims(ctx) }
        AlertDialog(
            onDismissRequest = { simDialog = false },
            title = { Text("Call ${title.split(" ").first()} from") },
            text = {
                Column {
                    sims.forEach { sim ->
                        Text(
                            sim.label,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch {
                                        Prefs.setSimPrefFor(ctx, numbers.first(), sim.handle?.id)
                                    }
                                    simDialog = false
                                }
                                .padding(vertical = 12.dp),
                            fontSize = 16.sp
                        )
                    }
                    Text(
                        "No preference",
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                scope.launch { Prefs.setSimPrefFor(ctx, numbers.first(), null) }
                                simDialog = false
                            }
                            .padding(vertical = 12.dp),
                        fontSize = 16.sp, color = Sub
                    )
                }
            },
            confirmButton = { TextButton(onClick = { simDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun simPrefLabel(ctx: android.content.Context, number: String): String {
    val pref by Prefs.simPrefFor(ctx, number).collectAsState(initial = null)
    val sims = remember { SimRepo.sims(ctx) }
    val sim = sims.firstOrNull { it.handle?.id == pref }
    return sim?.label ?: "Use default SIM"
}

@Composable
private fun SheetAction(icon: ImageVector, label: String, bg: Color, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(bg)
                .clickable(onClick = onClick)
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp)) }
        Text(label, fontSize = 12.5.sp, color = Color(0xFF66666B), fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SheetRow(
    icon: ImageVector,
    title: String,
    sub: String,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon, null,
            tint = if (danger) MissedRed else Color(0xFF66666B),
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column {
            Text(
                title, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                color = if (danger) MissedRed else MaterialTheme.colorScheme.onBackground
            )
            if (sub.isNotEmpty()) Text(sub, fontSize = 13.sp, color = Sub)
        }
    }
}
