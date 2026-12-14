package cl.duoc.mpazpro.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp

// Paleta propia de ExploraPaz (Material Design 3).
val VerdePaz = Color(0xFF285A64)      // principal: botones y barra superior
val CelestePaz = Color(0xFFCBECED)    // contenedores y mensajes de éxito
val CremaPaz = Color(0xFFF9E3B9)      // tarjetas de ejemplo guiado
val AmarilloLogro = Color(0xFFF2B632) // estrella del logo, acentos
val FondoPaz = Color(0xFFF7FAF9)

private val ColoresPaz = lightColorScheme(
    primary = VerdePaz,
    onPrimary = Color.White,
    primaryContainer = CelestePaz,
    onPrimaryContainer = Color(0xFF0E2E34),
    secondary = AmarilloLogro,
    secondaryContainer = CremaPaz,
    onSecondaryContainer = Color(0xFF3A2A00),
    background = FondoPaz,
    surface = Color.White
)

// Texto un poco más grande que el estándar: los usuarios finales son lectores iniciales (caso MPAZ).
private val base = Typography()
private val TipografiaPaz = Typography(
    bodyLarge = base.bodyLarge.copy(fontSize = 18.sp, lineHeight = 26.sp),
    bodyMedium = base.bodyMedium.copy(fontSize = 16.sp, lineHeight = 22.sp)
)

@Composable
fun ExploraPazTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ColoresPaz, typography = TipografiaPaz, content = content)
}
