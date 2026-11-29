package top.yogiczy.mytv.ui.screens.leanback.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import top.yogiczy.mytv.ui.screens.leanback.settings.components.LeanbackSettingsCategoryContent

@Composable
internal fun TabletSettingsScreen(
    modifier: Modifier,
    category: LeanbackSettingsCategories,
    onCategorySelected: (LeanbackSettingsCategories) -> Unit,
    onClose: () -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val useRail = maxWidth >= 760.dp
        val padding = if (useRail) 24.dp else 16.dp
        val categories = LeanbackSettingsCategories.entries
        val state = rememberLazyListState(categories.indexOf(category))

        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = padding, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    Text("返回", modifier = Modifier.padding(start = 6.dp))
                }
                Text("设置", style = MaterialTheme.typography.titleLarge)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (useRail) {
                Row(Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier
                            .width(208.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp)),
                        state = state,
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(categories, key = { it.name }) { item ->
                            TabletSettingsCategoryButton(
                                modifier = Modifier.fillMaxWidth(),
                                category = item,
                                selected = item == category,
                                onClick = { onCategorySelected(item) },
                            )
                        }
                    }
                    LeanbackSettingsCategoryContent(
                        modifier = Modifier.weight(1f).fillMaxHeight().padding(padding),
                        focusedCategoryProvider = { category },
                    )
                }
            } else {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    state = state,
                    contentPadding = PaddingValues(horizontal = padding, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(categories, key = { it.name }) { item ->
                        TabletSettingsCategoryButton(
                            category = item,
                            selected = item == category,
                            onClick = { onCategorySelected(item) },
                        )
                    }
                }
                LeanbackSettingsCategoryContent(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = padding, vertical = 8.dp),
                    focusedCategoryProvider = { category },
                )
            }
        }
    }
}

@Composable
private fun TabletSettingsCategoryButton(
    category: LeanbackSettingsCategories,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier.semantics { this.selected = selected },
        colors = if (selected) {
            ButtonDefaults.textButtonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        } else {
            ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
        },
        contentPadding = PaddingValues(horizontal = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(category.icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(category.title)
        }
    }
}
