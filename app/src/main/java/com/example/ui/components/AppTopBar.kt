package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppMode
import com.example.model.SyncState
import com.example.model.SyncStatus
import com.example.ui.theme.SkateCyan
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    currentMode: AppMode,
    syncState: SyncState,
    onSwitchToAdmin: () -> Unit,
    onSwitchToStaff: () -> Unit,
    onTriggerSync: () -> Unit
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface
        ),
        title = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Galaxy Skate",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    )
                }
                // Sync status indicator
                Row(
                    modifier = Modifier
                        .clickable { onTriggerSync() }
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (color, icon, text) = when (syncState.status) {
                        SyncStatus.SYNCED -> Triple(StatusAvailable, Icons.Default.CloudDone, "Synced")
                        SyncStatus.SYNCING -> Triple(SkateCyan, Icons.Default.Sync, "Syncing...")
                        SyncStatus.OFFLINE -> Triple(WarningAmber, Icons.Default.CloudOff, "Offline (Local)")
                        SyncStatus.NOT_CONFIGURED -> Triple(Color.Gray, Icons.Default.CloudOff, "Local Mode")
                        SyncStatus.ERROR -> Triple(StatusOverdue, Icons.Default.CloudOff, "Sync Error")
                    }

                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        },
        actions = {
            // Mode Selector Pill (Staff / Admin)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .padding(end = 12.dp)
                    .testTag("mode_selector_pill")
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Staff Button
                    val isStaff = currentMode == AppMode.STAFF
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isStaff) SkateCyan else Color.Transparent)
                            .clickable { onSwitchToStaff() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("staff_mode_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Staff Mode",
                                modifier = Modifier.size(14.dp),
                                tint = if (isStaff) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Staff",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isStaff) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isStaff) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }

                    // Admin Button
                    val isAdmin = currentMode == AppMode.ADMIN
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isAdmin) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { onSwitchToAdmin() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("admin_mode_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isAdmin) Icons.Default.AdminPanelSettings else Icons.Default.Lock,
                                contentDescription = "Admin Mode",
                                modifier = Modifier.size(14.dp),
                                tint = if (isAdmin) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Admin",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isAdmin) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isAdmin) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        }
    )
}
