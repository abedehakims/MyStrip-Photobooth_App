package com.abdul.mystrip

import android.os.Bundle
import android.net.Uri
import androidx.activity.viewModels
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.Paint
import android.graphics.BlurMaskFilter
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.abdul.mystrip.ui.theme.MyStripTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.abdul.mystrip.api.StripViewModel
import com.abdul.mystrip.backend.AppDatabase
import com.abdul.mystrip.backend.StripProject
import com.abdul.mystrip.backend.StripProjectRepository
import com.abdul.mystrip.extension.ComingSoonScreen
import com.abdul.mystrip.ui.SettingsScreen
import kotlinx.coroutines.launch
import java.io.File
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.abdul.mystrip.extension.PrefsManager
import com.abdul.mystrip.ui.theme.RomanSerifApp
import com.abdul.mystrip.ui.theme.NeoBorderWidth
import com.abdul.mystrip.ui.theme.NeoButton
import com.abdul.mystrip.ui.theme.NeoDialog
import com.abdul.mystrip.ui.theme.neoShadow
import androidx.compose.foundation.border
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Define route and Icon
sealed class BottomNavItem(val route : String, val icon : ImageVector, val label : String) {
    object Home : BottomNavItem("home", Icons.Default.Home, "Home")
    object StripEdit : BottomNavItem("strip_edit", Icons.Default.ViewCarousel, "Strip Edit")
    object Camera : BottomNavItem("camera", Icons.Default.CameraAlt, "Camera")
    object BackgroundEdit : BottomNavItem("bg_edit", Icons.Default.FormatColorFill, "BG Edit")
    object Profile : BottomNavItem("profile", Icons.Default.Settings, "Settings")
}

class MainActivity : ComponentActivity() {
    private val database by lazy { AppDatabase.getDatabase(this) }
    private val repository by lazy { StripProjectRepository(database.stripProjectDao()) }
    private val viewModel: StripViewModel by viewModels {
        StripViewModel.StripViewModelFactory(repository)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        // Initiate the splash screen
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyStripTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen(viewModel = viewModel)
                }
            }
        }
    }
}

// Utility to copy URI to internal storage for persistence
suspend fun copyUriToInternalStorage(context: Context, uri: Uri): Uri {
    return withContext(Dispatchers.IO) {
        try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return@withContext uri
            val fileName = "upload_${System.currentTimeMillis()}.jpg"
            val folder = File(context.filesDir, "uploaded_photos")
            if (!folder.exists()) folder.mkdirs()
            
            val file = File(folder, fileName)
            file.outputStream().use { outputStream ->
                inputStream.copyTo(outputStream)
            }
            file.toUri()
        } catch (e: Exception) {
            e.printStackTrace()
            uri
        }
    }
}

@Composable
fun MainScreen(viewModel: StripViewModel) {
    var renderQuality by remember { mutableStateOf("Normal") }
    val context = LocalContext.current
    val prefsManager = remember { PrefsManager(context) }
    var currentQuality by remember { mutableStateOf(prefsManager.getSavedQuality()) }
    var currentRoute by rememberSaveable { mutableStateOf(BottomNavItem.Home.route) }
    var photosForPreEdit by remember { mutableStateOf<List<Uri>?>(null) }
    val projectList by viewModel.allProjects.collectAsState(initial = emptyList())
    val coroutineScope = rememberCoroutineScope()
    var globalHasUnsavedChanges by remember { mutableStateOf(false) }
    var pendingNavigationRoute by remember { mutableStateOf<String?>(null) }
    var showGlobalExitDialog by remember { mutableStateOf(false) }

    fun performNavigation(targetRoute: String) {
        if (globalHasUnsavedChanges && targetRoute != currentRoute) {
            pendingNavigationRoute = targetRoute
            showGlobalExitDialog = true
        } else {
            currentRoute = targetRoute
            if (targetRoute == BottomNavItem.Home.route) {
                globalHasUnsavedChanges = false
            }
        }
    }

    // BUG FIX 2 PROJ2.0 : Global BackHandler for controlling phone navigation while isn't at home page
    BackHandler(enabled = currentRoute != BottomNavItem.Home.route && !globalHasUnsavedChanges) {
        if (currentRoute == BottomNavItem.Camera.route || currentRoute == "pre-edit") {
            performNavigation(BottomNavItem.Home.route)
        } else {
            viewModel.setEditingProject(null)
            performNavigation(BottomNavItem.Home.route)
        }
    }
    
    // Sync viewModel.selectedProjectToEdit with latest DB data to avoid ID mismatch/duplication
    LaunchedEffect(projectList) {
        viewModel.selectedProjectToEdit?.let { current ->
            projectList.find { it.timestamp == current.timestamp }?.let {
                viewModel.setEditingProject(it)
            }
        }
    }

    val items = listOf(
        BottomNavItem.Home,
        BottomNavItem.StripEdit,
        BottomNavItem.BackgroundEdit,
        BottomNavItem.Profile
    )

    val showMainBottomNav = currentRoute == BottomNavItem.Home.route
    Scaffold(
        floatingActionButton = {
            if (showMainBottomNav) {
                if (currentRoute != BottomNavItem.Camera.route && currentRoute != "pre-edit") {
                    FloatingActionButton(
                        onClick = { performNavigation(BottomNavItem.Camera.route) },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                        modifier = Modifier
                            .size(70.dp)
                            .neoShadow(CircleShape, MaterialTheme.colorScheme.outline)
                            .border(NeoBorderWidth, MaterialTheme.colorScheme.outline, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Camera",
                            modifier = Modifier.size(35.dp)
                        )
                    }
                }
            }
        },
        floatingActionButtonPosition = FabPosition.Center,

        bottomBar = {
            if (currentRoute != BottomNavItem.Camera.route && currentRoute != "pre-edit") {
                Column {
                    HorizontalDivider(thickness = NeoBorderWidth, color = MaterialTheme.colorScheme.outline)
                    BottomAppBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars).height(80.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                    ) {
                        items.forEachIndexed { index, item ->
                            if (index == 2) {
                                Spacer (Modifier.weight(1f))
                            }

                            NavigationBarItem(
                                icon = { Icon(item.icon, contentDescription = item.label)},
                                label = { Text(item.label, fontWeight = FontWeight.Bold) },
                                selected = currentRoute == item.route,
                                onClick = { performNavigation(item.route) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onSurface,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = MaterialTheme.colorScheme.surface,
                                    unselectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                    unselectedTextColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                when (currentRoute) {
                    BottomNavItem.Home.route -> HomeScreen(
                        projects = projectList,
                        onAddNewProject = { title, type, layout ->
                            val slotCount = when(layout) {
                                "1x1" -> 1
                                "4x1" -> 4
                                else -> 3
                            }

                            val placeholders = List(slotCount) { "".toUri() }

                            val newProject = StripProject(
                                title = title,
                                projectType = type,
                                layoutType = layout,
                                timestamp = System.currentTimeMillis(),
                                photoUris = placeholders,
                                frameColor = android.graphics.Color.WHITE
                            )
                            viewModel.insert(newProject)
                            viewModel.setEditingProject(newProject)
                            val target = if (type == "STRIP") {
                                BottomNavItem.StripEdit.route
                            } else {
                                BottomNavItem.BackgroundEdit.route
                            }
                            performNavigation(target)
                        },
                        onImportProject = { importedProject ->
                            viewModel.insert(importedProject)
                        },
                        onNavigate = {route -> performNavigation(route)},
                        onOpenProject = { project ->
                            viewModel.setEditingProject(project)
                            val target = if (project.projectType == "STRIP") {
                                BottomNavItem.StripEdit.route
                            } else {
                                BottomNavItem.BackgroundEdit.route
                            }
                            performNavigation(target)
                        },
                        onDeleteProjects = { projectsToDelete ->
                            projectsToDelete.forEach { project ->
                                viewModel.delete(project)
                            }
                        }
                    )
                    BottomNavItem.StripEdit.route -> {
                        val editStripGraphicsLayer = rememberGraphicsLayer()
                        val project = viewModel.selectedProjectToEdit

                        if (project == null) {
                            LaunchedEffect(Unit) {
                                Toast.makeText(context, "Choose your project first", Toast.LENGTH_SHORT).show()
                                performNavigation(BottomNavItem.Home.route)
                            }
                        } else {
                            val savedColor = Color(project.frameColor)
                            val savedText = project.stripText

                            EditableCanvasScreen(
                                onUnsavedChangesChanged = { hasChanges ->
                                    // Update global state
                                    globalHasUnsavedChanges = hasChanges
                                },
                                headerTitle = "Strip Edit",
                                activeProject = project,
                                initialColor = savedColor,
                                initialText = savedText,
                                onUpdateProject = { updatedProject ->
                                    viewModel.setEditingProject(updatedProject)
                                    // Fix 1 & 2: Use update if ID exists to avoid duplication
                                    if (updatedProject.id != 0) {
                                        viewModel.update(updatedProject)
                                    } else {
                                        viewModel.insert(updatedProject)
                                    }
                                },
                                onBack = {
                                    viewModel.setEditingProject(null)
                                    performNavigation(BottomNavItem.Home.route)
                                },
                                onExportStrip = {
                                    coroutineScope.launch {
                                        try {
                                            val bitmap = editStripGraphicsLayer.toImageBitmap().asAndroidBitmap()
                                            saveBitmapToGallery(context, bitmap, renderQuality)
                                            Toast.makeText(context, "Strip Saved!", Toast.LENGTH_LONG).show()
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                            Toast.makeText(context, "Failed to save strip", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }, // Ikutin di mystrip MVP
                                canvasContent = { pickerColor, typedText, _ , activeStickers, onUpdate, onSelect, onSlotClick ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight(0.90f)
                                            .aspectRatio(6f / 12f, matchHeightConstraintsFirst = true)
                                            .clipToBounds()
                                            .recordForExport(editStripGraphicsLayer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val photosToEdit = project.photoUris
                                        val isDoubleStrip = (photosToEdit.size == 3 || photosToEdit.size == 4)
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val stripLayer1 = rememberGraphicsLayer()
                                            Photostrip(
                                                photos = project.photoUris,
                                                graphicsLayer = stripLayer1,
                                                frameColor = pickerColor,
                                                stripText = typedText,
                                                isBackgroundMode = false,
                                                onPhotoClick = {index -> onSlotClick(index)}
                                            )
                                            if (isDoubleStrip) {
                                                val stripLayer2 = rememberGraphicsLayer()
                                                Photostrip(
                                                    photos = photosToEdit,
                                                    graphicsLayer = stripLayer2,
                                                    frameColor = pickerColor,
                                                    stripText = typedText,
                                                    isBackgroundMode = false,
                                                    onPhotoClick = {index -> onSlotClick(index)}
                                                )
                                            }
                                        }
                                        // Sticker layer
                                        var canvasSize by remember { mutableStateOf(Size.Zero) }
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .clipToBounds()
                                                .onGloballyPositioned { canvasSize = it.size.toSize() }
                                        ) {
                                            activeStickers.forEach { stickerItem ->
                                                TransformableSticker(
                                                    item = stickerItem,
                                                    canvasSize = canvasSize,
                                                    onUpdate = onUpdate,
                                                    onSelect = { onSelect(stickerItem.id) }
                                                )
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                    BottomNavItem.BackgroundEdit.route -> {
                        val project = viewModel.selectedProjectToEdit

                        if (project == null) {
                            LaunchedEffect(Unit) {
                                Toast.makeText(context, "Choose / Make your project first", Toast.LENGTH_SHORT).show()
                                performNavigation(BottomNavItem.Home.route)
                            }
                        } else {
                            val savedFrameColor = Color(project.frameColor)
                            val savedText = project.stripText
                            val savedPatternStr = project.bgPattern ?: "SOLID"
                            val savedPattern = try { BgPattern.valueOf(savedPatternStr) } catch (e : Exception) { BgPattern.SOLID }
                            val savedBgColor = Color(project.bgColor)
                            val savedBgText = project.bgText

                            val bgGraphicsLayer = rememberGraphicsLayer()
                            
                            EditableCanvasScreen(
                                onUnsavedChangesChanged = { hasChanges ->
                                    globalHasUnsavedChanges = hasChanges
                                },
                                headerTitle = "Background Edit",
                                activeProject = project,
                                initialColor = savedBgColor,
                                initialText = savedBgText,
                                initialPattern = savedPattern,
                                onUpdateProject = { updatedProject ->
                                    viewModel.setEditingProject(updatedProject)
                                    if (updatedProject.id != 0) {
                                        viewModel.update(updatedProject)
                                    } else {
                                        viewModel.insert(updatedProject)
                                    }
                                },
                                showPatternTool = true,
                                onBack = {performNavigation(BottomNavItem.StripEdit.route)},
                                onExportStrip = {
                                    coroutineScope.launch {
                                        try {
                                            val bitmap = bgGraphicsLayer.toImageBitmap().asAndroidBitmap()
                                            saveBitmapToGallery(context, bitmap, renderQuality)
                                            Toast.makeText(context, "Background Saved!", Toast.LENGTH_LONG).show()
                                        } catch (e : Exception) {
                                            Toast.makeText(context, "Failed to export", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                canvasContent = { pickerBgColor, typedText, selectedPattern, activeStickers, onUpdate, onSelect, onSlotClick ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight(0.85f)
                                            .aspectRatio(9f / 16f)
                                            .recordForExport(bgGraphicsLayer)
                                            .clipToBounds()
                                            .drawBehind {
                                                drawRect(color = pickerBgColor)
                                                val isLightBg = pickerBgColor.luminance() > 0.5f
                                                val patternColor = if (isLightBg) Color.Black.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.15f)
                                                when (selectedPattern) {
                                                    BgPattern.SOLID -> {}
                                                    BgPattern.DOTS -> {
                                                        val spacing = 29.7.dp.toPx()
                                                        val radius = 7.dp.toPx()
                                                        var y = 0f
                                                        while (y < size.height) {
                                                            var x = 0f
                                                            while (x < size.width) {
                                                                drawCircle(color = patternColor, radius = radius, center = androidx.compose.ui.geometry.Offset(x, y))
                                                                x += spacing
                                                            }
                                                            y += spacing
                                                        }
                                                    }
                                                    BgPattern.STRIPES -> {
                                                        val spacing = 50.dp.toPx()
                                                        val strokeW = 10.dp.toPx()
                                                        var i = -size.height
                                                        while (i < size.width + size.height) {
                                                            drawLine(
                                                                color = patternColor,
                                                                start = androidx.compose.ui.geometry.Offset(i, 0f),
                                                                end = androidx.compose.ui.geometry.Offset(i - size.height, size.height),
                                                                strokeWidth = strokeW
                                                            )
                                                            i += spacing
                                                        }
                                                    }
                                                    BgPattern.CHECKER -> {
                                                        val squareSize = 40.dp.toPx()
                                                        var y = 0f
                                                        var isOffsetRow = false
                                                        while (y < size.height) {
                                                            var x = if (isOffsetRow) squareSize else 0f
                                                            while (x < size.width) {
                                                                drawRect(
                                                                    color = patternColor,
                                                                    topLeft = androidx.compose.ui.geometry.Offset(x, y),
                                                                    size = androidx.compose.ui.geometry.Size(squareSize, squareSize)
                                                                )
                                                                x += squareSize * 2
                                                            }
                                                            y += squareSize
                                                            isOffsetRow = !isOffsetRow
                                                        }
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val photosToEdit = project.photoUris
                                        val isDoubleStripProject = (photosToEdit.size == 3 || photosToEdit.size == 4)
                                        if (isDoubleStripProject) {
                                            val dummyLayerLeft = rememberGraphicsLayer()
                                            Photostrip(
                                                photos = photosToEdit,
                                                graphicsLayer = dummyLayerLeft,
                                                frameColor = savedFrameColor,
                                                stripText = savedText,
                                                onPhotoClick = {index -> onSlotClick(index)},
                                                isBackgroundMode = true,
                                                modifier = Modifier
                                                    .wrapContentSize(unbounded = true)
                                                    .graphicsLayer{
                                                        translationX = -47.dp.toPx()
                                                        translationY = -10.dp.toPx()
                                                        rotationZ = -4f
                                                    }
                                                    .drawBehind {
                                                        // Fix 3: Shadow for strips in BG Edit
                                                        drawIntoCanvas { canvas ->
                                                            val paint = Paint()
                                                            val frameworkPaint = paint.asFrameworkPaint()
                                                            frameworkPaint.color =  android.graphics.Color.argb(60, 0, 0, 0)
                                                            frameworkPaint.maskFilter = BlurMaskFilter(20f, BlurMaskFilter.Blur.NORMAL)
                                                            canvas.translate(10f, 15f)
                                                            canvas.drawRect(0f, 0f, size.width, size.height, paint)
                                                        }
                                                    }
                                            )
                                            val dummyLayerRight = rememberGraphicsLayer()
                                            Photostrip(
                                                photos = photosToEdit,
                                                graphicsLayer = dummyLayerRight,
                                                frameColor = savedFrameColor,
                                                stripText = savedText,
                                                onPhotoClick = {index -> onSlotClick(index)},
                                                isBackgroundMode = true,
                                                modifier = Modifier
                                                    .wrapContentSize(unbounded = true)
                                                    .graphicsLayer{
                                                        translationX = 47.dp.toPx()
                                                        translationY = 10.dp.toPx()
                                                        rotationZ = 6f
                                                    }
                                                    .drawBehind {
                                                        drawIntoCanvas { canvas ->
                                                            val paint = Paint()
                                                            val frameworkPaint = paint.asFrameworkPaint()
                                                            frameworkPaint.color =  android.graphics.Color.argb(90, 0, 0, 0)
                                                            frameworkPaint.maskFilter = BlurMaskFilter(35f, BlurMaskFilter.Blur.NORMAL)
                                                            canvas.translate(15f, 25f)
                                                            canvas.drawRect(0f, 0f, size.width, size.height, paint)
                                                        }
                                                    }
                                            )
                                        } else {
                                            val dummyLayerSingle = rememberGraphicsLayer()
                                            Photostrip(
                                                photos = photosToEdit,
                                                graphicsLayer = dummyLayerSingle,
                                                frameColor = savedFrameColor,
                                                stripText = savedText,
                                                onPhotoClick = {index -> onSlotClick(index)},
                                                isBackgroundMode = true,
                                                modifier = Modifier
                                                    .wrapContentSize(unbounded = true)
                                                    .graphicsLayer{
                                                        rotationZ = 3f
                                                    }
                                                    .drawBehind {
                                                        drawIntoCanvas { canvas ->
                                                            val paint = Paint()
                                                            val frameworkPaint = paint.asFrameworkPaint()
                                                            frameworkPaint.color =  android.graphics.Color.argb(80, 0, 0, 0)
                                                            frameworkPaint.setShadowLayer(25f, 5f, 10f, android.graphics.Color.argb(100, 0, 0, 0))
                                                            canvas.drawRect(0f, 0f, size.width, size.height, paint)
                                                        }
                                                    }
                                            )
                                        }
                                        var canvasSize by remember { mutableStateOf(Size.Zero) }
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .clipToBounds()
                                                .onGloballyPositioned { canvasSize = it.size.toSize() }
                                        ) {
                                            activeStickers.forEach { stickerItem ->
                                                TransformableSticker(
                                                    item = stickerItem,
                                                    canvasSize = canvasSize,
                                                    onUpdate = onUpdate,
                                                    onSelect = { onSelect(stickerItem.id) }
                                                )
                                            }
                                        }
                                        // Watermark Preview - use typedText instead of project.bgText
                                        // === XXX REMOVED FEATURE XXX ===
//                                        if (typedText.isNotBlank()) {
//                                            Text(
//                                                text = typedText,
//                                                color = Color.Black,
//                                                fontSize = 8.sp,
//                                                fontWeight = FontWeight.Bold,
//                                                modifier = Modifier
//                                                    .align(Alignment.BottomEnd)
//                                                    .padding(bottom = 14.dp, end = 14.dp)
//                                                    .background(
//                                                        color = Color.LightGray.copy(alpha = 0.6f),
//                                                        shape = RoundedCornerShape(8.dp)
//                                                    )
//                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
//                                            )
//                                        }
                                    }
                                }
                            )
                        }
                    }
                    BottomNavItem.Profile.route -> SettingsScreen(
                        currentQuality = currentQuality,
                        onQualityChange = { newQuality ->
                            currentQuality = newQuality
                            prefsManager.setSavedQuality(newQuality)
                                          },
                        onBack = { performNavigation(BottomNavItem.Home.route) }
                    )
                    // Camera
                    BottomNavItem.Camera.route -> CameraScreen(
                        // Action when the cross (x) button clicked
                        onCloseCamera = { performNavigation(BottomNavItem.Home.route) },
                        // Action while auto transition triggered
                        onTransitionToPreEdit = { photos ->
                            photosForPreEdit = photos
                            performNavigation("pre-edit")
                        }
                    )
                    "coming_soon" -> ComingSoonScreen(
                        onBack = { performNavigation(BottomNavItem.Home.route) }
                    )

                    "pre-edit" -> {
                        val photos = photosForPreEdit
                        if (!photos.isNullOrEmpty()) {
                            PreEditScreen(
                                photos = photos,
                                renderQuality = renderQuality,
                                onBackToHome = {
                                    photosForPreEdit = null
                                    performNavigation(BottomNavItem.Home.route)
                                },
                                onSaveProjectOnly = { newProject ->
                                    viewModel.insert(newProject)
                                    photosForPreEdit = null
                                    performNavigation(BottomNavItem.Home.route)
                                },
                                onNavigateToStripEdit = { newProject ->
                                    viewModel.insert(newProject)
                                    viewModel.setEditingProject(newProject)
                                    photosForPreEdit = null

                                    // Move to Strip Edit
                                    performNavigation(BottomNavItem.StripEdit.route)
                                }
                            )
                        } else {
                            LaunchedEffect(Unit) {
                                performNavigation(BottomNavItem.Home.route)
                            }
                        }
                    }
                }
            }
    }
    if (showGlobalExitDialog) {
        NeoDialog(onDismissRequest = {showGlobalExitDialog = false}) {
            Text(
                text = "Unsaved Progress!",
                fontFamily = RomanSerifApp,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "You've made changes in edit page. Leaving this page will discard your unsaved progress.",
            )
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeoButton(
                    onClick = { showGlobalExitDialog = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Text("Stay & Edit")
                }
                Spacer(modifier = Modifier.width(12.dp))
                NeoButton(
                    onClick = {
                        showGlobalExitDialog = false
                        globalHasUnsavedChanges = false
                        // Execute page routing
                        pendingNavigationRoute?.let { route ->
                            currentRoute = route
                        }
                        pendingNavigationRoute = null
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