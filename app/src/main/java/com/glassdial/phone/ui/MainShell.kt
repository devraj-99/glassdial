package com.glassdial.phone.ui

import android.content.Context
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
import androidx.compose.material.icons.rounded.Grid3x3
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.glassdial.phone.data.Prefs

enum class MainTab { KEYPAD, RECENTS, CONTACTS, SETTINGS }

@Composable
fun MainShell(
    initialTab: String?,
    prefillNumber: String?,
    onPrefillConsumed: () -> Unit,
    onTabConsumed: () -> Unit
) {
    val ctx = LocalContext.current
    var tab by remember { mutableStateOf(MainTab.KEYPAD) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val glassOn by Prefs.liquidGlass(ctx).collectAsState(initial = true)

    // consume requested tab (test hook / deep link)
    androidx.compose.runtime.LaunchedEffect(initialTab) {
        if (initialTab != null) {
            tab = when (initialTab.lowercase()) {
                "recents", "history" -> MainTab.RECENTS
                "contacts" -> MainTab.CONTACTS
                "settings" -> MainTab.SETTINGS
                else -> MainTab.KEYPAD
            }
            onTabConsumed()
        }
    }

    val backdrop = rememberGlassLayer()

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Source layer: everything the glass samples.
        Box(Modifier.fillMaxSize().glassLayer(backdrop)) {
            when (tab) {
                MainTab.KEYPAD -> KeypadScreen(
                    prefillNumber = prefillNumber,
                    onPrefillConsumed = onPrefillConsumed,
                    onNavigate = { tab = it }
                )
                MainTab.RECENTS -> RecentsScreen(
                    searchOpen = searchOpen,
                    searchQuery = searchQuery,
                    onSearchQuery = { searchQuery = it },
                    onCloseSearch = { searchOpen = false; searchQuery = "" },
                    onNavigate = { tab = it }
                )
                MainTab.CONTACTS -> ContactsScreen(
                    searchOpen = searchOpen,
                    searchQuery = searchQuery,
                    onSearchQuery = { searchQuery = it },
                    onCloseSearch = { searchOpen = false; searchQuery = "" },
                    onNavigate = { tab = it }
                )
                MainTab.SETTINGS -> SettingsScreen(onBack = { tab = MainTab.RECENTS })
            }
        }
        // Glass chrome sits ABOVE the source layer (siblings, never inside).
        if (tab == MainTab.RECENTS || tab == MainTab.CONTACTS) {
            TopPills(
                current = tab,
                onSelect = {
                    tab = it
                    searchOpen = false; searchQuery = ""
                },
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 12.dp)
            )
            GlassDock(
                backdrop = if (glassOn) backdrop else null,
                current = tab,
                glassEnabled = glassOn,
                onSelect = {
                    tab = it
                    searchOpen = false; searchQuery = ""
                },
                onSearch = { searchOpen = !searchOpen },
                onSettings = { tab = MainTab.SETTINGS },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
fun TopPills(current: MainTab, onSelect: (MainTab) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
    ) {
        Pill("Dialpad", current == MainTab.KEYPAD) { onSelect(MainTab.KEYPAD) }
        Spacer(Modifier.width(6.dp))
        Pill("Recents", current == MainTab.RECENTS) { onSelect(MainTab.RECENTS) }
        Spacer(Modifier.width(6.dp))
        Pill("Contacts", current == MainTab.CONTACTS) { onSelect(MainTab.CONTACTS) }
    }
}

@Composable
private fun Pill(label: String, on: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (on) Ink else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 11.dp)
            .semantics { contentDescription = "tab_$label" }
    ) {
        Text(
            label,
            color = if (on) Color.White else Sub,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp
        )
    }
}

@Composable
fun GlassDock(
    backdrop: com.kyant.backdrop.backdrops.LayerBackdrop?,
    current: MainTab,
    glassEnabled: Boolean,
    onSelect: (MainTab) -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(88.dp)
                .glassSurface(backdrop, RoundedCornerShape(40.dp), dark = false, enabled = glassEnabled, blurRadius = 26.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockItem(Icons.Rounded.History, "Calls", current == MainTab.RECENTS) { onSelect(MainTab.RECENTS) }
            DockItem(Icons.Rounded.Person, "Contacts", current == MainTab.CONTACTS) { onSelect(MainTab.CONTACTS) }
            DockItem(Icons.Rounded.Grid3x3, "Keypad", current == MainTab.KEYPAD) { onSelect(MainTab.KEYPAD) }
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(62.dp)
                .glassSurface(backdrop, CircleShape, dark = false, enabled = glassEnabled, blurRadius = 26.dp)
                .clickable(onClick = onSearch)
                .semantics { contentDescription = "Search" },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.Search, null, tint = Ink, modifier = Modifier.size(24.dp)) }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(62.dp)
                .glassSurface(backdrop, CircleShape, dark = false, enabled = glassEnabled, blurRadius = 26.dp)
                .clickable(onClick = onSettings)
                .semantics { contentDescription = "Settings" },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.Settings, null, tint = Ink, modifier = Modifier.size(24.dp)) }
    }
}

@Composable
private fun DockItem(icon: ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(26.dp))
            .background(if (on) Color.White.copy(alpha = 0.85f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .semantics { contentDescription = "dock_$label" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, null, tint = if (on) Ink else Color(0xFF55555A), modifier = Modifier.size(24.dp))
        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (on) Ink else Color(0xFF55555A))
    }
}
