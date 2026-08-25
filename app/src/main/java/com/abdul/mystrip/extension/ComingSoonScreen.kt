package com.abdul.mystrip.extension

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdul.mystrip.ui.theme.GoldenSlayerTitle
import com.abdul.mystrip.ui.theme.RomanSerifApp

@Composable
fun ComingSoonScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Coming Soon",
            fontFamily = GoldenSlayerTitle,
            fontSize = 40.sp,
            color = Color.Gray
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "This feature will be available in next version",
            fontFamily = RomanSerifApp,
            fontSize = 16.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(onBack,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.hsl(128f, 0.64f, 0.70f, 1f),
                contentColor = Color.White)) {
            Text("Back To Home", fontFamily = RomanSerifApp)
        }
    }
}