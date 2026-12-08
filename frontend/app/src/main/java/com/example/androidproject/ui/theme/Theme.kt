package com.example.androidproject.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

// Sötét és világos színséma (tartalék, ha a dinamikus szín nem elérhető).
private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40,
)

/**
 * Az app témája: a rendszer beállítása szerint sötét vagy világos, Android 12+ eszközön a háttérkép színeiből képzett dinamikus színekkel.
 * Ez köré van csomagolva az összes képernyő (MainActivity).
 */
@Composable
fun AndroidProjectTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // A dinamikus szín Android 12-től érhető el
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    // Színséma kiválasztása: dinamikus szín, ha elérhető, egyébként a sötét vagy a világos séma.
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}