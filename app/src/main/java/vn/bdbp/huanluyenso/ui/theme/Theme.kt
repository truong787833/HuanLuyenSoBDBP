package vn.bdbp.huanluyenso.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val MilitaryGreen = Color(0xFF1B5E20)
val MilitaryGreenLight = Color(0xFF2E7D32)
val MilitaryGreenDark = Color(0xFF0E3B14)
val StarYellow = Color(0xFFFBC02D)
val StarYellowDark = Color(0xFFF9A825)
val TacticalRed = Color(0xFFD32F2F)
val TargetBlue = Color(0xFF1565C0)
val GradeGold = Color(0xFF2E7D32)
val GradeSilver = Color(0xFF1565C0)
val GradePass = Color(0xFFEF6C00)
val GradeFail = Color(0xFFC62828)
val RunningGreen = Color(0xFF1B8A2A)
val StopRed = Color(0xFFC62828)
val ViewerBgDark = Color(0xFF121814)

private val LightColors = lightColorScheme(
    primary = MilitaryGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFEAD2),
    onPrimaryContainer = Color(0xFF08290B),
    secondary = StarYellow,
    onSecondary = Color(0xFF1A1A00),
    secondaryContainer = Color(0xFFFFF3C4),
    onSecondaryContainer = Color(0xFF261E00),
    background = Color(0xFFF2F6F2),
    onBackground = Color(0xFF101911),
    surface = Color.White,
    onSurface = Color(0xFF101911),
    surfaceVariant = Color(0xFFE6EFE7),
    onSurfaceVariant = Color(0xFF3C4D3E),
    outline = Color(0xFFC4D4C6),
    error = Color(0xFFB71C1C),
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF56C25B),
    onPrimary = Color(0xFF052108),
    primaryContainer = MilitaryGreenDark,
    onPrimaryContainer = Color(0xFFE8F5E9),
    secondary = StarYellow,
    onSecondary = Color(0xFF1F1900),
    secondaryContainer = Color(0xFF4A3B00),
    onSecondaryContainer = Color(0xFFFFF3C4),
    background = Color(0xFF0C140E),
    onBackground = Color(0xFFF1F5F1),
    surface = Color(0xFF152017),
    onSurface = Color(0xFFF1F5F1),
    surfaceVariant = Color(0xFF202F23),
    onSurfaceVariant = Color(0xFFB4C6B6),
    outline = Color(0xFF394D3D),
    error = Color(0xFFEF5350),
    onError = Color(0xFF2B0000)
)

@Composable
fun HocLieuSoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}

