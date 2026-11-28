package com.glassdial.phone.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassdial.phone.data.RecentsRepo
import com.glassdial.phone.data.formatAgo
import kotlinx.coroutines.launch
import android.provider.CallLog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentsScreen(
    searchOpen: Boolean,
    searchQuery: String,
    onSearchQuery: (String) -> Unit,
    onCloseSearch: () -> Unit,
    onNavigate: (MainTab) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var entries by remember { mutableStateOf(emptyList<com.glassdial.phone.data.RecentEntry>()) }
    var sheetFor by remember { mutableStateOf<com.glassdial.phone.data.RecentEntry?>(null) }

    LaunchedEffect(Unit) { entries = RecentsRepo.load(ctx) }

    val filtered = remember(entries, searchQuery) {
        if (searchQuery.isBlank()) entries
        else entries.filter {
            (it.name?.contains(searchQuery, true) == true) || it.number.contains(searchQuery)
        }
    }

    Column(Modifier.fillMaxSize()) {
        if (searchOpen) {
            SearchBarRow(searchQuery, onSearchQuery, onCloseSearch)
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            // 96dp tab row + 128dp dock clearance: the floating glass dock must
            // never cover the last recent (reported overlap fix).
            contentPadding = PaddingValues(top = 116.dp, bottom = 140.dp)
        ) {
            items(filtered, key = { "${it.number}-${it.lastTime}" }) { e ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { sheetFor = e }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Avatar(e.photoUri, e.name ?: e.number, 52.dp, ctx)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                e.name ?: e.number,
                                fontWeight = FontWeight.Bold, fontSize = 16.5.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (e.count > 1) {
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    "(${"${e.count}"})",
                                    fontSize = 12.sp, color = Sub, fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val missed = e.type == CallLog.Calls.MISSED_TYPE || e.type == CallLog.Calls.REJECTED_TYPE
                            val outgoing = e.type == CallLog.Calls.OUTGOING_TYPE
                            val (icon, tint) = when {
                                missed -> Icons.Rounded.CallMissed to MissedRed
                                outgoing -> Icons.AutoMirrored.Rounded.CallMade to OutGreen
                                else -> Icons.AutoMirrored.Rounded.CallReceived to Sub
                            }
                            Icon(icon, null, tint = tint, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                formatAgo(e.lastTime),
                                fontSize = 13.sp,
                                fontWeight = if (missed) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (missed) MissedRed else Sub
                            )
                            e.simLabel?.let {
                                Text(" · $it", fontSize = 13.sp, color = Sub)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircleBtn(desc = "Call ${e.name ?: e.number}") {
                            scope.launch { CallRouter.dial(ctx, e.number) }
                        }
                        CircleBtn(desc = "Message ${e.name ?: e.number}", icon = {
                            Icon(Icons.AutoMirrored.Rounded.Message, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }) {
                            ctx.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("sms:${Uri.encode(e.number)}"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(top = 120.dp), contentAlignment = Alignment.Center) {
                        Text("No calls yet", color = Sub, fontSize = 15.sp)
                    }
                }
            }
        }
    }

    sheetFor?.let { e ->
        ModalBottomSheet(onDismissRequest = { sheetFor = null }) {
            NumberSheet(
                number = e.number,
                name = e.name,
                photoUri = e.photoUri,
                onDismiss = { sheetFor = null }
            )
        }
    }
}

@Composable
fun CircleBtn(
    desc: String,
    icon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(Ink)
            .clickable(onClick = onClick)
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center
    ) {
        icon?.invoke() ?: Icon(Icons.Rounded.Call, null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun SearchBarRow(query: String, onQuery: (String) -> Unit, onClose: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 116.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 16.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.weight(1f).semantics { contentDescription = "Search field" },
            placeholder = { Text("Search", color = Sub) },
            singleLine = true,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            )
        )
        Icon(
            Icons.Rounded.Close, null,
            tint = Sub,
            modifier = Modifier.clickable(onClick = onClose).semantics { contentDescription = "Close search" }
        )
    }
}
