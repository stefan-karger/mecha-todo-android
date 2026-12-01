package stefankarger.mechatodo.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Branded semantic color roles (IDEA section 10). Dark is the approved reference; light is the
 * adapted palette whose text, status and accent roles reach at least 4.72:1 on every light surface.
 * [onFill] is the foreground on filled accent, progress, status, warning or danger controls.
 */
@Immutable
data class MechaPalette(
    val background: Color,
    val surface: Color,
    val raisedSurface: Color,
    val border: Color,
    val text: Color,
    val mutedText: Color,
    val accent: Color,
    val progress: Color,
    val status: Color,
    val warning: Color,
    val danger: Color,
    val onFill: Color,
)

val DarkPalette = MechaPalette(
    background = Color(0xFF09070D),
    surface = Color(0xFF15101D),
    raisedSurface = Color(0xFF1E1629),
    border = Color(0xFF4A355B),
    text = Color(0xFFF5F1F8),
    mutedText = Color(0xFFB7A9C2),
    accent = Color(0xFFB86CFF),
    progress = Color(0xFF45FF63),
    status = Color(0xFF54FF73),
    warning = Color(0xFFFFC857),
    danger = Color(0xFFFF6B7A),
    onFill = Color(0xFF09070D),
)

val LightPalette = MechaPalette(
    background = Color(0xFFF5F1F8),
    surface = Color(0xFFFFFFFF),
    raisedSurface = Color(0xFFEDE5F2),
    border = Color(0xFF897895),
    text = Color(0xFF21152B),
    mutedText = Color(0xFF67546F),
    accent = Color(0xFF7636A9),
    progress = Color(0xFF26742D),
    status = Color(0xFF246B2B),
    warning = Color(0xFF8A5A00),
    danger = Color(0xFFB32642),
    onFill = Color(0xFFFFFFFF),
)
