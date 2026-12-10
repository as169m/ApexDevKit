package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val LocalDevKitTheme = staticCompositionLocalOf { DevKitThemes.ApexCyberBlue }

@Composable
fun MyApplicationTheme(
    themeId: String = DevKitThemes.ApexCyberBlue.id,
    content: @Composable () -> Unit
) {
    val themeSpec = DevKitThemes.byId(themeId)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !themeSpec.isDark
                controller.isAppearanceLightNavigationBars = !themeSpec.isDark
            }
        }
    }

    CompositionLocalProvider(LocalDevKitTheme provides themeSpec) {
        MaterialTheme(
            colorScheme = themeSpec.toColorScheme(),
            typography = Typography,
            content = content
        )
    }
}
