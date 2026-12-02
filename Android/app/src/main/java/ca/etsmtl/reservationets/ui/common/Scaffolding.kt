package ca.etsmtl.reservationets.ui.common

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.ui.theme.ReservationEtsTheme

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Separator between breadcrumb parts, as in the spec: Accueil › Pavillon B › 2e étage. */
const val BREADCRUMB_SEPARATOR = " › "

/** From this width on, screens use two columns (tablets, phones in landscape). */
val WIDE_LAYOUT_MIN_WIDTH = 600.dp

/** Content never grows wider than this, so lines stay readable on large tablets. */
val MAX_CONTENT_WIDTH = 1200.dp

/** Space between the screen edge and its content. */
val SCREEN_PADDING = 16.dp

/**
 * Lays out a screen with a top app bar (back button, title, breadcrumb) above its content.
 * @param title Screen title.
 * @param breadcrumb Path from the home screen, shown under the title (empty to hide it).
 * @param onBack Called by the back button, or null on a top-level screen (no back button).
 * @param actions Icons at the end of the app bar.
 * @param snackbarHostState Snackbars of the screen, or null when it shows none.
 * @param content Screen content; it receives the padding of the app bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenScaffold(
        title: String,
        breadcrumb: List<String>,
        onBack: (() -> Unit)?,
        actions: @Composable RowScope.() -> Unit = {},
        snackbarHostState: SnackbarHostState? = null,
        content: @Composable (PaddingValues) -> Unit) {
    val path = remember(breadcrumb) { breadcrumb.joinToString(BREADCRUMB_SEPARATOR) }
    val pathDescription = stringResource(R.string.breadcrumb_description, path)

    Scaffold(
            // the outer scaffold (bottom navigation) already handles the system bars below
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { snackbarHostState?.let { SnackbarHost(it) } },
            topBar = {
                TopAppBar(
                        title = {
                            Column {
                                Text(title, style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (breadcrumb.isNotEmpty()) {
                                    Text(
                                            text = path,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ReservationEtsTheme.extended.inkSoft,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.semantics { contentDescription = pathDescription })
                                }
                            }
                        },
                        navigationIcon = {
                            if (onBack != null) {
                                IconButton(onClick = onBack) {
                                    Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = stringResource(R.string.action_back))
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                scrolledContainerColor = MaterialTheme.colorScheme.background),
                        actions = actions)
            },
            content = content)
}
