package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.model.AppMode
import com.example.model.Rental
import com.example.ui.theme.SkateCyan
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.WarningAmber
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilledTonalButton

@Composable
fun RentalCard(
    rental: Rental,
    currentTime: Long,
    currentMode: AppMode,
    onRequestReturn: (Rental) -> Unit,
    onTogglePause: (Rental) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isOverdue = rental.isOverdue(currentTime)
    val remainingMs = rental.remainingMillis(currentTime)
    val overdueMs = rental.overdueMillis(currentTime)

    val totalDurationMs = rental.durationMinutes * 60_000L
    val effectiveCurrentTime = if (rental.isPaused && rental.pausedAt != null) rental.pausedAt else currentTime
    val elapsedMs = (effectiveCurrentTime - rental.startedAt - rental.totalPausedDurationMs).coerceAtLeast(0L)
    val progress = (elapsedMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)

    val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
    val startedTimeStr = timeFormat.format(Date(rental.startedAt))

    var showEnlargedPhoto by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rental_card_${rental.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isOverdue) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.22f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = if (isOverdue) {
            CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(StatusOverdue))
        } else {
            CardDefaults.outlinedCardBorder()
        },
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            // Top Row: Photo Thumbnail + Skate/Customer Info + Sync Badge & Price
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // Customer Photo Thumbnail
                    if (rental.isPhotoAvailable) {
                        val photoSource = rental.photoPath?.let { File(it) }
                            ?: rental.photoBase64?.let { "data:image/jpeg;base64,$it" }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { showEnlargedPhoto = true }
                                .testTag("photo_thumbnail_${rental.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = photoSource,
                                contentDescription = "Customer Photo",
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                    } else {
                        // Avatar placeholder
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                    }

                    // Skate Number Badge & Customer Identifier
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!rental.skateNumber.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isOverdue) StatusOverdue else MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.testTag("skate_number_badge_${rental.id}")
                                ) {
                                    Text(
                                        text = "#${rental.skateNumber}",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp,
                                            color = if (isOverdue) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            }

                            val name = rental.customerName?.ifBlank { null }
                            Text(
                                text = name ?: (if (rental.skateNumber.isNullOrBlank()) "Unassigned Rental" else "Rental #${rental.skateNumber}"),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                ),
                                maxLines = 1
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        // Started time & sync status
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Started $startedTimeStr • ${rental.durationMinutes}m",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                // Price & Sync Badge Column
                Column(horizontalAlignment = Alignment.End) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "${rental.priceBirr.toInt()} Birr",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Sync state label: "Saved on this device", "Sync pending", "Synced"
                    val (syncIcon, syncColor, syncText) = when (rental.syncStatus) {
                        "SYNCED" -> Triple(Icons.Default.CloudDone, StatusAvailable, "Synced")
                        "PENDING_SYNC" -> Triple(Icons.Default.CloudUpload, WarningAmber, "Sync pending")
                        else -> Triple(Icons.Default.PhoneAndroid, MaterialTheme.colorScheme.primary, "Saved on this device")
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.testTag("sync_status_badge_${rental.id}")
                    ) {
                        Icon(
                            imageVector = syncIcon,
                            contentDescription = null,
                            tint = syncColor,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = syncText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                color = syncColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Timer & Status Row
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = when {
                    isOverdue -> StatusOverdue.copy(alpha = 0.12f)
                    rental.isPaused -> WarningAmber.copy(alpha = 0.15f)
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = when {
                                isOverdue -> Icons.Default.Warning
                                rental.isPaused -> Icons.Default.PauseCircle
                                else -> Icons.Default.AccessTime
                            },
                            contentDescription = null,
                            tint = when {
                                isOverdue -> StatusOverdue
                                rental.isPaused -> WarningAmber
                                else -> SkateCyan
                            },
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = when {
                                        isOverdue -> "OVERDUE (EXPIRED)"
                                        rental.isPaused -> "TIMER PAUSED"
                                        else -> "TIME REMAINING"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp,
                                        color = when {
                                            isOverdue -> StatusOverdue
                                            rental.isPaused -> WarningAmber
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                )
                                if (rental.isPaused) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = WarningAmber.copy(alpha = 0.2f),
                                        modifier = Modifier.testTag("paused_badge_${rental.id}")
                                    ) {
                                        Text(
                                            text = "PAUSED",
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Black,
                                                color = WarningAmber
                                            )
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (isOverdue) "+${formatTime(overdueMs)}" else formatTime(remainingMs),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp,
                                    color = when {
                                        isOverdue -> StatusOverdue
                                        rental.isPaused -> WarningAmber
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            )
                        }
                    }

                    // Actions in Staff Mode: Pause/Resume + Return
                    if (currentMode == AppMode.STAFF) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Pause / Resume Button
                            FilledTonalButton(
                                onClick = { onTogglePause(rental) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (rental.isPaused) WarningAmber.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (rental.isPaused) WarningAmber else MaterialTheme.colorScheme.onSurface
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("pause_resume_button_${rental.id}")
                            ) {
                                Icon(
                                    imageVector = if (rental.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = if (rental.isPaused) "Resume Timer" else "Pause Timer",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (rental.isPaused) "Resume" else "Pause",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }

                            // Return Button
                            Button(
                                onClick = { onRequestReturn(rental) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isOverdue) StatusOverdue else SkateCyan,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("return_skate_button_${rental.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AssignmentTurnedIn,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Return",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    } else {
                        // Admin Mode: Remote Monitoring Indicator
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (rental.isPaused) WarningAmber.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = if (rental.isPaused) "Paused" else "Active",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (rental.isPaused) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }

            // Progress Bar (Active only)
            if (!isOverdue) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = SkateCyan,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
            }
        }
    }

    // Enlarged Photo Verification Modal for Staff
    if (showEnlargedPhoto && rental.isPhotoAvailable) {
        val photoSource = rental.photoPath?.let { File(it) }
            ?: rental.photoBase64?.let { "data:image/jpeg;base64,$it" }

        Dialog(onDismissRequest = { showEnlargedPhoto = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                modifier = Modifier.padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Customer Photo ID",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        IconButton(onClick = { showEnlargedPhoto = false }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    AsyncImage(
                        model = photoSource,
                        contentDescription = "Customer Photo",
                        modifier = Modifier
                            .size(240.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = rental.displayIdentifier,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                    )

                    Text(
                        text = "Temporary identification only. Photo is purged after rental is returned.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    TextButton(onClick = { showEnlargedPhoto = false }) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

private fun formatTime(millis: Long): String {
    val totalSec = (millis / 1000).coerceAtLeast(0)
    val hrs = totalSec / 3600
    val mins = (totalSec % 3600) / 60
    val secs = totalSec % 60
    return if (hrs > 0) {
        String.format(Locale.getDefault(), "%02d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
    }
}
