package com.abdul.mystrip

import android.Manifest
import android.net.Uri
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import coil.compose.AsyncImage
import com.abdul.mystrip.backend.StripProject
import com.abdul.mystrip.extension.PrefsManager
import com.abdul.mystrip.ui.theme.basicSansStrip
import kotlin.contracts.contract

// Function to save Bitmap to phone gallery
fun saveBitmapToGallery(context: Context, bitmap: Bitmap, quality: String) {
    val name = "MyStrip-Export-${System.currentTimeMillis()}.jpg"
    val prefsManager = PrefsManager(context)
    // Trigger print execution
    val currentSavedQuality = prefsManager.getSavedQuality()
    val compressionLevel = when (quality) {
        "Low" -> 40
        "Normal" -> 75
        "Print" -> 100
        else -> 75
    }
    val contentValues = ContentValues().apply{
        put(MediaStore.MediaColumns.DISPLAY_NAME, name)
        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) {
            // if target sdk from android is less from the version code build, this is will save at the same folder
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/MyStrip")
        }
    } //material
    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)

    uri?.let {
        try {
            context.contentResolver.openOutputStream(it).use { outputStream ->
                if (outputStream != null) {
                    // Compress bitmap to jpg with various quality
                    bitmap.compress(Bitmap.CompressFormat.JPEG, compressionLevel, outputStream)
                }
            }
            Toast.makeText(context, "Photo strip success saved with $currentSavedQuality quality", Toast.LENGTH_LONG).show()
        } catch (e : Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Failed to save: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
@Composable
fun PreEditScreen(
    photos: List<Uri>,
    onBackToHome: () -> Unit,
    onNavigateToStripEdit: (StripProject) -> Unit,
    onSaveProjectOnly: (StripProject) -> Unit,
    renderQuality: String,
) {
    // Main Column to wrap all pre-edit screen
    val context = LocalContext.current
    // State for record the render picture
    val coroutineScope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()
    // State for dialog rename
    var showRenameDialog by remember { mutableStateOf(false) }
    var projectName by remember { mutableStateOf("MyStrip - ${System.currentTimeMillis().toString().takeLast(4)}") }
    var projectDesc by remember  { mutableStateOf("") }
    // launcher for permission request
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            // If is granted, execute to save the picture
            coroutineScope.launch {
                val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                saveBitmapToGallery(context, bitmap, renderQuality)
            }
        } else {
            Toast.makeText(context, "Permission Denied! Can't save photo.", Toast.LENGTH_SHORT).show()
        }
    }
    // State for action after confirmed dialog
    var isEditAfterSave by remember { mutableStateOf(false) }
    // Helper Function to make Object Project
    fun createProjectObject(title: String, desc: String): StripProject {
        return StripProject(
            title = title,
            description = desc, // Default description
            timestamp = System.currentTimeMillis(),
            projectType = "STRIP",
            photoUris = photos // List of photo uri
        )
    }
    // --- RENAME DIALOG ---
    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Name Your Project") },
            text = {
                Column {
                    OutlinedTextField(
                        value = projectName,
                        onValueChange = { projectName = it },
                        label = { Text("Project Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = projectDesc,
                        onValueChange = { projectDesc = it },
                        label = { Text("Description (Optional)")},
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val finalProject = createProjectObject(projectName, projectDesc)
                    if (isEditAfterSave) {
                        onNavigateToStripEdit(finalProject)
                    } else {
                        onSaveProjectOnly(finalProject)
                        Toast.makeText(context, "Project Saved!", Toast.LENGTH_SHORT).show()
                    }
                    showRenameDialog = false
                },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.hsl(128f, 0.64f, 0.70f, 1f),
                        contentColor = Color.White
                    )
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.Black)) {
                    Text("Cancel")
                }
            }
        )
    }
     Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // ========== HEADER ==========
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 32.dp, start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Return
            IconButton(onClick = onBackToHome ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.Black
                )
            }
            // Title Page
            Text(
                text = "Pre-Edit Strip",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        // ====== MIDDLE SECTION (Photo strip) ======
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            // put the strip graphicsLayer here
            val stripLayer = rememberGraphicsLayer()
            Row(
                modifier = Modifier
                    .drawWithContent {
                        graphicsLayer.record{
                            this@drawWithContent.drawContent()
                        }
                        drawContent()
                    }
                    .shadow(elevation = 16.dp, shape = RectangleShape),
                horizontalArrangement = Arrangement.Center
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Photostrip(
                        photos = photos,
                        graphicsLayer = stripLayer,
                        onPhotoClick = {}
                    )
                }
            }
        }
        // === BELOW SECTION ===
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
            color = Color.White,
            shadowElevation = 16.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // SAVE PROJECT BUTTON
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable {
                            isEditAfterSave = false
                            showRenameDialog = true
                    }) {
                    Box(
                        modifier = Modifier.size(50.dp)
                            .background(Color.hsl(128f, 0.64f, 0.70f, 1f), CircleShape),
                        contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Save,
                                contentDescription = "Save Project",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Save Project", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                // DOWNLOAD TO THE GALLERY
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable {
                        // Determine the permission based on Android version
                        val permissionToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Manifest.permission.READ_MEDIA_IMAGES
                        } else {
                            Manifest.permission.READ_EXTERNAL_STORAGE
                        }

                        // Check when the apps have a permission
                        val isPermissionGranted = ContextCompat.checkSelfPermission(
                            context, permissionToRequest
                        ) == PackageManager.PERMISSION_GRANTED

                        if (isPermissionGranted) {
                            coroutineScope.launch {
                                val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                                saveBitmapToGallery(context, bitmap, renderQuality)
                            }
                        } else {
                            // If it's not, show the pop-up system
                            permissionLauncher.launch(permissionToRequest)
                        }
                }) {
                    Box(
                        modifier = Modifier.size(60.dp)
                            .background(Color.Green, CircleShape),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Download,
                            contentDescription = "Save Strip",
                            tint = Color.White)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Save to Gallery", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Green)
                }
                // MOVE TO BACKGROUND EDIT PAGE
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable {
                    isEditAfterSave = true
                        showRenameDialog = true
                }) {
                    Box(
                        modifier = Modifier.size(50.dp)
                            .background(MaterialTheme.colorScheme.tertiaryContainer, CircleShape),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Edit,
                            contentDescription = "Edit Strip",
                            tint = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Edit", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}


// COMPONENT FOR PHOTO STRIP DRAWING
@Composable
fun Photostrip(
    modifier: Modifier = Modifier,
    photos: List<Uri>,
    onPhotoClick: (Int) -> Unit,
    frameColor: Color = Color.White,
    stripText: String = "",
    isBackgroundMode : Boolean = false,
    graphicsLayer: GraphicsLayer
) {
    val dynamicWidth = if (photos.size == 1) 190.dp else 65.dp // Dynamic width
    val photoAspectRatio = if (photos.size == 1) 2f / 2.5f else 3f / 4f // Dynamic aspect ratio
    Box(
        modifier = modifier
            .wrapContentSize(unbounded = true)
            .drawWithContent{
                graphicsLayer.record{
                    this@drawWithContent.drawContent()
                }
                drawContent()
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .background(frameColor)
                .border(
                    width = 1.dp,
                    color = Color(0xFFE2E8F0)
                )
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            photos.forEachIndexed{ index, photoUri ->
                val isEmpty = photoUri.toString().isBlank()

                Box(
                    modifier = Modifier
                        .width(dynamicWidth)
                        .aspectRatio(photoAspectRatio)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (isEmpty) Color.LightGray.copy(alpha = 0.4f) else Color.Transparent)
                        .clickable{ onPhotoClick(index) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isEmpty) {
                        Icon(Icons.Default.AddAPhoto,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        AsyncImage(
                            model = photoUri,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
            if (stripText.isNotBlank()) {
                Text(
                    text = stripText,
                    // Auto-Contrast Magic: If frame is bright, text is black. And also the opposite
                    color = if (frameColor.luminance() > 0.5f) Color.Black else Color.White,
                    fontSize = if (photos.size == 1) 12.sp else 9.sp,
                    textAlign = TextAlign.Center,
                    fontFamily = basicSansStrip,
                    modifier = Modifier
                        // .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 2.dp)
                )
            }
        }
    }
}


