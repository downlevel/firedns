package dev.downlevel.firedns.ui.settings

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import dev.downlevel.firedns.R
import dev.downlevel.firedns.data.AppFilter
import dev.downlevel.firedns.data.AppFilterMode
import dev.downlevel.firedns.data.InstalledApp
import dev.downlevel.firedns.ui.components.FireFocus
import dev.downlevel.firedns.ui.components.SwitchSettingsRow
import dev.downlevel.firedns.ui.components.screenPadding
import dev.downlevel.firedns.ui.theme.FireDnsColors

private val IconSize = 40.dp

/**
 * Which apps use FireDNS. In both modes a switch that is on means "this app uses FireDNS".
 * [apps] is `null` while loading.
 */
@Composable
fun AppsScreen(
    filter: AppFilter,
    apps: List<InstalledApp>?,
    loadIcon: suspend (packageName: String, sizePx: Int) -> Bitmap?,
    onModeChange: (AppFilterMode) -> Unit,
    onAppChange: (packageName: String, uses: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val modeFocus = remember { FocusRequester() }
    Column(modifier.fillMaxSize().screenPadding()) {
        Text(stringResource(R.string.settings_apps), style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(20.dp))
        Row(Modifier.widthIn(max = 760.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppFilterMode.entries.forEach { mode ->
                ModeOption(
                    label = stringResource(mode.label),
                    selected = mode == filter.mode,
                    onClick = { onModeChange(mode) },
                    modifier = Modifier
                        .weight(1f)
                        .then(if (mode == filter.mode) Modifier.focusRequester(modeFocus) else Modifier)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(hint(filter, apps)),
            style = MaterialTheme.typography.bodyMedium,
            color = FireDnsColors.TextSecondary,
            modifier = Modifier.widthIn(max = 760.dp)
        )
        if (filter.mode != AppFilterMode.ALL && apps != null) {
            val (system, user) = remember(apps) { apps.partition { it.isSystem } }
            LazyColumn(
                modifier = Modifier.weight(1f).widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                // Room for the focus scale, otherwise the first and last rows get clipped.
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                section(R.string.apps_section_user, user, filter, loadIcon, onAppChange)
                section(R.string.apps_section_system, system, filter, loadIcon, onAppChange)
            }
        }
    }
    LaunchedEffect(Unit) { modeFocus.requestFocus() }
}

private val AppFilterMode.label: Int
    get() = when (this) {
        AppFilterMode.ALL -> R.string.apps_mode_all
        AppFilterMode.EXCLUDE -> R.string.apps_mode_exclude
        AppFilterMode.INCLUDE -> R.string.apps_mode_include
    }

private fun hint(filter: AppFilter, apps: List<InstalledApp>?): Int = when {
    filter.mode == AppFilterMode.ALL -> R.string.apps_hint_all
    apps == null -> R.string.apps_loading
    filter.mode == AppFilterMode.EXCLUDE -> R.string.apps_hint_exclude
    apps.none { filter.uses(it.packageName) } -> R.string.apps_hint_include_empty
    else -> R.string.apps_hint_include
}

private fun LazyListScope.section(
    title: Int,
    apps: List<InstalledApp>,
    filter: AppFilter,
    loadIcon: suspend (String, Int) -> Bitmap?,
    onAppChange: (String, Boolean) -> Unit
) {
    if (apps.isEmpty()) return
    item(key = title) {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
    items(apps, key = { it.packageName }) { app ->
        SwitchSettingsRow(
            title = app.label,
            description = null,
            checked = filter.uses(app.packageName),
            onCheckedChange = { onAppChange(app.packageName, it) },
            leading = { AppIcon(app.packageName, loadIcon) }
        )
    }
}

@Composable
private fun AppIcon(packageName: String, loadIcon: suspend (String, Int) -> Bitmap?) {
    val sizePx = with(LocalDensity.current) { IconSize.roundToPx() }
    var icon by remember(packageName) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(packageName) { icon = loadIcon(packageName, sizePx) }
    Box(Modifier.size(IconSize)) {
        icon?.let { Image(it.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize()) }
    }
}

@Composable
private fun ModeOption(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        onClick = onClick,
        modifier = modifier.semantics {
            role = Role.RadioButton
            this.selected = selected
        },
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = FireFocus.colors(content = if (selected) FireDnsColors.Fire else FireDnsColors.TextPrimary),
        border = FireFocus.border(
            shape,
            idle = if (selected) Border(BorderStroke(2.dp, FireDnsColors.Fire), shape = shape) else Border.None
        ),
        scale = FireFocus.scale(focused = 1.02f)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)
        )
    }
}
