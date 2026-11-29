package top.yogiczy.mytv.ui.screens.leanback.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import top.yogiczy.mytv.ui.rememberLeanbackChildPadding
import top.yogiczy.mytv.ui.screens.leanback.settings.components.LeanbackSettingsCategoryContent
import top.yogiczy.mytv.ui.screens.leanback.settings.components.LeanbackSettingsCategoryList
import top.yogiczy.mytv.ui.screens.leanback.tablet.LocalTabletControls
import top.yogiczy.mytv.ui.theme.LeanbackTheme
import top.yogiczy.mytv.ui.utils.SP
import top.yogiczy.mytv.ui.utils.tvTouchClickable

@Composable
fun LeanbackSettingsScreen(
    modifier: Modifier = Modifier,
    onClose: () -> Unit = {},
    initialCategory: LeanbackSettingsCategories? = null,
) {
    val childPadding = rememberLeanbackChildPadding()

    var focusedCategory by remember(initialCategory) {
        mutableStateOf(
            initialCategory ?: LeanbackSettingsCategories.entries
                .firstOrNull { it.name == SP.uiSettingsLastCategory }
                ?: LeanbackSettingsCategories.entries.first()
        )
    }

    val selectCategory: (LeanbackSettingsCategories) -> Unit = {
        focusedCategory = it
        SP.uiSettingsLastCategory = it.name
    }
    if (LocalTabletControls.current) {
        TabletSettingsScreen(modifier, focusedCategory, selectCategory, onClose)
        return
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(
                top = childPadding.top + 8.dp,
                bottom = childPadding.bottom,
                start = childPadding.start,
                end = childPadding.end,
            )
            .pointerInput(Unit) { detectTapGestures(onTap = { }) },
    ) {
        val compact = maxWidth < 700.dp
        Row(
            horizontalArrangement = Arrangement.spacedBy(if (compact) 18.dp else 28.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // 触摸设备（平板/手机无返回键）的退出入口
                androidx.tv.material3.Button(
                    onClick = onClose,
                    modifier = Modifier.tvTouchClickable(onClick = onClose),
                ) {
                    androidx.tv.material3.Text("← 返回")
                }

                LeanbackSettingsCategoryList(
                    modifier = Modifier.width(if (compact) 168.dp else 200.dp),
                    focusedCategoryProvider = { focusedCategory },
                    onFocused = selectCategory,
                )
            }

            LeanbackSettingsCategoryContent(
                modifier = Modifier.weight(1f),
                focusedCategoryProvider = { focusedCategory },
            )
        }
    }
}

@Preview(device = "id:Android TV (720p)")
@Composable
private fun LeanbackSettingsScreenPreview() {
    LeanbackTheme {
        LeanbackSettingsScreen()
    }
}
