package com.haoanlan.douyinlive.ui

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.composables.icons.tabler.outline.R as TablerOutline
import com.haoanlan.douyinlive.AppController
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun PlayerScreen(controller: AppController) {
    val context = LocalContext.current
    val url = controller.playerUrl ?: return
    val colors = MiuixTheme.colorScheme
    val backdrop = rememberLayerBackdrop()
    val backIcon = MiuixIcons.Symbol.ChevronBackward.toImageVector()

    val exo = remember(url) {
        ExoPlayer.Builder(context)
            .setLoadControl(fastLoadControl())
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(url))
                prepare()
            }
    }
    var playing by remember(url) { mutableStateOf(true) }
    var buffering by remember(url) { mutableStateOf(true) }
    var duration by remember(url) { mutableLongStateOf(0L) }
    var position by remember(url) { mutableLongStateOf(0L) }
    var scrubbing by remember(url) { mutableStateOf<Long?>(null) }
    var resumeAfterScrub by remember(url) { mutableStateOf(false) }
    var suppressPollUntil by remember(url) { mutableLongStateOf(0L) }

    DisposableEffect(exo) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                buffering = playbackState == Player.STATE_BUFFERING || playbackState == Player.STATE_IDLE
                if (playbackState == Player.STATE_ENDED) {
                    playing = false
                    scrubbing = null
                    if (duration > 0L) position = duration
                }
            }
        }
        exo.addListener(listener)
        onDispose {
            exo.removeListener(listener)
            exo.release()
        }
    }
    LaunchedEffect(playing, exo) { exo.playWhenReady = playing }
    LaunchedEffect(exo) {
        while (true) {
            val total = exo.duration
            if (total != C.TIME_UNSET && total > 0L) duration = total
            if (scrubbing == null && SystemClock.uptimeMillis() >= suppressPollUntil) {
                val current = exo.currentPosition.coerceAtLeast(0L)
                position = if (duration > 0L) current.coerceIn(0L, duration) else current
            }
            delay(80)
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
                    .padding(start = 8.dp, end = 16.dp, top = 4.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(onClick = { controller.closePlayer() }) {
                    Image(
                        imageVector = backIcon,
                        contentDescription = "返回",
                        colorFilter = ColorFilter.tint(colors.onSurface),
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = controller.playerTitle.ifEmpty { "播放" },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .navigationBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                AndroidView(
                    factory = { ctx ->
                        createTexturePlayerView(ctx).apply {
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            player = exo
                        }
                    },
                    update = { view -> view.player = exo },
                    onRelease = { it.player = null },
                    modifier = Modifier.fillMaxSize(),
                )
                if (buffering) {
                    CircularProgressIndicator(size = 32.dp, strokeWidth = 2.5.dp)
                }
            }
            val maxDuration = maxOf(duration, 1L)
            val shown = (scrubbing ?: position).coerceIn(0L, maxDuration)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        if ((!playing && duration > 0L && position >= duration - 150L) ||
                            exo.playbackState == Player.STATE_ENDED
                        ) {
                            position = 0L
                            exo.seekTo(0L)
                        }
                        playing = !playing
                    },
                ) {
                    Image(
                        painter = painterResource(
                            if (playing) TablerOutline.drawable.tabler_ic_player_pause_outline
                            else TablerOutline.drawable.tabler_ic_player_play_outline
                        ),
                        contentDescription = if (playing) "暂停" else "播放",
                        colorFilter = ColorFilter.tint(colors.onSurface),
                        modifier = Modifier.size(24.dp),
                    )
                }
                Text(
                    text = formatPlayerClock(shown),
                    fontSize = 10.sp,
                    color = colors.onSurfaceVariantSummary,
                )
                PlayerSeekBar(
                    value = shown,
                    duration = duration,
                    onScrubStart = {
                        if (playing) {
                            resumeAfterScrub = true
                            playing = false
                        }
                        exo.pause()
                    },
                    onScrub = { ms ->
                        scrubbing = ms
                        position = ms
                        exo.seekTo(ms)
                    },
                    onScrubEnd = {
                        val target = (scrubbing ?: position).coerceIn(0L, maxDuration)
                        scrubbing = null
                        position = target
                        suppressPollUntil = SystemClock.uptimeMillis() + 180L
                        exo.seekTo(target)
                        if (resumeAfterScrub) {
                            resumeAfterScrub = false
                            playing = true
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp),
                )
                Text(
                    text = formatPlayerClock(duration),
                    fontSize = 10.sp,
                    color = colors.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun PlayerSeekBar(
    value: Long,
    duration: Long,
    onScrubStart: () -> Unit,
    onScrub: (Long) -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MiuixTheme.colorScheme.primary
    val trackColor = MiuixTheme.colorScheme.surfaceVariant
    val innerColor = MiuixTheme.colorScheme.surface
    val scrubStart by rememberUpdatedState(onScrubStart)
    val scrub by rememberUpdatedState(onScrub)
    val scrubEnd by rememberUpdatedState(onScrubEnd)
    val fraction = if (duration > 0L) {
        (value.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Canvas(
        modifier = modifier
            .height(40.dp)
            .pointerInput(duration) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val totalWidth = size.width.toFloat().coerceAtLeast(1f)
                    fun msAt(x: Float): Long {
                        val fractionAt = (x / totalWidth).coerceIn(0f, 1f)
                        return (fractionAt * duration).toLong().coerceIn(0L, duration)
                    }
                    down.consume()
                    scrubStart()
                    scrub(msAt(down.position.x))
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        change.consume()
                        if (!change.pressed) break
                        scrub(msAt(change.position.x))
                    }
                    scrubEnd()
                }
            },
    ) {
        val cy = size.height / 2f
        val trackHeight = 4.dp.toPx()
        val radius = trackHeight / 2f
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(0f, cy - radius),
            size = Size(size.width, trackHeight),
            cornerRadius = CornerRadius(radius, radius),
        )
        val progressWidth = size.width * fraction
        if (progressWidth > 0f) {
            drawRoundRect(
                color = primary,
                topLeft = Offset(0f, cy - radius),
                size = Size(progressWidth, trackHeight),
                cornerRadius = CornerRadius(radius, radius),
            )
        }
        val thumbRadius = 6.dp.toPx()
        val cx = (size.width * fraction).coerceIn(
            thumbRadius,
            (size.width - thumbRadius).coerceAtLeast(thumbRadius),
        )
        drawCircle(color = primary, radius = thumbRadius, center = Offset(cx, cy))
        drawCircle(color = innerColor, radius = thumbRadius * 0.42f, center = Offset(cx, cy))
    }
}

private fun formatPlayerClock(ms: Long): String {
    val totalSeconds = ms.coerceAtLeast(0L) / 1000L
    val h = totalSeconds / 3600L
    return if (h > 0) {
        "%d:%02d:%02d".format(h, (totalSeconds % 3600L) / 60L, totalSeconds % 60L)
    } else {
        "%02d:%02d".format(totalSeconds / 60L, totalSeconds % 60L)
    }
}
