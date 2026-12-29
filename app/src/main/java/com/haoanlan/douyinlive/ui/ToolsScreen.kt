package com.haoanlan.douyinlive.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.haoanlan.douyinlive.AppController
import com.haoanlan.douyinlive.data.ServerFile
import com.haoanlan.douyinlive.data.formatHms
import com.haoanlan.douyinlive.net.Api
import com.haoanlan.douyinlive.net.ApiException
import com.haoanlan.douyinlive.net.applyVideoId
import com.haoanlan.douyinlive.net.burnVideo
import com.haoanlan.douyinlive.net.biliUsers
import com.haoanlan.douyinlive.net.FFmpegPresetItem
import com.haoanlan.douyinlive.net.cutVideo
import com.haoanlan.douyinlive.net.danmuPresets
import com.haoanlan.douyinlive.net.extractPeaks
import com.haoanlan.douyinlive.net.ffmpegPresetOptions
import com.haoanlan.douyinlive.net.flvRepairFile
import com.haoanlan.douyinlive.net.listFiles
import com.haoanlan.douyinlive.net.mergeVideos
import com.haoanlan.douyinlive.net.mergeXml
import com.haoanlan.douyinlive.net.syncFile
import com.haoanlan.douyinlive.net.transcodeVideo
import com.haoanlan.douyinlive.net.uploadToBili
import com.haoanlan.douyinlive.net.videoPresets
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.composables.icons.tabler.outline.R as TablerOutline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.LocalDismissState
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import top.yukonga.miuix.kmp.window.WindowDialog

data class ToolDef(
    val key: String,
    val title: String,
    val desc: String,
    val icon: Int,
    val multi: Boolean,
)

val TOOLS = listOf(
    ToolDef("merge", "视频合并", "按顺序合并多个分段录像（流复制）", TablerOutline.drawable.tabler_ic_git_merge_outline, true),
    ToolDef("transcode", "转码", "用视频预设转封装 / 重编码成 mp4", TablerOutline.drawable.tabler_ic_transform_outline, true),
    ToolDef("flv", "FLV 修复", "修复异常的 FLV 录制文件", TablerOutline.drawable.tabler_ic_tool_outline, true),
    ToolDef("cut", "视频切片", "按起止时间剪出一段", TablerOutline.drawable.tabler_ic_cut_outline, false),
    ToolDef("sync", "文件同步", "把文件上传到网盘（阿里云盘等）", TablerOutline.drawable.tabler_ic_cloud_upload_outline, true),
    ToolDef("upload", "B站上传", "用投稿预设上传视频到 B 站", TablerOutline.drawable.tabler_ic_upload_outline, true),
)

@Composable
fun ToolsContent(
    controller: AppController,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenTool: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    LaunchedEffect(Unit) { controller.warmToolCaches() }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(TOOLS.size, key = { TOOLS[it].key }) { index ->
            val tool = TOOLS[index]
            Card(
                onClick = { onOpenTool(tool.key) },
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(0.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(tool.icon),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colors.primary),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tool.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tool.desc,
                            fontSize = 11.sp,
                            color = colors.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Image(
                        painter = painterResource(TablerOutline.drawable.tabler_ic_chevron_right_outline),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(colors.onSurfaceVariantSummary),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

private fun baseName(path: String): String {
    val name = path.substringAfterLast('/')
    val dot = name.lastIndexOf('.')
    return if (dot > 0) name.substring(0, dot) else name
}

private val SYNC_TYPES = listOf(
    "aliyunpan" to "阿里云盘",
    "baiduPCS" to "百度网盘",
    "alist" to "AList",
    "pan123" to "123云盘",
    "quark" to "夸克",
    "copy" to "本地复制",
)

@Composable
private fun SwitchRow(label: String, desc: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
            if (!desc.isNullOrEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(text = desc, fontSize = 11.sp, lineHeight = 15.sp, color = colors.onSurfaceVariantSummary)
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun RowDivider() {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .height(1.dp)
            .background(colors.surfaceContainerHigh),
    )
}

@Composable
private fun ToolSection(title: String, content: @Composable () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun OptionDialog(
    title: String,
    options: List<Pair<String, String>>,
    value: String?,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    WindowDialog(
        show = true,
        title = title,
        summary = null,
        insideMargin = DpSize(22.dp, 16.dp),
        onDismissRequest = onDismiss,
        onDismissFinished = onDismiss,
    ) {
        val dismiss = LocalDismissState.current
        Column {
            if (options.isEmpty()) {
                Text(
                    text = "没有可选项",
                    fontSize = 13.sp,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(vertical = 10.dp),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                options.forEach { (v, l) ->
                    val selected = v == value
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) colors.primary.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable {
                                onSelect(v)
                                onDismiss()
                            }
                            .padding(horizontal = 10.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = l,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) colors.primary else colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (selected) {
                            Text(text = "✓", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.primary)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            MiuixButton(
                onClick = { onDismiss(); dismiss?.invoke() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    color = colors.surfaceContainerHigh,
                    contentColor = colors.onSurfaceContainer,
                ),
                insideMargin = PaddingValues(vertical = 11.dp, horizontal = 14.dp),
            ) { Text(text = "取消", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun SelectField(
    label: String,
    options: List<Pair<String, String>>,
    value: String?,
    emptyHint: String = "未选择",
    onSelect: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    val valueLabel = options.firstOrNull { it.first == value }?.second ?: emptyHint
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { open = true }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = "$valueLabel ▾",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = if (value != null) colors.primary else colors.onSurfaceVariantSummary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surfaceContainerHigh)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
    if (open) {
        OptionDialog(title = label, options = options, value = value, onDismiss = { open = false }, onSelect = onSelect)
    }
}

/** 并排的紧凑选择器：小标签在上，值在下（用于一行放两个） */
@Composable
private fun SelectTile(
    label: String,
    options: List<Pair<String, String>>,
    value: String?,
    enabled: Boolean = true,
    onSelect: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    val valueLabel = if (enabled) (options.firstOrNull { it.first == value }?.second ?: "未选择") else "—"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceContainerHigh)
            .clickable(enabled = enabled) { open = true }
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = colors.onSurfaceVariantSummary,
            maxLines = 1,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = if (enabled) "$valueLabel ▾" else valueLabel,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) colors.primary else colors.onSurfaceVariantSummary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    if (open) {
        OptionDialog(title = label, options = options, value = value, onDismiss = { open = false }, onSelect = onSelect)
    }
}

/** 字号缩小一点的输入框（miuix TextField 的 label 占位默认偏大） */
@Composable
private fun CompactField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
) {
    val d = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density = d.density, fontScale = d.fontScale * 0.86f)
    ) {
        TextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            singleLine = singleLine,
            modifier = modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun ToolScreen(controller: AppController, tool: String, onBack: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("douyinlive", android.content.Context.MODE_PRIVATE) }
    val syncTargetKey = "sync_target_path_" + controller.activeServerId
    fun toast(msg: String) {
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }
    val def = TOOLS.firstOrNull { it.key == tool }
    val backIcon = MiuixIcons.Symbol.ChevronBackward.toImageVector()
    val multi = def?.multi ?: true
    val onlyFlv = tool == "flv"

    // 用首页预热的缓存同步初始化，进页面直接显示正确选项，不再先闪“正在读取设置”
    val cachedCfg = controller.toolConfigCache
    val cachedFf = controller.ffPresetCache
    val cachedDm = controller.danmuPresetCache
    val cachedToolCfg = cachedCfg?.optJSONObject("tool")
    val cachedHome = cachedToolCfg?.optJSONObject("home")
    val cachedCopyPresetId = cachedFf?.firstOrNull { it.config.optString("encoder") == "copy" }?.id
    val cachedFfId = if (tool == "cut") {
        cachedCopyPresetId ?: cachedFf?.firstOrNull()?.id
    } else {
        cachedHome?.optString("ffmpegPresetId")?.takeIf { id -> cachedFf?.any { it.id == id } == true }
            ?: cachedFf?.firstOrNull()?.id
    }
    val cachedDmId = cachedHome?.optString("danmuPresetId")?.takeIf { id -> cachedDm?.any { it.optString("id") == id } == true }
        ?: cachedDm?.firstOrNull()?.optString("id")
    val cachedV2 = cachedToolCfg?.optJSONObject("video2mp4")
    val cachedMerge = cachedToolCfg?.optJSONObject("videoMerge")
    val cachedFlv = cachedToolCfg?.optJSONObject("flvRepair")
    val cachedCut = cachedToolCfg?.optJSONObject("videoCut")
    val cachedUsers = controller.biliUsersCache
    val cachedVideoPresets = controller.videoPresetsCache
    val cacheReady = when (tool) {
        "transcode", "cut" -> cachedCfg != null && cachedFf != null && (tool != "transcode" || cachedDm != null)
        "merge", "flv" -> cachedCfg != null
        "upload" -> cachedUsers != null && cachedVideoPresets != null
        "sync" -> true
        else -> false
    }
    val cachedSaveRadio = if (tool == "flv") cachedFlv?.optInt("saveRadio", 1) ?: 1 else cachedV2?.optInt("saveRadio", 1) ?: 1
    val cachedSavePath = if (tool == "flv") cachedFlv?.optString("savePath", "") ?: "" else cachedV2?.optString("savePath", "") ?: ""

    var picked by remember { mutableStateOf(listOf<ServerFile>()) }
    var pickerOpen by remember { mutableStateOf(false) }
    var keepFirstMeta by remember { mutableStateOf(cachedMerge?.optBoolean("keepFirstVideoMeta", true) ?: true) }
    var mergeXml by remember { mutableStateOf(cachedMerge?.optBoolean("mergeXml", false) ?: false) }
    var mergeSaveOrigin by remember { mutableStateOf(cachedMerge?.optBoolean("saveOriginPath", true) ?: true) }
    var mergeOutputDir by remember { mutableStateOf("") }
    var mergeOutputName by remember { mutableStateOf("") }
    var removeOrigin by remember { mutableStateOf(cachedV2?.optBoolean("removeOrigin", false) ?: false) }
    var flvType by remember { mutableStateOf(cachedFlv?.optString("type", "bililive")?.ifEmpty { "bililive" } ?: "bililive") }
    var ffPresetOptions by remember { mutableStateOf(cachedFf ?: emptyList<FFmpegPresetItem>()) }
    var ffPresetId by remember { mutableStateOf(cachedFfId) }
    var danmuPresets by remember { mutableStateOf(cachedDm ?: emptyList<JSONObject>()) }
    var danmaPresetId by remember { mutableStateOf(cachedDmId) }
    var hotProgress by remember { mutableStateOf(cachedV2?.optBoolean("hotProgress", false) ?: false) }
    var homeCfg by remember { mutableStateOf(cachedHome) }
    var saveType by remember { mutableStateOf(cachedSaveRadio.toString()) }
    var savePath by remember { mutableStateOf(cachedSavePath) }
    var overrideFile by remember { mutableStateOf(cachedV2?.optBoolean("override", true) ?: true) }
    var syncType by remember { mutableStateOf("aliyunpan") }
    var driveType by remember { mutableStateOf("resource") }
    var targetPath by remember(syncTargetKey) { mutableStateOf(prefs.getString(syncTargetKey, "") ?: "") }
    var title by remember { mutableStateOf("") }
    var users by remember { mutableStateOf(cachedUsers ?: emptyList<JSONObject>()) }
    var presets by remember { mutableStateOf(cachedVideoPresets ?: emptyList<JSONObject>()) }
    var uid by remember { mutableStateOf((cachedUsers?.firstOrNull()?.optInt("uid") ?: 0).takeIf { it != 0 }) }
    var presetId by remember { mutableStateOf(cachedVideoPresets?.firstOrNull()?.optString("id")) }
    var running by remember { mutableStateOf(false) }

    // ---- 视频切片预览 ----
    var cutUrl by remember { mutableStateOf<String?>(null) }
    var cutLoading by remember { mutableStateOf(false) }
    var cutError by remember { mutableStateOf<String?>(null) }
    var cutDurationMs by remember { mutableStateOf(0L) }
    var cutStartMs by remember { mutableStateOf(0L) }
    var cutEndMs by remember { mutableStateOf(0L) }
    var cutPosMs by remember { mutableStateOf(0L) }
    var cutPlaying by remember { mutableStateOf(false) }
    var cutWaveform by remember { mutableStateOf<FloatArray?>(null) }
    var cutWaveformUrl by remember { mutableStateOf<String?>(null) }
    var cutWaveformLoading by remember { mutableStateOf(false) }
    var cutAspect by remember { mutableStateOf<Float?>(null) }
    var cutFileName by remember { mutableStateOf("") }
    var cutSaveType by remember { mutableStateOf((cachedCut?.optInt("saveRadio", 1) ?: 1).toString()) }
    var cutSavePath by remember {
        mutableStateOf(
            cachedCut?.optString("savePath", "")?.takeUnless { it.startsWith(".\\") || it.startsWith("./") } ?: ""
        )
    }
    var cutOverride by remember { mutableStateOf(cachedCut?.optBoolean("override", true) ?: true) }
    var showCutSheet by remember { mutableStateOf(false) }
    var cfgLoaded by remember { mutableStateOf(cacheReady) }
    val cutPlayer = remember(tool) {
        if (tool == "cut") {
            ExoPlayer.Builder(context)
                .setLoadControl(fastLoadControl())
                .build()
                .apply { playWhenReady = false }
        } else null
    }
    DisposableEffect(tool) {
        onDispose { cutPlayer?.release() }
    }

    LaunchedEffect(tool) {
        if (cfgLoaded) return@LaunchedEffect
        try {
            val cfg = withContext(Dispatchers.IO) { runCatching { Api.getConfig() }.getOrNull() }
            val toolCfg = cfg?.optJSONObject("tool")
            when (tool) {
                "transcode", "cut" -> {
                    val fp = withContext(Dispatchers.IO) { Api.ffmpegPresetOptions() }
                    ffPresetOptions = fp
                    val home = toolCfg?.optJSONObject("home")
                    homeCfg = home
                    ffPresetId = if (tool == "cut") {
                        fp.firstOrNull { it.config.optString("encoder") == "copy" }?.id ?: fp.firstOrNull()?.id
                    } else {
                        home?.optString("ffmpegPresetId")?.takeIf { id -> fp.any { it.id == id } }
                            ?: fp.firstOrNull()?.id
                    }
                    if (tool == "cut") {
                        toolCfg?.optJSONObject("videoCut")?.let { v ->
                            cutSaveType = v.optInt("saveRadio", 1).toString()
                            cutSavePath = v.optString("savePath", "")
                                .takeUnless { it.startsWith(".\\") || it.startsWith("./") } ?: ""
                            cutOverride = v.optBoolean("override", true)
                        }
                    }
                    if (tool == "transcode") {
                        val dp = withContext(Dispatchers.IO) { Api.danmuPresets() }
                        danmuPresets = dp
                        danmaPresetId = home?.optString("danmuPresetId")?.takeIf { id -> dp.any { it.optString("id") == id } }
                            ?: dp.firstOrNull()?.optString("id")
                        toolCfg?.optJSONObject("video2mp4")?.let { v ->
                            saveType = v.optInt("saveRadio", 1).toString()
                            savePath = v.optString("savePath", "")
                            overrideFile = v.optBoolean("override", true)
                            removeOrigin = v.optBoolean("removeOrigin", false)
                            hotProgress = v.optBoolean("hotProgress", false)
                        }
                    }
                }
                "merge" -> {
                    toolCfg?.optJSONObject("videoMerge")?.let { v ->
                        mergeSaveOrigin = v.optBoolean("saveOriginPath", true)
                        mergeXml = v.optBoolean("mergeXml", false)
                        keepFirstMeta = v.optBoolean("keepFirstVideoMeta", true)
                    }
                }
                "flv" -> {
                    toolCfg?.optJSONObject("flvRepair")?.let { v ->
                        flvType = v.optString("type", "bililive").ifEmpty { "bililive" }
                        saveType = v.optInt("saveRadio", 1).toString()
                        savePath = v.optString("savePath", "")
                    }
                }
                "upload" -> {
                    val (u, p) = withContext(Dispatchers.IO) { Api.biliUsers() to Api.videoPresets() }
                    users = u
                    presets = p
                    uid = (u.firstOrNull()?.optInt("uid") ?: 0).takeIf { it != 0 }
                    presetId = p.firstOrNull()?.optString("id")
                }
            }
            cfgLoaded = true
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            toast(e.message ?: "加载预设失败")
            cfgLoaded = true
        }
    }

    // 切片：解析预览地址
    LaunchedEffect(tool, picked.map { it.path }) {
        if (tool != "cut") return@LaunchedEffect
        val f = picked.firstOrNull()
        cutPlaying = false
        cutUrl = null
        cutError = null
        cutDurationMs = 0L
        cutStartMs = 0L
        cutEndMs = 0L
        cutPosMs = 0L
        cutWaveform = null
        cutWaveformUrl = null
        cutWaveformLoading = false
        cutAspect = null
        if (f == null) {
            cutPlayer?.stop()
            cutPlayer?.clearMediaItems()
            return@LaunchedEffect
        }
        val baseNameNoExt = baseName(f.path)
        cutFileName = if (baseNameNoExt.endsWith("-cut")) baseNameNoExt else "$baseNameNoExt-cut"
        cutLoading = true
        val url = try {
            withContext(Dispatchers.IO) { Api.applyVideoId(f.path) }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            null
        }
        if (url.isNullOrEmpty()) {
            cutLoading = false
            cutError = "无法加载视频预览"
        } else {
            // 先用 MMR 读宽高/时长（只读元数据，不抽帧），拿到真实比例再挂预览，避免先横屏黑框再跳竖屏
            val meta = withTimeoutOrNull(4000) {
                withContext(Dispatchers.IO) { probeVideoMeta(url) }
            }
            if (meta != null) {
                if (meta.aspect > 0f && cutAspect == null) cutAspect = meta.aspect
                if (meta.durationMs > 0L && cutDurationMs == 0L) {
                    cutDurationMs = meta.durationMs
                    cutEndMs = meta.durationMs
                }
            }
            cutLoading = false
            cutUrl = url
            cutPlayer?.setMediaItem(MediaItem.fromUri(url))
            cutPlayer?.prepare()
        }
    }

    // 切片：轮询时长/进度；到选区尾部自动回到开头
    LaunchedEffect(tool, cutUrl) {
        if (tool != "cut" || cutUrl == null) return@LaunchedEffect
        val p = cutPlayer ?: return@LaunchedEffect
        while (true) {
            delay(120)
            val d = p.duration
            if (d != C.TIME_UNSET && d > 0) {
                if (cutDurationMs != d) cutDurationMs = d
                if (cutEndMs <= 0L || cutEndMs > d) cutEndMs = d
            }
            val vs = p.videoSize
            if (vs.height > 0 && vs.width > 0) {
                val a = vs.width.toFloat() / vs.height.toFloat()
                if (cutAspect != a) cutAspect = a
            }
            if (cutPlaying) {
                val pos = p.currentPosition
                if (cutEndMs > cutStartMs && pos >= cutEndMs) {
                    p.seekTo(cutStartMs)
                    cutPosMs = cutStartMs
                } else {
                    cutPosMs = pos.coerceAtLeast(0L)
                }
            } else {
                cutPosMs = p.currentPosition.coerceAtLeast(0L)
            }
        }
    }
    LaunchedEffect(cutPlaying, cutUrl) {
        val p = cutPlayer ?: return@LaunchedEffect
        if (cutUrl == null) return@LaunchedEffect
        p.playWhenReady = cutPlaying
        if (cutPlaying && (cutPosMs < cutStartMs || cutPosMs >= cutEndMs)) {
            p.seekTo(cutStartMs)
            cutPosMs = cutStartMs
        }
    }

    // 切片：服务端 waveform（视频先出画面再取，避免抢带宽；按视频 URL 缓存）
    val cutReady = cutDurationMs > 0L
    LaunchedEffect(tool, cutUrl, cutReady) {
        val url = cutUrl
        if (tool != "cut" || url == null || !cutReady) return@LaunchedEffect
        if (cutWaveformUrl == url) return@LaunchedEffect
        val path = picked.firstOrNull()?.path ?: return@LaunchedEffect
        cutWaveformLoading = true
        val peaks = withContext(Dispatchers.IO) { runCatching { Api.extractPeaks(path) }.getOrNull() }
        cutWaveform = peaks?.let { downsamplePeaks(it, 1400) }
        cutWaveformUrl = url
        cutWaveformLoading = false
    }

    fun submit(onSuccess: (() -> Unit)? = null) {
        if (running) return
        val first = picked.firstOrNull()
        if (first == null) {
            toast("先选择文件")
            return
        }
        if (tool == "merge" && picked.size < 2) {
            toast("合并至少需要两个文件")
            return
        }
        if (tool == "cut") {
            if (cutDurationMs <= 0L || cutUrl == null) {
                toast("视频还没加载好，稍等一下")
                return
            }
            if (cutEndMs <= cutStartMs) {
                toast("结束时间要大于开始时间")
                return
            }
            if (cutFileName.isBlank()) {
                toast("请填写输出文件名")
                return
            }
            if (cutSaveType == "2" && cutSavePath.isBlank()) {
                toast("请填写保存目录")
                return
            }
        }
        if (tool == "merge" && !mergeSaveOrigin && (mergeOutputDir.isBlank() || mergeOutputName.isBlank())) {
            toast("请填写输出目录和输出文件名")
            return
        }
        if ((tool == "transcode" || tool == "cut") && ffPresetId == null) {
            toast("请选择视频预设")
            return
        }
        if ((tool == "transcode" || tool == "flv") && saveType == "2" && savePath.isBlank()) {
            toast("请填写保存目录")
            return
        }
        if (tool == "upload" && (uid == null || presetId == null)) {
            toast("需要选择投稿账号和预设")
            return
        }
        if (tool == "sync") {
            prefs.edit().putString(syncTargetKey, targetPath.trim()).apply()
        }
        running = true
        scope.launch {
            try {
                val count = picked.size
                withContext(Dispatchers.IO) {
                    when (tool) {
                        "merge" -> {
                            val outPath = if (mergeSaveOrigin) null else {
                                val dir = mergeOutputDir.trim().trimEnd('/')
                                val name = mergeOutputName.trim()
                                if (dir.isEmpty() || name.isEmpty()) throw ApiException("请填写输出目录和输出文件名")
                                "$dir/$name"
                            }
                            if (mergeXml) {
                                val map = findMatchingDanma(picked, xmlOnly = true)
                                val missing = picked.filter { map[it.path] == null }
                                if (missing.isNotEmpty()) throw ApiException("缺少弹幕文件：${missing.first().name}")
                                val xmlOut = outPath?.let { it.substringBeforeLast('.', it) + ".xml" }
                                Api.mergeXml(picked.map { it.path to map[it.path]!! }, mergeSaveOrigin, xmlOut, true)
                            }
                            Api.mergeVideos(picked.map { it.path }, keepFirstMeta, mergeSaveOrigin, outPath)
                        }
                        "transcode" -> {
                            val cfg = ffPresetOptions.firstOrNull { it.id == ffPresetId }?.config ?: JSONObject()
                            val danmaMap = findMatchingDanma(picked, xmlOnly = false)
                            if (hotProgress && picked.any { danmaMap[it.path] == null }) {
                                throw ApiException("开启高能进度条需要每个视频都有同名弹幕文件")
                            }
                            if (cfg.optString("encoder") == "copy" && picked.any { danmaMap[it.path] != null }) {
                                throw ApiException("视频预设编码器为 copy，无法压制弹幕")
                            }
                            val danmaCfg = danmuPresets.firstOrNull { it.optString("id") == danmaPresetId }
                                ?.optJSONObject("config") ?: JSONObject()
                            val home = homeCfg ?: JSONObject()
                            val hotOpts = JSONObject()
                                .put("interval", home.optInt("hotProgressSample", 30))
                                .put("height", home.optInt("hotProgressHeight", 60))
                                .put("color", home.optString("hotProgressColor", "#f9f5f3"))
                                .put("fillColor", home.optString("hotProgressFillColor", "#333333"))
                            val path = savePath.trim().ifEmpty { null }
                            picked.forEach { f ->
                                val outName = baseName(f.path) + ".mp4"
                                val danma = danmaMap[f.path]
                                if (danma != null) {
                                    Api.burnVideo(
                                        f.path, danma, outName, cfg, danmaCfg,
                                        hotProgress, hotOpts, overrideFile, removeOrigin,
                                        saveType.toInt(), path,
                                    )
                                } else {
                                    Api.transcodeVideo(
                                        f.path, outName, cfg, removeOrigin, overrideFile,
                                        saveType.toInt(), path,
                                    )
                                }
                            }
                        }
                        "flv" -> picked.forEach { f ->
                            Api.flvRepairFile(
                                f.path, baseName(f.path) + ".flv", flvType,
                                saveType.toInt(), savePath.trim().ifEmpty { null },
                            )
                        }
                        "cut" -> {
                            val preset = ffPresetOptions.firstOrNull { it.id == ffPresetId }?.config
                                ?: throw ApiException("请选择视频预设")
                            val ff = JSONObject(preset.toString())
                                .put("ss", String.format(Locale.US, "%.3f", cutStartMs / 1000.0))
                                .put("to", String.format(Locale.US, "%.3f", cutEndMs / 1000.0))
                            val outName = cutFileName.trim().let {
                                if (it.lowercase().endsWith(".mp4")) it else "$it.mp4"
                            }
                            Api.cutVideo(
                                first.path,
                                outName,
                                ff,
                                cutSaveType.toInt(),
                                if (cutSaveType == "2") cutSavePath.trim() else null,
                                cutOverride,
                            )
                        }
                        "sync" -> picked.forEach { f ->
                            Api.syncFile(
                                f.path,
                                syncType,
                                targetPath.trim(),
                                if (syncType == "aliyunpan") driveType else null,
                                removeOrigin,
                            )
                        }
                        else -> {
                            val preset = presets.firstOrNull { it.optString("id") == presetId }
                            val config = JSONObject(preset?.optJSONObject("config")?.toString() ?: "{}")
                            if (title.isNotBlank()) config.put("title", title.trim())
                            Api.uploadToBili(uid!!, picked.map { it.path }, config)
                        }
                    }
                }
                val msg = "已提交 $count 个任务，在「队列」里看进度"
                toast(msg)
                picked = emptyList()
                if (tool == "cut") {
                    showCutSheet = false
                    cutPlayer?.stop()
                    cutPlayer?.clearMediaItems()
                }
                controller.refreshTasks(true)
                onSuccess?.invoke()
            } catch (e: Exception) {
                toast(e.message ?: "提交失败")
            } finally {
                running = false
            }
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
                GlassIconButton(onClick = onBack) {
                    Image(
                        imageVector = backIcon,
                        contentDescription = "返回",
                        colorFilter = ColorFilter.tint(colors.onSurface),
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = def?.title ?: "处理",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    if (!def?.desc.isNullOrEmpty()) {
                        Text(
                            text = def?.desc ?: "",
                            fontSize = 11.sp,
                            color = colors.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (tool == "cut" && picked.isNotEmpty()) {
                    Text(
                        text = "换视频",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(colors.primary.copy(alpha = 0.12f))
                            .clickable { pickerOpen = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                val verb = when (tool) {
                    "merge" -> "开始合并"
                    "transcode" -> "开始转码"
                    "flv" -> "开始修复"
                    "cut" -> "导出"
                    "sync" -> "开始上传"
                    else -> "开始上传"
                }
                MiuixButton(
                    onClick = {
                        if (tool == "cut") {
                            showCutSheet = true
                        } else {
                            submit()
                        }
                    },
                    enabled = !running,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = when {
                            running -> "提交中…"
                            picked.isNotEmpty() -> "$verb（${picked.size}）"
                            else -> verb
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = paddingValues.calculateTopPadding())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(6.dp))
            AnimatedVisibility(
                visible = !(tool == "cut" && picked.isNotEmpty()),
                enter = expandVertically(expandFrom = Alignment.Top, animationSpec = tween(240)) + fadeIn(tween(200)),
                exit = shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = tween(200)) + fadeOut(tween(140)),
            ) {
            // 文件区：固定高度，超出内部滚动，不撑动整页
            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (picked.isEmpty()) "文件" else "已选 ${picked.size} 个文件",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurfaceVariantSummary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (picked.isEmpty()) "选择" else "修改",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(colors.primary.copy(alpha = 0.12f))
                                .clickable { pickerOpen = true }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    val listBoxModifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                    Box(modifier = listBoxModifier) {
                    AnimatedContent(
                        targetState = picked,
                        contentKey = { it.isEmpty() },
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 8 }) togetherWith
                                (fadeOut(tween(160)) + slideOutVertically(tween(160)) { -it / 8 })
                        },
                        label = "tool-picked",
                        modifier = Modifier.fillMaxSize(),
                    ) { pickedList ->
                        Box(modifier = Modifier.fillMaxSize()) {
                        if (pickedList.isEmpty()) {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "还没有选择文件",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.onSurface,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = when {
                                        onlyFlv -> "仅支持 FLV 文件"
                                        tool == "merge" -> "至少选择两个视频，按顺序合并"
                                        tool == "cut" -> "选择一个视频文件"
                                        else -> "从服务器文件里选择视频"
                                    },
                                    fontSize = 11.sp,
                                    color = colors.onSurfaceVariantSummary,
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                            ) {
                                pickedList.forEachIndexed { index, f ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(colors.primary.copy(alpha = 0.12f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = if (multi) "${index + 1}" else "·",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.primary,
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = f.name,
                                            fontSize = 13.sp,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "移除",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.primary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { picked = picked - f }
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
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
            }

            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                AnimatedVisibility(
                    visible = tool == "cut" && picked.isNotEmpty(),
                    enter = expandVertically(expandFrom = Alignment.Top, animationSpec = tween(240)) + fadeIn(tween(200)),
                    exit = shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = tween(200)) + fadeOut(tween(140)),
                ) {
                    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            // 高度固定 300dp：比例确定前后下方元素都不动；拿到真实比例按比例居中显示
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(300.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                BoxWithConstraints(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val a = cutAspect?.coerceIn(0.35f, 3f)
                                    val boxW: Dp
                                    val boxH: Dp
                                    when {
                                        a == null -> {
                                            boxW = maxWidth
                                            boxH = maxHeight
                                        }
                                        a >= 1f -> {
                                            boxW = maxWidth
                                            boxH = (maxWidth / a).coerceAtMost(maxHeight)
                                        }
                                        else -> {
                                            boxW = (maxHeight * a).coerceAtMost(maxWidth)
                                            boxH = maxHeight
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(boxW, boxH)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (a == null) Color.Transparent else Color.Black)
                                            .clickable(enabled = cutUrl != null && a != null) {
                                                if (cutUrl != null) cutPlaying = !cutPlaying
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (cutUrl != null && cutPlayer != null) {
                                            AndroidView(
                                                factory = { ctx ->
                                                    createTexturePlayerView(ctx).apply {
                                                        useController = false
                                                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                                        player = cutPlayer
                                                    }
                                                },
                                                modifier = Modifier.fillMaxSize(),
                                                onRelease = { it.player = null },
                                            )
                                            if (!cutPlaying) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.Black.copy(alpha = 0.42f)),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Image(
                                                        painter = painterResource(TablerOutline.drawable.tabler_ic_player_play_outline),
                                                        contentDescription = "播放",
                                                        colorFilter = ColorFilter.tint(Color.White),
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .fillMaxWidth()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                                                        )
                                                    )
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = formatCut(cutPosMs),
                                                    fontSize = 10.sp,
                                                    color = Color.White,
                                                )
                                                Spacer(Modifier.weight(1f))
                                                Text(
                                                    text = formatCut(cutDurationMs),
                                                    fontSize = 10.sp,
                                                    color = Color.White.copy(alpha = 0.85f),
                                                )
                                            }
                                        }
                                        if (a == null) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(if (cutUrl == null) Color.Transparent else colors.surface),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    if (cutError == null && cutUrl != null) {
                                                        CircularProgressIndicator(size = 26.dp, strokeWidth = 2.5.dp)
                                                        Spacer(Modifier.height(8.dp))
                                                    }
                                                    Text(
                                                        text = cutError ?: "正在加载预览…",
                                                        fontSize = 12.sp,
                                                        color = if (cutError != null) colors.error else colors.onSurfaceVariantSummary,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            // 播放 + 当前时间 + 总时长
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(colors.primary)
                                        .clickable { if (cutUrl != null) cutPlaying = !cutPlaying },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Image(
                                        painter = painterResource(
                                            if (cutPlaying) TablerOutline.drawable.tabler_ic_player_pause_outline
                                            else TablerOutline.drawable.tabler_ic_player_play_outline
                                        ),
                                        contentDescription = if (cutPlaying) "暂停" else "播放",
                                        colorFilter = ColorFilter.tint(colors.onPrimary),
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = formatCut(cutPosMs),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                )
                                Spacer(Modifier.weight(1f))
                                if (cutWaveformLoading) {
                                    Text(text = "生成波形中…", fontSize = 11.sp, color = colors.onSurfaceVariantSummary)
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(
                                    text = formatCut(cutDurationMs),
                                    fontSize = 11.sp,
                                    color = colors.onSurfaceVariantSummary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.surfaceContainerHigh)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            CutRangeBar(
                                durationMs = cutDurationMs,
                                startMs = cutStartMs,
                                endMs = cutEndMs,
                                positionMs = cutPosMs,
                                waveform = cutWaveform,
                                onStartChange = { ms ->
                                    cutStartMs = ms.coerceIn(0L, (cutEndMs - 100L).coerceAtLeast(0L))
                                    if (cutPosMs < cutStartMs) {
                                        cutPosMs = cutStartMs
                                        cutPlayer?.seekTo(cutPosMs)
                                    }
                                },
                                onEndChange = { ms ->
                                    cutEndMs = ms.coerceIn(cutStartMs + 100L, (cutDurationMs.coerceAtLeast(cutStartMs + 100L)))
                                    if (cutPosMs > cutEndMs) {
                                        cutPosMs = cutEndMs
                                        cutPlayer?.seekTo(cutPosMs)
                                    }
                                },
                                onPositionChange = { ms ->
                                    cutPosMs = ms.coerceIn(cutStartMs, cutEndMs.coerceAtLeast(cutStartMs))
                                    cutPlayer?.seekTo(cutPosMs)
                                },
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CutBoundCard(
                                    label = "开始",
                                    ms = cutStartMs,
                                    modifier = Modifier.weight(1f),
                                    onMinus = {
                                        cutStartMs = (cutStartMs - 1000L).coerceAtLeast(0L)
                                        if (cutPosMs < cutStartMs) {
                                            cutPosMs = cutStartMs
                                            cutPlayer?.seekTo(cutPosMs)
                                        }
                                    },
                                    onPlus = {
                                        cutStartMs = (cutStartMs + 1000L).coerceAtMost((cutEndMs - 500L).coerceAtLeast(0L))
                                        if (cutPosMs < cutStartMs) {
                                            cutPosMs = cutStartMs
                                            cutPlayer?.seekTo(cutPosMs)
                                        }
                                    },
                                )
                                CutBoundCard(
                                    label = "结束",
                                    ms = cutEndMs,
                                    modifier = Modifier.weight(1f),
                                    onMinus = {
                                        cutEndMs = (cutEndMs - 1000L).coerceAtLeast(cutStartMs + 500L)
                                        if (cutPosMs > cutEndMs) {
                                            cutPosMs = cutEndMs
                                            cutPlayer?.seekTo(cutPosMs)
                                        }
                                    },
                                    onPlus = {
                                        cutEndMs = (cutEndMs + 1000L).coerceAtMost(cutDurationMs)
                                    },
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "片段时长 ${formatCut((cutEndMs - cutStartMs).coerceAtLeast(0L))}",
                                fontSize = 11.sp,
                                color = colors.onSurfaceVariantSummary,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                if (!cfgLoaded && tool != "cut") {
                    ToolSection(title = "设置") {
                        Text(text = "正在读取设置…", fontSize = 13.sp, color = colors.onSurfaceVariantSummary)
                    }
                } else if (tool != "cut") ToolSection(title = "设置") {
                    when (tool) {
                        "merge" -> {
                            SwitchRow(
                                label = "合并弹幕",
                                desc = "需要每个视频都有同名 xml 弹幕文件",
                                checked = mergeXml,
                                onChange = { mergeXml = it },
                            )
                            RowDivider()
                            SwitchRow(
                                label = "保存到首个视频所在文件夹",
                                desc = if (mergeSaveOrigin) "输出文件将自动命名" else "需填写输出目录和文件名",
                                checked = mergeSaveOrigin,
                                onChange = { mergeSaveOrigin = it },
                            )
                            if (!mergeSaveOrigin) {
                                Spacer(Modifier.height(6.dp))
                                CompactField(
                                    value = mergeOutputDir,
                                    onValueChange = { mergeOutputDir = it },
                                    label = "输出目录（服务器路径）",
                                )
                                Spacer(Modifier.height(8.dp))
                                CompactField(
                                    value = mergeOutputName,
                                    onValueChange = { mergeOutputName = it },
                                    label = "输出文件名（含 .mp4）",
                                )
                            }
                            RowDivider()
                            SwitchRow(
                                label = "保留首个视频元数据",
                                desc = "输出沿用第一个文件的标题、时间等信息",
                                checked = keepFirstMeta,
                                onChange = { keepFirstMeta = it },
                            )
                        }
                        "transcode" -> {
                            SelectField(
                                label = "视频预设",
                                options = ffPresetOptions.map { it.id to it.label },
                                value = ffPresetId,
                                emptyHint = "没有预设",
                                onSelect = { ffPresetId = it },
                            )
                            RowDivider()
                            SelectField(
                                label = "弹幕预设",
                                options = danmuPresets.map { it.optString("id") to it.optString("name", it.optString("id")) },
                                value = danmaPresetId,
                                emptyHint = "没有预设",
                                onSelect = { danmaPresetId = it },
                            )
                            RowDivider()
                            SwitchRow(
                                label = "高能进度条",
                                desc = "使用首页的数据；每个视频都需要同名弹幕文件",
                                checked = hotProgress,
                                onChange = { hotProgress = it },
                            )
                            RowDivider()
                            Text(text = "保存位置", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
                            Spacer(Modifier.height(6.dp))
                            ChoiceRow(
                                options = listOf("1" to "源文件所在文件夹", "2" to "指定文件夹"),
                                value = saveType,
                                onSelect = { saveType = it },
                            )
                            if (saveType == "2") {
                                Spacer(Modifier.height(8.dp))
                                CompactField(
                                    value = savePath,
                                    onValueChange = { savePath = it },
                                    label = "保存目录（服务器路径）",
                                )
                            }
                            RowDivider()
                            SwitchRow(
                                label = "覆盖同名文件",
                                desc = "关闭后遇到同名文件不会覆盖",
                                checked = overrideFile,
                                onChange = { overrideFile = it },
                            )
                            RowDivider()
                            SwitchRow(
                                label = "转换完成后移除源文件",
                                desc = "任务成功后删除源视频，失败不会删",
                                checked = removeOrigin,
                                onChange = { removeOrigin = it },
                            )
                        }
                        "flv" -> {
                            SelectField(
                                label = "修复方式",
                                options = listOf("bililive" to "录播姬", "mesio" to "mesio"),
                                value = flvType,
                                onSelect = { flvType = it },
                            )
                            RowDivider()
                            Text(text = "保存位置", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
                            Spacer(Modifier.height(6.dp))
                            ChoiceRow(
                                options = listOf("1" to "源文件所在文件夹", "2" to "指定文件夹"),
                                value = saveType,
                                onSelect = { saveType = it },
                            )
                            if (saveType == "2") {
                                Spacer(Modifier.height(8.dp))
                                CompactField(
                                    value = savePath,
                                    onValueChange = { savePath = it },
                                    label = "保存目录（服务器路径）",
                                )
                            }
                        }
                        "sync" -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.weight(1f)) {
                                    SelectTile(
                                        label = "同步网盘",
                                        options = SYNC_TYPES,
                                        value = syncType,
                                        onSelect = { syncType = it },
                                    )
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    SelectTile(
                                        label = "上传位置",
                                        options = listOf("resource" to "资源库", "backup" to "备份盘"),
                                        value = driveType,
                                        enabled = syncType == "aliyunpan",
                                        onSelect = { driveType = it },
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            CompactField(
                                value = targetPath,
                                onValueChange = { targetPath = it },
                                label = "目标路径（留空用网盘默认位置）",
                            )
                            RowDivider()
                            SwitchRow(
                                label = "完成后移除源文件",
                                desc = "任务成功后删除源视频，失败不会删",
                                checked = removeOrigin,
                                onChange = { removeOrigin = it },
                            )
                        }
                        else -> {
                            CompactField(
                                value = title,
                                onValueChange = { title = it },
                                label = "稿件标题（留空用预设标题）",
                            )
                            RowDivider()
                            if (users.isEmpty()) {
                                Text(text = "网页端还没有登录 B 站账号", fontSize = 12.sp, color = colors.error)
                            } else {
                                SelectField(
                                    label = "投稿账号",
                                    options = users.map { it.optInt("uid").toString() to it.optString("name", "UID") },
                                    value = uid?.toString(),
                                    onSelect = { uid = it.toIntOrNull() },
                                )
                            }
                            RowDivider()
                            SelectField(
                                label = "投稿预设",
                                options = presets.map { it.optString("id") to it.optString("name", it.optString("id")) },
                                value = presetId,
                                onSelect = { presetId = it },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (tool == "cut" && showCutSheet) {
        WindowBottomSheet(
            show = true,
            title = "导出切片",
            insideMargin = DpSize(0.dp, 0.dp),
            onDismissRequest = { if (!running) showCutSheet = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 2.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SelectField(
                    label = "视频预设",
                    options = ffPresetOptions.map { it.id to it.label },
                    value = ffPresetId,
                    emptyHint = "没有预设",
                    onSelect = { ffPresetId = it },
                )
                CompactField(
                    value = cutFileName,
                    onValueChange = { cutFileName = it },
                    label = "文件名（不含 .mp4）",
                )
                SelectField(
                    label = "输出位置",
                    options = listOf("1" to "视频所在文件夹", "2" to "指定文件夹"),
                    value = cutSaveType,
                    emptyHint = "选择输出位置",
                    onSelect = { cutSaveType = it },
                )
                if (cutSaveType == "2") {
                    CompactField(
                        value = cutSavePath,
                        onValueChange = { cutSavePath = it },
                        label = "保存目录（服务器路径）",
                    )
                }
                SwitchRow(
                    label = "覆盖同名文件",
                    desc = "输出文件已存在时直接覆盖",
                    checked = cutOverride,
                    onChange = { cutOverride = it },
                )
                MiuixButton(
                    onClick = { submit { showCutSheet = false } },
                    enabled = !running,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = if (running) "提交中…" else "导出切片",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }

    if (pickerOpen) {
        FilePickerDialog(
            controller = controller,
            multi = multi,
            onlyFlv = onlyFlv,
            initialPicked = picked,
            onDismiss = { pickerOpen = false },
            onConfirm = { files ->
                picked = files
                pickerOpen = false
            },
        )
    }
}

/** 分段选择（保存位置等二选一） */
@Composable
private fun ChoiceRow(
    options: List<Pair<String, String>>,
    value: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceContainerHigh)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        options.forEach { (v, l) ->
            val selected = v == value
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) colors.surface else Color.Transparent)
                    .clickable { onSelect(v) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = l,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) colors.primary else colors.onSurfaceVariantSummary,
                )
            }
        }
    }
}

/** 切片选区条：缩略图（或波形）为底，拖动两端改起止时间，拖中间定位，白线为播放位置 */
@Composable
private fun CutRangeBar(
    durationMs: Long,
    startMs: Long,
    endMs: Long,
    positionMs: Long,
    waveform: FloatArray?,
    onStartChange: (Long) -> Unit,
    onEndChange: (Long) -> Unit,
    onPositionChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = Color(0xFFFF9F0A)
    val duration = durationMs.coerceAtLeast(1L)
    val zoom = remember(durationMs) { mutableFloatStateOf(1f) }
    val scroll = remember(durationMs) { mutableFloatStateOf(0f) }
    val startNow by rememberUpdatedState(startMs)
    val endNow by rememberUpdatedState(endMs)
    val posNow by rememberUpdatedState(positionMs)
    val onStartNow by rememberUpdatedState(onStartChange)
    val onEndNow by rememberUpdatedState(onEndChange)
    val onPosNow by rememberUpdatedState(onPositionChange)
    val colors = MiuixTheme.colorScheme

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clipToBounds()
            .background(colors.surfaceContainerHigh)
            .pointerInput(durationMs) {
                val fullW = size.width.toFloat().coerceAtLeast(1f)
                val durF = durationMs.coerceAtLeast(1L).toFloat()
                val handleHit = 26.dp.toPx()
                val slop = viewConfiguration.touchSlop
                fun curVis() = durF / zoom.floatValue.coerceIn(1f, 20f)
                fun curScroll() = scroll.floatValue.coerceIn(0f, (durF - curVis()).coerceAtLeast(0f))
                fun msAtX(x: Float) = curScroll() + (x / fullW) * curVis()
                fun xAtMs(ms: Float) = ((ms - curScroll()) / curVis()) * fullW
                val knobZone = 22.dp.toPx()
                val knobHit = 20.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downX = down.position.x
                    // 边界在视野外时把手贴在屏幕边上（夹到可见范围）
                    val sxPx = xAtMs(startNow.toFloat()).coerceIn(0f, fullW)
                    val exPx = xAtMs(endNow.toFloat()).coerceIn(0f, fullW)
                    val pxPx = xAtMs(posNow.toFloat())
                    val dS = abs(downX - sxPx)
                    val dE = abs(downX - exPx)
                    // 选区很窄时缩小把手命中区，避免一按就抓到把手
                    val selW = (exPx - sxPx).coerceAtLeast(0f)
                    val hit = if (selW < 64.dp.toPx()) 12.dp.toPx() else handleHit
                    var mode = when {
                        down.position.y <= knobZone && abs(downX - pxPx) <= knobHit -> 5
                        dS <= hit && dS <= dE -> 1
                        dE <= hit -> 2
                        else -> 3
                    }
                    var multi = false
                    var moved = false
                    if (mode == 3 && zoom.floatValue <= 1.01f) {
                        onPosNow(msAtX(downX).toLong().coerceIn(0L, durationMs))
                    }
                    while (true) {
                        val ev = awaitPointerEvent()
                        val pressed = ev.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break
                        if (pressed.size >= 2) {
                            multi = true
                            moved = true
                            val zoomChange = ev.calculateZoom()
                            val pan = ev.calculatePan()
                            val oldVis = curVis()
                            val oldScroll = curScroll()
                            val newZoom = (zoom.floatValue * zoomChange).coerceIn(1f, 20f)
                            val newVis = durF / newZoom
                            val centroidX = pressed.map { it.position.x }.average().toFloat().coerceIn(0f, fullW)
                            val centroidMs = oldScroll + (centroidX / fullW) * oldVis
                            zoom.floatValue = newZoom
                            val newMax = (durF - newVis).coerceAtLeast(0f)
                            scroll.floatValue = (centroidMs - (centroidX / fullW) * newVis - (pan.x / fullW) * newVis)
                                .coerceIn(0f, newMax)
                            ev.changes.forEach { it.consume() }
                            continue
                        }
                        if (multi) continue
                        val ch = pressed.first()
                        val x = ch.position.x
                        // 放大时单指拖动先当作平移，没移动则松手时定位
                        if (mode == 3 && zoom.floatValue > 1.01f && !moved && abs(x - downX) > slop) {
                            mode = 4
                            moved = true
                        }
                        when (mode) {
                            1 -> {
                                val ms = msAtX(x).toLong().coerceIn(0L, (endNow - 100L).coerceAtLeast(0L))
                                onStartNow(ms)
                                ch.consume()
                            }
                            2 -> {
                                val ms = msAtX(x).toLong().coerceIn(startNow + 100L, durationMs)
                                onEndNow(ms)
                                ch.consume()
                            }
                            3 -> {
                                if (zoom.floatValue <= 1.01f) {
                                    val ms = msAtX(x).toLong().coerceIn(0L, durationMs)
                                    onPosNow(ms)
                                    ch.consume()
                                }
                            }
                            5 -> {
                                val ms = msAtX(x).toLong().coerceIn(0L, durationMs)
                                onPosNow(ms)
                                ch.consume()
                            }
                            4 -> {
                                val dx = ch.positionChange().x
                                val maxS = (durF - curVis()).coerceAtLeast(0f)
                                scroll.floatValue = (scroll.floatValue - dx / fullW * curVis()).coerceIn(0f, maxS)
                                ch.consume()
                            }
                        }
                    }
                    // 放大状态下没移动 = 点按定位
                    if (mode == 3 && !moved) {
                        onPosNow(msAtX(downX).toLong().coerceIn(0L, durationMs))
                    }
                }
            },
    ) {
        val durF = duration.toFloat()
        val zoomF = zoom.floatValue.coerceIn(1f, 20f)
        val vis = durF / zoomF
        val maxScroll = (durF - vis).coerceAtLeast(0f)
        val sc = scroll.floatValue.coerceIn(0f, maxScroll)
        val startF = startMs.toFloat().coerceIn(0f, durF)
        val endF = endMs.toFloat().coerceIn(0f, durF)
        val posF = positionMs.toFloat().coerceIn(0f, durF)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val sx = (startF - sc) / vis * w
            val ex = (endF - sc) / vis * w
            val px = (posF - sc) / vis * w
            if (waveform != null && waveform.isNotEmpty()) {
                val n = waveform.size
                val bars = 200
                val bw = w / bars
                for (i in 0 until bars) {
                    val t = sc + (i + 0.5f) / bars * vis
                    val idx = ((t / durF) * n).toInt().coerceIn(0, n - 1)
                    val amp = waveform[idx].coerceIn(0f, 1f)
                    val bh = (h * 0.86f * amp).coerceAtLeast(1.5f)
                    val cx = i * bw + bw / 2f
                    drawRoundRect(
                        color = Color(0xFF9CA3AF).copy(alpha = 0.85f),
                        topLeft = Offset(cx - bw * 0.3f, (h - bh) / 2f),
                        size = Size(bw * 0.6f, bh),
                        cornerRadius = CornerRadius(bw * 0.3f, bw * 0.3f),
                    )
                }
            }
            val dim = Color.Black.copy(alpha = 0.42f)
            val sxC = sx.coerceIn(0f, w)
            val exC = ex.coerceIn(0f, w)
            if (sxC > 0f) drawRect(dim, topLeft = Offset(0f, 0f), size = Size(sxC, h))
            if (exC < w) drawRect(dim, topLeft = Offset(exC, 0f), size = Size(w - exC, h))
            // 选区边框：直角
            val stroke = 2.dp.toPx()
            if (ex > sx) {
                drawRect(
                    color = accent,
                    topLeft = Offset(sx + stroke / 2f, stroke / 2f),
                    size = Size((ex - sx - stroke).coerceAtLeast(0f), (h - stroke).coerceAtLeast(0f)),
                    style = Stroke(width = stroke),
                )
            }
            // 两端把手：和波形一样高，压在选区边线上；出界时贴在可见边缘
            val handleW = 6.dp.toPx()
            fun drawHandle(rawX: Float) {
                if (rawX < -handleW || rawX > w + handleW) {
                    // 真实边界在视野之外 → 画一个贴在边缘的把手
                    val edgeLeft = if (rawX < 0f) 0f else (w - handleW)
                    drawRect(
                        color = accent.copy(alpha = 0.85f),
                        topLeft = Offset(edgeLeft, 0f),
                        size = Size(handleW, h),
                    )
                    return
                }
                val left = (rawX - handleW / 2f).coerceIn(0f, (w - handleW).coerceAtLeast(0f))
                drawRect(
                    color = accent,
                    topLeft = Offset(left, 0f),
                    size = Size(handleW, h),
                )
            }
            drawHandle(sx)
            drawHandle(ex)
            // 播放位置 + 顶部拖动圆点
            if (px >= -8f && px <= w + 8f) {
                val pxC = px.coerceIn(0f, w)
                drawLine(Color.Black.copy(alpha = 0.35f), Offset(pxC, 0f), Offset(pxC, h), 4.dp.toPx())
                drawLine(Color.White, Offset(pxC, 0f), Offset(pxC, h), 2.dp.toPx())
                val knobY = 9.dp.toPx()
                val kx = pxC.coerceIn(9.dp.toPx(), (w - 9.dp.toPx()).coerceAtLeast(9.dp.toPx()))
                drawCircle(Color.White, 7.dp.toPx(), Offset(kx, knobY))
                drawCircle(accent, 3.dp.toPx(), Offset(kx, knobY))
            }
        }
        if (zoomF > 1.01f) {
            Text(
                text = String.format(java.util.Locale.US, "%.1f×", zoomF),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun CutBoundCard(
    label: String,
    ms: Long,
    modifier: Modifier = Modifier,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceContainerHigh)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = colors.onSurfaceVariantSummary,
                modifier = Modifier.weight(1f),
            )
            StepChip("−", onMinus)
            Spacer(Modifier.width(5.dp))
            StepChip("+", onPlus)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = formatCut(ms),
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
        )
    }
}

@Composable
private fun StepChip(text: String, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(colors.surface)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
    }
}

/** 只到秒：mm:ss（超过 1 小时带小时） */
private fun formatCut(ms: Long): String {
    val total = ms.coerceAtLeast(0L) / 1000L
    val h = total / 3600L
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, (total % 3600L) / 60L, total % 60L)
    } else {
        String.format(Locale.US, "%02d:%02d", total / 60L, total % 60L)
    }
}

/** 服务端波形数据（min/max 成对）压成 bars 根柱子 */
private fun downsamplePeaks(peaks: DoubleArray, bars: Int): FloatArray {
    if (peaks.size < 2) return FloatArray(0)
    val pairs = peaks.size / 2
    val out = FloatArray(bars)
    for (b in 0 until bars) {
        val s = (b * pairs / bars).coerceAtMost(pairs - 1)
        val e = (((b + 1) * pairs) / bars).coerceAtLeast(s + 1).coerceAtMost(pairs)
        var m = 0.0
        for (i in s until e) {
            val v = maxOf(abs(peaks[i * 2]), abs(peaks[i * 2 + 1]))
            if (v > m) m = v
        }
        // audiowaveform 输出是 16 位（-32768..32767）；开根号让小声/大声差别更明显，便于找热点
        out[b] = kotlin.math.sqrt((m / 32768.0).coerceIn(0.0, 1.0)).toFloat()
    }
    return out
}

/** 找与视频同名的弹幕文件（同目录） */
private suspend fun findMatchingDanma(videos: List<ServerFile>, xmlOnly: Boolean): Map<String, String> =
    withContext(Dispatchers.IO) {
        val dirs = HashMap<String, List<ServerFile>>()
        val out = HashMap<String, String>()
        for (v in videos) {
            val dir = v.path.substringBeforeLast('/', "")
            val list = dirs.getOrPut(dir) {
                runCatching { Api.listFiles(dir).files }.getOrDefault(emptyList())
            }
            val base = baseName(v.name)
            val found = list.firstOrNull { f ->
                if (f.isDirectory || f.isVideo || baseName(f.name) != base) {
                    false
                } else if (xmlOnly) {
                    f.name.endsWith(".xml", ignoreCase = true)
                } else {
                    f.name.endsWith(".xml", ignoreCase = true) || f.name.endsWith(".ass", ignoreCase = true)
                }
            }
            if (found != null) out[v.path] = found.path
        }
        out
    }

@Composable
private fun FilePickerDialog(
    controller: AppController,
    multi: Boolean,
    onlyFlv: Boolean,
    initialPicked: List<ServerFile>,
    onDismiss: () -> Unit,
    onConfirm: (List<ServerFile>) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val preloadScope = rememberCoroutineScope()
    var currentPath by remember { mutableStateOf<String?>(null) }
    var parentPath by remember { mutableStateOf<String?>(null) }
    var entries by remember { mutableStateOf(listOf<ServerFile>()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf(initialPicked) }

    LaunchedEffect(currentPath) {
        val cached = controller.dirCache[currentPath]
        if (cached != null) {
            entries = cached.files
            parentPath = cached.parentPath
            loading = false
        } else {
            entries = emptyList()
            parentPath = null
            loading = true
        }
        error = null
        try {
            // 目录已缓存也静默刷新；不再回写 currentPath（之前写回会触发第二次读取）
            val listing = withContext(Dispatchers.IO) { Api.listFiles(currentPath) }
            controller.dirCache[currentPath] = listing
            entries = listing.files
            parentPath = listing.parentPath
            // 后台预取子文件夹，点进下一级就不用等“正在读取”
            preloadScope.launch {
                listing.files.filter { it.isDirectory }.take(12).forEach { d ->
                    if (controller.dirCache[d.path] == null) {
                        val child = runCatching { withContext(Dispatchers.IO) { Api.listFiles(d.path) } }.getOrNull()
                        if (child != null) controller.dirCache[d.path] = child
                    }
                }
            }
        } catch (e: Exception) {
            if (controller.dirCache[currentPath] == null) error = e.message ?: "读取目录失败"
        } finally {
            loading = false
        }
    }

    WindowDialog(
        show = true,
        title = if (multi) "选择文件（可多选）" else "选择文件",
        summary = null,
        insideMargin = DpSize(22.dp, 16.dp),
        onDismissRequest = onDismiss,
        onDismissFinished = onDismiss,
    ) {
        val dismiss = LocalDismissState.current
        Column {
            if (parentPath != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.primary.copy(alpha = 0.10f))
                        .clickable { currentPath = parentPath }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(TablerOutline.drawable.tabler_ic_chevron_left_outline),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(colors.primary),
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(text = "返回上级", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.primary)
                }
                Spacer(Modifier.height(8.dp))
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 340.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                when {
                    loading -> Text(text = "正在读取…", fontSize = 13.sp, color = colors.onSurfaceVariantSummary, modifier = Modifier.padding(10.dp))
                    error != null -> Text(text = error ?: "", fontSize = 13.sp, color = colors.error, modifier = Modifier.padding(10.dp))
                    entries.isEmpty() -> Text(text = "空目录", fontSize = 13.sp, color = colors.onSurfaceVariantSummary, modifier = Modifier.padding(10.dp))
                    else -> entries.forEach { f ->
                        val visible = if (f.isDirectory) true else {
                            f.isVideo && (!onlyFlv || f.name.endsWith(".flv", ignoreCase = true))
                        }
                        if (!visible) return@forEach
                        if (f.isDirectory) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { currentPath = f.path }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Image(
                                    painter = painterResource(TablerOutline.drawable.tabler_ic_folder_outline),
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(colors.primary.copy(alpha = 0.8f)),
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(Modifier.width(9.dp))
                                Text(
                                    text = f.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        } else {
                            val index = selected.indexOfFirst { it.path == f.path }
                            val isSel = index >= 0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) colors.primary.copy(alpha = 0.12f) else Color.Transparent)
                                    .clickable {
                                        if (multi) {
                                            selected = if (isSel) selected.filter { it.path != f.path } else selected + f
                                        } else {
                                            selected = listOf(f)
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(if (isSel) colors.primary else colors.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isSel) {
                                        Text(
                                            text = if (multi) "${index + 1}" else "✓",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onPrimary,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = f.name,
                                    fontSize = 14.sp,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiuixButton(
                    onClick = { onDismiss(); dismiss?.invoke() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        color = colors.surfaceContainerHigh,
                        contentColor = colors.onSurfaceContainer,
                    ),
                    insideMargin = PaddingValues(vertical = 11.dp, horizontal = 12.dp),
                ) { Text(text = "取消", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                MiuixButton(
                    onClick = {
                        onConfirm(selected)
                        dismiss?.invoke()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(vertical = 11.dp, horizontal = 12.dp),
                ) {
                    Text(
                        text = if (multi && selected.isNotEmpty()) "确定（${selected.size}）" else "确定",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}



private data class VideoMeta(val aspect: Float, val durationMs: Long)

/** 只读视频元数据（宽高/旋转/时长），不抽帧 */
private fun probeVideoMeta(url: String): VideoMeta? {
    val mmr = MediaMetadataRetriever()
    return try {
        mmr.setDataSource(url, emptyMap())
        var w = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        var h = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        val rot = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        if ((rot == 90 || rot == 270) && w > 0 && h > 0) {
            val t = w
            w = h
            h = t
        }
        val dur = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        val aspect = if (w > 0 && h > 0) w.toFloat() / h.toFloat() else 0f
        if (aspect <= 0f && dur <= 0L) null else VideoMeta(aspect, dur)
    } catch (e: Exception) {
        if (e is kotlinx.coroutines.CancellationException) throw e
        null
    } finally {
        runCatching { mmr.release() }
    }
}
