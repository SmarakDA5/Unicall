package com.smarak.unicall

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.smarak.core.common.CallLogRecord
import com.smarak.core.common.ContactRecord
import com.smarak.core.common.UnicallSettings
import com.smarak.core.datastore.UnicallPreferences
import com.smarak.core.design.UniCard
import com.smarak.core.design.UniDesign
import com.smarak.core.design.UniPermissionCard
import com.smarak.core.design.UniSectionHeader
import com.smarak.core.design.UniTheme
import com.smarak.core.design.UniToggleRow
import com.smarak.core.permissions.DialerRoleHelper
import com.smarak.unicall.feature.calllog.CallHistoryScreen
import com.smarak.unicall.feature.calllog.CallLogRepository
import com.smarak.unicall.feature.contacts.ContactsRepository
import com.smarak.unicall.feature.contacts.ContactsScreen
import com.smarak.unicall.feature.dialer.DialerScreen
import com.smarak.unicall.feature.dialer.placeCall
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = UnicallPreferences(applicationContext)
        setContent {
            val settings by prefs.settingsFlow.collectAsState(initial = UnicallSettings())
            UniTheme(darkTheme = settings.shared.darkTheme, accentId = settings.shared.accentId) {
                UnicallShell(prefs)
            }
        }
    }
}

@Composable
private fun UnicallShell(prefs: UnicallPreferences) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by prefs.settingsFlow.collectAsState(initial = UnicallSettings())

    var selectedTab by remember { mutableIntStateOf(0) }
    var contacts by remember { mutableStateOf<List<ContactRecord>>(emptyList()) }
    var callLogs by remember { mutableStateOf<List<CallLogRecord>>(emptyList()) }

    var hasContacts by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED)
    }
    var hasCallLog by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED)
    }
    var isDefaultDialer by remember { mutableStateOf(DialerRoleHelper.isDefaultDialer(context)) }

    val contactsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        hasContacts = res[Manifest.permission.READ_CONTACTS] == true
    }
    val callLogLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        hasCallLog = ok
    }
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefaultDialer = DialerRoleHelper.isDefaultDialer(context)
    }

    LaunchedEffect(hasContacts) {
        if (hasContacts) contacts = ContactsRepository.loadContacts(context)
    }
    LaunchedEffect(hasCallLog) {
        if (hasCallLog) callLogs = CallLogRepository.loadRecent(context)
    }

    val tabs = remember {
        listOf(
            "Dial" to Icons.Rounded.Dialpad,
            "Recents" to Icons.Rounded.History,
            "Contacts" to Icons.Rounded.Person,
            "Settings" to Icons.Rounded.Settings,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(UniDesign.colors.background)
            .statusBarsPadding(),
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
            when (selectedTab) {
                0 -> DialerScreen(contacts = contacts, onCall = { placeCall(context, it) })
                1 -> CallHistoryScreen(
                    records = callLogs,
                    hasPermission = hasCallLog,
                    onRequestPermission = { callLogLauncher.launch(Manifest.permission.READ_CALL_LOG) },
                    onCall = { placeCall(context, it) },
                )
                2 -> ContactsScreen(
                    contacts = contacts,
                    hasPermission = hasContacts,
                    onRequestPermission = {
                        contactsLauncher.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS))
                    },
                    onCall = { placeCall(context, it) },
                    onCreate = { name, phone, email ->
                        scope.launch {
                            val ok = ContactsRepository.createContact(context, name, phone, email)
                            Toast.makeText(context, if (ok) "Contact saved" else "Could not save contact", Toast.LENGTH_SHORT).show()
                            if (ok) contacts = ContactsRepository.loadContacts(context)
                        }
                    },
                    onToggleStar = { c ->
                        scope.launch {
                            if (ContactsRepository.toggleStarred(context, c.id, !c.starred)) {
                                contacts = ContactsRepository.loadContacts(context)
                            }
                        }
                    },
                    onDelete = { c ->
                        scope.launch {
                            if (ContactsRepository.deleteContact(context, c.lookupKey)) {
                                contacts = ContactsRepository.loadContacts(context)
                            }
                        }
                    },
                )
                else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Settings", style = MaterialTheme.typography.headlineMedium, color = UniDesign.colors.textPrimary)
                    UniSectionHeader("Default Phone Role")
                    UniPermissionCard(
                        title = "Default Phone App",
                        description = "Required for Telecom InCallService incoming & ongoing call UI.",
                        granted = isDefaultDialer,
                        icon = Icons.Rounded.PhoneInTalk,
                        onAction = { DialerRoleHelper.createRequestDefaultDialerIntent(context)?.let(roleLauncher::launch) },
                    )
                    UniSectionHeader("Ecosystem Integration")
                    UniCard {
                        UniToggleRow(
                            title = "Uniland Island Calls",
                            subtitle = "Send live call status to Origin Island via explicit broadcast.",
                            checked = settings.islandCallIntegration,
                            onCheckedChange = { scope.launch { prefs.setIslandSync(it) } },
                        )
                        UniToggleRow(
                            title = "Dark Mode (OLED)",
                            checked = settings.shared.darkTheme,
                            onCheckedChange = { scope.launch { prefs.setDarkTheme(it) } },
                        )
                    }
                }
            }
        }

        Surface(
            color = UniDesign.colors.card.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, UniDesign.colors.border),
            shape = CircleShape,
            shadowElevation = 12.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                tabs.forEachIndexed { idx, (label, icon) ->
                    val active = idx == selectedTab
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (active) UniDesign.colors.accentSoft else Color.Transparent)
                            .clickable { selectedTab = idx }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Icon(icon, label, tint = if (active) UniDesign.colors.accent else UniDesign.colors.textSecondary, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.height(2.dp))
                        Text(label, fontSize = 10.sp, color = if (active) UniDesign.colors.accent else UniDesign.colors.textSecondary)
                    }
                }
            }
        }
    }
}
