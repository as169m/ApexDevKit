package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.devkit.engine.SyntaxPalette

@Immutable
data class DevKitThemeSpec(
    val id: String,
    val name: String,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val elevatedSurface: Color,
    val secondarySurface: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color
) {
    fun toColorScheme(): ColorScheme {
        val onPrimary = if (isDark) Color(0xFF041019) else Color.White
        return if (isDark) {
            darkColorScheme(
                primary = primaryAccent,
                onPrimary = onPrimary,
                primaryContainer = secondarySurface,
                onPrimaryContainer = primaryAccent,
                secondary = secondaryAccent,
                onSecondary = Color.White,
                secondaryContainer = elevatedSurface,
                onSecondaryContainer = textPrimary,
                tertiary = success,
                onTertiary = Color(0xFF03140A),
                background = background,
                onBackground = textPrimary,
                surface = surface,
                onSurface = textPrimary,
                surfaceVariant = secondarySurface,
                onSurfaceVariant = textSecondary,
                surfaceContainer = elevatedSurface,
                surfaceContainerHigh = secondarySurface,
                outline = border,
                outlineVariant = border.copy(alpha = 0.6f),
                error = error,
                onError = Color.White
            )
        } else {
            lightColorScheme(
                primary = primaryAccent,
                onPrimary = Color.White,
                primaryContainer = secondarySurface,
                onPrimaryContainer = primaryAccent,
                secondary = secondaryAccent,
                onSecondary = Color.White,
                secondaryContainer = elevatedSurface,
                onSecondaryContainer = textPrimary,
                tertiary = success,
                onTertiary = Color.White,
                background = background,
                onBackground = textPrimary,
                surface = surface,
                onSurface = textPrimary,
                surfaceVariant = secondarySurface,
                onSurfaceVariant = textSecondary,
                surfaceContainer = elevatedSurface,
                surfaceContainerHigh = secondarySurface,
                outline = border,
                outlineVariant = border.copy(alpha = 0.6f),
                error = error,
                onError = Color.White
            )
        }
    }

    fun toSyntaxPalette(): SyntaxPalette = SyntaxPalette(
        keyword = secondaryAccent,
        stringLit = success,
        number = warning,
        comment = textSecondary.copy(alpha = 0.72f),
        typeOrKey = primaryAccent,
        punctuation = textSecondary
    )
}

object DevKitThemes {
    val ApexCyberBlue = DevKitThemeSpec(
        id = "apex_cyber_blue",
        name = "Apex Cyber Blue",
        isDark = true,
        background = Color(0xFF080C14),
        surface = Color(0xFF0F172A),
        elevatedSurface = Color(0xFF111827),
        secondarySurface = Color(0xFF1E293B),
        primaryAccent = Color(0xFF00D9FF),
        secondaryAccent = Color(0xFF7C3AED),
        success = Color(0xFF22C55E),
        warning = Color(0xFFF59E0B),
        error = Color(0xFFEF4444),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFF94A3B8),
        border = Color(0xFF243244)
    )

    val all: List<DevKitThemeSpec> = listOf(
        ApexCyberBlue,
        DevKitThemeSpec(
            id = "vscode_dark", name = "VS Code Dark+", isDark = true,
            background = Color(0xFF1E1E1E), surface = Color(0xFF252526),
            elevatedSurface = Color(0xFF2D2D30), secondarySurface = Color(0xFF333337),
            primaryAccent = Color(0xFF3794FF), secondaryAccent = Color(0xFFC586C0),
            success = Color(0xFF4EC9B0), warning = Color(0xFFDCDCAA), error = Color(0xFFF44747),
            textPrimary = Color(0xFFD4D4D4), textSecondary = Color(0xFF9E9E9E), border = Color(0xFF3E3E42)
        ),
        DevKitThemeSpec(
            id = "vscode_light", name = "VS Code Light+", isDark = false,
            background = Color(0xFFF8FAFC), surface = Color(0xFFFFFFFF),
            elevatedSurface = Color(0xFFF1F5F9), secondarySurface = Color(0xFFE2E8F0),
            primaryAccent = Color(0xFF0066B8), secondaryAccent = Color(0xFF6D28D9),
            success = Color(0xFF15803D), warning = Color(0xFFB45309), error = Color(0xFFDC2626),
            textPrimary = Color(0xFF0F172A), textSecondary = Color(0xFF475569), border = Color(0xFFCBD5E1)
        ),
        DevKitThemeSpec(
            id = "github_dark", name = "GitHub Dark", isDark = true,
            background = Color(0xFF0D1117), surface = Color(0xFF161B22),
            elevatedSurface = Color(0xFF1C2128), secondarySurface = Color(0xFF21262D),
            primaryAccent = Color(0xFF58A6FF), secondaryAccent = Color(0xFFBC8CFF),
            success = Color(0xFF3FB950), warning = Color(0xFFD29922), error = Color(0xFFF85149),
            textPrimary = Color(0xFFF0F6FC), textSecondary = Color(0xFF8B949E), border = Color(0xFF30363D)
        ),
        DevKitThemeSpec(
            id = "github_light", name = "GitHub Light", isDark = false,
            background = Color(0xFFF6F8FA), surface = Color(0xFFFFFFFF),
            elevatedSurface = Color(0xFFF0F3F6), secondarySurface = Color(0xFFEAECEF),
            primaryAccent = Color(0xFF0969DA), secondaryAccent = Color(0xFF8250DF),
            success = Color(0xFF1A7F37), warning = Color(0xFF9A6700), error = Color(0xFFCF222E),
            textPrimary = Color(0xFF1F2328), textSecondary = Color(0xFF59636E), border = Color(0xFFD0D7DE)
        ),
        DevKitThemeSpec(
            id = "matrix_green", name = "Matrix Green", isDark = true,
            background = Color(0xFF030B05), surface = Color(0xFF07160B),
            elevatedSurface = Color(0xFF0B2111), secondarySurface = Color(0xFF12301A),
            primaryAccent = Color(0xFF00FF66), secondaryAccent = Color(0xFF34D399),
            success = Color(0xFF22C55E), warning = Color(0xFFFACC15), error = Color(0xFFFF4D4D),
            textPrimary = Color(0xFFD9FFE6), textSecondary = Color(0xFF6FAF84), border = Color(0xFF1B4527)
        ),
        DevKitThemeSpec(
            id = "dracula", name = "Dracula", isDark = true,
            background = Color(0xFF1E1F29), surface = Color(0xFF282A36),
            elevatedSurface = Color(0xFF313444), secondarySurface = Color(0xFF3C4054),
            primaryAccent = Color(0xFFBD93F9), secondaryAccent = Color(0xFFFF79C6),
            success = Color(0xFF50FA7B), warning = Color(0xFFF1FA8C), error = Color(0xFFFF5555),
            textPrimary = Color(0xFFF8F8F2), textSecondary = Color(0xFF9AA3C2), border = Color(0xFF44475A)
        ),
        DevKitThemeSpec(
            id = "nord", name = "Nord Frost", isDark = true,
            background = Color(0xFF242933), surface = Color(0xFF2E3440),
            elevatedSurface = Color(0xFF3B4252), secondarySurface = Color(0xFF434C5E),
            primaryAccent = Color(0xFF88C0D0), secondaryAccent = Color(0xFF81A1C1),
            success = Color(0xFFA3BE8C), warning = Color(0xFFEBCB8B), error = Color(0xFFBF616A),
            textPrimary = Color(0xFFECEFF4), textSecondary = Color(0xFFB4BDCB), border = Color(0xFF4C566A)
        ),
        DevKitThemeSpec(
            id = "tokyo_night", name = "Tokyo Night", isDark = true,
            background = Color(0xFF16161E), surface = Color(0xFF1A1B26),
            elevatedSurface = Color(0xFF24283B), secondarySurface = Color(0xFF2F3549),
            primaryAccent = Color(0xFF7AA2F7), secondaryAccent = Color(0xFFBB9AF7),
            success = Color(0xFF9ECE6A), warning = Color(0xFFE0AF68), error = Color(0xFFF7768E),
            textPrimary = Color(0xFFC0CAF5), textSecondary = Color(0xFF7982A9), border = Color(0xFF343A55)
        ),
        DevKitThemeSpec(
            id = "catppuccin", name = "Catppuccin Mocha", isDark = true,
            background = Color(0xFF11111B), surface = Color(0xFF1E1E2E),
            elevatedSurface = Color(0xFF26263A), secondarySurface = Color(0xFF313244),
            primaryAccent = Color(0xFF89B4FA), secondaryAccent = Color(0xFFCBA6F7),
            success = Color(0xFFA6E3A1), warning = Color(0xFFF9E2AF), error = Color(0xFFF38BA8),
            textPrimary = Color(0xFFCDD6F4), textSecondary = Color(0xFFA6ADC8), border = Color(0xFF45475A)
        ),
        DevKitThemeSpec(
            id = "gruvbox", name = "Gruvbox Dark", isDark = true,
            background = Color(0xFF1D2021), surface = Color(0xFF282828),
            elevatedSurface = Color(0xFF32302F), secondarySurface = Color(0xFF3C3836),
            primaryAccent = Color(0xFFFE8019), secondaryAccent = Color(0xFFD3869B),
            success = Color(0xFFB8BB26), warning = Color(0xFFFABD2F), error = Color(0xFFFB4934),
            textPrimary = Color(0xFFEBDBB2), textSecondary = Color(0xFFA89984), border = Color(0xFF504945)
        ),
        DevKitThemeSpec(
            id = "solarized_dark", name = "Solarized Dark", isDark = true,
            background = Color(0xFF00212B), surface = Color(0xFF002B36),
            elevatedSurface = Color(0xFF073642), secondarySurface = Color(0xFF0E4554),
            primaryAccent = Color(0xFF2AA198), secondaryAccent = Color(0xFF268BD2),
            success = Color(0xFF859900), warning = Color(0xFFB58900), error = Color(0xFFDC322F),
            textPrimary = Color(0xFFEEE8D5), textSecondary = Color(0xFF93A1A1), border = Color(0xFF1B5260)
        ),
        DevKitThemeSpec(
            id = "retro_amber", name = "Retro Amber CRT", isDark = true,
            background = Color(0xFF0F0B04), surface = Color(0xFF1A1308),
            elevatedSurface = Color(0xFF261C0B), secondarySurface = Color(0xFF332610),
            primaryAccent = Color(0xFFFFB000), secondaryAccent = Color(0xFFFF7A00),
            success = Color(0xFF84CC16), warning = Color(0xFFFACC15), error = Color(0xFFEF4444),
            textPrimary = Color(0xFFFFE7B3), textSecondary = Color(0xFFC29B59), border = Color(0xFF473617)
        ),
        DevKitThemeSpec(
            id = "amoled_black", name = "AMOLED Obsidian", isDark = true,
            background = Color(0xFF000000), surface = Color(0xFF0A0D14),
            elevatedSurface = Color(0xFF121722), secondarySurface = Color(0xFF1B2333),
            primaryAccent = Color(0xFF38BDF8), secondaryAccent = Color(0xFFA855F7),
            success = Color(0xFF22C55E), warning = Color(0xFFF59E0B), error = Color(0xFFF43F5E),
            textPrimary = Color(0xFFFFFFFF), textSecondary = Color(0xFF94A3B8), border = Color(0xFF222B3D)
        ),
        DevKitThemeSpec(
            id = "custom_cobalt", name = "Custom Cobalt Coral", isDark = true,
            background = Color(0xFF0B132B), surface = Color(0xFF1C2541),
            elevatedSurface = Color(0xFF243054), secondarySurface = Color(0xFF3A506B),
            primaryAccent = Color(0xFF5BC0BE), secondaryAccent = Color(0xFFFF6B6B),
            success = Color(0xFF4ADE80), warning = Color(0xFFFBBF24), error = Color(0xFFFB7185),
            textPrimary = Color(0xFFF8FAFC), textSecondary = Color(0xFFA5B4CC), border = Color(0xFF405675)
        )
    )

    fun byId(id: String): DevKitThemeSpec =
        all.firstOrNull { it.id == id } ?: ApexCyberBlue
}
