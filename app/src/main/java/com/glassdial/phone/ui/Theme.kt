package com.glassdial.phone.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.glassdial.phone.R

val BgLight = Color(0xFFF4F4F5)
val CardWhite = Color(0xFFFFFFFF)
val Ink = Color(0xFF111111)
val Sub = Color(0xFF8A8A8E)
val AccentGreen = Color(0xFF22C55E)
val EndRed = Color(0xFFEF4444)
val MissedRed = Color(0xFFDC2626)
val OutGreen = Color(0xFF16A34A)

val BgDark = Color(0xFF17171A)
val CardDark = Color(0xFF232327)
val InkDark = Color(0xFFF4F4F5)
val SubDark = Color(0xFF8E8E94)

val Inter = FontFamily(Font(R.font.inter, FontWeight.Normal))

private val LightColors = lightColorScheme(
    primary = Ink,
    onPrimary = Color.White,
    background = BgLight,
    onBackground = Ink,
    surface = BgLight,
    onSurface = Ink,
    surfaceVariant = CardWhite,
    onSurfaceVariant = Sub
)

private val DarkColors = darkColorScheme(
    primary = Color.White,
    onPrimary = Ink,
    background = BgDark,
    onBackground = InkDark,
    surface = BgDark,
    onSurface = InkDark,
    surfaceVariant = CardDark,
    onSurfaceVariant = SubDark
)

@Composable
fun GlassDialTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = MaterialTheme.typography.let { t ->
            t.copy(
                displayLarge = t.displayLarge.copy(fontFamily = Inter),
                displayMedium = t.displayMedium.copy(fontFamily = Inter),
                headlineLarge = t.headlineLarge.copy(fontFamily = Inter),
                headlineMedium = t.headlineMedium.copy(fontFamily = Inter),
                titleLarge = t.titleLarge.copy(fontFamily = Inter),
                titleMedium = t.titleMedium.copy(fontFamily = Inter),
                titleSmall = t.titleSmall.copy(fontFamily = Inter),
                bodyLarge = t.bodyLarge.copy(fontFamily = Inter),
                bodyMedium = t.bodyMedium.copy(fontFamily = Inter),
                bodySmall = t.bodySmall.copy(fontFamily = Inter),
                labelLarge = t.labelLarge.copy(fontFamily = Inter),
                labelMedium = t.labelMedium.copy(fontFamily = Inter),
                labelSmall = t.labelSmall.copy(fontFamily = Inter)
            )
        },
        content = content
    )
}
