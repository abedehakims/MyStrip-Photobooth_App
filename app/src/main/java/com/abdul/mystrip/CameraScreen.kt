package com.abdul.mystrip

import android.Manifest
import android.net.Uri
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.abdul.mystrip.extension.PrefsManager
import kotlinx.coroutines.delay
import kotlin.coroutines.resume
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.coroutines.resumeWithException

enum class StripLayout(val title: String, val maxPhotos: Int) {
    ONE_BY_ONE("1x1 (Big)", 1),
    THREE_BY_ONE("3x1 (Strip)", 3),
    FOUR_BY_ONE("4x1 (Strip)", 4),
}

@Composable
fun CameraScreen(onCloseCamera: () -> Unit, onTransitionToPreEdit: (List<Uri>) -> Unit) {
    // State for camera loop logic
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    // State for Layout Grid Strip
    var selectedLayout by remember { mutableStateOf(StripLayout.FOUR_BY_ONE) }
    var isLayoutMenuExpanded by remember { mutableStateOf(false) }
    // State for Save list of the picture
    var capturedPhotos by remember { mutableStateOf(listOf<Uri>()) }
    // For easy method, change capturedPhotosCount to direct read from the long list photo
    val capturedPhotosCount = capturedPhotos.size
    // State for flash black effect
    var isFlashing by remember { mutableStateOf(false)}
    // State for timer
    var timerSetting by remember { mutableIntStateOf(0) }
    var currentCountdown by remember { mutableStateOf<Int?>(null) }
    // State for overlay Gallery
    var showGalleryOverlay by remember { mutableStateOf(false) }
    // State for Multi position camera
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_FRONT) }
    // State for Continuous Shoot / Pause After Shoot
    var isContinuousMode by remember { mutableStateOf(false) }
    var isShootingProcess by remember { mutableStateOf(false) }


    // State for checking the camera's user permission
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    // Launcher for pop-up request the camera permission
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            hasCameraPermission = isGranted
        }
    )

    // While the camera screen is first opened, direct to request permission if isn't
    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Make the Object Capture
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    // Automatic Transition after shoot
    LaunchedEffect(capturedPhotosCount) {
        if (capturedPhotosCount >= selectedLayout.maxPhotos && capturedPhotos.isNotEmpty()) {
            // Give a little delay to user able to see last photo preview
            delay(500)
            // Call all transition function, throw all photo to Pre-Edit page
            onTransitionToPreEdit(capturedPhotos)
        }
    }

    // UI Interface
    if (hasCameraPermission) {
        // If it has a camera permission, show the bridge AndroidView for CameraX
        // === Header (Black colored) ===
        Column(
           modifier = Modifier.fillMaxSize().background(Color.Black)
        ) {
            Row(
               modifier = Modifier.fillMaxWidth().weight(0.15f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Cross X button to return home
                IconButton(
                    onClick = { onCloseCamera() },
                    modifier = Modifier.padding(start = 16.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                }
                // Flip Camera Button
                IconButton(onClick = {
                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT)
                        CameraSelector.LENS_FACING_BACK else CameraSelector.LENS_FACING_FRONT
                }) {
                    Icon(Icons.Default.FlipCameraIos, contentDescription = "Flip Camera", tint = Color.White)
                }
                // Timer Indicator
                Text(
                    text = if (timerSetting == 0) "Timer Off" else "${timerSetting}s",
                    fontSize = 16.sp,
                    color = if (timerSetting > 0) Color.Green else Color.White,
                    modifier = Modifier
                        .padding(end = 24.dp)
                        .clickable {
                            // Timer Circle = 0,3,5,10,0
                            timerSetting = when (timerSetting) {
                                0 -> 3
                                3 -> 5
                                5 -> 10
                                else -> 0
                            }
                        }
                )
                // V2.0 can be added in this section soon
            }
            // === Middle (MAIN CAMERA) ===
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f)) {
                val previewView = remember { PreviewView(context) }
                // Layer below UI
                LaunchedEffect(lensFacing) {
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val cameraSelector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                        try {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageCapture)
                        } catch (exc: Exception) {
                            Log.e("CameraX", "Failed To Open Camera", exc)
                        }
                    }, ContextCompat.getMainExecutor(context))
                }
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { previewView }
                )
                if (currentCountdown != null) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = currentCountdown.toString(),
                            fontSize = 150.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
                // Black flash effect after shoot
                if (isFlashing) {
                    Box(modifier = Modifier.fillMaxSize().background(Color.White))
                }
            }
            // FOOTER, Shutter Button at the top of the layer, Grid Frame and Preview after shoot
            Box(
                modifier = Modifier.fillMaxWidth().weight(0.2f)
            ) {
               // LEFT: LAYOUT STRIP CHOOSER
                var isLayoutMenuExpended by remember { mutableStateOf(false) }
                Column(modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    IconButton(
                        onClick = { isLayoutMenuExpanded = true },
                        modifier = Modifier
                            .background(Color.DarkGray.copy(alpha = 0.5f),
                                CircleShape)
                    ) {
                        Icon(Icons.Default.GridView,
                            contentDescription = "Layout",
                            tint = Color.White)
                    }
                    Text(
                        text = selectedLayout.title,
                        color = Color.White,
                        fontSize = 12.sp
                    )
                    DropdownMenu(expanded = isLayoutMenuExpanded,
                        onDismissRequest = { isLayoutMenuExpanded = false },
                        modifier = Modifier.background(Color.DarkGray)) {
                        StripLayout.entries.forEach { layout ->
                            DropdownMenuItem(
                                text = { Text(layout.title, color = Color.White) },
                                onClick = { selectedLayout = layout;
                                    capturedPhotos = emptyList();
                                    isLayoutMenuExpanded = false }
                            )
                        }
                    }
                }
                // Shutter Button & Continuous Mode
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 4.dp)
                            .clickable { isContinuousMode = !isContinuousMode }
                    ) {
                        // Icon mode
                        Icon(
                            imageVector = if (isContinuousMode) Icons.Default.Autorenew else Icons.Default.TouchApp,
                            contentDescription = "Mode",
                            tint = if (isContinuousMode) Color.Green else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        // Text of the icon mode
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = if (isContinuousMode) "Continuous Shoot" else "Manual Shoot",
                            color = if (isContinuousMode) Color.Green else Color.White,
                            fontSize = 12.sp)
                    }
                    // Progress Indicator (Example : 0/4)
                    Text(
                        text = "$capturedPhotosCount / ${selectedLayout.maxPhotos}",
                        color = Color.Green,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(if (capturedPhotosCount >= selectedLayout.maxPhotos || isShootingProcess) Color.DarkGray else Color.White)
                            .border(4.dp, Color.LightGray, CircleShape)
                            .clickable(enabled = capturedPhotosCount < selectedLayout.maxPhotos && currentCountdown == null && !isShootingProcess) {
                                coroutineScope.launch {
                                    isShootingProcess = true

                                    // Continuous logic loop: Loop as much as untaken photo
                                    val loopCount = if (isContinuousMode) (selectedLayout.maxPhotos - capturedPhotosCount) else 1

                                    for (i in 1..loopCount) {
                                        // Timer
                                        if (timerSetting > 0) {
                                            for (t in timerSetting downTo 1) { currentCountdown = t; delay(1000) }
                                            currentCountdown = null
                                        }
                                        // Flash & Shoot
                                        isFlashing = true
                                        val uri = capturedPhotoSuspend(imageCapture, context)
                                        if (uri != null) capturedPhotos = capturedPhotos + uri

                                        delay(500)
                                        isFlashing = false

                                        // Delay 1 sec between photo on Continuous
                                        if (i < loopCount) delay(1000)
                                    }
                                    isShootingProcess = false
                                }
                            }
                    )
                }
                // Clickable Preview Photo Button (Right at the shutter)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 24.dp)
                ) {
                    if (capturedPhotos.isNotEmpty()) {
                        // If there is a photo, show the last picture
                        AsyncImage(
                            model = capturedPhotos.last(),
                            contentDescription = "Preview Photo",
                            contentScale = ContentScale.Crop, // Cut with the shape
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape) // Cut it to the circle shape
                                .border(2.dp, Color.White, CircleShape)
                                .clickable {
                                    showGalleryOverlay = true
                                }
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(Color.DarkGray)
                        )
                    }
                }
            }
        }
    } else {
        // If it isn't allowed, show the error message
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("This App requires camera permission to process Photo strip!")
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                Text("Give Access")
            }
        }
    }
    // TEMPORARY OVERLAY GALLERY (CLICKABLE PREVIEW)
    if (showGalleryOverlay) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .systemBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Back button to close overlay
                IconButton(
                    onClick = { showGalleryOverlay = false },
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = "Photo Result",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                // Show the photo
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(capturedPhotos) { uri ->
                        AsyncImage(
                            model = uri,
                            contentDescription = "Saved Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxHeight(0.6f)
                                .aspectRatio(3f/4f)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            }
        }
    }
}

// SUSPEND FUNCTION FOR CAMERA
// Change asynchronous function to waited function (suspend)
suspend fun capturedPhotoSuspend(imageCapture: ImageCapture, context: Context): Uri? =
    suspendCancellableCoroutine { continuation ->
        // Make file name based on time
        val name = SimpleDateFormat(
            "yyyy-MM-dd-HH-mm-ss-SSS",
            Locale.US
        ).format(System.currentTimeMillis())

        // Initiate PrefsManager to check autosave option
        val prefsManager = PrefsManager(context)
        val outputOptions: ImageCapture.OutputFileOptions

        if (prefsManager.isAutoSaveEnabled()) {
            // If autosave is active, save to public gallery via mediastore
            // Configure the storage using the Modern Android Standard (Media store)
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/MyStrip")
                }
            }
            // Output Option
            outputOptions = ImageCapture.OutputFileOptions.Builder(
                context.contentResolver,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                contentValues
            ).build()
        } else {
            // If autosave is inactive, save to internal cache
            val cacheFile = File(context.cacheDir, "temp_mystrip_$name.jpg")
            outputOptions = ImageCapture.OutputFileOptions.Builder(cacheFile).build()
        }

        // Shoot Execution
        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    // Take brought Uri
                    var savedUri = outputFileResults.savedUri
                    val cacheFile = File(context.cacheDir, "temp_mystrip_$name.jpg")

                    // If through internal cache, usually savedUri valued null
                    if (savedUri == null) {
                        // Direct convert
                        savedUri = Uri.fromFile(cacheFile)
                    }
                    // Show the preview picture
                    continuation.resume(savedUri)
                }
                override fun onError(exception: ImageCaptureException) {
                    Log.e("CameraX", "Failed to save the picture: ${exception.message}", exception)
                    Toast.makeText(context, "Failed to take a photo!", Toast.LENGTH_SHORT).show()
                    continuation.resumeWithException(exception) // Continue the loop
                }
            }
        )
    }



