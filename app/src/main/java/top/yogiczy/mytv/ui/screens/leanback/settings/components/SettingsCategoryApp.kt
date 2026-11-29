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
import top.yogiczy.mytv.ui.screens.leanback.toast.LeanbackToastState
import top.yogiczy.mytv.ui.screens.leanback.update.LeanBackUpdateViewModel
import top.yogiczy.mytv.ui.theme.LeanbackTheme
import top.yogiczy.mytv.ui.utils.LiveSettingsBus
import top.yogiczy.mytv.ui.utils.SP

@Composable
fun LeanbackSettingsCategoryApp(
    modifier: Modifier = Modifier,
    settingsViewModel: LeanbackSettingsViewModel = viewModel(),
    updateViewModel: LeanBackUpdateViewModel = viewModel(),
) {

    TvLazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 10.dp),
    ) {
        item {
            LeanbackSettingsCategoryListItem(
                headlineContent = "开机自启",
                supportingContent = "请确保当前设备支持该功能",
                checked = settingsViewModel.appBootLaunch,
                onSelected = {
                    settingsViewModel.appBootLaunch = !settingsViewModel.appBootLaunch
                },
            )
        }

        item {
            val tablet = LocalTabletControls.current
            var showModePicker by remember { mutableStateOf(false) }
            val modes = SP.AppDeviceDisplayType.entries
            fun label(type: SP.AppDeviceDisplayType) = when (type) {
                SP.AppDeviceDisplayType.AUTO -> "自动（推荐）"
                SP.AppDeviceDisplayType.LEANBACK -> "电视"
                SP.AppDeviceDisplayType.PAD -> "平板"
                SP.AppDeviceDisplayType.MOBILE -> "手机"
            }
            fun defaultRatio(type: SP.AppDeviceDisplayType) = when (type) {
                SP.AppDeviceDisplayType.AUTO,
                SP.AppDeviceDisplayType.LEANBACK -> 1f
                SP.AppDeviceDisplayType.PAD -> 1.1f
                SP.AppDeviceDisplayType.MOBILE -> 1.3f
            }
            val selectMode: (SP.AppDeviceDisplayType) -> Unit = { next ->
                val current = settingsViewModel.appDeviceDisplayType
                if (current != next) {
                    if (SP.uiDensityScaleRatio == defaultRatio(current)) {
                        settingsViewModel.uiDensityScaleRatio = defaultRatio(next)
                    }
                    settingsViewModel.appDeviceDisplayType = next
                    LeanbackToastState.I.showToast("显示模式已切换，正在刷新...")
                    LiveSettingsBus.recreateAppRequests.tryEmit(Unit)
                }
            }

            LeanbackSettingsCategoryListItem(
                headlineContent = "显示模式",
                supportingContent = if (tablet) "自动识别设备，也可手动选择布局"
                else "按确认键切换显示模式",
                trailingContent = if (tablet && settingsViewModel.appDeviceDisplayType == SP.AppDeviceDisplayType.AUTO)
                    "自动" else label(settingsViewModel.appDeviceDisplayType),
                onSelected = {
                    if (tablet) {
                        showModePicker = true
                    } else {
                        val current = settingsViewModel.appDeviceDisplayType
                        selectMode(modes[(current.ordinal + 1) % modes.size])
                    }
                },
            )

            if (tablet) {
                LeanbackSettingsValueSelectDialog(
                    showDialogProvider = { showModePicker },
                    onDismissRequest = { showModePicker = false },
                    title = "显示模式",
                    options = (listOf(SP.AppDeviceDisplayType.AUTO) + modes.filter {
                        it != SP.AppDeviceDisplayType.AUTO
                    }).map { label(it) to it },
                    currentValueProvider = { settingsViewModel.appDeviceDisplayType },
                    onSelected = selectMode,
                )
            }
        }

        item {
            LeanbackSettingsCategoryListItem(
                headlineContent = "应用更新",
                supportingContent = "最新版本：v${updateViewModel.latestRelease.version}",
                trailingContent = if (updateViewModel.isUpdateAvailable) "发现新版本" else "无更新",
                onSelected = {
                    if (updateViewModel.isUpdateAvailable)
                        updateViewModel.showDialog = true
                },
            )
        }
    }
}

@Preview
@Composable
private fun LeanbackSettingsCategoryAppPreview() {
    SP.init(LocalContext.current)
    LeanbackTheme {
        LeanbackSettingsCategoryApp(
            modifier = Modifier.padding(20.dp),
            settingsViewModel = LeanbackSettingsViewModel(),
        )
    }
}
