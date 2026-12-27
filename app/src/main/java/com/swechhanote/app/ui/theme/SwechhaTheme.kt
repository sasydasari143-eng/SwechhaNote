package com.swechhanote.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.swechhanote.app.model.NoteCardColor
import com.swechhanote.app.model.PointColor
import com.swechhanote.app.model.SwechhaThemeMode

@Immutable
data class SwechhaPalette(
    val mode: SwechhaThemeMode,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val chipActiveBg: Color,
    val chipActiveText: Color,
    val chipInactiveBg: Color,
    val chipInactiveText: Color,
    val micGradient: List<Color>,
    val briefBg: Color,
    val briefBorder: Color,
    val briefText: Color
)

@Immutable
data class CardStyle(
    val bgStart: Color,
    val bgEnd: Color,
    val borderColor: Color,
    val topAccentColor: Color?,
    val titleColor: Color,
    val bodyColor: Color,
    val pillBg: Color,
    val pillText: Color
)

@Immutable
data class PointStyle(
    val bg: Color,
    val accent: Color,
    val text: Color
)

val LocalSwechhaPalette = staticCompositionLocalOf { paletteFor(SwechhaThemeMode.VIBRANT_PASTEL) }

fun paletteFor(mode: SwechhaThemeMode): SwechhaPalette = when (mode) {
    SwechhaThemeMode.VIBRANT_PASTEL -> SwechhaPalette(
        mode = mode,
        isDark = false,
        background = Color(0xFFFDFBF7),
        surface = Color(0xFFF1F5F9),
        surfaceBorder = Color(0xFFE2E8F0),
        textPrimary = Color(0xFF1E293B),
        textSecondary = Color(0xFF64748B),
        accent = Color(0xFF6366F1),
        chipActiveBg = Color(0xFF6366F1),
        chipActiveText = Color.White,
        chipInactiveBg = Color(0xFFE2E8F0),
        chipInactiveText = Color(0xFF334155),
        micGradient = listOf(Color(0xFF6366F1), Color(0xFFEC4899)),
        briefBg = Color(0xFFEEF2FF),
        briefBorder = Color(0xFFC7D2FE),
        briefText = Color(0xFF1E1B4B)
    )
    SwechhaThemeMode.DARK_NEON -> SwechhaPalette(
        mode = mode,
        isDark = true,
        background = Color(0xFF090D16),
        surface = Color(0xFF131B2E),
        surfaceBorder = Color(0xFF1E293B),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFF94A3B8),
        accent = Color(0xFF22D3EE),
        chipActiveBg = Color(0xFF103444),
        chipActiveText = Color(0xFF22D3EE),
        chipInactiveBg = Color(0xFF131B2E),
        chipInactiveText = Color(0xFFCBD5E1),
        micGradient = listOf(Color(0xFF06B6D4), Color(0xFF8B5CF6)),
        briefBg = Color(0xFF151C36),
        briefBorder = Color(0xFF38BDF8),
        briefText = Color(0xFFE0F2FE)
    )
    SwechhaThemeMode.CLEAN_DIARY -> SwechhaPalette(
        mode = mode,
        isDark = false,
        background = Color(0xFFF8FAFC),
        surface = Color(0xFFFFFFFF),
        surfaceBorder = Color(0xFFE2E8F0),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF475569),
        accent = Color(0xFF0F172A),
        chipActiveBg = Color(0xFF0F172A),
        chipActiveText = Color.White,
        chipInactiveBg = Color(0xFFFFFFFF),
        chipInactiveText = Color(0xFF475569),
        micGradient = listOf(Color(0xFF0F172A), Color(0xFF1E3A8A)),
        briefBg = Color(0xFFFFFFFF),
        briefBorder = Color(0xFFCBD5E1),
        briefText = Color(0xFF0F172A)
    )
}

fun cardStyleFor(mode: SwechhaThemeMode, color: NoteCardColor): CardStyle = when (mode) {
    SwechhaThemeMode.VIBRANT_PASTEL -> when (color) {
        NoteCardColor.YELLOW -> CardStyle(Color(0xFFFEF08A), Color(0xFFFDE047), Color(0xFFFACC15), null, Color(0xFF422006), Color(0xFF713F12), Color(0xB8FFFFFF), Color(0xFF0F172A))
        NoteCardColor.BLUE -> CardStyle(Color(0xFFBAE6FD), Color(0xFF7DD3FC), Color(0xFF38BDF8), null, Color(0xFF0C4A6E), Color(0xFF075985), Color(0xB8FFFFFF), Color(0xFF0F172A))
        NoteCardColor.GREEN -> CardStyle(Color(0xFFBBF7D0), Color(0xFF86EFAC), Color(0xFF4ADE80), null, Color(0xFF064E3B), Color(0xFF065F46), Color(0xB8FFFFFF), Color(0xFF0F172A))
        NoteCardColor.PURPLE -> CardStyle(Color(0xFFE9D5FF), Color(0xFFD8B4FE), Color(0xFFC084FC), null, Color(0xFF3B0764), Color(0xFF581C87), Color(0xB8FFFFFF), Color(0xFF0F172A))
        NoteCardColor.PEACH -> CardStyle(Color(0xFFFED7AA), Color(0xFFFDBA74), Color(0xFFFB923C), null, Color(0xFF431407), Color(0xFF7C2D12), Color(0xB8FFFFFF), Color(0xFF0F172A))
        NoteCardColor.PINK -> CardStyle(Color(0xFFFBCFE8), Color(0xFFF9A8D4), Color(0xFFF472B6), null, Color(0xFF500724), Color(0xFF831843), Color(0xB8FFFFFF), Color(0xFF0F172A))
    }
    SwechhaThemeMode.DARK_NEON -> when (color) {
        NoteCardColor.YELLOW -> CardStyle(Color(0xFF191610), Color(0xFF1F1A10), Color(0xFFF59E0B), null, Color(0xFFFEF3C7), Color(0xFFFDE68A), Color(0x22FFFFFF), Color.White)
        NoteCardColor.BLUE -> CardStyle(Color(0xFF0D1821), Color(0xFF10202C), Color(0xFF06B6D4), null, Color(0xFFCFFAFE), Color(0xFFA5F3FC), Color(0x22FFFFFF), Color.White)
        NoteCardColor.GREEN -> CardStyle(Color(0xFF0C1B16), Color(0xFF0F241D), Color(0xFF10B981), null, Color(0xFFD1FAE5), Color(0xFFA7F3D0), Color(0x22FFFFFF), Color.White)
        NoteCardColor.PURPLE -> CardStyle(Color(0xFF1A1128), Color(0xFF211433), Color(0xFFA855F7), null, Color(0xFFF3E8FF), Color(0xFFE9D5FF), Color(0x22FFFFFF), Color.White)
        NoteCardColor.PEACH -> CardStyle(Color(0xFF21140E), Color(0xFF2A1910), Color(0xFFF97316), null, Color(0xFFFFEDD5), Color(0xFFFED7AA), Color(0x22FFFFFF), Color.White)
        NoteCardColor.PINK -> CardStyle(Color(0xFF1F1020), Color(0xFF29132A), Color(0xFFEC4899), null, Color(0xFFFCE7F3), Color(0xFFFBCFE8), Color(0x22FFFFFF), Color.White)
    }
    SwechhaThemeMode.CLEAN_DIARY -> {
        val accent = when (color) {
            NoteCardColor.YELLOW -> Color(0xFFF59E0B)
            NoteCardColor.BLUE -> Color(0xFF3B82F6)
            NoteCardColor.GREEN -> Color(0xFF10B981)
            NoteCardColor.PURPLE -> Color(0xFF8B5CF6)
            NoteCardColor.PEACH -> Color(0xFFF97316)
            NoteCardColor.PINK -> Color(0xFFEC4899)
        }
        CardStyle(
            bgStart = Color.White,
            bgEnd = Color.White,
            borderColor = Color(0xFFE2E8F0),
            topAccentColor = accent,
            titleColor = Color(0xFF0F172A),
            bodyColor = Color(0xFF475569),
            pillBg = Color(0xFFF1F5F9),
            pillText = Color(0xFF0F172A)
        )
    }
}

fun pointStyleFor(isDark: Boolean, color: PointColor): PointStyle = if (!isDark) {
    when (color) {
        PointColor.PURPLE -> PointStyle(Color(0xFFF3E8FF), Color(0xFF9333EA), Color(0xFF581C87))
        PointColor.BLUE -> PointStyle(Color(0xFFE0F2FE), Color(0xFF0284C7), Color(0xFF075985))
        PointColor.GREEN -> PointStyle(Color(0xFFDCFCE7), Color(0xFF16A34A), Color(0xFF166534))
        PointColor.ORANGE -> PointStyle(Color(0xFFFFEDD5), Color(0xFFEA580C), Color(0xFF9A3412))
        PointColor.PINK -> PointStyle(Color(0xFFFCE7F3), Color(0xFFDB2777), Color(0xFF831843))
        PointColor.TEAL -> PointStyle(Color(0xFFCCFBF1), Color(0xFF0D9488), Color(0xFF115E59))
    }
} else {
    when (color) {
        PointColor.PURPLE -> PointStyle(Color(0xFF221334), Color(0xFFC084FC), Color(0xFFF3E8FF))
        PointColor.BLUE -> PointStyle(Color(0xFF0E2233), Color(0xFF38BDF8), Color(0xFFE0F2FE))
        PointColor.GREEN -> PointStyle(Color(0xFF0E271E), Color(0xFF34D399), Color(0xFFD1FAE5))
        PointColor.ORANGE -> PointStyle(Color(0xFF2B190E), Color(0xFFFB923C), Color(0xFFFFEDD5))
        PointColor.PINK -> PointStyle(Color(0xFF2C1225), Color(0xFFF472B6), Color(0xFFFCE7F3))
        PointColor.TEAL -> PointStyle(Color(0xFF0D2626), Color(0xFF2DD4BF), Color(0xFFCCFBF1))
    }
}

fun CardStyle.brush(): Brush = Brush.linearGradient(listOf(bgStart, bgEnd))

@Composable
fun SwechhaNoteTheme(
    mode: SwechhaThemeMode,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(mode)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            background = palette.background,
            surface = palette.surface,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            background = palette.background,
            surface = palette.surface,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    }

    CompositionLocalProvider(LocalSwechhaPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}