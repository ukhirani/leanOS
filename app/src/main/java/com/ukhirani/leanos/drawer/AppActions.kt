package com.ukhirani.leanos.drawer

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.ukhirani.leanos.R
import com.ukhirani.leanos.platform.InstalledApp
import com.ukhirani.leanos.ui.springPress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** One entry in an app's long-press menu (favorite, hide, daily limit, app info, uninstall). */
data class AppAction(val label: String, val run: () -> Unit)

/**
 * Tap and long-press for an app. Handling the long-press here consumes it, so the home screen's
 * empty-space long-press never fires too.
 */
fun Modifier.appPress(onClick: () -> Unit, onLongPress: () -> Unit): Modifier = composed {
    springPress(onClick, onLongPress, stringResource(R.string.app_open), stringResource(R.string.app_options))
}

/** Whether [AppIcon]s draw in grayscale; provided once from the settings at the root. */
val LocalGrayscaleIcons = staticCompositionLocalOf { true }

private val grayscale = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/** [app]'s icon, loaded off the main thread. Grayscale is a draw-time filter, not a new bitmap. */
@Composable
fun AppIcon(app: InstalledApp, icon: (InstalledApp) -> ImageBitmap?, size: Dp) {
    val bitmap by produceState<ImageBitmap?>(null, app) { value = withContext(Dispatchers.IO) { icon(app) } }
    val filter = if (LocalGrayscaleIcons.current) grayscale else null
    Box(Modifier.size(size)) {
        bitmap?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize(), colorFilter = filter) }
    }
}

/** Splits [apps] into rows of [columns], filled left to right: Phone Messages / Camera Maps. */
fun <T> favoriteRows(apps: List<T>, columns: Int): List<List<T>> = apps.chunked(columns.coerceIn(1, 2))

/**
 * The favorites: plain app names in [textColor], one or two columns, an optional small icon before each.
 * With one column [centered] centers the names; with two, each column stays left-aligned.
 */
@Composable
fun FavoritesRow(
    apps: List<InstalledApp>,
    icon: (InstalledApp) -> ImageBitmap?,
    onLaunch: (InstalledApp) -> Unit,
    onMenu: (InstalledApp) -> Unit,
    iconSize: Dp = 24.dp,
    modifier: Modifier = Modifier,
    showIcons: Boolean = false,
    columns: Int = 1,
    centered: Boolean = false,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val single = columns < 2
    val style = MaterialTheme.typography.titleLarge.copy(fontSize = if (single) 24.sp else 22.sp)
    Column(modifier.fillMaxWidth()) {
        favoriteRows(apps, columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (single && centered) Arrangement.Center else Arrangement.Start) {
                row.forEach { app ->
                    Row(
                        (if (single) Modifier else Modifier.weight(1f))
                            .heightIn(min = 52.dp)
                            .appPress(onClick = { onLaunch(app) }, onLongPress = { onMenu(app) }),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (showIcons) AppIcon(app, icon, iconSize)
                        Text(app.label, style = style, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** The per-app long-press menu, as a bottom sheet listing [actions]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppActionsSheet(app: InstalledApp, actions: List<AppAction>, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            app.label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        Column(Modifier.padding(bottom = 24.dp)) {
            actions.forEach { action ->
                Text(
                    action.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable { onDismiss(); action.run() }
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                )
            }
        }
    }
}
