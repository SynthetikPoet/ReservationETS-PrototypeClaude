package ca.etsmtl.reservationets.ui.theme

import ca.etsmtl.reservationets.domain.CrowdingLevel
import ca.etsmtl.reservationets.domain.model.AlertSeverity

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

private val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }
private val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

/** Corner of tiles and plan elements (2 px in DESIGN.md is 4 dp here). Chips and the status badge use CircleShape. */
val TileShape = RoundedCornerShape(4.dp)

private val AppShapes = Shapes(
        extraSmall = TileShape,
        small = TileShape,
        medium = TileShape,
        large = TileShape,
        extraLarge = TileShape)

/** Weight of the ink outlines that give structure instead of shadows. */
val OutlineWidth = 1.5.dp

/**
 * Applies the app's light or dark theme, including the extended tokens and the status palette.
 * @param isDark Whether to use the dark theme (follows the system by default).
 * @param content The themed content.
 */
@Composable
fun ReservationEtsTheme(isDark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(
            LocalStatusColors provides if (isDark) DarkStatusColors else LightStatusColors,
            LocalExtendedColors provides if (isDark) DarkExtendedColors else LightExtendedColors) {
        MaterialTheme(
                colorScheme = if (isDark) DarkColors else LightColors,
                typography = AppTypography,
                shapes = AppShapes,
                content = content)
    }
}

/**
 * Responsibility: access to the extended tokens, like MaterialTheme.colorScheme.
 * Usage: `ReservationEtsTheme.extended.inkSoft`.
 */
object ReservationEtsTheme {
    /** The extended tokens (ink, inkSoft, rule, brand, route, calm, busy, onBusy, full) of the current theme. */
    val extended: ExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalExtendedColors.current
}

/**
 * Responsibility: access to the status palette from any composable, like MaterialTheme.colorScheme.
 */
object AppTheme {
    /** The status palette of the current theme. */
    val statusColors: StatusColors
        @Composable
        @ReadOnlyComposable
        get() = LocalStatusColors.current

    /**
     * Gets the colors of a crowding level.
     * @param level The level.
     * @return Green, yellow or red.
     */
    @Composable
    @ReadOnlyComposable
    fun crowdingColor(level: CrowdingLevel): StatusColor = when (level) {
        CrowdingLevel.CALM -> statusColors.calm
        CrowdingLevel.MODERATE -> statusColors.moderate
        CrowdingLevel.FULL -> statusColors.full
    }

    /**
     * Gets the colors of an alert severity.
     * @param severity The severity.
     * @return Red for critical, yellow for warning, blue (route) for information.
     */
    @Composable
    @ReadOnlyComposable
    fun severityColor(severity: AlertSeverity): StatusColor = when (severity) {
        AlertSeverity.CRITICAL -> statusColors.full
        AlertSeverity.WARNING -> statusColors.moderate
        AlertSeverity.INFO -> StatusColor(
                ReservationEtsTheme.extended.route,
                MaterialTheme.colorScheme.tertiaryContainer,
                MaterialTheme.colorScheme.onTertiaryContainer)
    }
}
