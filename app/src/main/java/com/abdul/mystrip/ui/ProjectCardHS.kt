package com.abdul.mystrip.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.abdul.mystrip.backend.StripProject
import com.abdul.mystrip.ui.theme.NeoBorderWidth
import com.abdul.mystrip.ui.theme.NeoDarkGreen
import com.abdul.mystrip.ui.theme.NeoIconButton
import com.abdul.mystrip.ui.theme.NeoInk
import com.abdul.mystrip.ui.theme.NeoLime
import com.abdul.mystrip.ui.theme.NeoNightSand
import com.abdul.mystrip.ui.theme.NeoYellow
import com.abdul.mystrip.ui.theme.neoSurface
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
    val shape = RoundedCornerShape(16.dp)
    // Make Card wrap, this bubble can detect long click for delete and click for edit
    Box(
        modifier = Modifier
            .padding(8.dp)
            .fillMaxWidth()
            .aspectRatio(0.7f)
            .neoSurface(
                shape = shape,
                color = if (isSelected) NeoYellow else NeoDarkGreen
            )
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        // Style for every project box
        Column(modifier = Modifier.fillMaxSize()) {
            // Show the picture thumbnail, separated from the text by the neo border
            if (project.photoUris.isNotEmpty()) {
                AsyncImage(
                    model = project.photoUris[0],
                    contentDescription = "Cover",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else {
                Box(modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(NeoBorderWidth)
                    .background(MaterialTheme.colorScheme.outline)
            )

            // Show the title, timestamp date and description
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = project.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) NeoInk else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = Date(project.timestamp).toString(),
                    fontSize = 10.sp,
                    color = if (isSelected) NeoInk else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Export button (hidden if the delete mode is active)
        if (!isSelectionMode) {
            NeoIconButton(
                onClick = onExportClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
                containerColor = MaterialTheme.colorScheme.tertiary,
                size = 34.dp
            ) {
                Icon(Icons.Default.Upload, contentDescription = "Export", tint = MaterialTheme.colorScheme.onTertiary, modifier = Modifier.size(16.dp))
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
