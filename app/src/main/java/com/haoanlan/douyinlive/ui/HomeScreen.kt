package com.haoanlan.douyinlive.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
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
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.RefreshState
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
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
    onOpenTool: (String) -> Unit,
    onAdd: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val backdrop = rememberLayerBackdrop()
    val pagerState = rememberPagerState(initialPage = initialTab, pageCount = { 5 })
    val roomsState = rememberLazyGridState()
    val listStates = listOf(
        rememberLazyListState(),
        rememberLazyListState(),
        rememberLazyListState(),
        rememberLazyListState(),
    )
    val scope = rememberCoroutineScope()
    val currentTab = pagerState.currentPage
    val titles = listOf("录播tools", "队列", "处理", "文件", "我的")
    var searching by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(pagerState.currentPage) { onTabSelected(pagerState.currentPage) }


    LaunchedEffect(Unit) {
        if (!controller.roomsLoaded) controller.refreshRooms(fetchLive = true)
        while (true) {
            delay(8000)
            controller.refreshRooms(fetchLive = false, silent = true)
        }
    }

    val navItems = listOf(
        GlassNavigationItem(icon = MiuixIcons.Symbol.Video.toImageVector(), label = "房间"),
        GlassNavigationItem(icon = ImageVector.vectorResource(TablerOutline.drawable.tabler_ic_stack_2_outline), label = "队列"),
        GlassNavigationItem(icon = ImageVector.vectorResource(TablerOutline.drawable.tabler_ic_tools_outline), label = "处理"),
        GlassNavigationItem(icon = ImageVector.vectorResource(TablerOutline.drawable.tabler_ic_folder_outline), label = "文件"),
        GlassNavigationItem(icon = MiuixIcons.Symbol.Settings.toImageVector(), label = "我的"),
    )

    val density = LocalDensity.current
    val statusTopDp = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val headerHeight by animateDpAsState(
        targetValue = statusTopDp + if (currentTab == 0 && searching) 142.dp else 70.dp,
        animationSpec = androidx.compose.animation.core.tween(220),
        label = "headerHeight",
    )

    Scaffold(
        containerColor = colors.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
            top = headerHeight + 4.dp,
            bottom = paddingValues.calculateBottomPadding() + 16.dp,
        )
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop)
                    .background(colors.surface),
            ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1,
            ) { page ->
                when (page) {
                    0 -> RoomsContent(
                        controller = controller,
                        gridState = roomsState,
                        contentPadding = pagePadding,
                        query = searchQuery,
                        onOpenRoom = onOpenRoom,
                    )
                    1 -> QueueContent(
                        controller = controller,
                        listState = listStates[0],
                        contentPadding = pagePadding,
                    )
                    2 -> ToolsContent(
                        controller = controller,
                        listState = listStates[1],
                        contentPadding = pagePadding,
                        onOpenTool = onOpenTool,
                    )
                    3 -> FilesContent(
                        controller = controller,
                        listState = listStates[2],
                        contentPadding = pagePadding,
                    )
                    else -> MineContent(
                        controller = controller,
                        listState = listStates[3],
                        contentPadding = pagePadding,
                    )
                }
            }
            }
            // 顶部标题栏：渐变淡出叠在滚动内容之上
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            0f to colors.surface,
                            0.58f to colors.surface,
                            1f to colors.surface.copy(alpha = 0f),
                        )
                    )
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 16.dp, top = 6.dp, bottom = 20.dp),
            ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = titles[currentTab],
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    Spacer(Modifier.weight(1f))
                    if (currentTab == 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassIconButton(
                                onClick = {
                                    searching = !searching
                                    if (!searching) searchQuery = ""
                                },
                                backdrop = backdrop,
                            ) {
                                Image(
                                    painter = painterResource(TablerOutline.drawable.tabler_ic_search_outline),
                                    contentDescription = "搜索",
                                    colorFilter = ColorFilter.tint(
                                        if (searching) colors.primary else colors.onSurface
                                    ),
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            GlassIconButton(
                                onClick = { onAdd() },
                                backdrop = backdrop,
                            ) {
                                Image(
                                    painter = painterResource(TablerOutline.drawable.tabler_ic_plus_outline),
                                    contentDescription = "添加",
                                    colorFilter = ColorFilter.tint(colors.onSurface),
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
                AnimatedVisibility(
                    visible = currentTab == 0 && searching,
                    enter = expandVertically(animationSpec = androidx.compose.animation.core.tween(220)) + fadeIn(
                        animationSpec = androidx.compose.animation.core.tween(180)
                    ),
                    exit = shrinkVertically(animationSpec = androidx.compose.animation.core.tween(200)) + fadeOut(
                        animationSpec = androidx.compose.animation.core.tween(120)
                    ),
                ) {
                    Column {
                        Spacer(Modifier.height(14.dp))
                        TextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            label = "搜索直播间 / 备注 / 房间号",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun RoomsContent(
    controller: AppController,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    contentPadding: PaddingValues,
    query: String,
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
    val q = query.trim()
    val shownRooms = if (q.isEmpty()) controller.rooms else controller.rooms.filter { r ->
        r.ownerName.contains(q, ignoreCase = true) ||
            r.roomTitle.contains(q, ignoreCase = true) ||
            r.channelId.contains(q, ignoreCase = true) ||
            r.providerId.contains(q, ignoreCase = true)
    }
    val recording = controller.rooms.count { it.isRecording }
    val activeTasks = controller.tasks.filter { it.isActive }
    val runningTasks = controller.tasks.count { it.isRunning }
    val pendingTasks = controller.tasks.count { it.isPending }
    val disk = controller.diskSpace
    val diskLow = disk != null && disk.freeGb < 15.0

    val ptrState = rememberPullToRefreshState()
    var pullProgress by remember { mutableFloatStateOf(0f) }
    var trackPull by remember { mutableStateOf(true) }
    val refreshState = ptrState.refreshState
    val topInset = contentPadding.calculateTopPadding()
    // 刷新中/刚刷新完：忽略库回报的进度（含收起动画），避免「正在刷新」与「下拉刷新」文字重叠闪一下
    LaunchedEffect(controller.refreshing) {
        if (controller.refreshing) {
            trackPull = false
            pullProgress = 0f
        } else {
            delay(450)
            pullProgress = 0f
            trackPull = true
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
    PullToRefresh(
        isRefreshing = controller.refreshing,
        onRefresh = { scope.launch { controller.refreshRooms(true) } },
        pullToRefreshState = ptrState,
        refreshTexts = listOf("", "", "", ""),
        color = Color.Transparent,
        circleSize = 0.dp,
        onPullProgress = { if (trackPull) pullProgress = it },
        contentPadding = PaddingValues(top = topInset),
        modifier = Modifier.fillMaxSize(),
    ) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        state = gridState,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            val heroBg: Brush = if (recording > 0) {
                Brush.linearGradient(listOf(colors.primary, lerp(colors.primary, Color.Black, 0.36f)))
            } else {
                Brush.linearGradient(
                    listOf(colors.primary.copy(alpha = 0.16f), colors.tertiaryContainer.copy(alpha = 0.5f))
                )
            }
            val fg = if (recording > 0) Color.White else colors.onSurface
            val subFg = fg.copy(alpha = 0.68f)
            val accent = if (recording > 0) Color.White else colors.primary
            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(heroBg)
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                ) {
                    // 标题行
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            modifier = Modifier.weight(1.1f),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (recording > 0) Color(0xFF34D399)
                                        else colors.onSurfaceVariantSummary.copy(alpha = 0.45f)
                                    ),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (recording > 0) "正在录制" else "当前空闲",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = subFg,
                                maxLines = 1,
                            )
                        }
                        Text(
                            text = "队列任务",
                            fontSize = 11.sp,
                            color = subFg,
                            maxLines = 1,
                            modifier = Modifier.weight(0.95f),
                        )
                        Text(
                            text = "可用空间",
                            fontSize = 11.sp,
                            color = subFg,
                            maxLines = 1,
                            modifier = Modifier.weight(1.15f),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    // 数值行：底部对齐
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                        Row(
                            modifier = Modifier.weight(1.1f),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Text(
                                text = "$recording",
                                fontSize = 40.sp,
                                lineHeight = 42.sp,
                                fontWeight = FontWeight.Bold,
                                color = fg,
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "/ ${controller.rooms.size} 路",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = subFg,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                        }
                        Row(
                            modifier = Modifier.weight(0.95f),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Text(
                                text = "${activeTasks.size}",
                                fontSize = 24.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (activeTasks.isNotEmpty()) accent else fg,
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "个",
                                fontSize = 12.sp,
                                color = subFg,
                                modifier = Modifier.padding(bottom = 3.dp),
                            )
                        }
                        Row(
                            modifier = Modifier.weight(1.15f),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            DiskRing(
                                fraction = (disk?.usedFraction ?: 0.0).toFloat(),
                                color = if (diskLow) Color(0xFFEF4444) else accent,
                                trackColor = accent.copy(alpha = 0.22f),
                                centerText = disk?.let { "${it.usedPercentage.toInt()}%" } ?: "—",
                                centerColor = fg,
                                diameter = 44.dp,
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.padding(bottom = 1.dp)) {
                                Text(
                                    text = disk?.let { String.format(Locale.US, "%.1f GB", it.freeGb) } ?: "—",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (diskLow) Color(0xFFEF4444) else fg,
                                    maxLines = 1,
                                )
                                Text(
                                    text = disk?.let { String.format(Locale.US, "共 %.0f GB", it.totalGb) } ?: "",
                                    fontSize = 10.sp,
                                    color = subFg,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
            if (diskLow) {
                Text(
                    text = "服务器可用空间不足 15 GB，请及时清理",
                    fontSize = 11.sp,
                    color = Color(0xFFEF4444),
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                )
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
        gridItems(shownRooms, key = { it.id }) { room ->
            RoomCard(
                item = room,
                now = now,
                onClick = { onOpenRoom(room.id) },
            )
        }
        if (shownRooms.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    contentAlignment = Alignment.Center,
                ) {
                if (q.isNotEmpty()) {
                    EmptyState(
                        iconRes = TablerOutline.drawable.tabler_ic_search_outline,
                        title = "没有匹配「$q」的直播间",
                        subtitle = "试试搜主播名、备注或房间号",
                    )
                } else if (controller.roomsLoaded) {
                    EmptyState(
                        iconRes = TablerOutline.drawable.tabler_ic_video_off_outline,
                        title = "还没有直播间",
                        subtitle = "点右上角的 + 添加抖音直播间，添加后会自动检查开播",
                    )
                } else {
                    EmptyState(
                        iconRes = TablerOutline.drawable.tabler_ic_video_outline,
                        title = "正在加载直播间…",
                    )
                }
                }
            }
        }
    }
    }
    // 下拉刷新指示器：画在下拉出来的空白处（表头下方）
    val showIndicator = controller.refreshing ||
        refreshState == RefreshState.Pulling ||
        refreshState == RefreshState.ThresholdReached ||
        refreshState == RefreshState.Refreshing
    if (showIndicator) {
        PullIndicator(
            progress = pullProgress,
            refreshing = controller.refreshing || refreshState == RefreshState.Refreshing,
            thresholdReached = refreshState == RefreshState.ThresholdReached,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = topInset + 10.dp),
        )
    }
    }
}

@Composable
private fun DiskRing(
    fraction: Float,
    color: Color,
    trackColor: Color,
    centerText: String,
    centerColor: Color,
    diameter: Dp = 58.dp,
) {
    Box(modifier = Modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 6.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * fraction.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
        }
        Text(
            text = centerText,
            fontSize = if (diameter < 50.dp) 10.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            color = centerColor,
        )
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
                val badgeText = item.statusLabel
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
                    item.roomTitle.isNotEmpty() -> item.roomTitle
                    else -> "房间 ${item.channelId}"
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

@Composable
private fun PullIndicator(
    progress: Float,
    refreshing: Boolean,
    thresholdReached: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "pull")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "angle",
    )
    Row(
        modifier = modifier
            .width(96.dp)
            .height(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(modifier = Modifier.size(14.dp)) {
            val stroke = 1.8.dp.toPx()
            if (refreshing) {
                drawArc(
                    color = colors.primary,
                    startAngle = angle,
                    sweepAngle = 280f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            } else {
                drawArc(
                    color = colors.primary,
                    startAngle = -90f,
                    sweepAngle = (progress.coerceIn(0f, 1f) * 320f).coerceAtLeast(30f),
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = when {
                refreshing -> "正在刷新…"
                thresholdReached || progress >= 0.25f -> "松开刷新"
                else -> "下拉刷新"
            },
            fontSize = 11.sp,
            color = colors.primary,
        )
    }
}
