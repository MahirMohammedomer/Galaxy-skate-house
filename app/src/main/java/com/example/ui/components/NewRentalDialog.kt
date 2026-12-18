package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.model.BusinessSettings
import com.example.model.IdMode
import com.example.ui.theme.SkateCyan
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.WarningAmber
import com.example.util.PhotoManager
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun NewRentalDialog(
    settings: BusinessSettings,
    isSkateInUse: (String) -> Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        skateNumber: String?,
        customerName: String?,
        durationMinutes: Int,
        priceBirr: Double,
        photoPath: String?,
        photoBase64: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var skateNumber by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf("") }
    var durationMinutes by remember { mutableIntStateOf(settings.defaultDurationMinutes) }
    var priceText by remember { mutableStateOf(settings.defaultPriceBirr.toInt().toString()) }

    // Photo Capture States
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var capturedPhotoPath by remember { mutableStateOf<String?>(null) }
    var capturedPhotoBase64 by remember { mutableStateOf<String?>(null) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }
    var showCameraRationaleDialog by remember { mutableStateOf(false) }

    val showSkateNumber = settings.idMode == IdMode.BOTH || settings.idMode == IdMode.SKATE_NUMBER_ONLY
    val showCustomerName = settings.idMode == IdMode.BOTH || settings.idMode == IdMode.NAME_ONLY

    val skateAlreadyRented = remember(skateNumber) {
        skateNumber.isNotBlank() && isSkateInUse(skateNumber)
    }

    val isValid = when (settings.idMode) {
        IdMode.BOTH -> (skateNumber.isNotBlank() || customerName.isNotBlank()) && !skateAlreadyRented
        IdMode.NAME_ONLY -> customerName.isNotBlank()
        IdMode.SKATE_NUMBER_ONLY -> skateNumber.isNotBlank() && !skateAlreadyRented
    }

    val parsedPrice = priceText.toDoubleOrNull() ?: settings.defaultPriceBirr

    // Camera Launcher
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            capturedBitmap = bitmap
            photoError = null
            isProcessingPhoto = true
            coroutineScope.launch {
                try {
                    val (path, b64) = PhotoManager.saveBitmap(context, bitmap)
                    capturedPhotoPath = path
                    capturedPhotoBase64 = b64
                } catch (e: Exception) {
                    photoError = "Could not save photo. You can proceed without it."
                } finally {
                    isProcessingPhoto = false
                }
            }
        }
    }

    // Permission Launcher
    val requestPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            takePictureLauncher.launch(null)
        } else {
            photoError = "Camera permission not granted. You can upload a photo or continue without one."
        }
    }

    // Photo Picker Launcher
    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoError = null
            isProcessingPhoto = true
            coroutineScope.launch {
                try {
                    val result = PhotoManager.saveFromUri(context, uri)
                    if (result != null) {
                        capturedPhotoPath = result.first
                        capturedPhotoBase64 = result.second
                        capturedBitmap = null // will load via path
                    } else {
                        photoError = "Failed to load selected photo."
                    }
                } catch (e: Exception) {
                    photoError = "Could not process photo file."
                } finally {
                    isProcessingPhoto = false
                }
            }
        }
    }

    fun launchCameraFlow() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            takePictureLauncher.launch(null)
        } else {
            showCameraRationaleDialog = true
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SkateCyan.copy(alpha = 0.15f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.DirectionsRun,
                        contentDescription = "New Rental",
                        tint = SkateCyan,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        },
        title = {
            Text(
                text = "Start New Rental",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Identification Fields based on Admin Setting
                if (showSkateNumber) {
                    OutlinedTextField(
                        value = skateNumber,
                        onValueChange = { skateNumber = it },
                        label = {
                            Text(if (settings.idMode == IdMode.BOTH) "Skate # (Optional)" else "Skate Number")
                        },
                        placeholder = { Text("e.g. 04, 18, 42") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = skateAlreadyRented,
                        supportingText = {
                            if (skateAlreadyRented) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                        tint = StatusOverdue
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Skate #$skateNumber is currently rented out!", color = StatusOverdue)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("skate_number_input")
                    )
                }

                if (showCustomerName) {
                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = {
                            Text(if (settings.idMode == IdMode.BOTH) "Customer Name (Optional)" else "Customer Name")
                        },
                        placeholder = { Text("e.g. Abebe, Selam, Kidus") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_name_input")
                    )
                }

                if (settings.idMode == IdMode.BOTH) {
                    Text(
                        text = "Tip: Enter either a name, a skate number, or both.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Customer Photo Section
                if (settings.enableCustomerPhoto) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = SkateCyan
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Customer Photo",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Text(
                                        text = "Optional",
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Temporary identification only. Automatically deleted when returned.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Photo preview or Capture Buttons
                            val hasPhoto = capturedPhotoPath != null || capturedBitmap != null

                            if (isProcessingPhoto) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Optimizing photo...",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            } else if (hasPhoto) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.surface),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (capturedBitmap != null) {
                                                Image(
                                                    bitmap = capturedBitmap!!.asImageBitmap(),
                                                    contentDescription = "Customer Photo",
                                                    modifier = Modifier.fillMaxWidth(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            } else if (capturedPhotoPath != null) {
                                                AsyncImage(
                                                    model = File(capturedPhotoPath!!),
                                                    contentDescription = "Customer Photo",
                                                    modifier = Modifier.fillMaxWidth(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = StatusAvailable,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Photo attached",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        color = StatusAvailable,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }
                                            Text(
                                                text = "Ready to attach",
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            )
                                        }
                                    }

                                    Row {
                                        TextButton(
                                            onClick = { launchCameraFlow() },
                                            modifier = Modifier.testTag("retake_photo_button")
                                        ) {
                                            Text("Retake", fontSize = 12.sp)
                                        }
                                        IconButton(
                                            onClick = {
                                                PhotoManager.deletePhoto(capturedPhotoPath)
                                                capturedPhotoPath = null
                                                capturedPhotoBase64 = null
                                                capturedBitmap = null
                                            },
                                            modifier = Modifier.testTag("remove_photo_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove photo",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                // Buttons to Take or Upload photo
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { launchCameraFlow() },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("take_customer_photo_button"),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CameraAlt,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Take Photo", fontSize = 12.sp)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            pickPhotoLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("upload_customer_photo_button"),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Image,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Upload", fontSize = 12.sp)
                                    }
                                }
                            }

                            if (photoError != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = photoError!!,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 11.sp
                                    )
                                )
                            }
                        }
                    }
                }

                // Duration Selector
                Column {
                    Text(
                        text = "Rental Duration",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    val durations = listOf(30, 45, 60, 90, 120)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        durations.forEach { mins ->
                            val label = when (mins) {
                                60 -> "1 Hour"
                                90 -> "1.5 Hrs"
                                120 -> "2 Hours"
                                else -> "$mins min"
                            }
                            FilterChip(
                                selected = durationMinutes == mins,
                                onClick = { durationMinutes = mins },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SkateCyan,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                // Rental Price Field
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Rental Fee (Birr)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rental_price_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        skateNumber.ifBlank { null },
                        customerName.ifBlank { null },
                        durationMinutes,
                        parsedPrice,
                        capturedPhotoPath,
                        capturedPhotoBase64
                    )
                },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(containerColor = SkateCyan),
                modifier = Modifier.testTag("confirm_start_rental_button")
            ) {
                Text(
                    text = "Start Rental (${parsedPrice.toInt()} Birr)",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    // Clean up temp photo if cancelled
                    PhotoManager.deletePhoto(capturedPhotoPath)
                    onDismiss()
                },
                modifier = Modifier.testTag("cancel_new_rental_button")
            ) {
                Text("Cancel")
            }
        }
    )

    // Privacy & Camera Permission Explanation Dialog
    if (showCameraRationaleDialog) {
        AlertDialog(
            onDismissRequest = { showCameraRationaleDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = "Privacy Notice",
                    tint = SkateCyan
                )
            },
            title = {
                Text(
                    text = "Camera Permission & Privacy",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Customer photos are used strictly for temporary identification during active rental sessions.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "• Photos are never shared or used for facial recognition.\n• All photos are automatically deleted after the skate rental is completed.\n• Photos are optional and you can skip this at any time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCameraRationaleDialog = false
                        requestPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                ) {
                    Text("Allow & Open Camera")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCameraRationaleDialog = false }) {
                    Text("Skip Photo")
                }
            }
        )
    }
}
