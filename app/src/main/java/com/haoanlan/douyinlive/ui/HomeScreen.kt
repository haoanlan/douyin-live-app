package com.haoanlan.douyinlive.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import java.util.Locale
import com.haoanlan.douyinlive.AppController
import com.composables.icons.tabler.outline.R as TablerOutline
import com.haoanlan.douyinlive.data.RecorderItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Video
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
fun HomeScreen(
    controller: AppController,
    initialTab: Int,
    onTabSelected: (Int) -> Unit,
    onOpenRoom: (String) -> Unit,
    onAdd: () -> Unit,
) {
    val backdrop = rememberLayerBackdrop()
    val pagerState = rememberPagerState(initialPage = initialTab, pageCount = { 4 })
    val roomsState = rememberLazyGridState()
    val listStates = listOf(
        rememberLazyListState(),
        rememberLazyListState(),
        rememberLazyListState(),
    )
    val scrollBehaviors = listOf(
        MiuixScrollBehavior(),
        MiuixScrollBehavior(),
        MiuixScrollBehavior(),
        MiuixScrollBehavior(),
    )
    val scope = rememberCoroutineScope()
    val currentTab = pagerState.currentPage
    val titles = listOf("抖音录播", "队列", "文件", "我的")

    LaunchedEffect(pagerState.currentPage) { onTabSelected(pagerState.currentPage) }

    LaunchedEffect(Unit) {
        controller.refreshRooms(fetchLive = true)
        while (true) {
            delay(8000)
            controller.refreshRooms(fetchLive = false, silent = true)
        }
    }

    val navItems = listOf(
        GlassNavigationItem(icon = MiuixIcons.Symbol.Video.toImageVector(), label = "房间"),
        GlassNavigationItem(icon = ImageVector.vectorResource(TablerOutline.drawable.tabler_ic_stack_2_outline), label = "队列"),
        GlassNavigationItem(icon = ImageVector.vectorResource(TablerOutline.drawable.tabler_ic_folder_outline), label = "文件"),
        GlassNavigationItem(icon = MiuixIcons.Symbol.Settings.toImageVector(), label = "我的"),
    )

    Scaffold(
        containerColor = MiuixTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            GlassTopAppBar(
                title = titles[currentTab],
                largeTitle = titles[currentTab],
                backdrop = backdrop,
                isContentScrolled = if (currentTab == 0) roomsState.canScrollBackward else listStates[currentTab - 1].canScrollBackward,
                scrollBehavior = scrollBehaviors[currentTab],
                actions = {
                    if (currentTab == 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiuixButton(
                                onClick = { scope.launch { controller.refreshRooms(true) } },
                                colors = ButtonDefaults.buttonColors(
                                    color = MiuixTheme.colorScheme.tertiaryContainer,
                                    contentColor = MiuixTheme.colorScheme.onTertiaryContainer,
                                ),
                                minHeight = 36.dp,
                                insideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(text = "刷新", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            MiuixButton(
                                onClick = { onAdd() },
                                colors = ButtonDefaults.buttonColorsPrimary(),
                                minHeight = 36.dp,
                                insideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(text = "添加", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                },
            )
        },
        bottomBar = {
            GlassNavigationBar(
                items = navItems,
                selectedIndex = currentTab,
                onSelect = { index ->
                    scope.launch { pagerState.animateScrollToPage(index) }
                },
                backdrop = backdrop,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )
        },
    ) { paddingValues ->
        val pagePadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = paddingValues.calculateTopPadding() + 12.dp,
            bottom = paddingValues.calculateBottomPadding() + 16.dp,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop),
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = 1) { page ->
                when (page) {
                    0 -> RoomsContent(
                        controller = controller,
                        gridState = roomsState,
                        scrollBehavior = scrollBehaviors[0],
                        contentPadding = pagePadding,
                        onOpenRoom = onOpenRoom,
                    )
                    1 -> QueueContent(
                        controller = controller,
                        listState = listStates[0],
                        scrollBehavior = scrollBehaviors[1],
                        contentPadding = pagePadding,
                    )
                    2 -> FilesContent(
                        controller = controller,
                        listState = listStates[1],
                        scrollBehavior = scrollBehaviors[2],
                        contentPadding = pagePadding,
                    )
                    else -> MineContent(
                        controller = controller,
                        listState = listStates[2],
                        scrollBehavior = scrollBehaviors[3],
                        contentPadding = pagePadding,
                    )
                }
            }
        }
    }
}

@Composable
private fun RoomsContent(
    controller: AppController,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    scrollBehavior: ScrollBehavior,
    contentPadding: PaddingValues,
    onOpenRoom: (String) -> Unit,
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }
    val scope = rememberCoroutineScope()
    val colors = MiuixTheme.colorScheme
    val recording = controller.rooms.count { it.isRecording }
    val activeTasks = controller.tasks.filter { it.isActive }
    val runningTasks = controller.tasks.count { it.isRunning }
    val pendingTasks = controller.tasks.count { it.isPending }
    val disk = controller.diskSpace
    val diskLow = disk != null && disk.freeGb < 15.0

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        state = gridState,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // 录制中
                        Column(modifier = Modifier.weight(1.15f)) {
                            Text(
                                text = "正在录制",
                                fontSize = 11.sp,
                                color = colors.onSurfaceVariantSummary,
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "$recording",
                                    fontSize = 32.sp,
                                    lineHeight = 34.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (recording > 0) colors.primary else colors.onSurface,
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "/ ${controller.rooms.size} 路",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.onSurfaceVariantSummary,
                                    modifier = Modifier.padding(bottom = 5.dp),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(46.dp)
                                .background(colors.surfaceContainerHigh),
                        )
                        // 队列
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 14.dp),
                        ) {
                            Text(
                                text = "队列",
                                fontSize = 11.sp,
                                color = colors.onSurfaceVariantSummary,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${activeTasks.size}",
                                fontSize = 22.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (activeTasks.isNotEmpty()) colors.primary else colors.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = when {
                                    activeTasks.isEmpty() -> "空闲"
                                    else -> "运行 $runningTasks · 排队 $pendingTasks"
                                },
                                fontSize = 10.sp,
                                color = colors.onSurfaceVariantSummary,
                                maxLines = 1,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(46.dp)
                                .background(colors.surfaceContainerHigh),
                        )
                        // 可用空间
                        Column(
                            modifier = Modifier
                                .weight(1.25f)
                                .padding(start = 14.dp),
                        ) {
                            Text(
                                text = "可用空间",
                                fontSize = 11.sp,
                                color = colors.onSurfaceVariantSummary,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = disk?.let { String.format(Locale.US, "%.1fG", it.freeGb) } ?: "--",
                                fontSize = 22.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (diskLow) colors.error else colors.onSurface,
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(colors.surfaceContainerHigh),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((disk?.usedFraction ?: 0.0).toFloat().coerceIn(0f, 1f))
                                        .height(4.dp)
                                        .background(if (diskLow) colors.error else colors.primary.copy(alpha = 0.7f)),
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = disk?.let { String.format(Locale.US, "共 %.0fG · 已用 %.0f%%", it.totalGb, it.usedPercentage) } ?: "读取中…",
                                fontSize = 10.sp,
                                color = colors.onSurfaceVariantSummary,
                                maxLines = 1,
                            )
                        }
                    }
                    if (diskLow) {
                        Text(
                            text = "服务器可用空间不足 15 GB，请及时清理",
                            fontSize = 11.sp,
                            color = colors.error,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                        )
                    }
                }
            }
        }
        if (controller.listError != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                NoticeCard(text = controller.listError ?: "", onRetry = {
                    scope.launch { controller.refreshRooms(true) }
                })
            }
        }
        if (controller.actionError != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = controller.actionError ?: "",
                    fontSize = 12.sp,
                    color = colors.error,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
        gridItems(controller.rooms, key = { it.id }) { room ->
            RoomCard(
                item = room,
                now = now,
                onClick = { onOpenRoom(room.id) },
            )
        }
        if (controller.rooms.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(18.dp),
                ) {
                    Text(
                        text = if (controller.roomsLoaded) "还没有直播间\n点右上角「添加」加入抖音直播间" else "正在加载…",
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }
        }
    }
}

@Composable
private fun NoticeCard(text: String, onRetry: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = text,
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
            )
            MiuixButton(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    color = MiuixTheme.colorScheme.tertiaryContainer,
                    contentColor = MiuixTheme.colorScheme.onTertiaryContainer,
                ),
                minHeight = 32.dp,
                insideMargin = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(text = "重试", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun RoomAvatar(item: RecorderItem, size: Dp) {
    val colors = MiuixTheme.colorScheme
    val url = item.avatarUrl ?: item.coverUrl
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Text(
                text = item.ownerName.take(1).ifEmpty { "抖" },
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun RoomCard(
    item: RecorderItem,
    now: Long,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.Sink,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .background(colors.surfaceContainerHigh),
            ) {
                val img = item.coverUrl ?: item.avatarUrl
                if (img != null) {
                    AsyncImage(
                        model = img,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Text(
                        text = item.ownerName.take(1).ifEmpty { "抖" },
                        fontSize = 36.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceVariantSummary,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.66f))
                            )
                        ),
                )
                val badgeText = when {
                    item.isRecording -> "录制中"
                    item.living -> "直播中"
                    item.tempStopIntervalCheck -> "已停录"
                    item.disableAutoCheck -> "已停听"
                    else -> "监听中"
                }
                val badgeBg = when {
                    item.isRecording -> colors.primary
                    item.living -> colors.tertiaryContainer
                    else -> Color.Black.copy(alpha = 0.45f)
                }
                val badgeFg = when {
                    item.isRecording -> colors.onPrimary
                    item.living -> colors.onTertiaryContainer
                    else -> Color.White
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeBg)
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeFg,
                    )
                }
                if (item.isRecording) {
                    Text(
                        text = item.elapsedText(now),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 8.dp, bottom = 7.dp),
                    )
                }
            }
            Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp)) {
                Text(
                    text = item.ownerName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                val line = when {
                    !item.usedStream.isNullOrEmpty() -> item.usedStream
                    item.isRecording -> "原画"
                    else -> "自动"
                }
                val sub = when {
                    item.isRecording && item.metaSummary.isNotEmpty() -> "线路 $line · ${item.metaSummary}"
                    item.isRecording -> "线路 $line"
                    item.living -> "线路 $line · 开播中"
                    else -> "$line · ${item.state}"
                }
                Text(
                    text = sub,
                    fontSize = 10.sp,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
