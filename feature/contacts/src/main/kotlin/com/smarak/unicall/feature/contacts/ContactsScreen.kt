package com.smarak.unicall.feature.contacts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smarak.core.common.ContactRecord
import com.smarak.core.design.UniCard
import com.smarak.core.design.UniDesign
import com.smarak.core.design.UniEmptyState
import com.smarak.core.rust.UnicallNative

@Composable
fun ContactsScreen(
    contacts: List<ContactRecord>,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onCall: (String) -> Unit,
    onCreate: (name: String, phone: String, email: String) -> Unit,
    onToggleStar: (ContactRecord) -> Unit,
    onDelete: (ContactRecord) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(contacts, query) {
        if (query.isBlank()) contacts
        else contacts.mapNotNull { c ->
            val score = c.phoneNumbers.maxOfOrNull { UnicallNative.matchScore(c.displayName, it, query) }
                ?: UnicallNative.matchScore(c.displayName, "", query)
            if (score > 0) c to score else null
        }.sortedByDescending { it.second }.map { it.first }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Contacts", style = MaterialTheme.typography.headlineMedium, color = UniDesign.colors.textPrimary)
            if (hasPermission) {
                IconButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Rounded.Add, "Add contact", tint = UniDesign.colors.accent)
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        if (!hasPermission) {
            UniEmptyState(
                icon = Icons.Rounded.Person,
                title = "Contacts access required",
                subtitle = "Grant Contacts permission to search, view, and manage your address book.",
            )
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Button(
                    onClick = onRequestPermission,
                    colors = ButtonDefaults.buttonColors(containerColor = UniDesign.colors.accent),
                ) { Text("Grant Contacts Access") }
            }
            return
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            placeholder = { Text("Search name, number, or T9…") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            UniEmptyState(
                icon = Icons.Rounded.Person,
                title = "No contacts found",
                subtitle = if (query.isBlank()) "Tap + to add your first contact." else "Try a different search.",
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { contact ->
                    UniCard(onClick = { contact.phoneNumbers.firstOrNull()?.let(onCall) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(UniDesign.colors.accentSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    contact.displayName.take(1).uppercase(),
                                    color = UniDesign.colors.accent,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(contact.displayName, style = MaterialTheme.typography.titleMedium, color = UniDesign.colors.textPrimary)
                                Text(
                                    UnicallNative.formatPhone(contact.phoneNumbers.firstOrNull().orEmpty()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = UniDesign.colors.textSecondary,
                                )
                            }
                            IconButton(onClick = { onToggleStar(contact) }) {
                                Icon(
                                    if (contact.starred) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    "Favorite",
                                    tint = if (contact.starred) UniDesign.colors.warning else UniDesign.colors.textSecondary,
                                )
                            }
                            IconButton(onClick = { onDelete(contact) }) {
                                Icon(Icons.Rounded.Delete, "Delete", tint = UniDesign.colors.textSecondary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { contact.phoneNumbers.firstOrNull()?.let(onCall) }) {
                                Icon(Icons.Rounded.Call, "Call", tint = UniDesign.colors.success)
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(90.dp)) }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Contact") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone number") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank() && phone.isNotBlank()) {
                            onCreate(name, phone, email)
                            showAddDialog = false
                        }
                    },
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } },
        )
    }
}
