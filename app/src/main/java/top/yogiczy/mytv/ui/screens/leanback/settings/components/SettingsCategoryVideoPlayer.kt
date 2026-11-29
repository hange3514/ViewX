package top.yogiczy.mytv.ui.screens.leanback.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.foundation.lazy.list.TvLazyColumn
import top.yogiczy.mytv.ui.screens.leanback.settings.LeanbackSettingsViewModel
import top.yogiczy.mytv.ui.screens.leanback.tablet.LocalTabletControls
import top.yogiczy.mytv.ui.theme.LeanbackTheme
import top.yogiczy.mytv.ui.utils.SP
import top.yogiczy.mytv.utils.humanizeMs

@Composable
fun LeanbackSettingsCategoryVideoPlayer(
    modifier: Modifier = Modifier,
    settingsViewModel: LeanbackSettingsViewModel = viewModel(),
) {
    val tablet = LocalTabletControls.current
    TvLazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 10.dp),
    ) {
        item {
            var showRatioPicker by remember { mutableStateOf(false) }
            val ratios = SP.VideoPlayerAspectRatio.entries
            fun label(ratio: SP.VideoPlayerAspectRatio) = when (ratio) {
                SP.VideoPlayerAspectRatio.ORIGINAL -> "原始"
                SP.VideoPlayerAspectRatio.SIXTEEN_NINE -> "16:9"
                SP.VideoPlayerAspectRatio.FOUR_THREE -> "4:3"
                SP.VideoPlayerAspectRatio.AUTO -> "自动拉伸"
            }
            LeanbackSettingsCategoryListItem(
                headlineContent = "全局画面比例",
                trailingContent = label(settingsViewModel.videoPlayerAspectRatio),
                onSelected = {
                    if (tablet) {
                        showRatioPicker = true
                    } else {
                        val current = ratios.indexOf(settingsViewModel.videoPlayerAspectRatio)
                        settingsViewModel.videoPlayerAspectRatio = ratios[(current + 1) % ratios.size]
                    }
                },
            )
            if (tablet) {
                LeanbackSettingsValueSelectDialog(
                    showDialogProvider = { showRatioPicker },
                    onDismissRequest = { showRatioPicker = false },
                    title = "全局画面比例",
                    options = ratios.map { label(it) to it },
                    currentValueProvider = { settingsViewModel.videoPlayerAspectRatio },
                    onSelected = { settingsViewModel.videoPlayerAspectRatio = it },
                )
            }
        }


        item {
            var showDialog by remember { mutableStateOf(false) }

            LeanbackSettingsCategoryListItem(
                headlineContent = "播放器加载超时",
                supportingContent = "影响超时换源、断线重连",
                trailingContent = settingsViewModel.videoPlayerLoadTimeout.humanizeMs(),
                onSelected = { showDialog = true },
            )

            LeanbackSettingsValueSelectDialog(
                showDialogProvider = { showDialog },
                onDismissRequest = { showDialog = false },
                title = "播放器加载超时",
                options = listOf(5L, 10L, 15L, 20L, 30L).map { "${it}秒" to it * 1000 },
                currentValueProvider = { settingsViewModel.videoPlayerLoadTimeout },
                onSelected = { settingsViewModel.videoPlayerLoadTimeout = it },
            )
        }

        item {
            LeanbackSettingsCategoryListItem(
                headlineContent = "播放器自定义UA",
                supportingContent = settingsViewModel.videoPlayerUserAgent,
                remoteConfig = true,
            )
        }

    }
}

@Preview
@Composable
private fun LeanbackSettingsCategoryHttpPreview() {
    SP.init(LocalContext.current)
    LeanbackTheme {
        LeanbackSettingsCategoryVideoPlayer(
            modifier = Modifier.padding(20.dp),
        )
    }
}
