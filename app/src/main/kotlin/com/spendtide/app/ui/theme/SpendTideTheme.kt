@file:Suppress("FunctionNaming", "MagicNumber")

package com.spendtide.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spendtide.app.domain.preferences.ThemeMode

private val lightPrimary = Color(0xFF006A6A)
private val lightOnPrimary = Color(0xFFFFFFFF)
private val lightPrimaryContainer = Color(0xFF9CF6F6)
private val lightOnPrimaryContainer = Color(0xFF002020)
private val lightSecondary = Color(0xFF4A6363)
private val lightOnSecondary = Color(0xFFFFFFFF)
private val lightSecondaryContainer = Color(0xFFCCE8E7)
private val lightOnSecondaryContainer = Color(0xFF051F1F)
private val lightTertiary = Color(0xFF4B607C)
private val lightOnTertiary = Color(0xFFFFFFFF)
private val lightTertiaryContainer = Color(0xFFD3E4FF)
private val lightOnTertiaryContainer = Color(0xFF041C35)
private val lightBackground = Color(0xFFFAFDFC)
private val lightOnBackground = Color(0xFF191C1C)
private val lightSurface = Color(0xFFFAFDFC)
private val lightOnSurface = Color(0xFF191C1C)
private val lightSurfaceVariant = Color(0xFFDAE5E4)
private val lightOnSurfaceVariant = Color(0xFF3F4948)
private val lightOutline = Color(0xFF6F7979)
private val lightOutlineVariant = Color(0xFFBEC9C8)
private val lightError = Color(0xFFBA1A1A)
private val lightOnError = Color(0xFFFFFFFF)
private val lightErrorContainer = Color(0xFFFFDAD6)
private val lightOnErrorContainer = Color(0xFF410002)
private val lightSurfaceContainerLowest = Color(0xFFFFFFFF)
private val lightSurfaceContainerLow = Color(0xFFF4F7F6)
private val lightSurfaceContainer = Color(0xFFEEF1F0)
private val lightSurfaceContainerHigh = Color(0xFFE8ECEB)
private val lightSurfaceContainerHighest = Color(0xFFE2E6E5)
private val lightInverseSurface = Color(0xFF2D3131)
private val lightInverseOnSurface = Color(0xFFEFF1F0)
private val lightInversePrimary = Color(0xFF80D5D5)

private val darkPrimary = Color(0xFF80D5D5)
private val darkOnPrimary = Color(0xFF003738)
private val darkPrimaryContainer = Color(0xFF004F50)
private val darkOnPrimaryContainer = Color(0xFF9CF6F6)
private val darkSecondary = Color(0xFFB1CCCB)
private val darkOnSecondary = Color(0xFF1C3535)
private val darkSecondaryContainer = Color(0xFF334B4B)
private val darkOnSecondaryContainer = Color(0xFFCCE8E7)
private val darkTertiary = Color(0xFFB3C7E8)
private val darkOnTertiary = Color(0xFF1C314C)
private val darkTertiaryContainer = Color(0xFF334863)
private val darkOnTertiaryContainer = Color(0xFFD3E4FF)
private val darkBackground = Color(0xFF191C1C)
private val darkOnBackground = Color(0xFFE0E3E2)
private val darkSurface = Color(0xFF191C1C)
private val darkOnSurface = Color(0xFFE0E3E2)
private val darkSurfaceVariant = Color(0xFF3F4948)
private val darkOnSurfaceVariant = Color(0xFFBEC9C8)
private val darkOutline = Color(0xFF899393)
private val darkOutlineVariant = Color(0xFF3F4948)
private val darkError = Color(0xFFFFB4AB)
private val darkOnError = Color(0xFF690005)
private val darkErrorContainer = Color(0xFF93000A)
private val darkOnErrorContainer = Color(0xFFFFDAD6)
private val darkSurfaceContainerLowest = Color(0xFF0C1010)
private val darkSurfaceContainerLow = Color(0xFF202424)
private val darkSurfaceContainer = Color(0xFF242828)
private val darkSurfaceContainerHigh = Color(0xFF2C3030)
private val darkSurfaceContainerHighest = Color(0xFF363A3A)
private val darkInverseSurface = Color(0xFFE0E3E2)
private val darkInverseOnSurface = Color(0xFF2D3131)
private val darkInversePrimary = Color(0xFF006A6A)

private val tideTypography =
    Typography(
        headlineLarge =
            TextStyle(
                fontSize = 32.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.25).sp,
                fontFeatureSettings = "tnum",
            ),
        headlineMedium =
            TextStyle(
                fontSize = 28.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
            ),
        titleLarge =
            TextStyle(
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.sp,
                fontFeatureSettings = "tnum",
            ),
        titleMedium =
            TextStyle(
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.1.sp,
            ),
        titleSmall =
            TextStyle(
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.1.sp,
            ),
        bodyLarge =
            TextStyle(
                fontSize = 16.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.1.sp,
            ),
        bodyMedium =
            TextStyle(
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.1.sp,
            ),
        bodySmall =
            TextStyle(
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.2.sp,
            ),
        labelLarge =
            TextStyle(
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.1.sp,
            ),
        labelMedium =
            TextStyle(
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.3.sp,
            ),
        labelSmall =
            TextStyle(
                fontSize = 11.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.3.sp,
            ),
    )

private val tideShapes =
    Shapes(
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(28.dp),
    )

private val tideLightColorScheme =
    lightColorScheme(
        primary = lightPrimary,
        onPrimary = lightOnPrimary,
        primaryContainer = lightPrimaryContainer,
        onPrimaryContainer = lightOnPrimaryContainer,
        secondary = lightSecondary,
        onSecondary = lightOnSecondary,
        secondaryContainer = lightSecondaryContainer,
        onSecondaryContainer = lightOnSecondaryContainer,
        tertiary = lightTertiary,
        onTertiary = lightOnTertiary,
        tertiaryContainer = lightTertiaryContainer,
        onTertiaryContainer = lightOnTertiaryContainer,
        background = lightBackground,
        onBackground = lightOnBackground,
        surface = lightSurface,
        onSurface = lightOnSurface,
        surfaceVariant = lightSurfaceVariant,
        onSurfaceVariant = lightOnSurfaceVariant,
        outline = lightOutline,
        outlineVariant = lightOutlineVariant,
        error = lightError,
        onError = lightOnError,
        errorContainer = lightErrorContainer,
        onErrorContainer = lightOnErrorContainer,
        surfaceContainerLowest = lightSurfaceContainerLowest,
        surfaceContainerLow = lightSurfaceContainerLow,
        surfaceContainer = lightSurfaceContainer,
        surfaceContainerHigh = lightSurfaceContainerHigh,
        surfaceContainerHighest = lightSurfaceContainerHighest,
        inverseSurface = lightInverseSurface,
        inverseOnSurface = lightInverseOnSurface,
        inversePrimary = lightInversePrimary,
    )

private val tideDarkColorScheme =
    darkColorScheme(
        primary = darkPrimary,
        onPrimary = darkOnPrimary,
        primaryContainer = darkPrimaryContainer,
        onPrimaryContainer = darkOnPrimaryContainer,
        secondary = darkSecondary,
        onSecondary = darkOnSecondary,
        secondaryContainer = darkSecondaryContainer,
        onSecondaryContainer = darkOnSecondaryContainer,
        tertiary = darkTertiary,
        onTertiary = darkOnTertiary,
        tertiaryContainer = darkTertiaryContainer,
        onTertiaryContainer = darkOnTertiaryContainer,
        background = darkBackground,
        onBackground = darkOnBackground,
        surface = darkSurface,
        onSurface = darkOnSurface,
        surfaceVariant = darkSurfaceVariant,
        onSurfaceVariant = darkOnSurfaceVariant,
        outline = darkOutline,
        outlineVariant = darkOutlineVariant,
        error = darkError,
        onError = darkOnError,
        errorContainer = darkErrorContainer,
        onErrorContainer = darkOnErrorContainer,
        surfaceContainerLowest = darkSurfaceContainerLowest,
        surfaceContainerLow = darkSurfaceContainerLow,
        surfaceContainer = darkSurfaceContainer,
        surfaceContainerHigh = darkSurfaceContainerHigh,
        surfaceContainerHighest = darkSurfaceContainerHighest,
        inverseSurface = darkInverseSurface,
        inverseOnSurface = darkInverseOnSurface,
        inversePrimary = darkInversePrimary,
    )

@Composable
fun SpendTideTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }

            darkTheme -> {
                tideDarkColorScheme
            }

            else -> {
                tideLightColorScheme
            }
        }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = tideTypography,
        shapes = tideShapes,
        content = content,
    )
}

internal fun resolveDarkTheme(
    mode: ThemeMode,
    systemDark: Boolean,
): Boolean =
    when (mode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
