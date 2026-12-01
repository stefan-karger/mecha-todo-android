package stefankarger.mechatodo.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import stefankarger.mechatodo.R

/** Bundled JetBrains Mono (OFL, see assets/licenses). Android falls back for other scripts and emoji. */
val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold),
)

private val base = Typography()

val Typography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = JetBrainsMono),
    displayMedium = base.displayMedium.copy(fontFamily = JetBrainsMono),
    displaySmall = base.displaySmall.copy(fontFamily = JetBrainsMono),
    headlineLarge = base.headlineLarge.copy(fontFamily = JetBrainsMono),
    headlineMedium = base.headlineMedium.copy(fontFamily = JetBrainsMono),
    headlineSmall = base.headlineSmall.copy(fontFamily = JetBrainsMono),
    titleLarge = base.titleLarge.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
    titleSmall = base.titleSmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
    bodyLarge = base.bodyLarge.copy(fontFamily = JetBrainsMono),
    bodyMedium = base.bodyMedium.copy(fontFamily = JetBrainsMono),
    bodySmall = base.bodySmall.copy(fontFamily = JetBrainsMono),
    labelLarge = base.labelLarge.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
    labelMedium = base.labelMedium.copy(fontFamily = JetBrainsMono),
    labelSmall = base.labelSmall.copy(fontFamily = JetBrainsMono),
)
