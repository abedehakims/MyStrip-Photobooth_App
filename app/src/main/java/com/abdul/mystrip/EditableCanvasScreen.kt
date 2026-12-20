package com.abdul.mystrip

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.abdul.mystrip.backend.StripProject
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.abdul.mystrip.extension.ColorWheelPicker
import com.abdul.mystrip.ui.theme.NeoBorderWidth
import com.abdul.mystrip.ui.theme.NeoButton
import com.abdul.mystrip.ui.theme.NeoDialog
import com.abdul.mystrip.ui.theme.NeoIconButton
import com.abdul.mystrip.ui.theme.NeoInk
import com.abdul.mystrip.ui.theme.RomanSerifApp
import com.abdul.mystrip.ui.theme.neoShadow
import com.abdul.mystrip.ui.theme.neoSurface
import kotlin.math.atan2

// New ENUM FOR TOOLBAR
enum class EditingToolbarOption(val title: String, val icon: ImageVector ) {
    SHAPE("Shape", Icons.Default.Square), // For adding basic shape element
    FRAME("Frame", Icons.Default.PhotoAlbum), // For adding Canvas Photo for upload photo
    TEXT("Text", Icons.Default.TextFields), // For adding basic Text effect
    STACK("Stack", Icons.Default.FlipToFront), // For select and set the stack of layer
    STRIP("Strip", Icons.Default.LocalMovies), // For adding strip / choose canvas strip in the background edit
}

enum class BgPattern(val title: String) {
    SOLID("BLANK"),
    DOTS("DOTS"),
    STRIPES("GRID"),
    CHECKER("CHECKER")
} // stripText

@Composable
fun EditableCanvasScreen(
    initialColor: Color = Color.White,
    initialText: String = "",
    initialPattern: BgPattern = BgPattern.SOLID,
    headerTitle: String,
    showPatternTool: Boolean = false,
    onBack: () -> Unit,
    activeProject: StripProject,
    onUpdateProject: (StripProject) -> Unit,
    onExportStrip: () -> Unit,
    onUnsavedChangesChanged: (Boolean) -> Unit = {},
    // COMPOSABLE SLOT
    canvasContent: @Composable (
        Color,
        String,
        BgPattern,
        List<StickerItem>,
        (StickerItem) -> Unit,
        (Long) -> Unit,
        onPhotoClick: (Int) -> Unit
    ) -> Unit
) {
    // State for frame coloring & active menu
    // FIX: Using remember(activeProject.id, headerTitle) ensures state is reset when switching between modes
    var frameColor by remember(activeProject.id, headerTitle) { mutableStateOf(initialColor) }
    var activeTool by remember { mutableStateOf<String?>(null) } // Active current tool

    // State for text
    var stripText by remember(activeProject.id, headerTitle) { mutableStateOf(initialText) }
    var currentPattern by remember(activeProject.id, headerTitle, activeProject.bgPattern) {
        mutableStateOf(
            try {
                BgPattern.valueOf(activeProject.bgPattern ?: "SOLID")
            } catch (e: Exception) {
                initialPattern
            }
        )
    }

    // State for Sticker Memory - Shared between modes
    var activeStickers by remember(activeProject.id) { mutableStateOf(activeProject.stickers) }


    LaunchedEffect(activeProject.stickers) {
        activeStickers = activeProject.stickers
    }

    // State for controlling appear of remember exit dialog
    var showExitReminderDialog by remember { mutableStateOf(false) }
    // Auto detection
    val isUnsavedChanges by remember(activeProject, frameColor, stripText, currentPattern, activeStickers, headerTitle) {
        derivedStateOf {
            // BUG FIX 1.2
            val isBgMode = headerTitle.contains("Background")
            val stickersMatch = activeStickers == (activeProject.stickers)
            if (isBgMode) {
                // Check match
                val patternMatch = currentPattern.name == (activeProject.bgPattern ?: "SOLID")
                val colorMatch = frameColor.toArgb() == activeProject.bgColor
                val textMatch = stripText.trim() == (activeProject.bgText ?: "").trim()

                // JUST considered change if one of the component is truly not changed
                !(stickersMatch && patternMatch && colorMatch && textMatch)

            } else {
                // Strip Edit Logic
                val textMatch = stripText.trim() == (activeProject.stripText ?: "").trim()
                val colorMatch = frameColor.toArgb() == activeProject.frameColor

                // If Text and Color are same, equals no changes
                !(stickersMatch && textMatch && colorMatch)
            }
        }
    }
    LaunchedEffect(isUnsavedChanges) {
        onUnsavedChangesChanged(isUnsavedChanges)
    }

    // BUG FIX 2.1 PROJ2.0 : Back handler implementation
    BackHandler(enabled = true) {
        when {
            // 1. Close tray / panel
            activeTool != null -> {
                activeTool = null
            }
            // 2. If it's changed data, show confirm dialog
            isUnsavedChanges -> {
                showExitReminderDialog = true
            }
            // 3. If it's all secured, return to previous screen
            else -> {
                onBack()
            }
        }
    }

    var currentStickerColor by remember { mutableStateOf(Color.White) }
    var activeSlotIndex by remember { mutableIntStateOf(-1) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Register the permission launcher upper side Screen
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            // If is granted, execute to save the picture
            onExportStrip()
        } else {
            Toast.makeText(context, "Permission Denied! Can't save photo.", Toast.LENGTH_SHORT).show()
        }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && activeSlotIndex != -1) {
            coroutineScope.launch {
                val internalUri = copyUriToInternalStorage(context, uri)
                // Update list photo
                val newList = activeProject.photoUris.toMutableList()
                // Change empty slot to photo uri
                newList[activeSlotIndex] = internalUri
                // Update project state
                val updatedProject = activeProject.copy(photoUris = newList)
                onUpdateProject(updatedProject)
                // Reset Index to avoid wrong slot fill
                activeSlotIndex = -1
            }
        }
    }
    // Update the sticker function
    fun updateSticker(updatedItem: StickerItem) {
        activeStickers = activeStickers.map {
            if (it.id == updatedItem.id) updatedItem else it
        }
    }
    // Function for selected sticker
    fun selectSticker(id: Long) {
        activeStickers = activeStickers.map {
            it.copy(isSelected = it.id == id)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
    ) {
        // ========== HEADER (RETURN & SAVE) =========
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Back Button
            NeoIconButton(onClick = {
                if (isUnsavedChanges) {
                    showExitReminderDialog = true // Hold user and show the reminder dialog
                } else {
                    onBack() // Exit  if it's no changes or saved progress
                }
            }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface)
            }
            // Title Page
            Text(
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                maxLines = 1,
                text = headerTitle,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row (
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Save Project button icon
                NeoIconButton(onClick = {
                    val isBgMode = headerTitle.contains("Background")
                    // Isolated saving logic to prevent overwriting mode-specific properties while sharing stickers
                    val projectToSave = activeProject.copy(
                        id = activeProject.id,
                        photoUris = activeProject.photoUris,
                        stickers = activeStickers, // Always save shared stickers
                        frameColor = if (isBgMode) activeProject.frameColor else frameColor.toArgb(),
                        stripText = if (isBgMode) activeProject.stripText else stripText,
                        bgPattern = currentPattern.name,
                        bgColor = if (isBgMode) frameColor.toArgb() else activeProject.bgColor,
                        bgText = if (isBgMode) stripText else activeProject.bgText,
                    )
                    onUpdateProject(projectToSave)
                    Toast.makeText(context, "Progress Saved!!", Toast.LENGTH_SHORT).show()
                }) {
                    Icon(Icons.Default.Save,
                        contentDescription = "Save Project",
                        tint = MaterialTheme.colorScheme.onSurface)
                }
                // Download to Gallery button & the icon
                NeoIconButton(
                    containerColor = MaterialTheme.colorScheme.primary,
                    onClick = {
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
                            onExportStrip()
                        } else {
                            // If it's not, show the pop-up system
                            permissionLauncher.launch(permissionToRequest)
                        }
                    }) {
                    Icon(Icons.Default.Download, contentDescription = "Export to Gallery", tint = NeoInk)
                }
            }
        }
        // ========= MIDDLE (CANVAS SLOT) ==========
        Box(
           modifier = Modifier
               .fillMaxWidth()
               .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Box (
                // Main Canvas
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) { detectTapGestures { selectSticker(-1L) } },
                contentAlignment = Alignment.Center
            ) {
                // Call Photo strip and text function and insert parameter frameColor
                canvasContent(frameColor, stripText, currentPattern, activeStickers, ::updateSticker, ::selectSticker) { index ->
                    activeSlotIndex = index
                    launcher.launch("image/*")
                }
            }
            // == PANEL TOOL AREA ==
            if (activeTool != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .neoShadow(RoundedCornerShape(24.dp), MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(NeoBorderWidth, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val isBgMode = headerTitle.contains("Background")
                        when (activeTool) {
                            "COLOR" -> {
                                Text(
                                    if (isBgMode) "Pick Background Color" else "Pick Frame Color",
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 16.dp),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                ColorWheelPicker(
                                    modifier = Modifier
                                        .height(250.dp)
                                        .fillMaxWidth(),
                                    initialColor = frameColor,
                                    onColorSelected = { selectedColor ->
                                        frameColor = selectedColor
                                    }
                                )
                            }
                            "TEXT" -> {
                                Text(
                                    if (isBgMode) "Write Background Watermark" else "Write Strip Text",
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 16.dp),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                OutlinedTextField(
                                    value = stripText,
                                    onValueChange = { stripText = it }, // Update real-time
                                    label = { Text("Edit your text here...") },
                                    placeholder = { Text("Examples: MyStrip") },
                                    singleLine = false,
                                    maxLines = 5,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.outline,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                        cursorColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            "PATTERN" -> {
                                Text(
                                    "Choose Pattern Layout",
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 16.dp),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    BgPattern.entries.forEach { pattern ->
                                        val isSelected = currentPattern == pattern
                                        Box(
                                            modifier = Modifier
                                                .size(60.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (isSelected)
                                                        MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.surfaceVariant
                                                )
                                                .border(
                                                    if (isSelected) NeoBorderWidth else 1.dp,
                                                    MaterialTheme.colorScheme.outline,
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .clickable { currentPattern = pattern },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                pattern.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color =
                                                    if (isSelected) NeoInk
                                                    else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                            "SHAPE" -> {
                                Text(
                                    "Add Sticker Shape",
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 16.dp),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                ColorWheelPicker(
                                    modifier = Modifier
                                        .height(100.dp)
                                        .fillMaxWidth()
                                        .padding(bottom = 6.dp),
                                    initialColor = currentStickerColor,
                                    onColorSelected = { currentStickerColor = it }
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    // Activate stickers to the screen
                                    stickerMap.forEach { (name, icon) ->
                                        NeoIconButton(
                                            onClick = {
                                                val newSticker = StickerItem(
                                                    iconName = name,
                                                    colorArgb = currentStickerColor.toArgb(),
                                                    x = 0.3f,
                                                    y = 0.3f,
                                                    isSelected = true
                                                )
                                                // Auto select the new one and deselect others
                                                activeStickers = activeStickers.map { it.copy(isSelected = false) } + newSticker
                                            },
                                            size = 52.dp
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = name,
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        // ========== BOTTOM (EDIT OPTIONS) ===========
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            border = BorderStroke(NeoBorderWidth, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // FRAME COLOR EDIT BUTTON
                EditToolButton(
                    icon = Icons.Default.ColorLens,
                    label = "Color",
                    active = activeTool == "COLOR"
                ) {
                    activeTool = if (activeTool == "COLOR") null else "COLOR"
                }

                // ADD STICKER SHAPE EDIT BUTTON
                EditToolButton(
                    icon = Icons.Default.Star,
                    label = "Shape",
                    active = activeTool == "SHAPE"
                ) {
                    activeTool = if (activeTool == "SHAPE") null else "SHAPE"
                }

                // PATTERN EDIT BUTTON
                if (showPatternTool) {
                    EditToolButton(
                        icon = Icons.Default.Apps,
                        label = "Pattern",
                        active = activeTool == "PATTERN"
                    ) {
                        activeTool = if (activeTool == "PATTERN") null else "PATTERN"
                    }
                }

                // TEXT EDIT BUTTON
                if (!showPatternTool) {
                    EditToolButton(
                        icon = Icons.Default.TextFields,
                        label = "Text",
                        active = activeTool == "TEXT"
                    ) {
                        activeTool = if (activeTool == "TEXT") null else "TEXT"
                    }
                }
            }
        }
    }
    if (showExitReminderDialog) {
        NeoDialog(onDismissRequest = {showExitReminderDialog = false}) {
            Text(
                text = "Unsaved Progress!",
                fontFamily = RomanSerifApp,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "You've made changes to this strip. Are you sure want to leave without saving your progress?",
            )
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeoButton(
                    onClick = { showExitReminderDialog = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Text("Stay & Edit")
                }
                Spacer(modifier = Modifier.width(12.dp))
                NeoButton(
                    onClick = {
                        showExitReminderDialog = false
                        onBack()
                    },
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ) {
                    Text("Leave", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun EditToolButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val contentColor = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
    Column(
        modifier = Modifier
            .then(
                if (active) Modifier.neoSurface(shape, MaterialTheme.colorScheme.surface, shadow = false)
                else Modifier
            )
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = contentColor)
        Text(label, color = contentColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

data class StickerItem(
    val id: Long = System.currentTimeMillis() + (0..1000).random(),
    val iconName: String,
    val colorArgb : Int,
    val alpha : Float = 1f,
    var x : Float,
    var y : Float,
    val currentScale : Float = 1f,
    val currentRotation : Float = 0f,
    val width : Float = 100f,
    val height : Float = 100f,
    val isSelected : Boolean = false,
)

val stickerMap = listOf(
    "Love" to Icons.Default.Favorite,
    "Star" to Icons.Default.Star,
    "Square" to Icons.Default.Square,
    "Rectangle" to Icons.Default.Rectangle,
    "Moon" to Icons.Default.DarkMode
)

@Composable
fun TransformableSticker(
    item: StickerItem,
    canvasSize: Size = Size.Zero, // New parameter for percentage-based positioning
    onUpdate: (StickerItem) -> Unit,
    onSelect: () -> Unit
) {
    val currentItem by rememberUpdatedState(item)

    // Calculate pixel positions from percentages if canvasSize is provided
    val pxX = if (canvasSize.width > 0) currentItem.x * canvasSize.width else currentItem.x
    val pxY = if (canvasSize.height > 0) currentItem.y * canvasSize.height else currentItem.y

    Box(
        modifier = Modifier
            .offset { IntOffset(pxX.roundToInt(), pxY.roundToInt()) }
            // 1. Movement logic BEFORE graphicsLayer to fix inverted movement
            .pointerInput(currentItem.id) {
                detectDragGestures(
                    onDragStart = { onSelect() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        // Convert drag (pixels) back to percentages for storage
                        val newX = if (canvasSize.width > 0) currentItem.x + (dragAmount.x / canvasSize.width) else currentItem.x + dragAmount.x
                        val newY = if (canvasSize.height > 0) currentItem.y + (dragAmount.y / canvasSize.height) else currentItem.y + dragAmount.y

                        onUpdate(currentItem.copy(
                            x = newX,
                            y = newY
                        ))
                    }
                )
            }
            .graphicsLayer(
                scaleX = currentItem.currentScale,
                scaleY = currentItem.currentScale,
                rotationZ = currentItem.currentRotation
            )
            .pointerInput(currentItem.id) {
                detectTapGestures(onTap = { onSelect() })
            }
    ) {
        if (currentItem.isSelected) {
            Box(modifier = Modifier.matchParentSize().border(2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)))
        }

        Icon(
            imageVector = stickerMap.find{ it.first == currentItem.iconName }?.second ?: Icons.Default.Help,
            contentDescription = null,
            tint = Color(currentItem.colorArgb).copy(alpha = currentItem.alpha),
            modifier = Modifier.size(80.dp).padding(10.dp)
        )

        // 3. Handlers
        if (currentItem.isSelected) {
            // ROTATION HANDLE (Top End / Right)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 10.dp, y = (-10).dp)
                    .size(30.dp)
                    .background(MaterialTheme.colorScheme.surface, CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    .pointerInput(currentItem.id) {
                        val center = Offset(40.dp.toPx(), 40.dp.toPx())
                        // Handler Top-Left in sticker coordinates: (80dp + 10dp, 0dp - 10dp)
                        val handlerOffset = Offset(90.dp.toPx(), (-10).dp.toPx())

                        var initialAngle = 0f
                        var startRotation = 0f

                        detectDragGestures(
                            onDragStart = { offset ->
                                val touchInSticker = offset + handlerOffset
                                initialAngle = calculateAngle(center, touchInSticker)
                                startRotation = currentItem.currentRotation
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val touchInSticker = change.position + handlerOffset
                                val currentAngle = calculateAngle(center, touchInSticker)
                                val rotationDelta = currentAngle - initialAngle
                                onUpdate(currentItem.copy(currentRotation = startRotation + rotationDelta))
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurface)
            }

            // SCALE HANDLE (Bottom End / Right)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 10.dp, y = 10.dp)
                    .size(30.dp)
                    .background(MaterialTheme.colorScheme.surface, CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    .pointerInput(currentItem.id) {
                        val center = Offset(40.dp.toPx(), 40.dp.toPx())
                        // Handler Top-Left in sticker coordinates: (80dp + 10dp, 80dp + 10dp)
                        val handlerOffset = Offset(90.dp.toPx(), 90.dp.toPx())

                        var initialDist = 1f
                        var startScale = 1f

                        detectDragGestures(
                            onDragStart = { offset ->
                                val touchInSticker = offset + handlerOffset
                                initialDist = calculateDistance(center, touchInSticker)
                                startScale = currentItem.currentScale
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val touchInSticker = change.position + handlerOffset
                                val currentDist = calculateDistance(center, touchInSticker)
                                val scaleFactor = currentDist / initialDist
                                onUpdate(currentItem.copy(currentScale = (startScale * scaleFactor).coerceIn(0.5f, 5f)))
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

// Helper for counting scale and rotation based on the finger drag
// Count the angle between two point for rotate
fun calculateAngle(center: Offset, target: Offset): Float {
    val dx = target.x - center.x
    val dy = target.y - center.y
    return Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
}

// Count the angle between two point for scale
fun calculateDistance(center: Offset, target: Offset): Float {
    val dx = target.x - center.x
    val dy = target.y - center.y
    return kotlin.math.sqrt(dx * dx + dy * dy)
}
