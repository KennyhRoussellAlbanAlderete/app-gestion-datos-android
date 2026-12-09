package pe.kennyh.registrocampo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Marino = Color(0xFF12355B)
private val Celeste = Color(0xFF4FC3F7)

private val Claro = lightColorScheme(
    primary = Marino,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E4FF),
    onPrimaryContainer = Color(0xFF001C38),
    secondary = Color(0xFF0277BD),
    tertiary = Color(0xFF2E7D32),
    background = Color(0xFFF4F6F9),
    surface = Color.White,
)

private val Oscuro = darkColorScheme(
    primary = Celeste,
    onPrimary = Color(0xFF003549),
    secondary = Color(0xFF81D4FA),
    tertiary = Color(0xFF81C784),
)

@Composable
fun RegistroCampoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Oscuro else Claro, content = content)
}
