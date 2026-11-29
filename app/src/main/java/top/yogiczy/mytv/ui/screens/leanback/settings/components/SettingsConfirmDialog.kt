package top.yogiczy.mytv.ui.screens.leanback.settings.components

import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import top.yogiczy.mytv.ui.screens.leanback.tablet.LocalTabletControls
import top.yogiczy.mytv.ui.utils.tvTouchClickable

/**
 * 破坏性操作二次确认对话框（清空收藏、清除缓存等）
 */
@Composable
fun LeanbackSettingsConfirmDialog(
    showDialogProvider: () -> Boolean,
    onDismissRequest: () -> Unit,
    title: String,
    text: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!showDialogProvider()) return

    val tablet = LocalTabletControls.current
    val cancelFocusRequester = remember { FocusRequester() }
    LaunchedEffect(tablet) { if (!tablet) cancelFocusRequester.requestFocus() }
    val confirm = {
        onConfirm()
        onDismissRequest()
    }

    AlertDialog(
        properties = DialogProperties(usePlatformDefaultWidth = tablet),
        modifier = modifier.widthIn(max = 480.dp),
        onDismissRequest = onDismissRequest,
        confirmButton = {
            if (tablet) {
                TextButton(onClick = confirm) { Text("确定") }
            } else {
                androidx.tv.material3.Button(
                    onClick = confirm,
                    modifier = Modifier.tvTouchClickable(onClick = confirm),
                ) {
                    androidx.tv.material3.Text(text = "确定")
                }
            }
        },
        dismissButton = {
            if (tablet) {
                TextButton(onClick = onDismissRequest) { Text("取消") }
            } else {
                androidx.tv.material3.Button(
                    onClick = onDismissRequest,
                    modifier = Modifier
                        .focusRequester(cancelFocusRequester)
                        .tvTouchClickable(onClick = onDismissRequest),
                ) {
                    androidx.tv.material3.Text(text = "取消")
                }
            }
        },
        title = { Text(title) },
        text = { Text(text) },
    )
}
