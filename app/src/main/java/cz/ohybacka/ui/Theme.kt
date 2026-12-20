package cz.ohybacka.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Light = lightColorScheme(
    primary = Color(0xFF0B4F8A), onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E4F5), onPrimaryContainer = Color(0xFF052744),
    secondary = Color(0xFF4A5A6E), onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDE4EE), onSecondaryContainer = Color(0xFF16212E),
    tertiary = Color(0xFFC1121F), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDAD8), onTertiaryContainer = Color(0xFF410005),
    background = Color(0xFFF4F6F9), onBackground = Color(0xFF10131A),
    surface = Color(0xFFF4F6F9), onSurface = Color(0xFF10131A),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEDF0F4), surfaceContainerHigh = Color(0xFFE6EAF0),
    surfaceVariant = Color(0xFFE1E6ED), onSurfaceVariant = Color(0xFF4A5260),
    outline = Color(0xFF8A93A1), outlineVariant = Color(0xFFCDD3DC),
    error = Color(0xFFC1121F),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF8EC5FF), onPrimary = Color(0xFF00213D),
    primaryContainer = Color(0xFF123B63), onPrimaryContainer = Color(0xFFD6E8FF),
    secondary = Color(0xFFB4C3D6), onSecondary = Color(0xFF1F2C3B),
    secondaryContainer = Color(0xFF263444), onSecondaryContainer = Color(0xFFD9E3F0),
    tertiary = Color(0xFFFF8A80), onTertiary = Color(0xFF5C0009),
    tertiaryContainer = Color(0xFF5E1218), onTertiaryContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0B0F14), onBackground = Color(0xFFE4E8EE),
    surface = Color(0xFF0B0F14), onSurface = Color(0xFFE4E8EE),
    surfaceContainerLowest = Color(0xFF080B0F), surfaceContainerLow = Color(0xFF131921),
    surfaceContainer = Color(0xFF161D26), surfaceContainerHigh = Color(0xFF1C2430),
    surfaceContainerHighest = Color(0xFF232C39),
    surfaceVariant = Color(0xFF232C39), onSurfaceVariant = Color(0xFFAAB4C2),
    outline = Color(0xFF6B7686), outlineVariant = Color(0xFF2C3644),
    error = Color(0xFFFF8A80),
)

/** Barva hlavičky: značková modrá ve světlém, hluboká noční modrá v tmavém režimu. */
val HeaderLight = Color(0xFF0B4F8A)
val HeaderDark = Color(0xFF0E2A45)

private val Type = Typography().let {
    it.copy(
        headlineSmall = it.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = it.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = it.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = it.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

val StatValue = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold)

/** 0 = podle systému, 1 = světlý, 2 = tmavý */
@Composable
fun isDark(mode: Int): Boolean = when (mode) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }

@Composable
fun OhybackaTheme(mode: Int = 0, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isDark(mode)) Dark else Light, typography = Type, content = content)
}
