package com.trackerteer.duobudget.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Brand palette: deep teal (money/savings) + amber accent, on a soft mint-grey canvas.
val Teal = Color(0xFF0E7A63)
val TealDeep = Color(0xFF0A5747)
val TealInk = Color(0xFF0B2E28)
val Amber = Color(0xFFF2A93B)
val Rose = Color(0xFFE05C7B)
val Canvas = Color(0xFFF3F6F4)
val CardWhite = Color(0xFFFFFFFF)
val Ink = Color(0xFF10201B)
val InkMuted = Color(0xFF6B7D77)
val Hairline = Color(0xFFE3EAE6)
val User1Color = Color(0xFF2F6FED)
val User2Color = Color(0xFFC2477F)

private val AppColors = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EFE7),
    onPrimaryContainer = TealDeep,
    secondary = Amber,
    onSecondary = Color(0xFF3A2A05),
    background = Canvas,
    onBackground = Ink,
    surface = CardWhite,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEAF1ED),
    onSurfaceVariant = InkMuted,
    outline = Hairline,
    error = Rose
)

@Composable
fun DuoBudgetTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColors,
        typography = Typography(),
        content = content
    )
}
