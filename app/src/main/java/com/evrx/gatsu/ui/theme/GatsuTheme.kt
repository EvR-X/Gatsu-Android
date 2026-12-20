package com.evrx.gatsu.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Sage = Color(0xFF6B7F6E)
val Moss = Color(0xFFA7B8A7)
val Mist = Color(0xFFD9E1D9)
val Ivory = Color(0xFFF4EFE8)
val Sand = Color(0xFFC9BDAF)

private val LightColors = lightColorScheme(
    primary = Sage,
    onPrimary = Ivory,
    primaryContainer = Moss,
    secondary = Sand,
    tertiary = Moss,
    background = Ivory,
    surface = Ivory,
    surfaceVariant = Mist,
    outline = Color(0xFF8F9B90)
)

private val DarkColors = darkColorScheme(
    primary = Moss,
    onPrimary = Color(0xFF263128),
    primaryContainer = Sage,
    onPrimaryContainer = Ivory,
    secondary = Sand,
    background = Color(0xFF171D18),
    surface = Color(0xFF202721),
    surfaceVariant = Color(0xFF323D34),
    outline = Mist
)

@Composable
fun GatsuTheme(theme: String = "system", content: @Composable () -> Unit) {
    val dark = when (theme) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = Typography(),
        content = content
    )
}
