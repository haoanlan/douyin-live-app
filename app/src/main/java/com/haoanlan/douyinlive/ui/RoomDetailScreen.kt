package com.haoanlan.douyinlive.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.haoanlan.douyinlive.AppController
import com.haoanlan.douyinlive.data.DanmuMessage
import com.haoanlan.douyinlive.data.RecordHistoryEntry
import com.haoanlan.douyinlive.data.RecorderItem
import com.haoanlan.douyinlive.data.parseDanmuSse
import com.haoanlan.douyinlive.net.Api
import com.haoanlan.douyinlive.net.SseConnection
import com.haoanlan.douyinlive.net.danmaSseUrl
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.LocalDismissState
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
fun RoomDetailScreen(controller: AppController, roomId: String, onBack: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val backIcon = MiuixIcons.Symbol.ChevronBackward.toImageVector()
    val room = controller.rooms.firstOrNull { it.id == roomId }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var confirmDelete by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(0) }
    var userPickedTab by remember { mutableStateOf(false) }

    LaunchedEffect(roomId) {
        val current = controller.rooms.firstOrNull { it.id == roomId }
        if (current != null) {
            controller.loadDetail(current.id, current.channelId, current.providerId)
        } else {
            controller.refreshRooms(false, silent = true)
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }
    LaunchedEffect(roomId) {
        while (true) {
            delay(10000)
            controller.refreshRooms(false, silent = true)
        }
    }
    LaunchedEffect(room?.living, room?.isRecording) {
        if (!userPickedTab && room != null) {
            tab = if (room.living || room.isRecording) 0 else 1
        }
    }

    // 实时弹幕 SSE
    DisposableEffect(roomId) {
        controller.clearDanmus()
        val sse = SseConnection(
            url = Api.danmaSseUrl(roomId),
            onEvent = { payload ->
                try {
                    parseDanmuSse(JSONObject(payload))?.let { msg -> controller.pushDanmu(msg) }
                } catch (_: Exception) {
                }
            },
            onConnected = { connected -> controller.danmuConnected = connected },
        )
        sse.start(scope)
        onDispose {
            sse.close()
            controller.danmuConnected = false
        }
    }

    Scaffold(
        containerColor = colors.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .statusBarsPadding()
                    .padding(start = 8.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(onClick = onBack) {
                    Image(
                        imageVector = backIcon,
                        contentDescription = "返回",
                        colorFilter = ColorFilter.tint(colors.onSurface),
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = room?.ownerName ?: "直播间",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (room != null) {
                    Text(
                        text = room.statusLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (room.isRecording) colors.primary else colors.onSurfaceVariantSummary,
                    )
                }
            }
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = paddingValues.calculateTopPadding()),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (room == null) {
                    item {
                        Text(
                            text = "直播间不存在或已删除",
                            fontSize = 14.sp,
                            color = colors.onSurfaceVariantSummary,
                            modifier = Modifier.padding(vertical = 24.dp, horizontal = 4.dp),
                        )
                    }
                } else {
                    // ---- 16:9 视频框 ----
                    item {
                        VideoFrame(room = room, now = now, onClick = {
                            if (room.living || room.isRecording) {
                                scope.launch { controller.prepareLive(room) }
                            }
                        })
                    }
                    // ---- 两个操作按钮 ----
                    item {
                        val busy = controller.busyRoomId == room.id
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MiuixButton(
                                onClick = {
                                    if (busy) return@MiuixButton
                                    scope.launch {
                                        if (room.isRecording) controller.stopRecord(room.id)
                                        else controller.startRecord(room.id)
                                    }
                                },
                                enabled = !busy,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                colors = if (room.isRecording) {
                                    ButtonDefaults.buttonColors(color = colors.error, contentColor = colors.onError)
                                } else {
                                    ButtonDefaults.buttonColorsPrimary()
                                },
                                insideMargin = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = when {
                                        busy -> "处理中…"
                                        room.isRecording -> "停止录制"
                                        else -> "开始录制"
                                    },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            MiuixButton(
                                onClick = { scope.launch { controller.prepareLive(room) } },
                                enabled = room.living || room.isRecording,
                                modifier = Modifier.height(48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    color = colors.tertiaryContainer,
                                    contentColor = colors.onTertiaryContainer,
                                ),
                                insideMargin = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            ) {
                                Text(text = "看直播", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    if (controller.actionError != null) {
                        item {
                            Text(
                                text = controller.actionError ?: "",
                                fontSize = 12.sp,
                                color = colors.error,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    }
                    // ---- 房间信息 + 自动录制 ----
                    item {
                        Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(14.dp)) {
                            Column {
                                Text(
                                    text = room.roomTitle.ifEmpty { "房间 ${room.channelId}" },
                                    style = MiuixTheme.textStyles.title4,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = listOfNotNull(
                                        room.platformLabel,
                                        "房间 ${room.channelId}",
                                        "线路 ${room.usedStream?.takeIf { it.isNotEmpty() } ?: "自动"}",
                                        if (room.onlyAudio) "纯音频" else null,
                                    ).joinToString(" · "),
                                    fontSize = 11.sp,
                                    color = colors.onSurfaceVariantSummary,
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "开播自动录制",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.onSurface,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = when (controller.autoRecord) {
                                                true -> "已开启，开播会自动录制"
                                                false -> "已关闭，需要手动开始录制"
                                                null -> "读取中…"
                                            },
                                            fontSize = 11.sp,
                                            color = colors.onSurfaceVariantSummary,
                                        )
                                    }
                                    val enabled = controller.autoRecord
                                    MiuixButton(
                                        onClick = {
                                            if (enabled == null || controller.detailBusy) return@MiuixButton
                                            scope.launch { controller.setAutoRecord(room.id, !enabled) }
                                        },
                                        enabled = enabled != null && !controller.detailBusy,
                                        colors = ButtonDefaults.buttonColors(
                                            color = colors.tertiaryContainer,
                                            contentColor = colors.onTertiaryContainer,
                                        ),
                                        minHeight = 34.dp,
                                        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                                    ) {
                                        Text(
                                            text = if (enabled == true) "关闭" else "开启",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    // ---- 标签页 ----
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SubTab(label = "实时弹幕", selected = tab == 0) {
                                tab = 0
                                userPickedTab = true
                            }
                            Spacer(Modifier.width(20.dp))
                            SubTab(label = "往期录播", selected = tab == 1) {
                                tab = 1
                                userPickedTab = true
                            }
                            Spacer(Modifier.weight(1f))
                            if (tab == 0) {
                                Text(
                                    text = if (controller.danmuConnected) "● 已连接" else "连接中…",
                                    fontSize = 11.sp,
                                    color = if (controller.danmuConnected) colors.primary else colors.onSurfaceVariantSummary,
                                )
                            } else if (controller.history.isNotEmpty()) {
                                Text(
                                    text = "${controller.history.size} 个录像",
                                    fontSize = 11.sp,
                                    color = colors.onSurfaceVariantSummary,
                                )
                            }
                        }
                    }
                    // ---- 弹幕 / 录播列表 ----
                    if (tab == 0) {
                        if (controller.danmus.isEmpty()) {
                            item {
                                Text(
                                    text = if (room.living || room.isRecording) "等待实时弹幕流入…" else "当前未开播，暂无弹幕",
                                    fontSize = 12.sp,
                                    color = colors.onSurfaceVariantSummary,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 14.dp),
                                )
                            }
                        } else {
                            items(controller.danmus.take(60), key = { it.hashCode() + it.user.hashCode() * 31 + it.text.hashCode() }) { dm ->
                                DanmuRow(dm)
                            }
                        }
                    } else {
                        if (controller.historyLoading) {
                            item {
                                Text(
                                    text = "正在加载…",
                                    fontSize = 12.sp,
                                    color = colors.onSurfaceVariantSummary,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                                )
                            }
                        } else if (controller.history.isEmpty()) {
                            item {
                                Text(
                                    text = "暂无往期录播",
                                    fontSize = 12.sp,
                                    color = colors.onSurfaceVariantSummary,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 14.dp),
                                )
                            }
                        } else {
                            items(controller.history, key = { it.id }) { entry ->
                                HistoryCard(entry = entry, onClick = {
                                    scope.launch { controller.prepareVod(entry) }
                                })
                            }
                        }
                    }
                    // ---- 删除直播间 ----
                    item {
                        MiuixButton(
                            onClick = { confirmDelete = true },
                            enabled = !controller.detailBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                color = colors.surfaceContainerHigh,
                                contentColor = colors.error,
                            ),
                            insideMargin = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                        ) {
                            Text(text = "删除直播间", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    WindowDialog(
        show = confirmDelete,
        title = "删除直播间",
        summary = "删除后不再检查这个直播间，往期录播文件保留。",
        onDismissRequest = { confirmDelete = false },
        onDismissFinished = { confirmDelete = false },
    ) {
        val dismiss = LocalDismissState.current
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MiuixButton(
                onClick = {
                    confirmDelete = false
                    dismiss?.invoke()
                    scope.launch {
                        controller.deleteRoom(roomId)
                        if (controller.rooms.none { it.id == roomId }) onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(color = colors.error, contentColor = colors.onError),
                insideMargin = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
            ) {
                Text(text = "删除", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            MiuixButton(
                onClick = { confirmDelete = false; dismiss?.invoke() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    color = colors.surfaceContainerHigh,
                    contentColor = colors.onSurfaceContainer,
                ),
                insideMargin = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
            ) {
                Text(text = "取消", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun VideoFrame(room: RecorderItem, now: Long, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val live = room.living || room.isRecording
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceContainerHigh)
            .clickable(enabled = live, onClick = onClick),
    ) {
        val img = room.coverUrl ?: room.avatarUrl
        if (img != null) {
            AsyncImage(
                model = img,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.55f))
                    )
                ),
        )
        // 左上状态徽章
        val badgeBg = when {
            room.isRecording -> colors.primary
            room.living -> colors.tertiaryContainer
            else -> Color.Black.copy(alpha = 0.45f)
        }
        val badgeFg = when {
            room.isRecording -> colors.onPrimary
            room.living -> colors.onTertiaryContainer
            else -> Color.White
        }
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(badgeBg)
                .padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = room.statusLabel,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = badgeFg,
            )
        }
        // 左下：时长 / 房间号
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(14.dp)) {
            if (room.isRecording) {
                Text(
                    text = room.elapsedText(now),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
            Text(
                text = if (room.isRecording) room.metaSummary else room.roomTitle.ifEmpty { "房间 ${room.channelId}" },
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.8f),
                maxLines = 1,
            )
        }
        // 中间：播放/未开播
        if (live) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "▶", fontSize = 22.sp, color = Color.White)
            }
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.4f))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
                Text(text = "未开播", fontSize = 13.sp, color = Color.White)
            }
        }
    }
}

@Composable
private fun SubTab(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = Modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) colors.onSurface else colors.onSurfaceVariantSummary,
        )
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .width(22.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(if (selected) colors.primary else Color.Transparent),
        )
    }
}

@Composable
private fun DanmuRow(dm: DanmuMessage) {
    val colors = MiuixTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "${dm.user}：",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = if (dm.isHighlight) colors.error else colors.primary,
        )
        Text(
            text = dm.text,
            fontSize = 13.sp,
            color = if (dm.isHighlight) colors.error else colors.onSurface,
        )
    }
}

@Composable
private fun HistoryCard(entry: RecordHistoryEntry, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(14.dp),
        pressFeedbackType = PressFeedbackType.Sink,
    ) {
        Column {
            Text(
                text = entry.dateTitle,
                style = MiuixTheme.textStyles.title4,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (entry.metaLine.isNotEmpty()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = entry.metaLine,
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariantSummary,
                )
            }
        }
    }
}
