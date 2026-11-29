package top.yogiczy.mytv.ui.screens.leanback.tablet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TabletPlayerControls(
    channelName: String,
    programmeTitle: String?,
    isSwitching: Boolean,
    visible: Boolean,
    isReplay: Boolean,
    isPaused: Boolean,
    elapsedMs: Long,
    durationMs: Long,
    lineCount: Int,
    selectedLine: Int,
    onToggleControls: () -> Unit,
    onInteraction: () -> Unit,
    onChannels: () -> Unit,
    onGuide: () -> Unit,
    onSettings: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onTogglePause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkip: (Long) -> Unit,
    onReturnToLive: () -> Unit,
    onAspectRatio: () -> Unit,
    onSelectLine: (Int) -> Unit,
) {
    val toggle by rememberUpdatedState(onToggleControls)
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.matchParentSize()
                .semantics {
                    contentDescription = "播放画面"
                    onClick(label = if (visible) "隐藏播放器控件" else "显示播放器控件") {
                        toggle()
                        true
                    }
                }
                .pointerInput(Unit) { detectTapGestures(onTap = { toggle() }) },
        )
        if (!visible) return@Box

        Box(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE0000000))))
                .safeDrawingPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = Color(0xF2141D2B),
                contentColor = Color(0xFFF4F6FB),
                border = BorderStroke(1.dp, Color(0xFF394455)),
            ) {
                Column(
                    Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                channelName,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val title = when {
                                isSwitching -> if (isReplay) "正在加载回看" else "正在切换频道"
                                isReplay -> "回看 · ${programmeTitle.orEmpty()}"
                                else -> programmeTitle.orEmpty()
                            }
                            if (title.isNotBlank()) {
                                Text(
                                    title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFBCC9DC),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (isSwitching) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.size(8.dp))
                        }
                        TabletPlaybackOptions(lineCount, selectedLine, onInteraction, onAspectRatio, onSelectLine)
                    }

                    if (isReplay) {
                        TabletReplayTimeline(elapsedMs, durationMs, programmeTitle, onInteraction, onSeek)
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (isReplay) {
                            TabletPlayerAction(
                                if (isPaused) "继续" else "暂停",
                                if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                primary = true,
                                onClick = onTogglePause,
                            )
                            TabletPlayerAction("后退 30 秒", Icons.Filled.FastRewind) { onSkip(-30_000) }
                            TabletPlayerAction("快进 30 秒", Icons.Filled.FastForward) { onSkip(30_000) }
                            TabletPlayerAction("返回直播", Icons.Filled.LiveTv, onClick = onReturnToLive)
                        } else {
                            TabletPlayerAction("频道", Icons.Filled.Tv, primary = true, onClick = onChannels)
                            TabletPlayerAction("上一台", Icons.AutoMirrored.Filled.KeyboardArrowLeft, onClick = onPrevious)
                            TabletPlayerAction("下一台", Icons.AutoMirrored.Filled.KeyboardArrowRight, onClick = onNext)
                        }
                        TabletPlayerAction("节目单", Icons.Filled.EventNote, onClick = onGuide)
                        TabletPlayerAction("设置", Icons.Filled.Settings, onClick = onSettings)
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletPlayerAction(
    label: String,
    icon: ImageVector,
    primary: Boolean = false,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 48.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (primary) Color(0xFFB5CDFC) else Color(0xFF263346),
            contentColor = if (primary) Color(0xFF132540) else Color(0xFFF4F6FB),
        ),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp))
        Spacer(Modifier.size(6.dp))
        Text(label, maxLines = 1)
    }
}

@Composable
private fun TabletPlaybackOptions(
    lineCount: Int,
    selectedLine: Int,
    onInteraction: () -> Unit,
    onAspectRatio: () -> Unit,
    onSelectLine: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = {
            expanded = true
            onInteraction()
        }) {
            Icon(Icons.Filled.MoreVert, contentDescription = "播放选项")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = {
            expanded = false
            onInteraction()
        }) {
            DropdownMenuItem(text = { Text("切换画面比例") }, onClick = {
                expanded = false
                onAspectRatio()
            })
            if (lineCount > 1) {
                repeat(lineCount) { index ->
                    val label = if (index == selectedLine) "线路 ${index + 1}（当前）" else "线路 ${index + 1}"
                    DropdownMenuItem(text = { Text(label) }, onClick = {
                        expanded = false
                        onSelectLine(index)
                    })
                }
            }
        }
    }
}

@Composable
private fun TabletReplayTimeline(
    elapsedMs: Long,
    durationMs: Long,
    programmeTitle: String?,
    onInteraction: () -> Unit,
    onSeek: (Long) -> Unit,
) {
    var draft by remember(programmeTitle, durationMs) { mutableStateOf<Float?>(null) }
    val progress = draft ?: if (durationMs > 0) elapsedMs.coerceIn(0L, durationMs).toFloat() / durationMs else 0f
    Slider(
        value = progress,
        onValueChange = {
            draft = it
            onInteraction()
        },
        onValueChangeFinished = {
            draft?.let { onSeek((it * durationMs).toLong()) }
            draft = null
        },
        enabled = durationMs > 0,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "回看进度" },
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(formatPlaybackTime((progress * durationMs).toLong()), style = MaterialTheme.typography.labelMedium)
        Text(formatPlaybackTime(durationMs), style = MaterialTheme.typography.labelMedium)
    }
}

private fun formatPlaybackTime(milliseconds: Long): String {
    val seconds = milliseconds.coerceAtLeast(0L) / 1000L
    return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)
}
