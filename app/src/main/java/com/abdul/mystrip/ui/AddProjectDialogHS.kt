package com.abdul.mystrip.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class) // Added to keep FilterChip not crash
@Composable
fun AddProjectDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, description: String, type: String, layout: String) -> Unit
) {
    // variable for remembering input user like title, description and selection type project
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("STRIP") } // Default Choice
    var selectedLayout by remember { mutableStateOf("4x1") }

    AlertDialog(
        // Make alert dialog in pre-edit screen if user choose add project
        onDismissRequest = onDismiss,
        title = { Text("New Project", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Title Input
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title of the Project") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                // Description Input
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label =  { Text("Simple Description") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                // spacer and padding for text space
                Spacer(modifier = Modifier.height(2.dp))
                Text("Select Type Of Canvas: ", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)

                // Selection project type (Strip Or Background)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Detection project for STRIP or BACKGROUND
                    FilterChip(
                        selected = selectedType == "STRIP",
                        onClick = { selectedType = "STRIP" },
                        label = { Text("Strip Edit") },
                        colors = FilterChipDefaults.filterChipColors(
                            // Unselected colors
                            containerColor = Color.Transparent,
                            labelColor = Color.Black,
                            // Selected colors
                            selectedContainerColor = Color.hsl(128f, 0.64f, 0.70f, 1f),
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = selectedType == "BACKGROUND",
                        onClick = { selectedType = "BACKGROUND" },
                        label = { Text("Background Edit") },
                        colors = FilterChipDefaults.filterChipColors(
                            // Unselected colors
                            containerColor = Color.Transparent,
                            labelColor = Color.Black,
                            // Selected colors
                            selectedContainerColor = Color.hsl(128f, 0.64f, 0.70f, 1f),
                            selectedLabelColor = Color.White
                        )
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text("Select Layout Type ", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                    listOf("1x1", "3x1", "4x1").forEach { layout ->
                        FilterChip(
                            selected = selectedLayout == layout,
                            onClick = { selectedLayout = layout },
                            label = { Text(layout) },
                            colors = FilterChipDefaults.filterChipColors(
                                // Unselected colors
                                containerColor = Color.Transparent,
                                labelColor = Color.Black,
                                // Selected colors
                                selectedContainerColor = Color.hsl(128f, 0.64f, 0.70f, 1f),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                // Confirm button, next button can only click while the title is not empty
                onClick = { onConfirm(title, description, selectedType, selectedLayout) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.hsl(128f, 0.64f, 0.70f, 1f),
                    contentColor = Color.White
                )
            ) {
                Text("Create & EDIT!")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel")}
        }
    )
}