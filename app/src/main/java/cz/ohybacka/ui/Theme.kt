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
    primary = Color(0xFF9CC7F0), onPrimary = Color(0xFF00325A),
    primaryContainer = Color(0xFF0B4F8A), onPrimaryContainer = Color(0xFFD3E4F5),
    secondary = Color(0xFFB9C6D6), onSecondary = Color(0xFF243140),
    secondaryContainer = Color(0xFF2B3746), onSecondaryContainer = Color(0xFFDDE4EE),
    tertiary = Color(0xFFFFB3AE), onTertiary = Color(0xFF68000C),
    tertiaryContainer = Color(0xFF93000F), onTertiaryContainer = Color(0xFFFFDAD8),
    background = Color(0xFF0F1217), onBackground = Color(0xFFE6E9EF),
    surface = Color(0xFF0F1217), onSurface = Color(0xFFE6E9EF),
    surfaceContainerLowest = Color(0xFF0B0D11), surfaceContainerLow = Color(0xFF171B22),
    surfaceContainer = Color(0xFF1B2028), surfaceContainerHigh = Color(0xFF232933),
    surfaceVariant = Color(0xFF2A303B), onSurfaceVariant = Color(0xFFB4BCC8),
    outline = Color(0xFF6E7785), outlineVariant = Color(0xFF353C48),
    error = Color(0xFFFFB3AE),
)

private val Type = Typography().let {
    it.copy(
        headlineSmall = it.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = it.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = it.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = it.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

val StatValue = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold)

@Composable
fun OhybackaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, typography = Type, content = content)
}
