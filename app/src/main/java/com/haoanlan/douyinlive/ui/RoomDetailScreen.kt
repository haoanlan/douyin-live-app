package com.haoanlan.douyinlive.ui

import android.widget.Toast
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.compose.BackHandler
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.util.Rational
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import java.util.Locale
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.haoanlan.douyinlive.AppController
import com.haoanlan.douyinlive.MainActivity
import com.haoanlan.douyinlive.data.DanmuMessage
import com.haoanlan.douyinlive.data.RecordHistoryEntry
import com.haoanlan.douyinlive.data.RecorderItem
import com.haoanlan.douyinlive.data.ServerFile
import com.haoanlan.douyinlive.data.formatHms
import com.haoanlan.douyinlive.data.parseDanmuSse
import com.haoanlan.douyinlive.net.Api
import com.haoanlan.douyinlive.net.SseConnection
import com.haoanlan.douyinlive.net.danmaSseUrl
import com.composables.icons.tabler.outline.R as TablerOutline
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
fun RoomDetailScreen(
    controller: AppController,
    roomId: String,
    /** 上层盖了设置页时暂停播放（画面保留、声音停） */
    obscured: Boolean = false,
    onBack: () -> Unit,
    onOpenSettings: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val backIcon = MiuixIcons.Symbol.ChevronBackward.toImageVector()
    val room = controller.rooms.firstOrNull { it.id == roomId }
    var tab by remember { mutableIntStateOf(0) }
    var userPickedTab by remember { mutableStateOf(false) }
    var streamUrl by remember { mutableStateOf<String?>(null) }
    var streamLoading by remember { mutableStateOf(false) }
    var streamError by remember { mutableStateOf<String?>(null) }
    var reconnectTick by remember { mutableIntStateOf(0) }
    var sseRetry by remember { mutableIntStateOf(0) }
    var audioOnly by remember { mutableStateOf(false) }
    var danmuOverlay by remember { mutableStateOf(true) }
    var fullscreen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var videoAspect by remember { mutableStateOf(1f) }
    var aspectKnown by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var downloadingId by remember { mutableStateOf<Long?>(null) }
    var vodUrl by remember { mutableStateOf<String?>(null) }
    var vodTitle by remember { mutableStateOf("") }
    var vodEntryId by remember { mutableStateOf<Long?>(null) }
    var vodBusyId by remember { mutableStateOf<Long?>(null) }
    val inPip = MainActivity.inPip.value

    // room?.id 进 key：进程被杀重建后 rooms 是空的，等 refreshRooms 回来再补拉详情
    LaunchedEffect(roomId, room?.id) {
        val current = controller.rooms.firstOrNull { it.id == roomId }
        if (current != null) {
            controller.loadDetail(current.id, current.channelId, current.providerId)
            controller.prefetchRoomSettings(roomId)
        } else {
            controller.refreshRooms(false, silent = true)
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

    fun exitVod() {
        vodUrl = null
        vodTitle = ""
        vodEntryId = null
        paused = false
        controlsVisible = true
        // 回到直播：流地址没拿到的（进房时离线、或回放期间才开播）重新拉一次，别停在封面头像
        val r = room
        if (r != null && (r.living || r.isRecording) && streamUrl == null) reconnectTick++
    }

    BackHandler(enabled = fullscreen || vodUrl != null) {
        if (vodUrl != null) {
            // 回放中返回 = 直接回上一页；不先 exitVod：页面的退出动画里会把 vodTitle 清掉，露出封面/头像闪一下
            // （播放器在详情页销毁时由 DisposableEffect 释放）。想回直播间用画面左上角「返回直播」
            fullscreen = false
            onBack()
        } else if (fullscreen) {
            fullscreen = false
        }
    }

    // 直播流地址
    LaunchedEffect(room?.living, reconnectTick) {
        val r = room
        if (r == null) {
            streamUrl = null
            streamError = null
            return@LaunchedEffect
        }
        // 停止录制后仍保持当前拉流（停录会让后端拿不到新流地址）；未开播且没在录且没有已有流时才清空
        if (!r.living && !r.isRecording) {
            if (streamUrl == null) streamError = null
            return@LaunchedEffect
        }
        streamLoading = true
        streamError = null
        try {
            val (url, err) = controller.fetchLiveStreamUrl(r.id)
            if (url == null) {
                streamError = err ?: "拉流未就绪 · 点击重试"
                streamUrl = null
            } else {
                streamUrl = url
            }
        } finally {
            streamLoading = false
        }
    }

    // 内嵌播放器：一个 ExoPlayer 实例，直播 / 往期回放切换 MediaItem
    val exo: ExoPlayer? = remember {
        ExoPlayer.Builder(context).build().apply { playWhenReady = false }
    }
    DisposableEffect(Unit) {
        onDispose {
            exo?.playWhenReady = false
            exo?.release()
        }
    }
    LaunchedEffect(streamUrl, vodUrl) {
        val url = vodUrl ?: streamUrl
        if (url == null) {
            exo?.stop()
        } else {
            exo?.setMediaItem(MediaItem.fromUri(url))
            exo?.prepare()
        }
    }
    LaunchedEffect(streamUrl) { paused = false; controlsVisible = true; aspectKnown = false }
    LaunchedEffect(controller.actionError) {
        val err = controller.actionError
        if (err != null) {
            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
            controller.actionError = null
        }
    }
    LaunchedEffect(vodUrl) {
        paused = false
        if (vodUrl != null) audioOnly = false
    }
    // 全屏时 4 秒后自动隐藏控件，点一下画面重新显示
    LaunchedEffect(fullscreen, controlsVisible) {
        if (fullscreen && controlsVisible) {
            delay(4000)
            controlsVisible = false
        }
    }
    LaunchedEffect(paused, exo, obscured) {
        // 省流听播也要有声音：不再静音，只是不渲染视频画面；设置页盖在上面时暂停
        exo?.volume = 1f
        if (exo != null) exo.playWhenReady = !paused && !obscured
    }
    LaunchedEffect(fullscreen, videoAspect, aspectKnown) {
        val act = context as? Activity
        if (act != null) {
            // 还不知道真实宽高时别先转横屏，等 onVideoSize 给出方向
            if (fullscreen && !aspectKnown) return@LaunchedEffect
            act.requestedOrientation = if (fullscreen) {
                // 横屏直播（宽>=高）转横屏；竖屏直播保持竖屏
                if (videoAspect >= 0.95f) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }
    // 全屏时隐藏系统栏，退出时恢复
    DisposableEffect(fullscreen) {
        val window = (context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        if (controller != null) {
            if (fullscreen) {
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            if (fullscreen) controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            (context as? Activity)?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // 实时弹幕 SSE（sseRetry 自增 = 手动重连，重新建一条连接）
    LaunchedEffect(roomId) {
        controller.clearDanmus()
        sseRetry = 0
    }
    DisposableEffect(roomId, sseRetry) {
        val sse = SseConnection(
            url = Api.danmaSseUrl(roomId),
            onEvent = { payload ->
                try {
                    parseDanmuSse(JSONObject(payload))?.let { msg -> controller.pushDanmu(msg) }
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                }
            },
            onConnected = { connected ->
                controller.danmuConnected = connected
                if (connected) controller.danmuRetries = 0
            },
            onRetrying = { tries -> controller.danmuRetries = tries },
            authKey = Api.passkey,
        )
        sse.start(scope)
        onDispose {
            sse.close()
            controller.danmuConnected = false
        }
    }

    fun enterPip() {
        val act = context as? Activity ?: return
        try {
            // 竖屏直播用 9:16，横屏用 16:9
            val ratio = if (videoAspect < 0.95f) Rational(9, 16) else Rational(16, 9)
            act.enterPictureInPictureMode(
                PictureInPictureParams.Builder()
                    .setAspectRatio(ratio)
                    .build()
            )
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    Scaffold(
        containerColor = colors.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (!fullscreen && !inPip) {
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
                    GlassIconButton(onClick = { onOpenSettings(roomId) }) {
                        Image(
                            painter = painterResource(TablerOutline.drawable.tabler_ic_settings_outline),
                            contentDescription = "直播间设置",
                            colorFilter = ColorFilter.tint(colors.onSurface),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        },
    ) { paddingValues ->
        if (room == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = paddingValues.calculateTopPadding()),
            ) {
                Text(
                    text = if (controller.roomsLoaded) "直播间不存在或已删除" else "正在加载…",
                    fontSize = 14.sp,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(24.dp),
                )
            }
            return@Scaffold
        }

        if (inPip) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                if (exo != null) {
                    AndroidView(
                        factory = { ctx ->
                            createTexturePlayerView(ctx).apply {
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                player = exo
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = paddingValues.calculateTopPadding()),
        ) {
            // ---- 固定的播放区 ----
            PlayerBox(
                room = room,
                exo = exo,
                streamUrl = streamUrl,
                loading = streamLoading,
                error = streamError,
                audioOnly = audioOnly,
                danmuOverlay = danmuOverlay,
                danmus = controller.danmus,
                danmuTick = controller.danmuTick,
                paused = paused,
                obscured = obscured,
                controlsVisible = controlsVisible,
                fullscreen = fullscreen,
                vodTitle = vodTitle.takeIf { vodUrl != null },
                modifier = if (fullscreen) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(16.dp))
                },
                onVideoSize = { w, h ->
                    if (w > 0 && h > 0) {
                        videoAspect = w.toFloat() / h.toFloat()
                        aspectKnown = true
                    }
                },
                onRetry = { reconnectTick++ },
                onToggleAudioOnly = { audioOnly = !audioOnly },
                onToggleDanmu = { danmuOverlay = !danmuOverlay },
                onEnterPip = { enterPip() },
                onToggleFullscreen = { fullscreen = !fullscreen },
                onTogglePause = { paused = !paused }
                , onToggleControls = { controlsVisible = !controlsVisible },
                onExitVod = { exitVod() },
            )

            if (!fullscreen) {
                // ---- 操作行 ----
                val busy = controller.busyRoomId == room.id
                fun toast(msg: String) {
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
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
                            .fillMaxWidth()
                            .height(46.dp),
                        colors = if (room.isRecording) {
                            ButtonDefaults.buttonColors(color = colors.error, contentColor = colors.onError)
                        } else {
                            ButtonDefaults.buttonColorsPrimary()
                        },
                        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!busy) {
                                Image(
                                    painter = painterResource(
                                        if (room.isRecording) TablerOutline.drawable.tabler_ic_player_stop_outline
                                        else TablerOutline.drawable.tabler_ic_player_record_outline
                                    ),
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(
                                        if (room.isRecording) colors.onError else colors.onPrimary
                                    ),
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                            }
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
                    }
                    val showCut = room.isRecording
                    val monitoring = !room.disableAutoCheck
                    val showStopMonitor = monitoring
                    val showStartMonitor = !monitoring && !room.isRecording
                    // 出现/消失带折叠动画，录制状态切换时下面的标签页不再整体跳一下
                    AnimatedVisibility(
                        visible = showCut || showStopMonitor || showStartMonitor,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Column {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (showCut) {
                                SecondaryAction(
                                    label = "切割",
                                    icon = TablerOutline.drawable.tabler_ic_cut_outline,
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    scope.launch {
                                        controller.cutRecord(room.id)
                                        toast("已切割，录制继续")
                                    }
                                }
                            }
                            if (showStopMonitor) {
                                SecondaryAction(
                                    label = "停止监控",
                                    icon = TablerOutline.drawable.tabler_ic_player_stop_outline,
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    scope.launch {
                                        controller.stopMonitoring(room.id)
                                        toast("已停止监控")
                                    }
                                }
                            }
                            if (showStartMonitor) {
                                SecondaryAction(
                                    label = "开始监控",
                                    icon = TablerOutline.drawable.tabler_ic_playlist_add_outline,
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    scope.launch {
                                        controller.startMonitoring(room.id)
                                        toast("已开始监控")
                                    }
                                }
                            }
                            }
                        }
                    }
                }
                // ---- 标签页 ----
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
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
                        if (controller.danmuRetries >= 3) {
                            // 连了几次都失败：给一个能点的地方重连（不是 toast）
                            Text(
                                text = "弹幕已断开 · 点击重试",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.error,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.error.copy(alpha = 0.10f))
                                    .clickable {
                                        controller.danmuRetries = 0
                                        sseRetry++
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        } else {
                            Text(
                                text = if (controller.danmuConnected) "● 已连接" else "连接中…",
                                fontSize = 11.sp,
                                color = if (controller.danmuConnected) colors.primary else colors.onSurfaceVariantSummary,
                            )
                        }
                    } else if (controller.history.isNotEmpty()) {
                        Text(
                            text = "${controller.history.size} 个录像",
                            fontSize = 11.sp,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                }
                // ---- 滚动区 ----
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .fadingTopEdge(listState, 26.dp),
                    state = listState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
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
                            // key 用 DanmuMessage.id（pushDanmu 自增序号，永远唯一）；带 key 才能让 animateItem 做位移动画
                            items(controller.danmus.take(80), key = { it.id }) { dm ->
                                DanmuRow(dm, modifier = Modifier.animateItem())
                            }
                        }
                    } else {
                        if (controller.historyLoading && controller.history.isEmpty()) {
                            items(4) { HistorySkeletonCard() }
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
                            items(controller.history) { entry ->
                                HistoryCard(
                                    entry = entry,
                                    onClick = {
                                        if (vodBusyId == null) {
                                            vodBusyId = entry.id
                                            scope.launch {
                                                val url = controller.resolveVodUrl(entry)
                                                vodBusyId = null
                                                if (url == null) {
                                                    Toast.makeText(context, controller.actionError ?: "播放失败，文件可能已删除", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    vodTitle = entry.title.trim().ifEmpty { "往期回放" }
                                                    vodEntryId = entry.id
                                                    vodUrl = url
                                                }
                                            }
                                        }
                                    },
                                    onDownload = {
                                        if (downloadingId == null) {
                                            downloadingId = entry.id
                                            scope.launch {
                                                val err = controller.downloadHistoryEntry(entry)
                                                downloadingId = null
                                                Toast.makeText(
                                                    context,
                                                    err ?: "已开始下载，进度见通知栏",
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                        }
                                    },
                                    playBusy = vodBusyId == entry.id,
                                    downloadBusy = downloadingId == entry.id,
                                    playing = vodEntryId != null && vodEntryId == entry.id,
                                )
                            }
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
private fun PlayerBox(
    room: RecorderItem,
    exo: ExoPlayer?,
    streamUrl: String?,
    loading: Boolean,
    error: String?,
    audioOnly: Boolean,
    danmuOverlay: Boolean,
    danmus: List<DanmuMessage>,
    danmuTick: Int,
    paused: Boolean,
    obscured: Boolean,
    controlsVisible: Boolean,
    fullscreen: Boolean,
    vodTitle: String? = null,
    modifier: Modifier = Modifier,
    onVideoSize: (Int, Int) -> Unit = { _, _ -> },
    onRetry: () -> Unit,
    onToggleAudioOnly: () -> Unit,
    onToggleDanmu: () -> Unit,
    onEnterPip: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleControls: () -> Unit,
    onExitVod: () -> Unit = {},
) {
    val live = room.living || room.isRecording
    val showCover = !live && streamUrl == null && vodTitle == null
    // AndroidView 的 factory 只跑一次，用它读最新暂停状态
    val pausedNow = rememberUpdatedState(paused || obscured)
    // 全屏时系统栏被隐藏，insets 会归零；记住隐藏前的高度，顶部返回 / 省流听播要留出状态栏的位置，
    // 不然把状态栏划出来会直接盖在按钮上
    val statusTopInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var fullscreenTopInset by remember { mutableStateOf(statusTopInset) }
    LaunchedEffect(statusTopInset) { if (statusTopInset > fullscreenTopInset) fullscreenTopInset = statusTopInset }
    val edgeTop = if (fullscreen) fullscreenTopInset + 2.dp else 10.dp
    val edgeBottom = if (fullscreen) WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 12.dp else 12.dp
    // 回放进度：轮询位置/时长，拖动时暂停回写位置
    var vodPosMs by remember { mutableLongStateOf(0L) }
    var vodDurMs by remember { mutableLongStateOf(0L) }
    var vodScrubbing by remember { mutableStateOf(false) }
    var vodScrubFrac by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(vodTitle, exo) {
        vodPosMs = 0L
        vodDurMs = 0L
        vodScrubFrac = 0f
        if (exo == null || vodTitle == null) return@LaunchedEffect
        while (true) {
            delay(300)
            val d = exo.duration
            if (d != C.TIME_UNSET && d > 0) vodDurMs = d
            if (!vodScrubbing) {
                vodPosMs = exo.currentPosition.coerceAtLeast(0L)
                if (vodDurMs > 0) vodScrubFrac = (vodPosMs.toFloat() / vodDurMs).coerceIn(0f, 1f)
            }
        }
    }
    // 视频尺寸是否已知：未知时 TextureView 会以 aspect=0 铺满容器导致首帧拉伸，先盖一层底色
    var sizeKnown by remember(exo, streamUrl, vodTitle) {
        mutableStateOf(exo?.videoSize?.let { it.width > 0 && it.height > 0 } ?: false)
    }
    DisposableEffect(exo, streamUrl, vodTitle) {
        if (exo?.videoSize?.let { it.width > 0 && it.height > 0 } == true) sizeKnown = true
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) sizeKnown = true
                onVideoSize(videoSize.width, videoSize.height)
            }
        }
        exo?.addListener(listener)
        onDispose { exo?.removeListener(listener) }
    }
    Box(
        modifier = modifier
            .background(Color(0xFF16171A))
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = onToggleControls,
            ),
    ) {
        // 未开播显示封面；开播/播放/回放时一律用灰黑底
        if (showCover) {
            val img = room.coverUrl ?: room.avatarUrl
            if (img != null) {
                AsyncImage(
                    model = img,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.6f))
                            )
                        ),
                )
            }
        }
        // 播放器
        if (exo != null && !audioOnly) {
            AndroidView(
                factory = { ctx ->
                    createTexturePlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        player = exo
                    }.also {
                        // 画面容器就绪后再开播，避免先出声音后出画面；但别把用户按的暂停顶掉
                        exo.playWhenReady = !pausedNow.value
                    }
                },
                modifier = Modifier.fillMaxSize(),
                onRelease = { it.player = null },
            )
            // 尺寸未定前遮住画面，避免 TextureView 以 aspect=0 铺满容器产生的拉伸帧
            if (!sizeKnown) {
                Box(modifier = Modifier.fillMaxSize().background(Color(0xFF16171A)))
            }
        } else if (exo != null && audioOnly) {
            LaunchedEffect(exo, audioOnly) { exo.playWhenReady = !pausedNow.value }
        }
        if (audioOnly && exo != null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = "省流听播中…", fontSize = 13.sp, color = Color.White.copy(alpha = 0.7f))
            }
        }
        // 透明点击层：AndroidView(PlayerView) 会吃掉触摸事件，盖一层让点画面能显隐控件
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                    onClick = onToggleControls,
                ),
        )
        // 弹幕浮层：横向飘屏
        if (danmuOverlay && live && vodTitle == null) {
            DanmakuOverlay(
                danmus = danmus,
                tick = danmuTick,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 44.dp, bottom = 52.dp)
                    .clipToBounds(),
            )
        }
        val showControls = controlsVisible || (streamUrl == null && vodTitle == null)
        if (showControls) {
            // 顶部栏：全屏时 = 返回 + 主播名 + 省流听播；竖屏 = 状态徽章 + 省流听播
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .background(
                        if (fullscreen) Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.5f), Color.Transparent)
                        ) else Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Transparent)
                        )
                    )
                    .padding(start = 10.dp, end = 10.dp, top = edgeTop, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (fullscreen) {
                    OverlayIconButton(
                        icon = TablerOutline.drawable.tabler_ic_arrow_left_outline,
                        label = "退出全屏",
                        onClick = onToggleFullscreen,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = room.ownerName.ifBlank { "直播间" },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                } else if (vodTitle != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color.Black.copy(alpha = 0.5f))
                            .clickable(onClick = onExitVod)
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(TablerOutline.drawable.tabler_ic_arrow_left_outline),
                            contentDescription = "返回直播",
                            colorFilter = ColorFilter.tint(Color.White),
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "返回直播",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = vodTitle ?: "",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color.Black.copy(alpha = 0.5f))
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        room.isRecording -> Color(0xFFEF4444)
                                        live -> Color(0xFFF59E0B)
                                        else -> Color(0xFF9CA3AF)
                                    }
                                ),
                        )
                        Spacer(Modifier.width(5.dp))
                        if (room.isRecording) {
                            RecordTimerText(room)
                        } else {
                            Text(
                                text = room.statusLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                }
                if (live && vodTitle == null) {
                    OverlayPill(
                        text = "省流听播",
                        active = audioOnly,
                        onClick = onToggleAudioOnly,
                    )
                }
            }
            // 底部控制条（回放进度条放在暂停与右侧按钮之间）
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))))
                    .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = edgeBottom),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (exo != null) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .clickable(onClick = onTogglePause),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (paused) {
                            Image(
                                painter = painterResource(TablerOutline.drawable.tabler_ic_player_play_outline),
                                contentDescription = "播放",
                                colorFilter = ColorFilter.tint(Color.White),
                                modifier = Modifier.size(17.dp),
                            )
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(1.5.dp))
                                        .background(Color.White),
                                )
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(1.5.dp))
                                        .background(Color.White),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                }
                if (vodTitle != null) {
                    if (vodDurMs > 0) {
                        Text(
                            text = formatHms(
                                (if (vodScrubbing) (vodDurMs * vodScrubFrac).toLong() else vodPosMs) / 1000
                            ),
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.width(42.dp),
                        )
                        VodSeekBar(
                            fraction = vodScrubFrac,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 2.dp),
                            onScrub = { f ->
                                vodScrubbing = true
                                vodScrubFrac = f
                            },
                            onCommit = { f ->
                                vodScrubFrac = f
                                vodPosMs = (vodDurMs * f).toLong()
                                exo?.seekTo(vodPosMs)
                                vodScrubbing = false
                            },
                        )
                        Text(
                            text = formatHms(vodDurMs / 1000),
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.width(42.dp),
                            textAlign = TextAlign.End,
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.width(8.dp))
                } else {
                    if (live) {
                        OverlayIconButton(
                            icon = TablerOutline.drawable.tabler_ic_rotate_clockwise_outline,
                            label = "重连",
                            onClick = onRetry,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = room.platformLabel,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Spacer(Modifier.weight(1f))
                    OverlayPill(
                        text = "弹幕",
                        active = danmuOverlay,
                        onClick = onToggleDanmu,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                OverlayPill(
                    text = "小窗",
                    active = false,
                    onClick = onEnterPip,
                )
                Spacer(Modifier.width(8.dp))
                OverlayIconButton(
                    icon = if (fullscreen) TablerOutline.drawable.tabler_ic_minimize_outline
                    else TablerOutline.drawable.tabler_ic_maximize_outline,
                    label = if (fullscreen) "退出全屏" else "全屏",
                    onClick = onToggleFullscreen,
                )
            }
        }
        // 中间状态
        when {
            !live && vodTitle == null && streamUrl == null -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(text = "未开播", fontSize = 13.sp, color = Color.White)
                }
            }
            vodTitle == null && streamUrl == null && loading -> {
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spinner()
                    Spacer(Modifier.width(8.dp))
                    Text(text = "正在连接直播流…", fontSize = 13.sp, color = Color.White)
                }
            }
            vodTitle == null && streamUrl == null && error != null && !loading -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (loading) {
                            Spinner()
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(text = error, fontSize = 12.sp, color = Color.White)
                    }
                    Spacer(Modifier.height(6.dp))
                    MiuixButton(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        minHeight = 30.dp,
                        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Text(text = "重试", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

private fun controllerDanmusNonEmpty(danmus: List<DanmuMessage>): Boolean = danmus.isNotEmpty()

/** 回放进度条：按住/拖动定位，松手提交 seek */
@Composable
private fun VodSeekBar(
    fraction: Float,
    onScrub: (Float) -> Unit,
    onCommit: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var current by remember { mutableFloatStateOf(fraction) }
    LaunchedEffect(fraction) { current = fraction }
    Box(
        modifier = modifier
            .height(28.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val f0 = (down.position.x / w).coerceIn(0f, 1f)
                    current = f0
                    onScrub(f0)
                    drag(down.id) { change ->
                        val fx = (change.position.x / w).coerceIn(0f, 1f)
                        current = fx
                        onScrub(fx)
                        change.consume()
                    }
                    onCommit(current)
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val track = 3.dp.toPx()
            val radius = track / 2f
            drawRoundRect(
                color = Color.White.copy(alpha = 0.3f),
                topLeft = Offset(0f, cy - radius),
                size = Size(size.width, track),
                cornerRadius = CornerRadius(radius, radius),
            )
            val filled = size.width * current
            if (filled > 0f) {
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(0f, cy - radius),
                    size = Size(filled, track),
                    cornerRadius = CornerRadius(radius, radius),
                )
            }
            val thumbR = 6.dp.toPx()
            val tx = (size.width * current).coerceIn(thumbR, (size.width - thumbR).coerceAtLeast(thumbR))
            drawCircle(color = Color.White, radius = thumbR, center = Offset(tx, cy))
        }
    }
}

@Composable
private fun OverlayPill(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = modifier
            .height(30.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) colors.primary else Color.White.copy(alpha = 0.18f))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (active) colors.onPrimary else Color.White,
        )
    }
}

@Composable
private fun SubTab(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = Modifier.clickable(
            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
            indication = null,
            onClick = onClick,
        ),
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
private fun DanmuRow(dm: DanmuMessage, modifier: Modifier = Modifier) {
    val colors = MiuixTheme.colorScheme
    val accent = if (dm.isHighlight) colors.error else colors.primary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (dm.isHighlight) colors.error.copy(alpha = 0.08f)
                else colors.surfaceContainerHigh.copy(alpha = 0.55f)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(danmuAvatarColor(dm.user)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = dm.user.trim().take(1).ifEmpty { "友" },
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = dm.user.ifBlank { "匿名" },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (!dm.badge.isNullOrEmpty()) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = dm.badge,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (dm.isGift) Color(0xFF3B2A00) else colors.onPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (dm.isGift) Color(0xFFFFC53D) else accent)
                            .padding(horizontal = 6.dp, vertical = 1.5.dp),
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = dm.text,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                color = if (dm.isHighlight) colors.error else colors.onSurface,
            )
        }
    }
}

private val DANMU_AVATAR_COLORS = listOf(
    Color(0xFF4C7DFF), Color(0xFF3B82F6), Color(0xFF8B5CF6), Color(0xFFEC4899),
    Color(0xFFF59E0B), Color(0xFF10B981), Color(0xFF06B6D4), Color(0xFFF97316),
)

private fun danmuAvatarColor(name: String): Color {
    if (name.isEmpty()) return DANMU_AVATAR_COLORS[0]
    var h = 0
    for (ch in name) h = h * 31 + ch.code
    val n = DANMU_AVATAR_COLORS.size
    return DANMU_AVATAR_COLORS[((h % n) + n) % n]
}

@Composable
private fun HistoryCard(
    entry: RecordHistoryEntry,
    onClick: () -> Unit,
    onDownload: () -> Unit,
    playBusy: Boolean = false,
    downloadBusy: Boolean = false,
    playing: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(14.dp),
        pressFeedbackType = PressFeedbackType.Sink,
    ) {
        Column {
            Text(
                text = entry.title.trim().ifEmpty { "直播录像" },
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = entry.timeLine,
                fontSize = 12.sp,
                color = colors.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.metaLine,
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.weight(1f),
                )
                SmallActionChip(
                    label = when {
                        playBusy -> "读取中"
                        playing -> "播放中"
                        else -> "播放"
                    },
                    icon = TablerOutline.drawable.tabler_ic_player_play_outline,
                    onClick = onClick,
                    enabled = !playBusy,
                    active = playing,
                )
                Spacer(Modifier.width(6.dp))
                SmallActionChip(
                    label = if (downloadBusy) "下载中" else "下载",
                    icon = TablerOutline.drawable.tabler_ic_download_outline,
                    onClick = onDownload,
                    enabled = !downloadBusy,
                )
            }
        }
    }
}

@Composable
private fun HistorySkeletonCard() {
    val colors = MiuixTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "historySkeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "historySkeletonAlpha",
    )
    val block = colors.surfaceContainerHigh.copy(alpha = alpha)
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(14.dp),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .height(18.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(block),
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.4f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(block),
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(block),
                    )
                }
                Box(
                    modifier = Modifier
                        .width(60.dp)
                        .height(26.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(block),
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .width(60.dp)
                        .height(26.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(block),
                )
            }
        }
    }
}

@Composable
private fun SmallActionChip(
    label: String,
    icon: Int,
    onClick: () -> Unit,
    enabled: Boolean = true,
    active: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val bg = when {
        active -> colors.primary
        enabled -> colors.primary.copy(alpha = 0.12f)
        else -> colors.primary.copy(alpha = 0.05f)
    }
    val fg = when {
        active -> colors.onPrimary
        enabled -> colors.primary
        else -> colors.onSurfaceVariantSummary
    }
    Row(
        modifier = Modifier
            .width(80.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .clickable(enabled = enabled) { onClick() },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            colorFilter = ColorFilter.tint(fg),
            modifier = Modifier.size(12.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
private fun SecondaryAction(
    label: String,
    icon: Int?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    MiuixButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(42.dp),
        colors = ButtonDefaults.buttonColors(
            color = colors.surfaceContainerHigh,
            contentColor = colors.onSurfaceContainer,
        ),
        insideMargin = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Image(
                    painter = painterResource(icon),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colors.onSurfaceContainer),
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(text = label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** 录制计时单独成一块：只有它按 1/4 秒重组，不带着整页每秒重组 */
@Composable
private fun RecordTimerText(room: RecorderItem) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(room.id, room.recordStartTimeMs) {
        now = System.currentTimeMillis()
        while (true) {
            delay(200)
            now = System.currentTimeMillis()
        }
    }
    Text(
        text = recordTimerText(room, now),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = Color.White,
    )
}

private fun recordTimerText(room: RecorderItem, nowMs: Long): String {
    val start = room.recordStartTimeMs
    if (start != null && start > 0) {
        val ms = (nowMs - start).coerceAtLeast(0)
        val h = ms / 3_600_000
        val m = (ms / 60_000) % 60
        val s = (ms / 1000) % 60
        val milli = ms % 1000
        return String.format(Locale.US, "%02d:%02d:%02d %03d", h, m, s, milli)
    }
    return room.elapsedText(nowMs)
}

private data class FloatDanmu(val key: Long, val text: String, val highlight: Boolean, val lane: Int)

/** 横向飘屏弹幕（真·弹幕：从右向左飘过视频区域） */
@Composable
private fun DanmakuOverlay(
    danmus: List<DanmuMessage>,
    tick: Int,
    modifier: Modifier = Modifier,
) {
    val floats = remember { mutableStateListOf<FloatDanmu>() }
    var seq by remember { mutableLongStateOf(0L) }
    var lastTick by remember { mutableIntStateOf(tick) }
    LaunchedEffect(tick) {
        if (tick == lastTick) return@LaunchedEffect
        lastTick = tick
        val dm = danmus.firstOrNull() ?: return@LaunchedEffect
        floats.add(FloatDanmu(seq, "${dm.user}：${dm.text}", dm.isHighlight, (seq % 4).toInt()))
        seq += 1
        while (floats.size > 12) floats.removeAt(0)
    }
    BoxWithConstraints(modifier = modifier) {
        val widthPx = constraints.maxWidth.toFloat()
        val laneHeight = 24.dp
        floats.forEach { f ->
            key(f.key) {
                val anim = remember { Animatable(1f) }
                LaunchedEffect(f.key) {
                    anim.snapTo(1f)
                    anim.animateTo(-1f, tween(durationMillis = 9000, easing = LinearEasing))
                    floats.remove(f)
                }
                Text(
                    text = f.text,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (f.highlight) Color(0xFFFFD54F) else Color.White,
                        shadow = Shadow(Color.Black.copy(alpha = 0.9f), Offset(1f, 1f), blurRadius = 4f),
                    ),
                    modifier = Modifier.offset {
                        IntOffset(
                            x = (widthPx * anim.value).toInt(),
                            y = (laneHeight.toPx() * f.lane).toInt(),
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun OverlayIconButton(
    icon: Int,
    label: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.18f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = label,
            colorFilter = ColorFilter.tint(Color.White),
            modifier = Modifier.size(17.dp),
        )
    }
}


@Composable
private fun Spinner() {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "spinner")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(900, easing = LinearEasing),
        ),
        label = "angle",
    )
    Image(
        painter = painterResource(TablerOutline.drawable.tabler_ic_loader_2_outline),
        contentDescription = null,
        colorFilter = ColorFilter.tint(Color.White),
        modifier = Modifier
            .size(14.dp)
            .graphicsLayer { rotationZ = angle },
    )
}
