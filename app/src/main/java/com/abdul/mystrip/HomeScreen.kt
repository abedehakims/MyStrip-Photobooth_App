package com.abdul.mystrip

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.abdul.mystrip.backend.StripProject
import com.abdul.mystrip.ui.AddProjectDialog
import com.abdul.mystrip.ui.ProjectCard
import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonPrimitive
import com.google.gson.JsonSerializationContext
import com.google.gson.JsonSerializer
import java.lang.reflect.Type
import java.sql.Date
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.core.net.toUri
import com.abdul.mystrip.ui.theme.GoldenSlayerTitle
import com.abdul.mystrip.ui.theme.RomanSerifApp
import com.abdul.mystrip.ui.theme.NeoButton
import com.abdul.mystrip.ui.theme.NeoIconButton
import com.abdul.mystrip.ui.theme.neoSurface
import com.google.gson.GsonBuilder

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    projects: List<StripProject>,
    onAddNewProject: (String, String, String) -> Unit,
    onImportProject: (StripProject) -> Unit,
    onOpenProject: (StripProject) -> Unit,
    onDeleteProjects: (List<StripProject>) -> Unit,
    onNavigate: (String) -> Unit
) {
    // State for Gson helper
    val customGson = GsonBuilder()
        .registerTypeAdapter(Uri::class.java, object : JsonSerializer<Uri>, JsonDeserializer<Uri> {
            override fun serialize(
                src: Uri,
                typeOfSrc: Type,
                context: JsonSerializationContext
            ): JsonElement {
                return JsonPrimitive(src.toString())
            }
            override fun deserialize(
                json: JsonElement,
                typeOfT: Type,
                context: JsonDeserializationContext
            ): Uri {
                return json.asString.toUri()
            }
        })
        .create()
    // State for multi-select mode
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedProjects by remember { mutableStateOf(setOf<StripProject>()) }
    // State for text in Search Bar
    var searchQuery by remember { mutableStateOf("") }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val filteredProjects = projects.filter { project ->
        val dateString = dateFormat.format(Date(project.timestamp))
        // Check the Title or the date string
        project.title.contains(searchQuery, ignoreCase = true) ||
                dateString.contains(searchQuery, ignoreCase = true)
    }
    // State for dialog control
    var showAddDialog by remember { mutableStateOf(false) }
    // State for Export
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    // State for remembering which project is wanted to export
    var projectToExport by remember { mutableStateOf<StripProject?>(null) }

    // Launcher to select file at Import
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { safeUri ->
            coroutineScope.launch {
                try {
                    // insert the input system of the content
                    context.contentResolver.openInputStream(safeUri)?.use { inputStream ->
                        // Import the JSON converter and gson function
                        val jsonString = inputStream.bufferedReader().readText()

                        // Return to JSON to StripProject Object with try-catch method
                        val importedProject = customGson.fromJson(jsonString, StripProject::class.java)

                        // Make the ID with ID 0
                        val newProject = importedProject.copy(id = 0)

                        // Use the callback to notify MainActivity about the imported project
                        onImportProject(newProject)

                        Toast.makeText(context, "Project Imported Successfully", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    Toast.makeText(context, "Failed to Import Project / Invalid Form", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Launcher to pop-up "Save-As" at Export
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        uri?.let { safeUri ->
            projectToExport?.let {project ->
                coroutineScope.launch {
                    try {
                        // Use GSON Google to export all project to .pbstrip
                        context.contentResolver.openOutputStream(safeUri)?.use { outputStream ->
                            val jsonString = customGson.toJson(project)
                            outputStream.write(jsonString.toByteArray())
                        }
                        Toast.makeText(context, "Project Exported Successfully", Toast.LENGTH_SHORT).show()
                    } catch (e : Exception) {
                        Toast.makeText(context, "Export failed / Invalid Form", Toast.LENGTH_SHORT).show()
                    }
                    projectToExport = null // Reset the state
                }
            }
        }
    }
    // Main column for wrap all appearing item in home screen
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (isSelectionMode) {
            // UI when the multi-select mode is active
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
                    .neoSurface(RoundedCornerShape(12.dp), MaterialTheme.colorScheme.errorContainer)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NeoIconButton(onClick = {
                        isSelectionMode = false
                        selectedProjects = emptySet()
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel", tint = MaterialTheme.colorScheme.onErrorContainer)
                    }
                    Text("${selectedProjects.size} Selected", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                }

                // Trash Icon
                NeoIconButton(onClick = {
                    onDeleteProjects(selectedProjects.toList())
                    isSelectionMode = false
                    selectedProjects = emptySet()
                }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
            }
        } else {
            // Name Application Title
            Text(
                text = "MyStrip",
                fontSize = 40.sp,
                fontFamily = GoldenSlayerTitle,
                modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 4.dp)
            )
            // 1. Header (Store, Search Bar, Filter)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Store Button (Left)
                NeoIconButton(onClick = { onNavigate("coming_soon") }) {
                    Icon(Icons.Default.Storefront, contentDescription = "Store", tint = MaterialTheme.colorScheme.onSurface)
                }

                // Search Bar (Middle)
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .height(55.dp)
                        .neoSurface(RoundedCornerShape(25.dp)),
                    placeholder = { Text("Search Project...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Icon") },
                    shape = RoundedCornerShape(25.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    singleLine = true
                )
                // Filter Adder Button (Left)
                NeoIconButton(onClick = { onNavigate("coming_soon") }) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = "Filter Adder", tint = MaterialTheme.colorScheme.onSurface)
                }
            }
            // 2. ACTION BUTTONS (Add, Import & Export Project)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NeoButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add")
                    Spacer(Modifier.width(4.dp))
                    Text("Add New Project", fontFamily = RomanSerifApp, fontWeight = FontWeight.Bold)
                }

                NeoButton(
                    onClick = { importLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = "Import File")
                    Spacer(Modifier.width(4.dp))
                    Text("Import Project", fontFamily = RomanSerifApp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (showAddDialog) { // THIS IS FOR CLICKED DIALOG ADD IMPORT
            AddProjectDialog(
                onDismiss = { showAddDialog = false },
                onConfirm = { title, type, layout ->
                    // Hide Pop-Up, and then send to filled data to MainActivity
                    showAddDialog = false
                    onAddNewProject(title, type, layout)
                }
            )
        }
        // Section Title And Card
        Text(
            text = "My Projects",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        // Show the filtering result of the search bar
        if (filteredProjects.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                if (searchQuery.isNotEmpty()) {
                    Text("No projects found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(" No projects yet, create a new one!\n\n(Press Camera or Add New Project) ", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            // If there exist, make a grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 80.dp) // Avoid bottom nav
            ) {
                // Use items() function for each project
                items(filteredProjects) { project ->
                    val isSelected = selectedProjects.contains(project)
                    ProjectCard(
                        project = project,
                        isSelected = isSelected,
                        isSelectionMode = isSelectionMode,
                        onClick = {
                            if (isSelectionMode) {
                                if (isSelected) selectedProjects -= project else selectedProjects += project
                                if (selectedProjects.isEmpty()) isSelectionMode = false
                            } else {
                                // Open the project
                                onOpenProject(project)
                            }
                        },
                        onLongClick = {
                            // Long Click to enter multi-select mode
                            if (!isSelectionMode) {
                                isSelectionMode = true
                            }
                        },
                        onExportClick = {
                            // Export the project
                            projectToExport = project
                            val safeName = project.title.replace(" ", "_")
                            exportLauncher.launch("${safeName}.pbstrip")
                        }
                    )
                }
            }
        }
    }
}
