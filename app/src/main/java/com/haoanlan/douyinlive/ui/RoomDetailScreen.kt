package com.haoanlan.douyinlive.ui

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haoanlan.douyinlive.AppController
import com.haoanlan.douyinlive.data.DanmuMessage
import com.haoanlan.douyinlive.data.RecordHistoryEntry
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
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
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
    val backdrop = rememberLayerBackdrop()
    val listState = rememberLazyListState()
    val backIcon = MiuixIcons.Symbol.ChevronBackward.toImageVector()
    val room = controller.rooms.firstOrNull { it.id == roomId }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var confirmDelete by remember { mutableStateOf(false) }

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
            GlassTopAppBar(
                title = room?.ownerName ?: "直播间",
                expandable = false,
                backdrop = backdrop,
                isContentScrolled = true,
                navigationIcon = {
                    GlassIconButton(onClick = onBack) {
                        Image(
                            imageVector = backIcon,
                            contentDescription = "返回",
                            colorFilter = ColorFilter.tint(colors.onSurface),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                },
            )
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = paddingValues.calculateTopPadding())
                    .navigationBarsPadding(),
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    item {
                        Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RoomAvatar(item = room, size = 56.dp)
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = room.ownerName,
                                        style = MiuixTheme.textStyles.title3,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = if (room.roomTitle.isNotEmpty()) room.roomTitle
                                        else "抖音 · 房间号 ${room.channelId}",
                                        fontSize = 12.sp,
                                        color = colors.onSurfaceVariantSummary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
                            Column {
                                Text(
                                    text = room.elapsedText(now),
                                    style = MiuixTheme.textStyles.title3,
                                    color = if (room.isRecording) colors.primary else colors.onSurface,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = listOf(
                                        room.state,
                                        room.metaSummary,
                                        if (room.living) "开播中" else "未开播",
                                    ).joinToString(" · "),
                                    fontSize = 12.sp,
                                    color = colors.onSurfaceVariantSummary,
                                )
                            }
                        }
                    }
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
                                    .height(50.dp),
                                colors = if (room.isRecording) {
                                    ButtonDefaults.buttonColors(color = colors.error, contentColor = colors.onError)
                                } else {
                                    ButtonDefaults.buttonColorsPrimary()
                                },
                                insideMargin = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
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
                            if (room.living) {
                                MiuixButton(
                                    onClick = { scope.launch { controller.prepareLive(room) } },
                                    modifier = Modifier.height(50.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        color = colors.tertiaryContainer,
                                        contentColor = colors.onTertiaryContainer,
                                    ),
                                    insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                ) {
                                    Text(text = "看直播", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    item {
                        Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "开播自动录制",
                                        style = MiuixTheme.textStyles.title4,
                                        color = colors.onSurface,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = when (controller.autoRecord) {
                                            true -> "已开启，开播会自动录制"
                                            false -> "已关闭，需要手动开始录制"
                                            null -> "读取中…"
                                        },
                                        fontSize = 12.sp,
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
                                    minHeight = 36.dp,
                                    insideMargin = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = if (enabled == true) "关闭" else "开启",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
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
                    item {
                        SmallTitle(
                            text = if (controller.danmuConnected) "实时弹幕" else "实时弹幕（连接中…）",
                            insideMargin = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                        )
                    }
                    if (controller.danmus.isEmpty()) {
                        item {
                            Text(
                                text = if (room.living) "等待实时弹幕流入…" else "暂无弹幕",
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariantSummary,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    } else {
                        items(controller.danmus.take(40), key = { it.hashCode() + it.user.hashCode() + it.text.hashCode() }) { dm ->
                            DanmuRow(dm)
                        }
                    }
                    item {
                        SmallTitle(
                            text = "往期录播",
                            insideMargin = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                        )
                    }
                    if (controller.historyLoading) {
                        item {
                            Text(
                                text = "正在加载…",
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariantSummary,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    } else if (controller.history.isEmpty()) {
                        item {
                            Text(
                                text = "暂无往期录播",
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariantSummary,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    } else {
                        items(controller.history, key = { it.id }) { entry ->
                            HistoryCard(entry = entry, onClick = {
                                scope.launch { controller.prepareVod(entry) }
                            })
                        }
                    }
                    item {
                        MiuixButton(
                            onClick = { confirmDelete = true },
                            enabled = !controller.detailBusy,
                            modifier = Modifier.fillMaxWidth(),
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
private fun DanmuRow(dm: DanmuMessage) {
    val colors = MiuixTheme.colorScheme
    Row {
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
