package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BusinessSettings
import com.example.model.IdMode
import com.example.model.PhotoRetentionOption
import com.example.model.SyncState
import com.example.ui.theme.SkateCyan
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.WarningAmber
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NoAccounts
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton

@Composable
fun AdminSettingsScreen(
    settings: BusinessSettings,
    syncState: SyncState,
    onSaveSettings: (BusinessSettings) -> Unit,
    onTestConnection: (url: String, key: String, onResult: (Boolean, String?) -> Unit) -> Unit,
    onTriggerSync: () -> Unit,
    onDisconnectAllSharedSessions: ((String) -> Unit) -> Unit = {},
    onExportBackup: ((String) -> Unit) -> Unit = {},
    onImportBackup: (String, (Boolean, Int, String) -> Unit) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var totalSkatesText by remember(settings.totalSkates) { mutableStateOf(settings.totalSkates.toString()) }
    var defaultPriceText by remember(settings.defaultPriceBirr) { mutableStateOf(settings.defaultPriceBirr.toInt().toString()) }
    var defaultDurationText by remember(settings.defaultDurationMinutes) { mutableStateOf(settings.defaultDurationMinutes.toString()) }
    var selectedIdMode by remember(settings.idMode) { mutableStateOf(settings.idMode) }
    var pinText by remember(settings.adminPin) { mutableStateOf(settings.adminPin) }

    var appAccessPasscodeText by remember(settings.appAccessPasscode) { mutableStateOf(settings.appAccessPasscode) }
    var authorizedStaffText by remember(settings.authorizedStaff) { mutableStateOf(settings.authorizedStaff) }
    var isDisconnectingSessions by remember { mutableStateOf(false) }
    var disconnectStatusMessage by remember { mutableStateOf<String?>(null) }

    var showImportDialog by remember { mutableStateOf(false) }
    var importJsonText by remember { mutableStateOf("") }
    var isImporting by remember { mutableStateOf(false) }
    var backupStatusMessage by remember { mutableStateOf<String?>(null) }

    var enableCustomerPhoto by remember(settings.enableCustomerPhoto) { mutableStateOf(settings.enableCustomerPhoto) }
    var selectedRetentionMinutes by remember(settings.photoRetentionMinutes) { mutableIntStateOf(settings.photoRetentionMinutes) }

    var customSupabaseUrl by remember(settings.customSupabaseUrl) {
        mutableStateOf(
            if (settings.customSupabaseUrl.isNotBlank()) {
                settings.customSupabaseUrl
            } else {
                try { com.example.BuildConfig.SUPABASE_URL } catch (e: Exception) { "" }
            }
        )
    }
    var customSupabaseKey by remember(settings.customSupabaseKey) {
        mutableStateOf(
            if (settings.customSupabaseKey.isNotBlank()) {
                settings.customSupabaseKey
            } else {
                try { com.example.BuildConfig.SUPABASE_KEY } catch (e: Exception) { "" }
            }
        )
    }

    var isTestingConnection by remember { mutableStateOf(false) }
    var connectionTestMessage by remember { mutableStateOf<String?>(null) }
    var connectionTestSuccess by remember { mutableStateOf<Boolean?>(null) }

    val sqlSetupScript = """
-- =========================================================
-- GALAXY SKATE: SUPABASE DATABASE INITIALIZATION & MIGRATION
-- Run this in your Supabase SQL Editor (100% Safe & Idempotent)
-- =========================================================

-- 1. Create tables if they do not already exist
create table if not exists rentals (
  id text primary key,
  skate_number text,
  customer_name text,
  started_at bigint not null,
  duration_minutes int not null,
  price_birr numeric not null,
  status text not null,
  returned_at bigint,
  updated_at bigint not null,
  photo_base64 text,
  photo_purged boolean default false,
  is_paused boolean default false,
  paused_at bigint,
  total_paused_duration_ms bigint default 0
);

create table if not exists snack_items (
  id text primary key,
  name text not null,
  price_birr numeric not null,
  category text not null,
  is_available boolean default true
);

create table if not exists snack_sales (
  id text primary key,
  timestamp bigint not null,
  items_summary text not null,
  total_birr numeric not null,
  items_count int default 1
);

-- 2. Non-Destructive Column Migration for Existing Tables
-- Safely adds newly introduced columns without dropping or modifying any past session history
alter table rentals add column if not exists is_paused boolean default false;
alter table rentals add column if not exists paused_at bigint;
alter table rentals add column if not exists total_paused_duration_ms bigint default 0;
alter table rentals add column if not exists photo_base64 text;
alter table rentals add column if not exists photo_purged boolean default false;

-- 3. Row Level Security & Idempotent Policies
alter table rentals enable row level security;
drop policy if exists "Allow anon operations rentals" on rentals;
create policy "Allow anon operations rentals" on rentals for all using (true) with check (true);

alter table snack_items enable row level security;
drop policy if exists "Allow anon operations snack_items" on snack_items;
create policy "Allow anon operations snack_items" on snack_items for all using (true) with check (true);

alter table snack_sales enable row level security;
drop policy if exists "Allow anon operations snack_sales" on snack_sales;
create policy "Allow anon operations snack_sales" on snack_sales for all using (true) with check (true);
    """.trimIndent()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_settings_screen"),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section: Header
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Business Configuration",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    )
                    Text(
                        text = "Owner controls & remote monitoring parameters",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Section: Core Business & Inventory Settings
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Inventory,
                            contentDescription = null,
                            tint = SkateCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Inventory & Defaults",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    // Total Skates
                    OutlinedTextField(
                        value = totalSkatesText,
                        onValueChange = { totalSkatesText = it },
                        label = { Text("Total Skate Inventory Capacity") },
                        supportingText = { Text("Used to compute Available Skates (e.g. 50)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setting_total_skates_input")
                    )

                    // Default Price
                    OutlinedTextField(
                        value = defaultPriceText,
                        onValueChange = { defaultPriceText = it },
                        label = { Text("Default Rental Price (Birr)") },
                        supportingText = { Text("Default session fee (configured to 150 birr)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setting_default_price_input")
                    )

                    // Default Duration
                    OutlinedTextField(
                        value = defaultDurationText,
                        onValueChange = { defaultDurationText = it },
                        label = { Text("Default Rental Duration (Minutes)") },
                        supportingText = { Text("Default rental session time (configured to 30 min)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setting_default_duration_input")
                    )
                }
            }
        }

        // Section: Identification Settings
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = null,
                            tint = SkateCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Identification Settings",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Text(
                        text = "Choose how staff identifies rentals. If Name + Skate Number is selected, neither is mandatory.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    IdMode.values().forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedIdMode = mode }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedIdMode == mode,
                                onClick = { selectedIdMode = mode },
                                modifier = Modifier.testTag("id_mode_radio_${mode.name}")
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = mode.description,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section: Customer Photo Privacy & Retention
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                tint = SkateCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Customer Photo & Privacy",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Switch(
                            checked = enableCustomerPhoto,
                            onCheckedChange = { enableCustomerPhoto = it }
                        )
                    }

                    Text(
                        text = "Photos are stored in private app storage solely for session identification. When skates are returned and retention expires, photos are automatically purged permanently without affecting rental records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Photo Retention Period:",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )

                    PhotoRetentionOption.values().forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedRetentionMinutes = option.minutes }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedRetentionMinutes == option.minutes,
                                onClick = { selectedRetentionMinutes = option.minutes }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = option.description,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section: Admin Security PIN
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = SkateCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Admin Security PIN",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    OutlinedTextField(
                        value = pinText,
                        onValueChange = { if (it.length <= 8) pinText = it },
                        label = { Text("4-Digit Admin PIN") },
                        supportingText = { Text("Required to switch into Admin Mode (Default: 1234)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_pin_setting_input")
                    )
                }
            }
        }

        // Section: Shared Access & Device Management
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = WarningAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Shared Access & Device Control",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    Text(
                        text = "Control who can open Galaxy Skate. You can rotate the access passcode or disconnect all other shared browser links and phones immediately.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Owner Email Indicator
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = SkateCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "System Owner",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = settings.ownerEmail,
                                    style = MaterialTheme.typography.bodyMedium.copy(color = SkateCyan, fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }

                    // Staff Passcode Input
                    OutlinedTextField(
                        value = appAccessPasscodeText,
                        onValueChange = { appAccessPasscodeText = it },
                        label = { Text("Staff Authorization Passcode") },
                        supportingText = { Text("Share this code only with trusted staff members") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Default.Key, contentDescription = null, tint = SkateCyan)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_access_passcode_input")
                    )

                    // Authorized Whitelist Names
                    OutlinedTextField(
                        value = authorizedStaffText,
                        onValueChange = { authorizedStaffText = it },
                        label = { Text("Authorized Staff / Permitted Users") },
                        supportingText = { Text("Comma-separated list of permitted personnel names or emails") },
                        singleLine = false,
                        maxLines = 3,
                        leadingIcon = {
                            Icon(Icons.Default.Group, contentDescription = null, tint = SkateCyan)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("authorized_staff_input")
                    )

                    // Disconnect All Shared Devices Button
                    Button(
                        onClick = {
                            isDisconnectingSessions = true
                            onDisconnectAllSharedSessions { newKey ->
                                isDisconnectingSessions = false
                                disconnectStatusMessage = "All other devices disconnected! Security session key rotated."
                                Toast.makeText(context, "All shared sessions have been revoked!", Toast.LENGTH_LONG).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("disconnect_shared_sessions_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.NoAccounts,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isDisconnectingSessions) "Disconnecting..." else "Disconnect All Shared Devices Now",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (disconnectStatusMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = disconnectStatusMessage ?: "",
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            )
                        }
                    }
                }
            }
        }

        // Section: Supabase Remote Synchronization
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Cloud,
                                contentDescription = null,
                                tint = SkateCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Supabase Remote Sync",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        // Sync button
                        OutlinedButton(
                            onClick = onTriggerSync,
                            modifier = Modifier.testTag("manual_sync_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sync")
                        }
                    }

                    Text(
                        text = "Synchronizes active rentals and photos across staff and remote owner devices with offline fallback.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = customSupabaseUrl,
                        onValueChange = { customSupabaseUrl = it },
                        label = { Text("Supabase Project URL") },
                        placeholder = { Text("https://your-project.supabase.co") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = customSupabaseKey,
                        onValueChange = { customSupabaseKey = it },
                        label = { Text("Supabase Anon / Publishable Key") },
                        placeholder = { Text("eyJhbGciOiJIUzI1NiIsInR5cCI6...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Test Connection Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                isTestingConnection = true
                                connectionTestMessage = null
                                connectionTestSuccess = null
                                onTestConnection(customSupabaseUrl, customSupabaseKey) { success, msg ->
                                    isTestingConnection = false
                                    connectionTestSuccess = success
                                    connectionTestMessage = msg
                                }
                            },
                            enabled = !isTestingConnection,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.testTag("test_supabase_connection_button")
                        ) {
                            if (isTestingConnection) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Testing...")
                            } else {
                                Text("Test Connection")
                            }
                        }
                    }

                    if (connectionTestMessage != null) {
                        val isSuccess = connectionTestSuccess == true
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSuccess) StatusAvailable.copy(alpha = 0.15f) else StatusOverdue.copy(alpha = 0.15f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = connectionTestMessage ?: "",
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = if (isSuccess) StatusAvailable else StatusOverdue
                                )
                            )
                        }
                    }

                    // SQL Snippet Helper
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Supabase Database Setup Script:",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = sqlSetupScript,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("Supabase SQL", sqlSetupScript)
                                    clipboard.setPrimaryClip(clip)
                                    Toast.makeText(context, "SQL copied to clipboard!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy SQL")
                            }
                        }
                    }
                }
            }
        }

        // Section: Past History Recovery & Data Backup
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Storage,
                                contentDescription = null,
                                tint = SkateCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Past History & Offline Backup",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    Text(
                        text = "Prevent data loss by exporting complete backups of your past rentals, snack sales, and customer logs. You can also restore past history here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Export Button
                        Button(
                            onClick = {
                                onExportBackup { json ->
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("Galaxy Skate Backup", json)
                                    clipboard.setPrimaryClip(clip)
                                    backupStatusMessage = "Backup copied to clipboard! Save or send this JSON to preserve all past history."
                                    Toast.makeText(context, "Backup copied to clipboard!", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SkateCyan),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_backup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileUpload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Export Backup", fontSize = 12.sp)
                        }

                        // Import / Restore Button
                        OutlinedButton(
                            onClick = {
                                showImportDialog = true
                                importJsonText = ""
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_backup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Restore History", fontSize = 12.sp)
                        }
                    }

                    if (backupStatusMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = StatusAvailable.copy(alpha = 0.15f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = backupStatusMessage ?: "",
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = StatusAvailable
                                )
                            )
                        }
                    }
                }
            }
        }

        // App Developer & Creator Credits Section
        item {
            com.example.ui.components.FirstformCreditsCard(
                websiteUrl = "https://firstform.pro.et/"
            )
        }

        // Save Settings Action Button
        item {
            Button(
                onClick = {
                    val parsedTotal = totalSkatesText.toIntOrNull() ?: settings.totalSkates
                    val parsedPrice = defaultPriceText.toDoubleOrNull() ?: settings.defaultPriceBirr
                    val parsedDuration = defaultDurationText.toIntOrNull() ?: settings.defaultDurationMinutes
                    val parsedPin = pinText.trim().ifBlank { "1234" }

                    val updated = settings.copy(
                        totalSkates = parsedTotal,
                        defaultPriceBirr = parsedPrice,
                        defaultDurationMinutes = parsedDuration,
                        idMode = selectedIdMode,
                        adminPin = parsedPin,
                        customSupabaseUrl = customSupabaseUrl.trim(),
                        customSupabaseKey = customSupabaseKey.trim(),
                        enableCustomerPhoto = enableCustomerPhoto,
                        photoRetentionMinutes = selectedRetentionMinutes,
                        appAccessPasscode = appAccessPasscodeText.trim().ifBlank { settings.appAccessPasscode },
                        authorizedStaff = authorizedStaffText.trim()
                    )
                    onSaveSettings(updated)
                    Toast.makeText(context, "Settings saved successfully!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_settings_button"),
                colors = ButtonDefaults.buttonColors(containerColor = SkateCyan)
            ) {
                Icon(
                    imageVector = Icons.Default.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Save Configuration",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }

    // Import Backup Dialog
    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { if (!isImporting) showImportDialog = false },
            title = {
                Text(
                    text = "Restore Past History from Backup",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Paste your exported JSON backup below. This will import all past rentals, sessions, and snack sales into this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = importJsonText,
                        onValueChange = { importJsonText = it },
                        label = { Text("Backup JSON Content") },
                        placeholder = { Text("Paste JSON here...") },
                        maxLines = 8,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .testTag("import_json_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (importJsonText.isNotBlank()) {
                            isImporting = true
                            onImportBackup(importJsonText.trim()) { success, count, msg ->
                                isImporting = false
                                if (success) {
                                    showImportDialog = false
                                    backupStatusMessage = "Restored $count records into history successfully!"
                                    Toast.makeText(context, "Restored $count records!", Toast.LENGTH_LONG).show()
                                } else {
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    },
                    enabled = importJsonText.isNotBlank() && !isImporting,
                    modifier = Modifier.testTag("confirm_restore_button")
                ) {
                    Text(if (isImporting) "Restoring..." else "Restore")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showImportDialog = false },
                    enabled = !isImporting
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
