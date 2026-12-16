package app.sonyir.remote.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object RemoteColors {
    val Background = Color(0xFF0B0E12)
    val Surface = Color(0xFF151A21)
    val Key = Color(0xFF1E242D)
    val KeyPressed = Color(0xFF323B48)
    val Accent = Color(0xFF4F8BFF)
    val AccentPressed = Color(0xFF3567CC)
    val Power = Color(0xFFE5484D)
    val PowerPressed = Color(0xFFB8363A)
    val Good = Color(0xFF3DD68C)
    val Warn = Color(0xFFFFB224)
    val Muted = Color(0xFF8B95A3)
}

@Composable
fun RemoteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = RemoteColors.Accent,
            onPrimary = Color.White,
            secondary = RemoteColors.Accent,
            background = RemoteColors.Background,
            onBackground = Color.White,
            surface = RemoteColors.Surface,
            onSurface = Color.White,
            surfaceVariant = RemoteColors.Key,
            onSurfaceVariant = Color(0xFFC9D1DC),
            error = RemoteColors.Power,
        ),
        content = content,
    )
}
