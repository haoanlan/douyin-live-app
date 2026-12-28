package com.haoanlan.douyinlive.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import java.util.Locale
import com.haoanlan.douyinlive.AppController
import com.haoanlan.douyinlive.ui.theme.LocalTargetColors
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
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
fun HomeScreen(
    controller: AppController,
    initialTab: Int,
    onTabSelected: (Int) -> Unit,
    onOpenRoom: (String) -> Unit,
    onOpenTool: (String) -> Unit,
    onOpenPage: (String) -> Unit = {},
) {
    val colors = MiuixTheme.colorScheme
    val targetColors = LocalTargetColors.current
    val backdrop = rememberLayerBackdrop()
    val pagerState = rememberPagerState(initialPage = initialTab, pageCount = { 5 })
    val roomsState = rememberLazyGridState()
    val listStates = listOf(
        rememberLazyListState(),
        rememberLazyListState(),
        rememberLazyListState(),
        // 文件列表用上次的滚动位置做初值：第一帧就在原位，不再先渲染顶部再跳过去（闪一帧）
        rememberLazyListState(
            initialFirstVisibleItemIndex = controller.filesScrollIndex,
            initialFirstVisibleItemScrollOffset = controller.filesScrollOffset,
        ),
    )
    val scope = rememberCoroutineScope()
    // 用 currentPage（跟原来一致）：settledPage 导致标题/底栏高亮要等滑完才动，副作用太多
    val currentTab = pagerState.currentPage
    val titles = listOf("录播tools", "队列", "处理", "文件", "我的")
    var searching by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) { onTabSelected(pagerState.currentPage) }


    LaunchedEffect(Unit) {
        if (!controller.roomsLoaded) controller.refreshRooms(fetchLive = true)
        controller.warmToolCaches()
        var tick = 0
        while (true) {
            delay(8000)
            tick++
            // 每 3 次轮询（24s）带一次 live-info：只靠列表拿不到新开播/新封面
            controller.refreshRooms(fetchLive = tick % 3 == 0, silent = true)
        }
    }

    // 图标/文案固定不变：每次重组都新建一份会让 GlassNavigationBar 内部记的状态反复重建，主题渐变时底栏会闪
    val navIconRoom = MiuixIcons.Symbol.Video.toImageVector()
    val navIconQueue = ImageVector.vectorResource(TablerOutline.drawable.tabler_ic_stack_2_outline)
    val navIconTools = ImageVector.vectorResource(TablerOutline.drawable.tabler_ic_tools_outline)
    val navIconFolder = ImageVector.vectorResource(TablerOutline.drawable.tabler_ic_folder_outline)
    val navIconMine = MiuixIcons.Symbol.Settings.toImageVector()
    // 底栏玻璃材质是按背景亮度（<0.5）在深浅两套之间硬切的：主题渐变到半路会突然换材质 → 浅色切换时闪一下。
    // 这里按“目标主题”挑好材质传进去，整段过渡只用一套，不再半路跳变。
    val targetIsDark = (targetColors ?: colors).background.luminance() < 0.5f
    val navItems = remember(navIconRoom, navIconQueue, navIconTools, navIconFolder, navIconMine) {
        listOf(
            GlassNavigationItem(icon = navIconRoom, label = "房间"),
            GlassNavigationItem(icon = navIconQueue, label = "队列"),
            GlassNavigationItem(icon = navIconTools, label = "处理"),
            GlassNavigationItem(icon = navIconFolder, label = "文件"),
            GlassNavigationItem(icon = navIconMine, label = "我的"),
        )
    }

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
                shadow = null,
                material = if (targetIsDark) GlassMaterials.PuredThinGlassDark else GlassMaterials.PuredThinGlassLight,
                stroke = GlassEdgeStrokes.forTheme(isDark = targetIsDark),
                // 底栏自己会对图标/文字颜色做 animateColorAsState；喂“过渡中的颜色”会让它追一个还在变的目标 → 慢半拍。
                // 这里直接喂目标主题的文字色，让它自己平滑过渡一次。
                selectedColor = (targetColors ?: colors).let {
                    if (MiuixTheme.isDynamicColor) it.primary else it.onBackground
                },
                unselectedColor = (targetColors ?: colors).onBackground,
                indicatorColor = colors.primary.copy(alpha = 0.12f),
                indicatorPressedColor = colors.primary.copy(alpha = 0.20f),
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
                        onOpenPage = onOpenPage,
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
                                onClick = { showAddDialog = true },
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
    if (showAddDialog) {
        AddRoomDialog(controller = controller, onDismiss = { showAddDialog = false })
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
    val recordingAnim by animateIntAsState(targetValue = recording, animationSpec = tween(500), label = "recordingCount")
    val tasksAnim by animateIntAsState(targetValue = activeTasks.size, animationSpec = tween(500), label = "activeTaskCount")
    val runningTasks = controller.tasks.count { it.isRunning }
    val pendingTasks = controller.tasks.count { it.isPending }
    val disk = controller.diskSpace
    val diskLow = disk != null && disk.freeGb < 15.0

    val ptrState = rememberPullToRefreshState()
    val topInset = contentPadding.calculateTopPadding()
    Box(modifier = Modifier.fillMaxSize()) {
    PullToRefresh(
        isRefreshing = controller.refreshing,
        onRefresh = { scope.launch { controller.refreshRooms(true) } },
        pullToRefreshState = ptrState,
        refreshTexts = listOf("下拉刷新", "松开刷新", "正在刷新", "刷新完成"),
        color = colors.primary,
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
            // 按字体度量把各数值的“字形底边”对齐（右侧保留两行：可用 / 共 N GB）
            val measurer = rememberTextMeasurer()
            val density = LocalDensity.current
            val bigStyle = TextStyle(fontSize = 40.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold)
            val style15 = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold)
            val style10 = TextStyle(fontSize = 10.sp)
            val mBig = remember(measurer) { measurer.measure("0", bigStyle) }
            val m13 = remember(measurer) { measurer.measure("0", TextStyle(fontSize = 13.sp)) }
            val m24 = remember(measurer) { measurer.measure("0", TextStyle(fontSize = 24.sp, lineHeight = 26.sp)) }
            val m12 = remember(measurer) { measurer.measure("0", TextStyle(fontSize = 12.sp)) }
            val m15 = remember(measurer) { measurer.measure("34.1 GB", style15) }
            val m10 = remember(measurer) { measurer.measure("共 80 GB", style10) }
            fun descOf(m: androidx.compose.ui.text.TextLayoutResult) = m.getLineBottom(0) - m.getLineBaseline(0)
            val dBig = descOf(mBig)
            val d13 = descOf(m13)
            val d24 = descOf(m24)
            val d12 = descOf(m12)
            val d15 = descOf(m15)
            val d10 = descOf(m10)
            // 所有底部（数字、单位、共 N GB、磁盘环底）对齐到大数字字形底边
            val baseB = maxOf(dBig, d13, d24, d12, d10)
            fun baselinePad(b: Float): Dp = with(density) { (baseB - b).coerceAtLeast(0f).toDp() }
            val padBig = baselinePad(dBig)
            val pad13 = baselinePad(d13)
            val pad24 = baselinePad(d24)
            val pad12 = baselinePad(d12)
            val padCol = baselinePad(d10) // 底行“共 N GB”与数字底边对齐
            val padRing = with(density) { baseB.toDp() } // 环底边 = 数字字形底边
            // LazyGrid 的 item 里平铺多个子节点是叠着画的（不是竖排）——必须包一层 Column，不然告警文字会压在卡片标题行上
            Column(modifier = Modifier.fillMaxWidth()) {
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
                                text = "$recordingAnim",
                                fontSize = 40.sp,
                                lineHeight = 42.sp,
                                fontWeight = FontWeight.Bold,
                                color = fg,
                                modifier = Modifier.padding(bottom = padBig),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "/ ${controller.rooms.size} 路",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = subFg,
                                modifier = Modifier.padding(bottom = pad13),
                            )
                        }
                        Row(
                            modifier = Modifier.weight(0.95f),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Text(
                                text = "$tasksAnim",
                                fontSize = 24.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (activeTasks.isNotEmpty()) accent else fg,
                                modifier = Modifier.padding(bottom = pad24),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "个",
                                fontSize = 12.sp,
                                color = subFg,
                                modifier = Modifier.padding(bottom = pad12),
                            )
                        }
                        Row(
                            modifier = Modifier.weight(1.15f),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Box(modifier = Modifier.padding(bottom = padRing)) {
                                DiskRing(
                                    fraction = (disk?.usedFraction ?: 0.0).toFloat(),
                                    color = if (diskLow) Color(0xFFEF4444) else accent,
                                    trackColor = accent.copy(alpha = 0.22f),
                                    centerText = disk?.let { "${it.usedPercentage.toInt()}%" } ?: "—",
                                    centerColor = fg,
                                    diameter = 42.dp,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.padding(bottom = padCol)) {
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
                // 独立一条圆角告警条，不再是一行贴在夹缝里的红字
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFEF4444).copy(alpha = 0.10f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444)),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "服务器可用空间不足 15 GB，请及时清理",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFEF4444),
                        maxLines = 1,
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
        gridItems(shownRooms, key = { it.id }) { room ->
            // 轮询导致卡片重排时有位置动画，不再瞬间跳位
            Box(Modifier.animateItem()) {
                RoomCard(
                    item = room,
                    onClick = { onOpenRoom(room.id) },
                )
            }
        }
        if (shownRooms.isEmpty()) {
            if (q.isEmpty() && !controller.roomsLoaded) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        repeat(2) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(Modifier.weight(1f)) { RoomSkeletonCard() }
                                Box(Modifier.weight(1f)) { RoomSkeletonCard() }
                            }
                        }
                    }
                }
            } else {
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
                        } else {
                            EmptyState(
                                iconRes = TablerOutline.drawable.tabler_ic_video_off_outline,
                                title = "还没有直播间",
                                subtitle = "点右上角的 + 添加抖音直播间，添加后会自动检查开播",
                            )
                        }
                    }
                }
            }
        }
    }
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
    val frac by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(600),
        label = "diskRing",
    )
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
                sweepAngle = 360f * frac,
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

/** 录制时长单独 tick：只让这一小块每秒重组，首页卡片不跟着整屏刷新 */
@Composable
private fun ElapsedText(item: RecorderItem, modifier: Modifier = Modifier) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(item.id) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    Text(
        text = item.elapsedText(now),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color.White,
        maxLines = 1,
        modifier = modifier,
    )
}

@Composable
private fun RoomCard(
    item: RecorderItem,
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
                    ElapsedText(
                        item = item,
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
private fun RoomSkeletonCard() {
    val colors = MiuixTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "roomSkeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surfaceContainerHigh.copy(alpha = alpha)),
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.62f)
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(colors.surfaceContainerHigh.copy(alpha = alpha)),
        )
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.42f)
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(colors.surfaceContainerHigh.copy(alpha = alpha)),
        )
    }
}
