package top.yogiczy.mytv.ui.screens.leanback.settings.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ListItem as TouchListItem
import androidx.compose.material3.ListItemDefaults as TouchListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItemDefaults
import top.yogiczy.mytv.ui.screens.leanback.components.LeanbackQrcodeDialog
import top.yogiczy.mytv.ui.screens.leanback.tablet.LocalTabletControls
import top.yogiczy.mytv.ui.utils.HttpServer
import top.yogiczy.mytv.ui.utils.tvTouchClickable

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LeanbackSettingsCategoryListItem(
    modifier: Modifier = Modifier,
    headlineContent: String,
    supportingContent: String? = null,
    trailingContent: @Composable () -> Unit = {},
    onSelected: (() -> Unit)? = null,
    onLongSelected: (() -> Unit)? = null,
    locK: Boolean = false,
    remoteConfig: Boolean = false,
    checked: Boolean? = null,
) {
    var showServerUrlDialog by remember { mutableStateOf(false) }
    val onClick = onSelected ?: if (remoteConfig) {
        { showServerUrlDialog = true }
    } else null
    val controls: @Composable () -> Unit = {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (checked == null) trailingContent() else Switch(checked, onCheckedChange = null)
            if (locK) Icon(Icons.Default.Lock, null, Modifier.size(16.dp))
            if (remoteConfig) Icon(Icons.AutoMirrored.Default.OpenInNew, null, Modifier.size(16.dp))
        }
    }

    if (LocalTabletControls.current) {
        val action = when {
            onClick == null -> Modifier
            checked != null -> Modifier.toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = { onClick() },
            )
            else -> Modifier.combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongSelected,
            )
        }
        TouchListItem(
            modifier = modifier.clip(MaterialTheme.shapes.medium).then(action),
            headlineContent = { Text(headlineContent) },
            supportingContent = supportingContent?.let { description ->
                { Text(description, maxLines = 3, overflow = TextOverflow.Ellipsis) }
            },
            trailingContent = controls,
            colors = TouchListItemDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp),
            ),
        )
    } else {
        androidx.tv.material3.ListItem(
            selected = false,
            onClick = { onClick?.invoke() },
            onLongClick = onLongSelected,
            colors = ListItemDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp),
            ),
            headlineContent = { androidx.tv.material3.Text(text = headlineContent) },
            trailingContent = controls,
            supportingContent = { supportingContent?.let { androidx.tv.material3.Text(it) } },
            modifier = modifier.tvTouchClickable(
                onClick = { onClick?.invoke() },
                onLongClick = onLongSelected,
            ),
        )
    }

    LeanbackQrcodeDialog(
        text = HttpServer.serverUrl,
        description = "扫码前往设置页面",
        showDialogProvider = { showServerUrlDialog },
        onDismissRequest = { showServerUrlDialog = false },
    )
}

@Composable
fun LeanbackSettingsCategoryListItem(
    modifier: Modifier = Modifier,
    headlineContent: String,
    supportingContent: String? = null,
    trailingContent: String,
    onSelected: (() -> Unit)? = null,
    onLongSelected: (() -> Unit)? = null,
    locK: Boolean = false,
    remoteConfig: Boolean = false,
) {
    LeanbackSettingsCategoryListItem(
        modifier = modifier,
        headlineContent = headlineContent,
        supportingContent = supportingContent,
        trailingContent = {
            if (LocalTabletControls.current) Text(trailingContent)
            else androidx.tv.material3.Text(trailingContent)
        },
        onSelected = onSelected,
        onLongSelected = onLongSelected,
        locK = locK,
        remoteConfig = remoteConfig,
    )
}
