package id.tenggat.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Warna sama dengan variabel CSS di input.css (terang & gelap).
@Immutable
class TColors(
    val bg: Color, val sf: Color, val ln: Color, val ink: Color, val mute: Color,
    val brand: Color, val soft: Color, val red: Color, val amber: Color, val ok: Color,
    val course: List<Color>,
)

val LightT = TColors(
    bg = Color(253, 253, 254), sf = Color(240, 243, 249), ln = Color(222, 226, 234),
    ink = Color(27, 29, 33), mute = Color(93, 98, 108), brand = Color(26, 98, 214),
    soft = Color(222, 233, 252), red = Color(200, 48, 40), amber = Color(254, 247, 224), ok = Color(26, 135, 80),
    course = listOf(Color(13, 148, 136), Color(37, 99, 235), Color(225, 87, 70), Color(202, 138, 4), Color(147, 82, 200), Color(219, 39, 119)),
)
val DarkT = TColors(
    bg = Color(24, 25, 28), sf = Color(36, 38, 43), ln = Color(58, 61, 68),
    ink = Color(228, 230, 235), mute = Color(158, 163, 173), brand = Color(138, 175, 255),
    soft = Color(42, 56, 90), red = Color(242, 139, 130), amber = Color(70, 60, 20), ok = Color(129, 201, 149),
    course = listOf(Color(94, 205, 190), Color(125, 160, 250), Color(244, 142, 126), Color(232, 190, 80), Color(196, 150, 240), Color(244, 130, 180)),
)

val LocalT = staticCompositionLocalOf { LightT }

/** Warna tetap per kegiatan (hash yang sama dengan versi web). */
@Composable
fun courseColor(c: String): Color {
    var h = 0
    for (ch in c.lowercase()) h = (h * 31 + ch.code) % 997
    return LocalT.current.course[h % 6]
}

@Composable
fun TenggatTheme(mode: String, content: @Composable () -> Unit) {
    val dark = mode == "dark" || (mode == "auto" && isSystemInDarkTheme())
    val t = if (dark) DarkT else LightT
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = t.brand, onPrimary = t.bg,
        primaryContainer = t.soft, onPrimaryContainer = t.brand,
        secondaryContainer = t.soft, onSecondaryContainer = t.brand,
        background = t.bg, onBackground = t.ink,
        surface = t.bg, onSurface = t.ink,
        surfaceVariant = t.sf, onSurfaceVariant = t.mute,
        surfaceContainer = t.bg, surfaceContainerLow = t.bg,
        surfaceContainerHigh = t.sf, surfaceContainerHighest = t.sf,
        outline = t.ln, outlineVariant = t.ln,
        error = t.red, onError = t.bg,
    )
    CompositionLocalProvider(LocalT provides t) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
