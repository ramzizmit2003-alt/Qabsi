package com.qabsi.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AmberPrimary = Color(0xFFD97706)
val AmberGlow = Color(0xFFF59E0B)
val AmberSoftLight = Color(0xFFFEF3C7)
val AmberSoftDark = Color(0xFF452A08)
val TealTopic = Color(0xFF0D9488)
val TealTopicDark = Color(0xFF2DD4BF)

private val QabsiLightColors = lightColorScheme(
    primary = AmberPrimary,
    onPrimary = Color.White,
    primaryContainer = AmberSoftLight,
    onPrimaryContainer = Color(0xFF78350F),
    secondary = TealTopic,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF134E4A),
    background = Color(0xFFFAF7F2),
    onBackground = Color(0xFF1C1917),
    surface = Color(0xFFFFFDF9),
    onSurface = Color(0xFF1C1917),
    surfaceVariant = Color(0xFFF3ECE1),
    onSurfaceVariant = Color(0xFF57534E),
    outline = Color(0xFFD6CEC2)
)

private val QabsiDarkColors = darkColorScheme(
    primary = AmberGlow,
    onPrimary = Color(0xFF231600),
    primaryContainer = AmberSoftDark,
    onPrimaryContainer = Color(0xFFFDE68A),
    secondary = TealTopicDark,
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF115E59),
    onSecondaryContainer = Color(0xFFCCFBF1),
    background = Color(0xFF141210),
    onBackground = Color(0xFFF5F2EC),
    surface = Color(0xFF1E1B18),
    onSurface = Color(0xFFF5F2EC),
    surfaceVariant = Color(0xFF292524),
    onSurfaceVariant = Color(0xFFA8A29E),
    outline = Color(0xFF44403C)
)

@Composable
fun QabsiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) QabsiDarkColors else QabsiLightColors,
        content = content
    )
}
