package com.glassdial.phone.ui

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassdial.phone.core.Miui

@Composable
fun OnboardingScreen(
    permsGranted: Boolean,
    isDefaultDialer: Boolean,
    onRequestPerms: () -> Unit,
    onRequestRole: () -> Unit
) {
    val ctx = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(Modifier.height(30.dp))
        Box(
            Modifier.size(72.dp).clip(RoundedCornerShape(22.dp)).background(AccentGreen),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.Call, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(36.dp)) }
        Text("GlassDial", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
        Text(
            "Two quick steps so GlassDial can take over your calls.",
            fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        SetupRow(
            icon = Icons.Rounded.Lock,
            title = "Contacts, calls & phone access",
            sub = "Needed to show your contacts and call history",
            done = permsGranted,
            actionLabel = "Grant",
            onAction = onRequestPerms
        )
        SetupRow(
            icon = Icons.Rounded.Phone,
            title = "Make GlassDial the default phone app",
            sub = "Android asks you once; incoming calls open GlassDial",
            done = isDefaultDialer,
            actionLabel = "Set default",
            onAction = onRequestRole
        )
        if (Miui.isMiui) {
            Text(
                "Redmi tip: after setup, Settings > Redmi system integration enables autostart and battery exceptions so incoming calls always ring.",
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SetupRow(
    icon: ImageVector,
    title: String,
    sub: String,
    done: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape)
                .background(if (done) AccentGreen else Ink),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (done) Icons.Rounded.Check else icon, null,
                tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = MaterialTheme.colorScheme.onBackground)
            Text(sub, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!done) {
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = Ink),
                shape = RoundedCornerShape(16.dp)
            ) { Text(actionLabel, fontSize = 13.sp) }
        }
    }
}

@Composable
fun LockedScreen(onUnlock: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(16.dp))
        Text("GlassDial is locked", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onUnlock,
            colors = ButtonDefaults.buttonColors(containerColor = Ink),
            shape = RoundedCornerShape(16.dp)
        ) { Text("Unlock") }
    }
}
