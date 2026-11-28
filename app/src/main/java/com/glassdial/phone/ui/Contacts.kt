package com.glassdial.phone.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassdial.phone.data.ContactEntry
import com.glassdial.phone.data.ContactsRepo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(
    searchOpen: Boolean,
    searchQuery: String,
    onSearchQuery: (String) -> Unit,
    onCloseSearch: () -> Unit,
    onNavigate: (MainTab) -> Unit
) {
    val ctx = LocalContext.current
    var contacts by remember { mutableStateOf(emptyList<ContactEntry>()) }
    var sheetFor by remember { mutableStateOf<ContactEntry?>(null) }

    LaunchedEffect(Unit) { contacts = ContactsRepo.load(ctx) }

    val filtered = remember(contacts, searchQuery) { ContactsRepo.search(contacts, searchQuery) }

    Column(Modifier.fillMaxSize()) {
        if (searchOpen) {
            SearchBarRow(searchQuery, onSearchQuery, onCloseSearch)
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 116.dp, bottom = 140.dp)
        ) {
            var lastLetter: Char? = null
            items(filtered, key = { it.id }) { ct ->
                val letter = ct.name.firstOrNull()?.uppercaseChar()
                val showLetter = letter != lastLetter
                lastLetter = letter
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { sheetFor = ct }
                        .padding(horizontal = 20.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (showLetter) (letter?.toString() ?: "") else "",
                        modifier = Modifier.width(34.dp),
                        fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Sub
                    )
                    Avatar(ct.photoUri, ct.name, 50.dp, ctx)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        ct.name,
                        fontWeight = FontWeight.Bold, fontSize = 16.5.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (ct.starred) {
                        Spacer(Modifier.width(8.dp))
                        Text("★", color = androidx.compose.ui.graphics.Color(0xFFF5A623), fontSize = 14.sp)
                    }
                }
            }
        }
    }

    sheetFor?.let { ct ->
        ModalBottomSheet(onDismissRequest = { sheetFor = null }) {
            ContactSheet(contact = ct, onDismiss = { sheetFor = null })
        }
    }
}
