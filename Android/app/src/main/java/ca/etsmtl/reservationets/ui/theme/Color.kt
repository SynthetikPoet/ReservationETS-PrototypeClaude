package ca.etsmtl.reservationets.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// The brand color is a deep blue, on purpose not red: red, yellow and green are kept for crowding, so the
// app's chrome never looks like a "Plein" signal.

/** Material color scheme of the light theme. */
val LightColors = lightColorScheme(
        primary = Color(0xFF00658F),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFC7E7FF),
        onPrimaryContainer = Color(0xFF001E2E),
        secondary = Color(0xFF4F616E),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFD2E5F5),
        onSecondaryContainer = Color(0xFF0B1D29),
        tertiary = Color(0xFF62597C),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFE8DEFF),
        onTertiaryContainer = Color(0xFF1E1635),
        background = Color(0xFFF7F9FC),
        onBackground = Color(0xFF181C20),
        surface = Color(0xFFF7F9FC),
        onSurface = Color(0xFF181C20),
        surfaceVariant = Color(0xFFDDE3EA),
        onSurfaceVariant = Color(0xFF41484D),
        outline = Color(0xFF71787E),
        outlineVariant = Color(0xFFC1C7CE),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002))

/** Material color scheme of the dark theme. */
val DarkColors = darkColorScheme(
        primary = Color(0xFF85CFFF),
        onPrimary = Color(0xFF00344C),
        primaryContainer = Color(0xFF004C6C),
        onPrimaryContainer = Color(0xFFC7E7FF),
        secondary = Color(0xFFB6C9D8),
        onSecondary = Color(0xFF21323E),
        secondaryContainer = Color(0xFF374955),
        onSecondaryContainer = Color(0xFFD2E5F5),
        tertiary = Color(0xFFCCC0E9),
        onTertiary = Color(0xFF332B4B),
        tertiaryContainer = Color(0xFF4A4263),
        onTertiaryContainer = Color(0xFFE8DEFF),
        background = Color(0xFF0F1418),
        onBackground = Color(0xFFDFE3E8),
        surface = Color(0xFF0F1418),
        onSurface = Color(0xFFDFE3E8),
        surfaceVariant = Color(0xFF41484D),
        onSurfaceVariant = Color(0xFFC1C7CE),
        outline = Color(0xFF8B9198),
        outlineVariant = Color(0xFF41484D),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6))

/**
 * Responsibility: the three colors of one status (crowding level or alert severity).
 * @property accent Strong color for icons, bars and borders.
 * @property container Soft background.
 * @property onContainer Text drawn on the container.
 */
@Immutable
data class StatusColor(val accent: Color, val container: Color, val onContainer: Color)

/**
 * Responsibility: the status palette that Material does not have: green / yellow / red and "unavailable".
 * @property calm Green, "Calme".
 * @property moderate Yellow, "Moyen".
 * @property full Red, "Plein".
 * @property unavailable Grey, a room that cannot be used now.
 * @property elevator Elevator on the floor plans.
 * @property route Highlighted route on the floor plans.
 */
@Immutable
data class StatusColors(
    val calm: StatusColor,
    val moderate: StatusColor,
    val full: StatusColor,
    val unavailable: StatusColor,
    val elevator: Color,
    val route: Color,
)

/** Status palette of the light theme. Yellow text uses a dark amber so it stays readable on white. */
val LightStatusColors = StatusColors(
        calm = StatusColor(Color(0xFF1B7F3B), Color(0xFFD4F5DC), Color(0xFF00391A)),
        moderate = StatusColor(Color(0xFF9A6B00), Color(0xFFFFEFB8), Color(0xFF3D2E00)),
        full = StatusColor(Color(0xFFC62828), Color(0xFFFFDAD6), Color(0xFF410002)),
        unavailable = StatusColor(Color(0xFF6F767C), Color(0xFFE3E6EA), Color(0xFF2C3135)),
        elevator = Color(0xFF62597C),
        route = Color(0xFF00658F))

/** Status palette of the dark theme. */
val DarkStatusColors = StatusColors(
        calm = StatusColor(Color(0xFF6FDB8A), Color(0xFF0F5226), Color(0xFFC8F5D2)),
        moderate = StatusColor(Color(0xFFF2C94C), Color(0xFF5A4500), Color(0xFFFFEFB8)),
        full = StatusColor(Color(0xFFFF8A80), Color(0xFF7A1C17), Color(0xFFFFDAD6)),
        unavailable = StatusColor(Color(0xFF9AA1A7), Color(0xFF2C3237), Color(0xFFDDE1E5)),
        elevator = Color(0xFFCCC0E9),
        route = Color(0xFF85CFFF))
