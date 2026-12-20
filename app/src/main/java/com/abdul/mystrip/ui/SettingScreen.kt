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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdul.mystrip.R
import com.abdul.mystrip.extension.PrefsManager
import com.abdul.mystrip.ui.theme.NeoBorderWidth
import com.abdul.mystrip.ui.theme.NeoButton
import com.abdul.mystrip.ui.theme.NeoDialog
import com.abdul.mystrip.ui.theme.NeoIconButton
import com.abdul.mystrip.ui.theme.RomanSerifApp
import com.abdul.mystrip.ui.theme.basicSansStrip
import com.abdul.mystrip.ui.theme.neoSurface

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
            NeoIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text("Settings", fontFamily = RomanSerifApp, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = MaterialTheme.colorScheme.onBackground)
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Biography Author
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .neoSurface(RoundedCornerShape(16.dp), MaterialTheme.colorScheme.secondary)
                .clip(RoundedCornerShape(16.dp))
                .clickable { showBioDialog = true }
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(28.dp), tint = MaterialTheme.colorScheme.onSecondary)
            Spacer(modifier = Modifier.width(16.dp))
            Text("Credits", fontFamily = RomanSerifApp, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSecondary)
        }
        // Spacer between section
        Spacer(modifier = Modifier.height(20.dp))

        // Render Quality
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .neoSurface(RoundedCornerShape(16.dp))
                .padding(20.dp)
        ) {
            Text(
                text = "Render Quality",
                fontFamily = RomanSerifApp,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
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
                            .neoSurface(
                                RoundedCornerShape(12.dp),
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                            )
                            .clip(RoundedCornerShape(12.dp))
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
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        // Spacer between section
        Spacer(modifier = Modifier.height(20.dp))

        // Autosave photo to gallery
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .neoSurface(RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Autosave photo to gallery",
                fontFamily = RomanSerifApp,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurface
            )
            // Switch component
            Switch(
                checked = isAutoSaveEnabled,
                onCheckedChange = { checked ->
                    // Change UI real time
                    isAutoSaveEnabled = checked
                    // Keep change to SharedPreferences
                    prefsManager.setAutoSave(checked)
                },
                colors = SwitchDefaults.colors(
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    checkedThumbColor = MaterialTheme.colorScheme.onSurface,
                    checkedBorderColor = MaterialTheme.colorScheme.outline,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                    uncheckedBorderColor = MaterialTheme.colorScheme.outline
                )
            )
        }

        // Spacer 1f to make it text really down
        Spacer(modifier = Modifier.weight(1f))

        // Version Info
        Text(
            text = "App Version: 1.2.9 (Stable)",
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
    NeoDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Author photo
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .neoSurface(CircleShape, MaterialTheme.colorScheme.primary, shadow = false)
                    .padding(NeoBorderWidth)
                    .clip(CircleShape)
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
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Name
            Text(
                text = "Abd. Hakim Maulana Siddiq",
                fontFamily = RomanSerifApp,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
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
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Close button
            NeoButton(
                onClick = onDismiss,
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary
            ) {
                Text("CLOSE", fontFamily = RomanSerifApp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
