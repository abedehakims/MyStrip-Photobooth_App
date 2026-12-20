package com.abdul.mystrip.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdul.mystrip.ui.theme.NeoBorderWidth
import com.abdul.mystrip.ui.theme.NeoButton
import com.abdul.mystrip.ui.theme.NeoDialog

@OptIn(ExperimentalMaterial3Api::class) // Added to keep FilterChip not crash
@Composable
fun AddProjectDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, type: String, layout: String) -> Unit
) {
    // variable for remembering input user like title and selection type project
    var title by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("STRIP") } // Default Choice
    var selectedLayout by remember { mutableStateOf("4x1") }

    NeoDialog(onDismissRequest = onDismiss) {
        Text("New Project", fontWeight = FontWeight.Bold, fontSize = 22.sp)
        Spacer(modifier = Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Title Input
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title of the Project") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.outline,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedLabelColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedLabelColor = MaterialTheme.colorScheme.onSurface,
                    cursorColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // spacer and padding for text space
            Text("Select Type Of Canvas: ", fontSize = 12.sp, fontWeight = FontWeight.Bold)

            // Selection project type (Strip Or Background)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Detection project for STRIP or BACKGROUND
                NeoFilterChip(
                    selected = selectedType == "STRIP",
                    onClick = { selectedType = "STRIP" },
                    label = "Strip Edit"
                )
                NeoFilterChip(
                    selected = selectedType == "BACKGROUND",
                    onClick = { selectedType = "BACKGROUND" },
                    label = "Background Edit"
                )
            }
            Text("Select Layout Type ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf("1x1", "3x1", "4x1").forEach { layout ->
                    NeoFilterChip(
                        selected = selectedLayout == layout,
                        onClick = { selectedLayout = layout },
                        label = layout
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            NeoButton(
                onClick = onDismiss,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Text("Cancel")
            }
            Spacer(modifier = Modifier.width(12.dp))
            NeoButton(
                // Confirm button, next button can only click while the title is not empty
                onClick = { onConfirm(title, selectedType, selectedLayout) },
                enabled = title.isNotBlank()
            ) {
                Text("Create & EDIT!", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NeoFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontWeight = FontWeight.Bold) },
        shape = RoundedCornerShape(12.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outline,
            selectedBorderColor = MaterialTheme.colorScheme.outline,
            borderWidth = NeoBorderWidth,
            selectedBorderWidth = NeoBorderWidth
        )
    )
}
