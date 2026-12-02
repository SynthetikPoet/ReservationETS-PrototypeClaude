package ca.etsmtl.reservationets.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Tokens of shared/DESIGN.md. Brand red is for primary buttons and the brand mark only; red/yellow/green
// belong to crowding.

private val PaperLight = Color(0xFFEEF1F4)
private val SurfaceLight = Color(0xFFFFFFFF)
private val InkLight = Color(0xFF12202E)
private val InkSoftLight = Color(0xFF52606F)
private val RuleLight = Color(0xFFCBD3DC)

private val PaperDark = Color(0xFF0E1621)
private val SurfaceDark = Color(0xFF162232)
private val InkDark = Color(0xFFE8EEF5)
private val InkSoftDark = Color(0xFF9FB0C2)
private val RuleDark = Color(0xFF2A3A4E)

/** Material color scheme of the light theme (DESIGN.md, light column). */
val LightColors = lightColorScheme(
        primary = Color(0xFFC8102E),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFBE3E7),
        onPrimaryContainer = InkLight,
        secondary = InkLight,
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDDE4EB),
        onSecondaryContainer = InkLight,
        tertiary = Color(0xFF1D5FD1),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFDCE7FA),
        onTertiaryContainer = InkLight,
        background = PaperLight,
        onBackground = InkLight,
        surface = SurfaceLight,
        onSurface = InkLight,
        surfaceVariant = Color(0xFFE3E8ED),
        onSurfaceVariant = InkSoftLight,
        surfaceTint = Color.Transparent,
        surfaceContainerLowest = SurfaceLight,
        surfaceContainerLow = SurfaceLight,
        surfaceContainer = SurfaceLight,
        surfaceContainerHigh = Color(0xFFE6EAEF),
        surfaceContainerHighest = Color(0xFFDDE3E9),
        outline = InkLight,
        outlineVariant = RuleLight,
        error = Color(0xFFD92D20),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFBE1DE),
        onErrorContainer = Color(0xFF5C0F09))

/** Material color scheme of the dark theme (DESIGN.md, dark column). */
val DarkColors = darkColorScheme(
        primary = Color(0xFFFF4D63),
        onPrimary = Color(0xFF0E1621),
        primaryContainer = Color(0xFF4A1A25),
        onPrimaryContainer = InkDark,
        secondary = InkDark,
        onSecondary = PaperDark,
        secondaryContainer = Color(0xFF243448),
        onSecondaryContainer = InkDark,
        tertiary = Color(0xFF6FA0FF),
        onTertiary = PaperDark,
        tertiaryContainer = Color(0xFF1B2F55),
        onTertiaryContainer = InkDark,
        background = PaperDark,
        onBackground = InkDark,
        surface = SurfaceDark,
        onSurface = InkDark,
        surfaceVariant = Color(0xFF1E2D40),
        onSurfaceVariant = InkSoftDark,
        surfaceTint = Color.Transparent,
        surfaceContainerLowest = PaperDark,
        surfaceContainerLow = SurfaceDark,
        surfaceContainer = SurfaceDark,
        surfaceContainerHigh = Color(0xFF1E2D40),
        surfaceContainerHighest = Color(0xFF263749),
        outline = InkDark,
        outlineVariant = RuleDark,
        error = Color(0xFFFF6B5E),
        onError = PaperDark,
        errorContainer = Color(0xFF5A1D18),
        onErrorContainer = InkDark)

/**
 * Responsibility: the DESIGN.md tokens that Material's ColorScheme has no slot for.
 * @property ink Text, plan lines and outlines.
 * @property inkSoft Secondary text.
 * @property rule Hairlines and dividers.
 * @property brand Primary buttons and the brand mark.
 * @property route Itinerary line, links, focus ring.
 * @property calm Green, crowding "Calme".
 * @property busy Yellow, crowding "Moyen".
 * @property onBusy Text on [busy] (ink in light mode, paper in dark mode).
 * @property full Red, crowding "Plein".
 * @property paper Page background.
 */
@Immutable
data class ExtendedColors(
    val ink: Color,
    val inkSoft: Color,
    val rule: Color,
    val brand: Color,
    val route: Color,
    val calm: Color,
    val busy: Color,
    val onBusy: Color,
    val full: Color,
    val paper: Color,
)

/** Extended tokens of the light theme. */
val LightExtendedColors = ExtendedColors(
        ink = InkLight, inkSoft = InkSoftLight, rule = RuleLight, brand = Color(0xFFC8102E),
        route = Color(0xFF1D5FD1), calm = Color(0xFF1F8A4C), busy = Color(0xFFF2B705), onBusy = InkLight,
        full = Color(0xFFD92D20), paper = PaperLight)

/** Extended tokens of the dark theme. */
val DarkExtendedColors = ExtendedColors(
        ink = InkDark, inkSoft = InkSoftDark, rule = RuleDark, brand = Color(0xFFFF4D63),
        route = Color(0xFF6FA0FF), calm = Color(0xFF3DD27A), busy = Color(0xFFFFD23F), onBusy = PaperDark,
        full = Color(0xFFFF6B5E), paper = PaperDark)

/**
 * Responsibility: the three colors of one status (crowding level or alert severity).
 * @property accent Strong color for icons, bars and borders.
 * @property container Soft background.
 * @property onContainer Text drawn on the container.
 */
@Immutable
data class StatusColor(val accent: Color, val container: Color, val onContainer: Color)

/**
 * Responsibility: status colors derived from the tokens, kept for the screens that already use them.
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

/** Status palette of the light theme: accents are the tokens, containers are soft tints readable under ink. */
val LightStatusColors = StatusColors(
        calm = StatusColor(Color(0xFF1F8A4C), Color(0xFFDDF1E5), InkLight),
        moderate = StatusColor(Color(0xFFF2B705), Color(0xFFFBF0C6), InkLight),
        full = StatusColor(Color(0xFFD92D20), Color(0xFFFBE1DE), InkLight),
        unavailable = StatusColor(InkSoftLight, Color(0xFFE3E7EC), InkLight),
        elevator = InkSoftLight,
        route = Color(0xFF1D5FD1))

/** Status palette of the dark theme. */
val DarkStatusColors = StatusColors(
        calm = StatusColor(Color(0xFF3DD27A), Color(0xFF123B28), InkDark),
        moderate = StatusColor(Color(0xFFFFD23F), Color(0xFF433A14), InkDark),
        full = StatusColor(Color(0xFFFF6B5E), Color(0xFF4D1F1C), InkDark),
        unavailable = StatusColor(InkSoftDark, Color(0xFF1E2D40), InkDark),
        elevator = InkSoftDark,
        route = Color(0xFF6FA0FF))
