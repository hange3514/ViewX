package top.yogiczy.mytv.ui.screens.leanback.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.foundation.lazy.list.TvLazyListState
import androidx.tv.foundation.lazy.list.items
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import top.yogiczy.mytv.data.repositories.epg.EpgRepository
import top.yogiczy.mytv.data.utils.Constants
import top.yogiczy.mytv.ui.screens.leanback.components.LeanbackQrcodeDialog
import top.yogiczy.mytv.ui.screens.leanback.settings.LeanbackSettingsViewModel
import top.yogiczy.mytv.ui.screens.leanback.tablet.LocalTabletControls
import top.yogiczy.mytv.ui.screens.leanback.toast.LeanbackToastState
import top.yogiczy.mytv.ui.theme.LeanbackTheme
import top.yogiczy.mytv.ui.utils.HttpServer
import top.yogiczy.mytv.ui.utils.LiveSettingsBus
import top.yogiczy.mytv.ui.utils.SP
import top.yogiczy.mytv.ui.utils.handleLeanbackKeyEvents
import top.yogiczy.mytv.ui.utils.tvTouchClickable
import kotlin.math.max

@Composable
fun LeanbackSettingsCategoryEpg(
    modifier: Modifier = Modifier,
    settingsViewModel: LeanbackSettingsViewModel = viewModel(),
) {
    val coroutineScope = rememberCoroutineScope()
    val tablet = LocalTabletControls.current

    TvLazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 10.dp),
    ) {
        if (tablet) item(key = "epg-address") { LeanbackSettingsEpgAddressItem(settingsViewModel) }

        item {
            LeanbackSettingsCategoryListItem(
                headlineContent = "节目单启用",
                supportingContent = "首次加载时可能会有跳帧风险",
                checked = settingsViewModel.epgEnable,
                onSelected = {
                    settingsViewModel.epgEnable = !settingsViewModel.epgEnable
                    LiveSettingsBus.requestEpgRefresh()
                },
            )
        }

        item {
            LeanbackSettingsCategoryListItem(
                headlineContent = "节目单回放",
                supportingContent = "在节目单中选择已结束的节目进行回放",
                checked = settingsViewModel.epgReplayEnable,
                onSelected = {
                    settingsViewModel.epgReplayEnable = !settingsViewModel.epgReplayEnable
                },
            )
        }

        item {
            var showDialog by remember { mutableStateOf(false) }

            LeanbackSettingsCategoryListItem(
                headlineContent = "节目单刷新间隔",
                supportingContent = "启动或切换直播源时，超出间隔才重新下载",
                trailingContent = if (settingsViewModel.epgRefreshTimeThreshold == 0) {
                    if (tablet) "自动" else "自动（30 分钟）"
                } else {
                    "${settingsViewModel.epgRefreshTimeThreshold} 小时"
                },
                onSelected = { showDialog = true },
                onLongSelected = if (tablet) null else ({
                    settingsViewModel.epgRefreshTimeThreshold = 0
                    LiveSettingsBus.requestEpgRefresh()
                }),
            )

            LeanbackSettingsValueSelectDialog(
                showDialogProvider = { showDialog },
                onDismissRequest = { showDialog = false },
                title = "节目单刷新间隔",
                options = listOf(0, 2, 4, 6, 8, 12, 24).map {
                    (if (it == 0) "自动（30 分钟）" else "$it 小时") to it
                },
                currentValueProvider = { settingsViewModel.epgRefreshTimeThreshold },
                onSelected = {
                    settingsViewModel.epgRefreshTimeThreshold = it
                    LiveSettingsBus.requestEpgRefresh()
                },
            )
        }

        if (!tablet) item(key = "epg-address") { LeanbackSettingsEpgAddressItem(settingsViewModel) }

        item {
            LeanbackSettingsCategoryListItem(
                headlineContent = "刷新节目单",
                supportingContent = "清除当前缓存并重新下载节目单",
                onSelected = {
                    coroutineScope.launch {
                        EpgRepository().clearAllCache()
                        LiveSettingsBus.requestEpgRefresh(forceRefresh = true)
                    }
                },
            )
        }
    }
}

@Composable
private fun LeanbackSettingsEpgAddressItem(settingsViewModel: LeanbackSettingsViewModel) {
    var showDialog by remember { mutableStateOf(false) }
    val tablet = LocalTabletControls.current
    val applyAddress: (String) -> Unit = { address ->
        showDialog = false
        if (settingsViewModel.epgXmlUrl != address) {
            if (tablet && address != Constants.EPG_XML_URL) {
                settingsViewModel.epgXmlUrlHistoryList += address
            }
            settingsViewModel.epgXmlUrl = address
            LiveSettingsBus.requestEpgRefresh()
            LeanbackToastState.I.showToast("节目单地址已切换，正在刷新...")
        }
    }
    val removeHistory: (String) -> Unit = { settingsViewModel.epgXmlUrlHistoryList -= it }

    LeanbackSettingsCategoryListItem(
        headlineContent = "自定义节目单",
        supportingContent = if (settingsViewModel.epgXmlUrl != Constants.EPG_XML_URL)
            settingsViewModel.epgXmlUrl else null,
        trailingContent = if (settingsViewModel.epgXmlUrl != Constants.EPG_XML_URL) "已启用" else "未启用",
        onSelected = { showDialog = true },
        remoteConfig = !tablet,
    )

    if (tablet) {
        if (showDialog) {
            TabletSourceAddressDialog(
                title = "自定义节目单",
                addressLabel = "节目单地址",
                currentAddress = settingsViewModel.epgXmlUrl,
                defaultAddress = Constants.EPG_XML_URL,
                history = settingsViewModel.epgXmlUrlHistoryList,
                onDismiss = { showDialog = false },
                onApply = applyAddress,
                onRemoveHistory = removeHistory,
            )
        }
    } else {
        LeanbackSettingsEpgSourceHistoryDialog(
            showDialogProvider = { showDialog },
            onDismissRequest = { showDialog = false },
            epgXmlUrlHistoryProvider = {
                settingsViewModel.epgXmlUrlHistoryList.filter {
                    it != Constants.EPG_XML_URL
                }.toImmutableList()
            },
            currentEpgXmlUrlProvider = { settingsViewModel.epgXmlUrl },
            onSelected = applyAddress,
            onDeleted = removeHistory,
        )
    }
}

@Composable
private fun LeanbackSettingsEpgSourceHistoryDialog(
    modifier: Modifier = Modifier,
    showDialogProvider: () -> Boolean = { false },
    onDismissRequest: () -> Unit = {},
    epgXmlUrlHistoryProvider: () -> ImmutableList<String> = { persistentListOf() },
    currentEpgXmlUrlProvider: () -> String = { Constants.EPG_XML_URL },
    onSelected: (String) -> Unit = {},
    onDeleted: (String) -> Unit = {},
) {
    val epgXmlUrlHistoryProviderValue = epgXmlUrlHistoryProvider()
    val epgXmlUrlHistory = remember(epgXmlUrlHistoryProviderValue) {
        listOf(Constants.EPG_XML_URL) + epgXmlUrlHistoryProviderValue
    }
    val currentEpgXmlUrl = currentEpgXmlUrlProvider()

    if (showDialogProvider()) {
        AlertDialog(
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = modifier,
            onDismissRequest = onDismissRequest,
            confirmButton = { Text(text = "短按切换；长按删除历史记录") },
            title = { Text("历史节目单") },
            text = {
                var hasFocused by remember { mutableStateOf(false) }

                TvLazyColumn(
                    state = TvLazyListState(
                        max(0, epgXmlUrlHistory.indexOf(currentEpgXmlUrl) - 2),
                    ),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(epgXmlUrlHistory, key = { it }) { url ->
                        val focusRequester = remember { FocusRequester() }
                        var isFocused by remember { mutableStateOf(false) }

                        LaunchedEffect(Unit) {
                            if (url == currentEpgXmlUrl && !hasFocused) {
                                hasFocused = true
                                focusRequester.requestFocus()
                            }
                        }

                        androidx.tv.material3.ListItem(
                            modifier = Modifier
                                .focusRequester(focusRequester)
                                .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
                                .tvTouchClickable(
                                    onClick = { onSelected(url) },
                                    onLongClick = { onDeleted(url) },
                                ),
                            selected = currentEpgXmlUrl == url,
                            onClick = { onSelected(url) },
                            onLongClick = { onDeleted(url) },
                            headlineContent = {
                                androidx.tv.material3.Text(
                                    text = if (url == Constants.EPG_XML_URL) "默认节目单" else url,
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = if (isFocused) Int.MAX_VALUE else 2,
                                )
                            },
                            trailingContent = {
                                if (currentEpgXmlUrl == url) {
                                    androidx.tv.material3.Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = "checked",
                                    )
                                }
                            },
                        )
                    }

                    item {
                        val focusRequester = remember { FocusRequester() }
                        var isFocused by remember { mutableStateOf(false) }
                        var showDialog by remember { mutableStateOf(false) }

                        androidx.tv.material3.ListItem(
                            modifier = Modifier
                                .focusRequester(focusRequester)
                                .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
                                .tvTouchClickable(onClick = { showDialog = true }),
                            selected = false,
                            onClick = { showDialog = true },
                            headlineContent = {
                                androidx.tv.material3.Text("添加其他节目单")
                            },
                        )

                        LeanbackQrcodeDialog(
                            text = HttpServer.serverUrl,
                            description = "扫码前往设置页面",
                            showDialogProvider = { showDialog },
                            onDismissRequest = { showDialog = false },
                        )
                    }
                }
            }
        )
    }
}

@Preview
@Composable
private fun LeanbackSettingsCategoryEpgPreview() {
    SP.init(LocalContext.current)
    LeanbackTheme {
        LeanbackSettingsCategoryEpg(
            modifier = Modifier.padding(20.dp),
            settingsViewModel = LeanbackSettingsViewModel().apply {
                epgXmlUrl = "https://iptv-org.github.io/epg.xml"
                epgXmlUrlHistoryList = setOf(
                    "https://iptv-org.github.io/epg.xml",
                    "https://iptv-org.github.io/epg2.xml",
                    "https://iptv-org.github.io/epg3.xml",
                )
            }
        )
    }
}
