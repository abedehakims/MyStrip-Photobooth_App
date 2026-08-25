package com.abdul.mystrip.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.abdul.mystrip.backend.StripProject
import java.sql.Date

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProjectCard(
    project: StripProject,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onExportClick: () -> Unit
) {
    // Make Card wrap, this bubble can detect long click for delete and click for edit
    Card(
        modifier = Modifier
            .padding(8.dp)
            .fillMaxWidth()
            .aspectRatio(0.7f)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .border(
                width = if (isSelected) 3.dp else 0.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = CardDefaults.shape
            ),
        colors = CardDefaults.cardColors(containerColor = Color.hsl(128f, 0.64f, 0.70f, 1f)),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        // Style for every project box
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Show the picture thumbnail
                if (project.photoUris.isNotEmpty()) {
                    AsyncImage(
                        model = project.photoUris[0],
                        contentDescription = "Cover",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                } else {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color.LightGray))
                }

                // Show the title, timestamp date and description
                Column(modifier = Modifier.padding(8.dp)) {
                    Text(text = project.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                    Text(text = Date(project.timestamp).toString(), fontSize = 10.sp, color = Color.Gray)
                    Text(text = project.description, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color.DarkGray)
                }
            }

            // Export button (hidden if the delete mode is active)
            if (!isSelectionMode) {
                IconButton(
                    onClick = onExportClick,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(32.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(Icons.Default.Upload, contentDescription = "Export", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }

            // Overlay check if the box card is selected
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
        }
    }
}