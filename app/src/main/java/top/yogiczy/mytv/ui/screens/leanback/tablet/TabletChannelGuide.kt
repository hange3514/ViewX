package top.yogiczy.mytv.ui.screens.leanback.tablet

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.yogiczy.mytv.data.entities.EpgList
import top.yogiczy.mytv.data.entities.EpgProgramme
import top.yogiczy.mytv.data.entities.Iptv
import top.yogiczy.mytv.data.entities.IptvGroupList
import top.yogiczy.mytv.data.entities.findByIptv
import top.yogiczy.mytv.data.entities.findCurrent
import top.yogiczy.mytv.data.utils.ChannelNameNormalizer
import top.yogiczy.mytv.ui.utils.CurrentTime
import top.yogiczy.mytv.ui.utils.rememberProgrammeIsLive
import java.text.SimpleDateFormat
import java.util.Locale

private const val ALL_GROUPS = -1
private const val FAVORITES = -2

private val guideColors = darkColorScheme(
    primary = Color(0xFFA8C8FF),
    onPrimary = Color(0xFF132E4F),
    surface = Color(0xFF171E2A),
    onSurface = Color(0xFFF2F5FA),
    surfaceVariant = Color(0xFF253042),
    onSurfaceVariant = Color(0xFFBAC7D9),
    secondaryContainer = Color(0xFF284163),
    onSecondaryContainer = Color(0xFFD8E7FF),
    outline = Color(0xFF66748A),
    outlineVariant = Color(0xFF354257),
)

private data class ChannelEntry(
    val index: Int,
    val groupIndex: Int,
    val groupName: String,
    val channel: Iptv,
    val searchableName: String,
)

@Composable
fun TabletChannelGuide(
    channelGroups: IptvGroupList,
    epgList: EpgList,
    currentChannel: Iptv,
    favoriteChannelNames: Set<String>,
    onChannelSelected: (Iptv) -> Unit,
    onPlayCatchup: (Iptv, EpgProgramme) -> Unit,
    onToggleFavorite: (Iptv) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    startOnGuide: Boolean = false,
    favoritesEnabled: Boolean = true,
    replayEnabled: Boolean = true,
) {
    val entries = remember(channelGroups) {
        buildList {
            channelGroups.forEachIndexed { groupIndex, group ->
                group.iptvList.forEach { channel ->
                    add(
                        ChannelEntry(
                            index = size,
                            groupIndex = groupIndex,
                            groupName = group.name,
                            channel = channel,
                            searchableName = searchKey(channel.name) + " " + searchKey(channel.channelName),
                        ),
                    )
                }
            }
        }
    }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedGroup by rememberSaveable { mutableIntStateOf(ALL_GROUPS) }
    var inspectedEntry by rememberSaveable { mutableIntStateOf(-1) }
    var showGuide by rememberSaveable(startOnGuide) { mutableStateOf(startOnGuide) }
    val focus = LocalFocusManager.current

    val filter = selectedGroup.takeIf {
        it in channelGroups.indices || (it == FAVORITES && favoritesEnabled)
    } ?: ALL_GROUPS
    val filtered = remember(entries, query, filter, favoriteChannelNames) {
        val rawQuery = query.trim()
        val normalizedQuery = searchKey(rawQuery)
        val channelNumber = rawQuery.toIntOrNull()
        entries.filter { entry ->
            val matchesGroup = when (filter) {
                ALL_GROUPS -> true
                FAVORITES -> entry.channel.channelName in favoriteChannelNames
                else -> entry.groupIndex == filter
            }
            matchesGroup && (rawQuery.isEmpty() ||
                channelNumber == entry.index + 1 ||
                entry.channel.name.contains(rawQuery, ignoreCase = true) ||
                entry.channel.channelName.contains(rawQuery, ignoreCase = true) ||
                (normalizedQuery.isNotEmpty() && entry.searchableName.contains(normalizedQuery)))
        }
    }
    val inspectedChannel = entries.getOrNull(inspectedEntry)?.channel
        ?: currentChannel.takeIf { it.name.isNotBlank() }
        ?: entries.firstOrNull()?.channel
    val playChannel: (Iptv) -> Unit = { channel ->
        focus.clearFocus()
        onChannelSelected(channel)
    }
    val close = {
        focus.clearFocus()
        onDismiss()
    }

    MaterialTheme(colorScheme = guideColors) {
        BoxWithConstraints(modifier.fillMaxSize().safeDrawingPadding()) {
            val wide = maxWidth >= 672.dp &&
                LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
            val channelPaneWidth = (maxWidth * 0.33f).coerceIn(240.dp, 360.dp)
            val detailOnly = !wide && showGuide && inspectedChannel != null
            BackHandler(enabled = detailOnly) { showGuide = false }

            Box(
                Modifier.matchParentSize()
                    .background(Color.Black.copy(alpha = 0.58f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = "关闭选台",
                        onClick = close,
                    ),
            )
            val panel = if (wide) {
                Modifier.align(Alignment.CenterEnd)
                    .padding(end = 16.dp, top = 14.dp, bottom = 14.dp)
                    .width((maxWidth * 0.87f).coerceAtMost(1000.dp))
                    .fillMaxHeight()
            } else {
                Modifier.align(Alignment.BottomCenter)
                    .padding(horizontal = 10.dp, vertical = 10.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(0.9f)
            }
            Surface(
                modifier = panel.imePadding(),
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 2.dp,
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (detailOnly) {
                            IconButton(onClick = { showGuide = false }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回频道")
                            }
                        } else {
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = when {
                                wide -> "频道与节目单"
                                detailOnly -> "节目单"
                                else -> "频道"
                            },
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        IconButton(onClick = close) {
                            Icon(Icons.Filled.Close, contentDescription = "关闭选台")
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    val programmeContent: @Composable () -> Unit = {
                        if (inspectedChannel != null) {
                            TabletProgrammeList(
                                channel = inspectedChannel,
                                epgList = epgList,
                                favorite = inspectedChannel.channelName in favoriteChannelNames,
                                favoritesEnabled = favoritesEnabled,
                                replayEnabled = replayEnabled,
                                onToggleFavorite = { onToggleFavorite(inspectedChannel) },
                                onPlayLive = { playChannel(inspectedChannel) },
                                onPlayCatchup = { onPlayCatchup(inspectedChannel, it) },
                            )
                        } else {
                            TabletGuideEmpty("暂无可显示的节目单")
                        }
                    }
                    val channelContent: @Composable () -> Unit = {
                        TabletChannelList(
                            groups = channelGroups,
                            entries = filtered,
                            currentChannel = currentChannel,
                            selectedGuideIndex = inspectedEntry,
                            favoriteChannelNames = favoriteChannelNames,
                            favoritesEnabled = favoritesEnabled,
                            filter = filter,
                            query = query,
                            onQueryChange = { query = it },
                            onFilter = { selectedGroup = it },
                            onPlay = playChannel,
                            onShowGuide = { entry ->
                                focus.clearFocus()
                                inspectedEntry = entry.index
                                showGuide = true
                            },
                        )
                    }
                    if (wide) {
                        Row(Modifier.fillMaxSize()) {
                            Box(Modifier.width(channelPaneWidth)) {
                                channelContent()
                            }
                            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Box(Modifier.weight(1f).fillMaxHeight()) { programmeContent() }
                        }
                    } else if (detailOnly) {
                        programmeContent()
                    } else {
                        channelContent()
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletChannelList(
    groups: IptvGroupList,
    entries: List<ChannelEntry>,
    currentChannel: Iptv,
    selectedGuideIndex: Int,
    favoriteChannelNames: Set<String>,
    favoritesEnabled: Boolean,
    filter: Int,
    query: String,
    onQueryChange: (String) -> Unit,
    onFilter: (Int) -> Unit,
    onPlay: (Iptv) -> Unit,
    onShowGuide: (ChannelEntry) -> Unit,
) {
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = entries.indexOfFirst { it.channel == currentChannel }.coerceAtLeast(0),
    )
    LaunchedEffect(filter, query) {
        if (listState.firstVisibleItemIndex > 0 && (filter != ALL_GROUPS || query.isNotBlank())) {
            listState.scrollToItem(0)
        }
    }
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("按名称或台号搜索") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = if (query.isNotBlank()) {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "清空搜索")
                    }
                }
            } else null,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = ALL_GROUPS) {
                TabletGuideChip("全部", filter == ALL_GROUPS) { onFilter(ALL_GROUPS) }
            }
            if (favoritesEnabled) {
                item(key = FAVORITES) {
                    TabletGuideChip("收藏", filter == FAVORITES) { onFilter(FAVORITES) }
                }
            }
            itemsIndexed(groups, key = { index, _ -> index }) { index, group ->
                TabletGuideChip(group.name.ifBlank { "其他" }, filter == index) { onFilter(index) }
            }
        }
        if (entries.isEmpty()) {
            TabletGuideEmpty(
                when {
                    query.isNotBlank() -> "未找到匹配频道"
                    filter == FAVORITES -> "暂无收藏频道"
                    else -> "暂无可播放频道"
                },
            )
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                items(entries, key = { it.index }) { entry ->
                    TabletChannelRow(
                        entry = entry,
                        playing = entry.channel == currentChannel,
                        inspected = selectedGuideIndex == entry.index,
                        favorite = favoritesEnabled && entry.channel.channelName in favoriteChannelNames,
                        onPlay = { onPlay(entry.channel) },
                        onShowGuide = { onShowGuide(entry) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TabletChannelRow(
    entry: ChannelEntry,
    playing: Boolean,
    inspected: Boolean,
    favorite: Boolean,
    onPlay: () -> Unit,
    onShowGuide: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val title = entry.channel.name.ifBlank { entry.channel.channelName }
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    playing -> scheme.secondaryContainer
                    inspected -> scheme.surfaceVariant
                    else -> scheme.surfaceVariant.copy(alpha = 0.40f)
                },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f)
                .heightIn(min = 58.dp)
                .clickable(
                    enabled = entry.channel.urlList.isNotEmpty(),
                    onClickLabel = "播放",
                    role = Role.Button,
                    onClick = onPlay,
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                (entry.index + 1).toString().padStart(2, '0'),
                style = MaterialTheme.typography.labelMedium,
                color = if (playing) scheme.primary else scheme.onSurfaceVariant,
                modifier = Modifier.widthIn(min = 22.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val subtitle = if (playing) "正在播放" else entry.groupName
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (playing) scheme.primary else scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (favorite) {
                Icon(Icons.Filled.Star, contentDescription = "已收藏", tint = scheme.primary, modifier = Modifier.size(14.dp))
            }
        }
        IconButton(onClick = onShowGuide, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Outlined.CalendarToday, contentDescription = "${title}节目单", modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
private fun TabletProgrammeList(
    channel: Iptv,
    epgList: EpgList,
    favorite: Boolean,
    favoritesEnabled: Boolean,
    replayEnabled: Boolean,
    onToggleFavorite: () -> Unit,
    onPlayLive: () -> Unit,
    onPlayCatchup: (EpgProgramme) -> Unit,
) {
    val programmes = remember(epgList, channel) { epgList.findByIptv(channel)?.programmes.orEmpty() }
    val dateKey = remember { SimpleDateFormat("yyyyMMdd", Locale.getDefault()) }
    val dateLabel = remember { SimpleDateFormat("M/d E", Locale.getDefault()) }
    val times = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val programmeDays = remember(programmes) { programmes.groupBy { dateKey.format(it.startAt) } }
    val today by remember(dateKey) { derivedStateOf { dateKey.format(CurrentTime.ms.longValue) } }
    val defaultDay = remember(programmeDays, today) {
        val current = programmes.findCurrent(System.currentTimeMillis())
        current?.let { dateKey.format(it.startAt) }
            ?: today.takeIf(programmeDays::containsKey)
            ?: programmeDays.keys.firstOrNull { it > today }
            ?: programmeDays.keys.lastOrNull()
    }
    var chosenDay by rememberSaveable(channel.name, channel.tvgId) { mutableStateOf<String?>(null) }
    val day = chosenDay?.takeIf(programmeDays::containsKey) ?: defaultDay
    val visibleProgrammes = programmeDays[day].orEmpty()
    val listState = rememberLazyListState()
    LaunchedEffect(channel, day, visibleProgrammes) {
        val now = System.currentTimeMillis()
        val activeRow = visibleProgrammes.indexOfFirst { now in it.startAt until it.endAt }
        listState.scrollToItem(if (activeRow > 0) activeRow - 1 else 0)
    }
    val scheme = MaterialTheme.colorScheme

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = channel.name.ifBlank { channel.channelName },
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (favoritesEnabled) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (favorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = if (favorite) "取消收藏" else "收藏频道",
                        tint = if (favorite) scheme.primary else scheme.onSurfaceVariant,
                    )
                }
            }
            TextButton(onClick = onPlayLive, enabled = channel.urlList.isNotEmpty()) { Text("看直播") }
        }
        if (programmes.isEmpty()) {
            TabletGuideEmpty("该频道暂无节目单")
        } else {
            if (programmeDays.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(programmeDays.keys.toList(), key = { it }) { date ->
                        val first = programmeDays.getValue(date).first()
                        TabletGuideChip(
                            label = if (date == today) "今天" else dateLabel.format(first.startAt),
                            selected = day == date,
                            onClick = { chosenDay = date },
                        )
                    }
                }
            }
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(
                    visibleProgrammes,
                    key = { index, entry -> "${entry.startAt}:${entry.endAt}:$index" },
                ) { _, programme ->
                    val range = remember(programme, times) {
                        "${times.format(programme.startAt)}–${times.format(programme.endAt)}"
                    }
                    TabletProgrammeRow(
                        programme = programme,
                        timeRange = range,
                        replayAllowed = replayEnabled && channel.catchupSource.isNotBlank(),
                        onPlay = { onPlayCatchup(programme) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TabletProgrammeRow(
    programme: EpgProgramme,
    timeRange: String,
    replayAllowed: Boolean,
    onPlay: () -> Unit,
) {
    val live = rememberProgrammeIsLive(programme)
    val started by remember(programme.startAt) {
        derivedStateOf { CurrentTime.ms.longValue > programme.startAt }
    }
    val canReplay = replayAllowed && started && programme.endAt > programme.startAt
    val action = if (live) "从头看" else "回看"
    val actionModifier = if (canReplay) {
        Modifier.clickable(onClickLabel = action, role = Role.Button, onClick = onPlay)
    } else Modifier
    val scheme = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(if (live) scheme.secondaryContainer else scheme.surfaceVariant.copy(alpha = 0.40f))
            .then(actionModifier)
            .heightIn(min = 60.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(timeRange, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            Text(
                programme.title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            if (live) {
                Text("直播中", style = MaterialTheme.typography.labelMedium, color = scheme.primary)
            }
            if (canReplay) {
                Text(action, style = MaterialTheme.typography.labelLarge, color = scheme.primary)
            } else if (!started && !live) {
                Text("未开始", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TabletGuideChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = Modifier.heightIn(min = 48.dp),
    )
}

@Composable
private fun TabletGuideEmpty(message: String) {
    Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun searchKey(value: String): String =
    ChannelNameNormalizer.normalize(value).filter { it.isLetterOrDigit() }
