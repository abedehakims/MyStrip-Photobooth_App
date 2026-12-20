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
import com.abdul.mystrip.ui.theme.NeoBorderWidth
import com.abdul.mystrip.ui.theme.NeoButton
import com.abdul.mystrip.ui.theme.NeoDialog
import com.abdul.mystrip.ui.theme.NeoIconButton
import com.abdul.mystrip.ui.theme.RomanSerifApp
import com.abdul.mystrip.ui.theme.neoShadow
import com.abdul.mystrip.ui.theme.neoSurface
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.IntSize
import coil.request.ImageRequest
import coil.size.Scale
import kotlin.math.roundToInt
import kotlin.contracts.contract

// Function to save Bitmap to phone gallery
fun saveBitmapToGallery(context: Context, bitmap: Bitmap, quality: String) {
    val name = "MyStrip-Export-${System.currentTimeMillis()}.jpg"
    val prefsManager = PrefsManager(context)
    // Trigger print execution
    val currentSavedQuality = prefsManager.getSavedQuality()
    val compressionLevel = when (quality) {
        "Low" -> 70
        "Normal" -> 92
        "Print" -> 100
        else -> 92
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

// Longest side of the exported image (px). WhatsApp downsizes to ~1600 px unless HD is chosen, which needs a larger image
private const val EXPORT_TARGET_LONG_SIDE = 3072f
private const val EXPORT_MAX_LONG_SIDE = 4096f

// Record the canvas into a GraphicsLayer at a higher resolution; the on-screen drawing keeps its normal size
fun Modifier.recordForExport(layer: GraphicsLayer): Modifier = drawWithContent {
    val longSide = maxOf(size.width, size.height)
    val exportScale = if (longSide > 0f) {
        (EXPORT_TARGET_LONG_SIDE / longSide).coerceIn(1f, maxOf(1f, EXPORT_MAX_LONG_SIDE / longSide))
    } else 1f
    layer.record(size = IntSize((size.width * exportScale).roundToInt(), (size.height * exportScale).roundToInt())) {
        scale(exportScale, pivot = Offset.Zero) {
            this@drawWithContent.drawContent()
        }
    }
    drawContent()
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
    fun createProjectObject(title: String): StripProject {
        return StripProject(
            title = title,
            timestamp = System.currentTimeMillis(),
            projectType = "STRIP",
            photoUris = photos // List of photo uri
        )
    }
    // --- RENAME DIALOG ---
    if (showRenameDialog) {
        NeoDialog(onDismissRequest = { showRenameDialog = false }) {
            Text(
                text = "Name Your Project",
                fontFamily = RomanSerifApp,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = projectName,
                onValueChange = { projectName = it },
                label = { Text("Project Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeoButton(
                    onClick = { showRenameDialog = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Text("Cancel")
                }
                Spacer(modifier = Modifier.width(12.dp))
                NeoButton(onClick = {
                    val finalProject = createProjectObject(projectName)
                    if (isEditAfterSave) {
                        onNavigateToStripEdit(finalProject)
                    } else {
                        onSaveProjectOnly(finalProject)
                        Toast.makeText(context, "Project Saved!", Toast.LENGTH_SHORT).show()
                    }
                    showRenameDialog = false
                }) {
                    Text("Confirm", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
     Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // ========== HEADER ==========
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 32.dp, start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Return
            NeoIconButton(onClick = onBackToHome) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            // Title Page
            Text(
                text = "Pre-Edit Strip",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 16.dp)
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
                    .neoShadow(RectangleShape, MaterialTheme.colorScheme.outline, 8.dp),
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
        // === BOTTOM SECTION ACTION ===
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(NeoBorderWidth, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // EDIT TO STRIP EDIT PAGE
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable {
                    isEditAfterSave = true
                        showRenameDialog = true
                }) {
                    Box(
                        modifier = Modifier.size(60.dp)
                            .neoSurface(CircleShape, MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Edit,
                            contentDescription = "Edit Strip",
                            tint = MaterialTheme.colorScheme.onPrimary)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Go To Edit", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}


// COMPONENT FOR PHOTO STRIP DRAWING
private const val PHOTO_DECODE_PX = 1280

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
    val context = LocalContext.current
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
                        // Decode at a sharper size so the exported strip is not upscaled from a thumbnail
                        AsyncImage(
                            model = remember(photoUri) {
                                ImageRequest.Builder(context)
                                    .data(photoUri)
                                    .size(PHOTO_DECODE_PX, PHOTO_DECODE_PX)
                                    .scale(Scale.FIT)
                                    .build()
                            },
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


