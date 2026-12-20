package com.abdul.mystrip.extension

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdul.mystrip.ui.theme.GoldenSlayerTitle
import com.abdul.mystrip.ui.theme.NeoButton
import com.abdul.mystrip.ui.theme.RomanSerifApp
import com.abdul.mystrip.ui.theme.neoSurface

@Composable
fun ComingSoonScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .neoSurface(RoundedCornerShape(24.dp), MaterialTheme.colorScheme.tertiary)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Coming Soon",
                fontFamily = GoldenSlayerTitle,
                fontSize = 40.sp,
                color = MaterialTheme.colorScheme.onTertiary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "This feature will be available in next version",
                fontFamily = RomanSerifApp,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onTertiary
            )
        }
        Spacer(modifier = Modifier.height(32.dp))
        NeoButton(onClick = onBack) {
            Text("Back To Home", fontFamily = RomanSerifApp, fontWeight = FontWeight.Bold)
        }
    }
}
