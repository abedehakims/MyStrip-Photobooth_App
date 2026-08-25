package com.abdul.mystrip.extension

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlin.math.*

@Composable
fun ColorWheelPicker(
    modifier: Modifier = Modifier,
    onColorSelected: (Color) -> Unit,
    initialColor: Color = Color.White,
) {
    // State for HSV Math key
    val initialHsv = remember (initialColor){
        val hsvArray = floatArrayOf(0f, 0f, 1f)
        android.graphics.Color.colorToHSV(initialColor.toAndroidColor(), hsvArray)
        hsvArray
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
    var brightness by remember { mutableFloatStateOf(initialHsv[2]) }

    // Helper function for rebuild back from HSV Color to Compose Color
    fun getComposeColor(): Color {
        return Color.hsv(hue = hue, saturation = saturation, value = brightness)
    }

    // Trigger Callback every the color changed
    LaunchedEffect(hue, saturation, brightness) {
        onColorSelected(getComposeColor())
    }

    // ALIGNMENT: place color wheel between hue slider
    Row(
        modifier = modifier.padding(10.dp),
    ) {
        // ===== 1. WHEEL COLOR COMPONENT =====
        Box(
            modifier = Modifier
                .weight(4f)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            Canvas (
                modifier = modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    // Detect finger drag
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val (h, s) = calculateHsvFromOffset(offset, size.toSize())
                            hue = h
                            saturation = s
                        }
                    }
                    // Detect finger tap
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            val (h, s) = calculateHsvFromOffset(change.position, size.toSize())
                            hue = h
                            saturation = s
                        }
                    }
            ) {
                // Make the radius and center of the color center
                val radius = size.minDimension / 2
                val center = Offset(size.width / 2, size.height / 2)
                // === RGB Color picture ===
                val hueColors = listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
                drawCircle(
                    brush = Brush.sweepGradient(hueColors, center = center),
                    radius = radius,
                    center = center
                )
                // == White centered color circle ==
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color.Transparent),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
                // Indicator picture
                val angleRad = Math.toRadians(hue.toDouble())
                val dist = saturation * radius
                val indicatorX = center.x + (dist * cos(angleRad)).toFloat()
                val indicatorY = center.y + (dist * sin(angleRad)).toFloat()

                // Draw indicator circle
                drawCircle(color = if (brightness > 0.5f)
                    Color.Black else
                        Color.White,
                    radius = 22f,
                    center = Offset(indicatorX, indicatorY),
                    style = Stroke(4f)
                )
                // Clear color
                drawCircle(Color.hsv(hue, saturation, 1f),
                    radius = 18f,
                    center = Offset(indicatorX, indicatorY))
            }
        }
        Spacer(modifier = Modifier.width(20.dp))
        // ===== 2. SLIDER BRIGHTNESS =====
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Final color indicator
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(getComposeColor())
                    .border(1.dp, Color.LightGray, CircleShape)
            )
            Spacer(modifier = Modifier.height(10.dp))
            // CUSTOM SLIDER BRIGHTNESS
            Canvas(
                modifier = Modifier
                    .width(25.dp)
                    .weight(1f) // Take the rest of it's height
                    .clip(RoundedCornerShape(15.dp)) // Capsule shaped
                    // Touch input in slider
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            brightness = calculateValueFromOffset(offset, size.toSize())
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            brightness = calculateValueFromOffset(change.position, size.toSize())
                        }
                    }
            ) {
                val barWidth = size.width
                val barHeight = size.height

                // --- DARK TO BRIGHT (Value) ---
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Black, Color.hsv(hue, saturation, 1f))
                    ),
                    size = size,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2)
                )

                // --- INDICATOR PICTURE (HANDLE) ---
                // Count Y position based on brightness percentage (Top=0, Bottom=1)
                val handleY = brightness * barHeight

                // Ring indicator on the stick
                drawCircle(
                    color = if (brightness > 0.5f) Color.Black else Color.White,
                    radius = barWidth / 2 + 4f,
                    center = Offset(barWidth / 2, handleY),
                    style = Stroke(4f)
                )
            }
        }
    }
}

// ===== 3. HELPER MATH FUNCTION =====

private fun calculateHsvFromOffset(offset: Offset, size: Size): Pair<Float, Float> {
    val center = Offset(size.width / 2, size.height / 2)
    val radius = size.minDimension / 2
    // Count distance from center
    val dx = offset.x - center.x
    val dy = offset.y - center.y
    val distance = sqrt(dx * dx + dy * dy)

    // Limit the indicator for keep in the circle
    val boundedDistance = min(distance, radius)

    // Count the saturation (0 in the middle, 1 at the edge)
    val saturation = boundedDistance / radius

    // Calculate the angle (Hue) from 0-360-0 degree
    var angleDeg = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat()
    if (angleDeg < 0) angleDeg += 360f

    return Pair(angleDeg, saturation)
}

// Function helper to count brightness from tap point in vertical bar
private fun calculateValueFromOffset(offset: Offset, size: Size): Float {
    // This is use percentage from below to up
    val percentageY = offset.y / size.height
    return percentageY.coerceIn(0f, 1f)
}

// Android color detection
private fun Color.toAndroidColor(): Int {
    return android.graphics.Color.argb(
        (this.alpha * 255).toInt(),
        (this.red * 255).toInt(),
        (this.green * 255).toInt(),
        (this.blue * 255).toInt(),
    )
}