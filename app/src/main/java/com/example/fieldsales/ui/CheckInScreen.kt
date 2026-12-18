package com.example.fieldsales.ui

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.fieldsales.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckInScreen(
    shop: ShopEntity,
    onSave: (Location, String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // rememberSaveable: camera খোলার সময় app মেমোরি থেকে সরে গেলেও এগুলো ফেরত আসে
    var location by rememberSaveable { mutableStateOf<Location?>(null) }
    var photoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPath by rememberSaveable { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = pendingPath?.let { File(it) }
        if (ok && f != null) {
            scope.launch {
                busy = true
                withContext(Dispatchers.IO) { compressPhoto(f) }
                photoPath = f.absolutePath
                busy = false
            }
        }
    }

    fun openCamera() {
        val dir = File(context.filesDir, "visit_photos").apply { mkdirs() }
        val file = File(dir, "${UUID.randomUUID()}.jpg")
        pendingPath = file.absolutePath
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        cameraLauncher.launch(uri)
    }

    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) openCamera() else message = "Camera permission is required for proof of visit."
    }

    fun fetchLocation() {
        scope.launch {
            busy = true
            message = "Getting GPS location..."
            val loc = currentLocation(context)
            if (loc == null) message = "Could not get location. Turn on GPS and try outdoors."
            else { location = loc; message = null }
            busy = false
        }
    }

    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) fetchLocation() else message = "Location permission is required to check in."
    }

    fun hasPermission(p: String) =
        ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED

    val distance = location?.let { distanceMeters(it.latitude, it.longitude, shop.lat, shop.lng) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(shop.name) },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }
            )
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(shop.address ?: "", style = MaterialTheme.typography.bodyMedium)

            // Step 1: GPS
            Button(
                onClick = {
                    if (hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)) fetchLocation()
                    else locationPermission.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                },
                enabled = !busy, modifier = Modifier.fillMaxWidth()
            ) { Text(if (location == null) "1. Get my location" else "1. Location captured (tap to refresh)") }

            distance?.let {
                val far = it > MAX_DISTANCE_M
                Text(
                    "Distance from shop: ${it.toInt()} m" +
                            if (far) "  (too far, visit will be flagged for the manager)" else "  (OK)",
                    color = if (far) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }

            // Step 2: Photo
            Button(
                onClick = {
                    if (hasPermission(Manifest.permission.CAMERA)) openCamera()
                    else cameraPermission.launch(Manifest.permission.CAMERA)
                },
                enabled = !busy, modifier = Modifier.fillMaxWidth()
            ) { Text(if (photoPath == null) "2. Take shop photo" else "2. Photo saved (tap to retake)") }

            // Step 3: Save
            Button(
                onClick = { onSave(location!!, photoPath!!) },
                enabled = !busy && location != null && photoPath != null,
                modifier = Modifier.fillMaxWidth()
            ) { Text("3. Check in") }

            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}