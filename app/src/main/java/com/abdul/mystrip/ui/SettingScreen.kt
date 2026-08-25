package com.abdul.mystrip.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.abdul.mystrip.R
import com.abdul.mystrip.extension.PrefsManager
import com.abdul.mystrip.ui.theme.RomanSerifApp
import com.abdul.mystrip.ui.theme.basicSansStrip

@Composable
fun SettingsScreen(
    currentQuality: String,
    onQualityChange: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefsManager = remember { PrefsManager(context) }
    var isAutoSaveEnabled by remember { mutableStateOf(prefsManager.isAutoSaveEnabled()) }
    var showBioDialog by remember { mutableStateOf(false) }

    // Sync state
    LaunchedEffect(Unit) {
        val savedQuality = prefsManager.getSavedQuality()
        if (savedQuality != currentQuality) {
            onQualityChange(savedQuality)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        // ========== HEADER ==========
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text("Settings", fontFamily = RomanSerifApp, fontSize = 24.sp, color = MaterialTheme.colorScheme.onBackground)
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Biography Author
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showBioDialog = true },
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(16.dp))
                Text("Credits", fontFamily = RomanSerifApp, fontSize = 18.sp)
            }
        }
        // Spacer between section
        Spacer(modifier = Modifier.height(16.dp))

        // Render Quality
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Render Quality",
                    fontFamily = RomanSerifApp,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Low", "Normal", "Print").forEach { quality ->
                        // Custom Chip/Button
                        val isSelected = currentQuality == quality
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) Color(0xFFB0B0C0) else Color.White)
                                .clickable {
                                    onQualityChange(quality)
                                    prefsManager.setSavedQuality(quality)
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = quality,
                                fontFamily = RomanSerifApp,
                                color = if (isSelected) Color.White else Color.Black
                            )
                        }
                    }
                }
            }
        }
        // Spacer between section
        Spacer(modifier = Modifier.height(16.dp))

        // Autosave photo to gallery
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Autosave photo to gallery",
                    fontFamily = RomanSerifApp,
                    fontSize = 18.sp,
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Switch component
                Switch(
                    checked = isAutoSaveEnabled,
                    onCheckedChange = { checked ->
                        // Change UI real time
                        isAutoSaveEnabled = checked
                        // Keep change to SharedPreferences
                        prefsManager.setAutoSave(checked)
                    }
                )
            }
        }

        // Spacer 1f to make it text really down
        Spacer(modifier = Modifier.weight(1f))

        // Version Info
        Text(
            text = "App Version: 1.2.4 (Stable)",
            fontFamily = basicSansStrip,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp
        )
    }
    if (showBioDialog) {
        AboutAuthorDialog(onDismiss = { showBioDialog = false })
    }
}

@Composable
fun AboutAuthorDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Author photo
                Box(
                   modifier = Modifier
                       .size(100.dp)
                       .clip(CircleShape)
                       .background(Color.hsl(128f, 0.64f, 0.70f, 1f))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.profile_abdul),
                        contentDescription = "Author photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Title
                Text(
                    text = "About Author",
                    fontFamily = basicSansStrip,
                    fontSize = 32.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Name
                Text(
                    text = "Abd. Hakim Maulana Siddiq",
                    fontFamily = RomanSerifApp,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Text bio
                Text(
                    text = "I'm a student studying at Telkom University, majoring in IT, I have quite a lot of interest and experience in the world of Full-Stack and Mobile App Developer.\n" +
                            "\n" +
                            "I create 'MyStrip' for the young generation out there so they can capture their moments wherever and whenever they want.\n" +
                            "\n" +
                            "Special thanks to my beloved people and friends who have inspired and given me aspirations to continue developing this application.\n" +
                            "\n" +
                            "Instagram: @dulmaulana.14" + "\n" + "Contact: ahakimmaulana07@gmail.com",
                    fontFamily = RomanSerifApp,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Close button
                Text(
                    text = "CLOSE",
                    modifier = Modifier
                        .clickable{ onDismiss() }
                        .padding(8.dp),
                    fontFamily = RomanSerifApp,
                    color = Color.Red,
                )
            }
        },
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.background
    )
}