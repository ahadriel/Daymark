package com.daymark.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val HorizonNavy = Color(0xFF171F29)
private val HorizonSurface = Color(0xFF202D38)
private val HorizonRaised = Color(0xFF293745)
private val Copper = Color(0xFFC27B49)
private val Amber = Color(0xFFE2B987)
private val Ivory = Color(0xFFEEE6D8)
private val Muted = Color(0xFFABB2B5)
private val Olive = Color(0xFF879078)

private val CopperHorizonColors = darkColorScheme(
    primary = Copper,
    onPrimary = Color(0xFF21150E),
    secondary = Olive,
    onSecondary = Color(0xFF10170F),
    tertiary = Amber,
    background = HorizonNavy,
    onBackground = Ivory,
    surface = HorizonSurface,
    onSurface = Ivory,
    surfaceVariant = HorizonRaised,
    onSurfaceVariant = Muted,
    outline = Color(0xFF46535D)
)

@Composable
fun EonisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CopperHorizonColors,
        content = content
    )
}
