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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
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
    val listStates = listOf(
        rememberLazyListState(),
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
                isContentScrolled = listStates[currentTab].canScrollBackward,
                scrollBehavior = scrollBehaviors[currentTab],
                actions = {
                    if (currentTab == 0) {
                        MiuixButton(
                            onClick = { onAdd() },
                            colors = ButtonDefaults.buttonColorsPrimary(),
                            minHeight = 36.dp,
                            insideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(text = "添加", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
                        listState = listStates[0],
                        scrollBehavior = scrollBehaviors[0],
                        contentPadding = pagePadding,
                        onOpenRoom = onOpenRoom,
                    )
                    1 -> QueueContent(
                        controller = controller,
                        listState = listStates[1],
                        scrollBehavior = scrollBehaviors[1],
                        contentPadding = pagePadding,
                    )
                    2 -> FilesContent(
                        controller = controller,
                        listState = listStates[2],
                        scrollBehavior = scrollBehaviors[2],
                        contentPadding = pagePadding,
                    )
                    else -> MineContent(
                        controller = controller,
                        listState = listStates[3],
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
    listState: androidx.compose.foundation.lazy.LazyListState,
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
    val recording = controller.rooms.count { it.isRecording }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (controller.listError != null) {
            item {
                NoticeCard(text = controller.listError ?: "", onRetry = {
                    scope.launch { controller.refreshRooms(true) }
                })
            }
        }
        if (controller.actionError != null) {
            item {
                Text(
                    text = controller.actionError ?: "",
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
        if (controller.rooms.isNotEmpty()) {
            item {
                Text(
                    text = if (recording > 0) "录制中 $recording · 共 ${controller.rooms.size} 个直播间"
                    else "共 ${controller.rooms.size} 个直播间",
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
        items(controller.rooms, key = { it.id }) { room ->
            RoomCard(
                item = room,
                now = now,
                onClick = { onOpenRoom(room.id) },
            )
        }
        if (controller.rooms.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(18.dp),
                ) {
                    Text(
                        text = if (controller.roomsLoaded) "还没有直播间\n点右上角「添加」加入抖音直播间" else "正在加载…",
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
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
        insideMargin = PaddingValues(14.dp),
        pressFeedbackType = PressFeedbackType.Sink,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoomAvatar(item = item, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.ownerName,
                    style = MiuixTheme.textStyles.title4,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.elapsedText(now) + " · " + item.metaSummary,
                    fontSize = 12.sp,
                    color = if (item.isRecording) colors.primary else colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            if (item.isRecording || item.living) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (item.isRecording) colors.primary.copy(alpha = 0.14f)
                            else colors.tertiaryContainer
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (item.isRecording) "录制中" else "直播中",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (item.isRecording) colors.primary else colors.onTertiaryContainer,
                    )
                }
            } else {
                Text(
                    text = "监听中",
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariantSummary,
                )
            }
        }
    }
}
