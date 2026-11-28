package com.glassdial.phone.ui

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhonelinkRing
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassdial.phone.data.BlockedDb
import com.glassdial.phone.data.Prefs
import com.glassdial.phone.data.SimRepo
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    val dark by Prefs.darkTheme(ctx).collectAsState(initial = false)
    val glass by Prefs.liquidGlass(ctx).collectAsState(initial = true)
    val keypadSounds by Prefs.keypadSounds(ctx).collectAsState(initial = true)
    val haptics by Prefs.haptics(ctx).collectAsState(initial = true)
    val vibrate by Prefs.vibrateRing(ctx).collectAsState(initial = true)
    val silenceUnknown by Prefs.silenceUnknown(ctx).collectAsState(initial = false)
    val appLock by Prefs.appLock(ctx).collectAsState(initial = false)
    val ringtone by Prefs.ringtoneUri(ctx).collectAsState(initial = null)
    val wallpaper by Prefs.wallpaperUri(ctx).collectAsState(initial = null)
    val defaultSim by Prefs.defaultSim(ctx).collectAsState(initial = null)
    val templates by Prefs.smsTemplates(ctx).collectAsState(initial = Prefs.DEFAULT_TEMPLATES)

    val blocked by BlockedDb.get(ctx).dao().all().collectAsState(initial = emptyList())
    val sims = remember { SimRepo.sims(ctx) }

    var simDialog by remember { mutableStateOf(false) }
    var cwDialog by remember { mutableStateOf(false) }
    var smsDialog by remember { mutableStateOf(false) }
    var blockedDialog by remember { mutableStateOf(false) }

    val ringtonePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val uri = res.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            scope.launch { Prefs.setRingtoneUri(ctx, uri?.toString()) }
        }
    }

    val wallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {}
            scope.launch { Prefs.setWallpaperUri(ctx, uri.toString()) }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 10.dp, end = 24.dp, top = 24.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack, null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .padding(10.dp)
                    .clickable(onClick = onBack)
                    .semantics { contentDescription = "Back" }
            )
            Text(
                "Settings", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground, letterSpacing = (-0.5).sp
            )
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 60.dp)
        ) {
            item { GroupName("Calling") }
            item {
                GroupCard {
                    NavRow(Icons.Rounded.SimCard, "Default SIM for calls",
                        sims.firstOrNull { it.handle?.id == defaultSim }?.label
                            ?: sims.firstOrNull()?.label ?: "Ask every time") { simDialog = true }
                    Divider()
                    NavRow(Icons.Rounded.Call, "Call waiting", "Carrier codes") { cwDialog = true }
                    Divider()
                    NavRow(Icons.AutoMirrored.Rounded.Message, "Reject with SMS", "${templates.size} replies") { smsDialog = true }
                }
            }
            item { GroupName("Sounds & haptics") }
            item {
                GroupCard {
                    NavRow(Icons.Rounded.Notifications, "Ringtone", ringtone?.let {
                        RingtoneManager.getRingtone(ctx, Uri.parse(it))?.getTitle(ctx)
                    } ?: "Default") {
                        ringtonePicker.launch(
                            Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, ringtone?.let { Uri.parse(it) })
                            }
                        )
                    }
                    Divider()
                    ToggleRow(Icons.Rounded.VolumeUp, "Keypad sounds", keypadSounds) {
                        scope.launch { Prefs.setKeypadSounds(ctx, it) }
                    }
                    Divider()
                    ToggleRow(Icons.Rounded.Vibration, "Haptic feedback", haptics) {
                        scope.launch { Prefs.setHaptics(ctx, it) }
                    }
                    Divider()
                    ToggleRow(Icons.Rounded.PhonelinkRing, "Vibrate when ringing", vibrate) {
                        scope.launch { Prefs.setVibrateRing(ctx, it) }
                    }
                }
            }
            item { GroupName("Display") }
            item {
                GroupCard {
                    ToggleRow(Icons.Rounded.DarkMode, "Dark theme", dark) {
                        scope.launch { Prefs.setDarkTheme(ctx, it) }
                    }
                    Divider()
                    NavRow(Icons.Rounded.Wallpaper, "Call screen wallpaper",
                        if (wallpaper != null) "Custom photo" else "Caller photo") {
                        wallpaperPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    Divider()
                    ToggleRow(Icons.Rounded.Wallpaper, "Liquid glass", glass) {
                        scope.launch { Prefs.setLiquidGlass(ctx, it) }
                    }
                }
            }
            item { GroupName("Blocking & privacy") }
            item {
                GroupCard {
                    NavRow(Icons.Rounded.Block, "Blocked numbers", "${blocked.size}") { blockedDialog = true }
                    Divider()
                    ToggleRow(Icons.Rounded.Block, "Silence unknown callers", silenceUnknown) {
                        scope.launch { Prefs.setSilenceUnknown(ctx, it) }
                    }
                    Divider()
                    ToggleRow(Icons.Rounded.Lock, "App lock", appLock) {
                        scope.launch { Prefs.setAppLock(ctx, it) }
                    }
                }
            }
            if (com.glassdial.phone.core.Miui.isMiui) {
                item { GroupName("Redmi system integration") }
                item {
                    GroupCard {
                        NavRow(Icons.Rounded.PhonelinkRing, "Autostart",
                            "Keep call service alive") {
                            com.glassdial.phone.core.Miui.openAutostart(ctx)
                        }
                        Divider()
                        NavRow(Icons.Rounded.BatterySaver, "Battery: no restrictions",
                            if (com.glassdial.phone.core.Miui.isIgnoringBatteryOptimizations(ctx)) "On" else "Off") {
                            com.glassdial.phone.core.Miui.openBatteryOptimization(ctx)
                        }
                        Divider()
                        NavRow(Icons.Rounded.Lock, "Lock screen & pop-ups",
                            "MIUI other permissions") {
                            com.glassdial.phone.core.Miui.openOtherPermissions(ctx)
                        }
                    }
                }
            }
            item { GroupName("About") }
            item {
                GroupCard {
                    val hyper = com.glassdial.phone.core.Miui.hyperOsVersion
                    NavRow(
                        Icons.Rounded.Info, "Version",
                        "1.0.0 · ${Build.MODEL} · Android ${Build.VERSION.RELEASE}" +
                            (if (hyper.isNotBlank()) " · HyperOS $hyper" else "")
                    ) {}
                }
            }
        }
    }

    // ---- dialogs ----
    if (simDialog) {
        AlertDialog(
            onDismissRequest = { simDialog = false },
            title = { Text("Default SIM for calls") },
            text = {
                Column {
                    sims.forEach { sim ->
                        DialogOption(sim.label) {
                            scope.launch { Prefs.setDefaultSim(ctx, sim.handle?.id) }
                            simDialog = false
                        }
                    }
                    DialogOption("Ask every time", dim = true) {
                        scope.launch { Prefs.setDefaultSim(ctx, null) }
                        simDialog = false
                    }
                }
            },
            confirmButton = { TextButton(onClick = { simDialog = false }) { Text("Cancel") } }
        )
    }

    if (cwDialog) {
        AlertDialog(
            onDismissRequest = { cwDialog = false },
            title = { Text("Call waiting") },
            text = { Text("Your carrier controls call waiting. These dial the standard codes on your active SIM.") },
            confirmButton = {
                Column {
                    DialogOption("Check status (*#43#)") { placeCall(ctx, "*#43#", null); cwDialog = false }
                    DialogOption("Turn on (*43#)") { placeCall(ctx, "*43#", null); cwDialog = false }
                    DialogOption("Turn off (#43#)") { placeCall(ctx, "#43#", null); cwDialog = false }
                }
            },
            dismissButton = { TextButton(onClick = { cwDialog = false }) { Text("Close") } }
        )
    }

    if (smsDialog) {
        SmsTemplatesDialog(
            templates = templates.toList(),
            onSave = { scope.launch { Prefs.setSmsTemplates(ctx, it.toSet()) } },
            onClose = { smsDialog = false }
        )
    }

    if (blockedDialog) {
        BlockedDialog(
            blocked = blocked,
            onAdd = { scope.launch { BlockedDb.get(ctx).dao().add(com.glassdial.phone.data.BlockedNumber(number = it)) } },
            onRemove = { scope.launch { BlockedDb.get(ctx).dao().remove(it) } },
            onClose = { blockedDialog = false }
        )
    }
}

@Composable
private fun GroupName(name: String) {
    Text(
        name.uppercase(),
        fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Sub,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(start = 8.dp, top = 18.dp, bottom = 8.dp)
    )
}

@Composable
private fun GroupCard(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 16.dp, vertical = 2.dp)
    ) { content() }
}

@Composable
private fun Divider() {
    Spacer(Modifier.fillMaxWidth().height(1.dp).background(androidx.compose.ui.graphics.Color(0xFFF0F0F2)))
}

@Composable
private fun RowBase(
    icon: ImageVector,
    label: String,
    value: String?,
    onClick: (() -> Unit)?,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 13.dp)
            .semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Ink),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
        ) { Icon(icon, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(17.dp)) }
        Spacer(Modifier.width(13.dp))
        Text(
            label, Modifier.weight(1f),
            fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (!value.isNullOrEmpty()) {
            Text(value, fontSize = 13.sp, color = Sub, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(4.dp))
        }
        trailing()
    }
}

@Composable
private fun NavRow(icon: ImageVector, label: String, value: String, onClick: () -> Unit) {
    RowBase(icon, label, value, onClick) {
        Icon(Icons.Rounded.ChevronRight, null, tint = androidx.compose.ui.graphics.Color(0xFFB9B9BE), modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun ToggleRow(icon: ImageVector, label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    RowBase(icon, label, null, { onChange(!on) }) {
        Switch(
            checked = on, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = AccentGreen,
                checkedThumbColor = androidx.compose.ui.graphics.Color.White
            )
        )
    }
}

@Composable
private fun DialogOption(label: String, dim: Boolean = false, onClick: () -> Unit) {
    Text(
        label,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        fontSize = 16.sp,
        color = if (dim) Sub else MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun SmsTemplatesDialog(
    templates: List<String>,
    onSave: (List<String>) -> Unit,
    onClose: () -> Unit
) {
    var items by remember { mutableStateOf(templates) }
    var newText by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Reject with SMS") },
        text = {
            Column {
                items.forEach { t ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(t, Modifier.weight(1f), fontSize = 14.sp)
                        Icon(
                            Icons.Rounded.Close, null,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { items = items - t; onSave(items) },
                            tint = Sub
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newText,
                        onValueChange = { newText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("New reply") },
                        singleLine = true
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Rounded.Add, null,
                        modifier = Modifier
                            .size(26.dp)
                            .clickable {
                                if (newText.isNotBlank()) {
                                    items = items + newText.trim()
                                    onSave(items)
                                    newText = ""
                                }
                            }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Done") } }
    )
}

@Composable
private fun BlockedDialog(
    blocked: List<com.glassdial.phone.data.BlockedNumber>,
    onAdd: (String) -> Unit,
    onRemove: (com.glassdial.phone.data.BlockedNumber) -> Unit,
    onClose: () -> Unit
) {
    var newNumber by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Blocked numbers") },
        text = {
            Column {
                if (blocked.isEmpty()) {
                    Text("No blocked numbers", color = Sub, fontSize = 14.sp)
                }
                blocked.forEach { b ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(b.number, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            if (b.label.isNotEmpty()) Text(b.label, fontSize = 12.sp, color = Sub)
                        }
                        Icon(
                            Icons.Rounded.Close, null,
                            modifier = Modifier.size(18.dp).clickable { onRemove(b) },
                            tint = Sub
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newNumber,
                        onValueChange = { newNumber = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Add number") },
                        singleLine = true
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Rounded.Add, null,
                        modifier = Modifier.size(26.dp).clickable {
                            val n = newNumber.trim()
                            if (n.isNotEmpty()) { onAdd(n); newNumber = "" }
                        }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Done") } }
    )
}
