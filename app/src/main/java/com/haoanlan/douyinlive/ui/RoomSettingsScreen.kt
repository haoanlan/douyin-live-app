package com.haoanlan.douyinlive.ui

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.haoanlan.douyinlive.AppController
import com.composables.icons.tabler.outline.R as TablerOutline
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.LocalDismissState
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

private val RECORDER_TYPES = listOf(
    "auto" to "自动",
    "ffmpeg" to "ffmpeg 优先",
    "mesio" to "mesio 优先",
    "bililive" to "录播姬引擎优先",
)
private val VIDEO_FORMATS = listOf(
    "auto" to "自动", "ts" to "TS", "mkv" to "MKV", "flv" to "FLV", "mp4" to "MP4",
)
private val QUALITIES = listOf(
    "origin" to "原画", "uhd" to "蓝光", "hd" to "超清",
    "sd" to "高清", "ld" to "标清", "ao" to "音频流", "real_origin" to "真原画",
    "highest" to "最高",
)
private val STREAM_FORMATS = listOf(
    "auto" to "自动", "flv" to "优先 flv", "hls" to "优先 hls",
    "flv_only" to "强制 flv", "hls_only" to "强制 hls",
)

private fun labelOf(options: List<Pair<String, String>>, value: String): String =
    options.firstOrNull { it.first == value }?.second ?: value

private fun segmentLabel(value: String): String =
    if (value == "0" || value.isBlank()) "不分段" else "$value 分钟"

private val TIME_RE = Regex("""^([01]?\d|2[0-3]):[0-5]\d$""")

@Composable
fun RoomSettingsScreen(
    controller: AppController,
    roomId: String,
    onBack: () -> Unit,
    onDeleted: () -> Unit = onBack,
) {
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val backIcon = MiuixIcons.Symbol.ChevronBackward.toImageVector()
    val room = controller.rooms.firstOrNull { it.id == roomId }

    // 预取的按 id 缓存 → 同步渲染；全局 settingsConfig 只在属于本房间时才当快照用
    val pre = controller.roomSettingsCache[roomId]
        ?: if (controller.settingsRoomId == roomId) controller.settingsConfig else null
    val init = remember(roomId) {
        buildRoomSettingsInit(
            pre,
            controller.toolConfigCache?.optJSONObject("recorder") ?: controller.settingsGlobal,
            room?.providerId ?: "",
        )
    }
    var loaded by remember { mutableStateOf(pre != null) }
    var remarks by remember { mutableStateOf(init.remarks) }
    var remarksSaved by remember { mutableStateOf(init.remarks) }
    var autoRecord by remember { mutableStateOf(init.autoRecord) }
    var onlyAudio by remember { mutableStateOf(init.onlyAudio) }
    var notify by remember { mutableStateOf(init.notify) }
    var sendToWebhook by remember { mutableStateOf(init.sendToWebhook) }
    var recorderType by remember { mutableStateOf(init.recorderType) }
    var videoFormat by remember { mutableStateOf(init.videoFormat) }
    var segment by remember { mutableStateOf(init.segment) }
    var convert2Mp4 by remember { mutableStateOf(init.convert2Mp4) }
    var quality by remember { mutableStateOf(init.quality) }
    var formatName by remember { mutableStateOf(init.formatName) }
    var picker by remember { mutableStateOf<Pair<String, List<Pair<String, String>>>?>(null) }
    var timeWindowEnabled by remember { mutableStateOf(init.timeWindowEnabled) }
    var timeStart by remember { mutableStateOf(init.timeStart) }
    var timeEnd by remember { mutableStateOf(init.timeEnd) }
    var pending by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun toast(msg: String) {
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(roomId) {
        if (pre == null) loaded = false
        controller.loadSettingsConfig(roomId)
    }
    LaunchedEffect(controller.settingsError) {
        val err = controller.settingsError
        if (err != null) {
            toast(err)
            controller.settingsError = null
        }
    }
    LaunchedEffect(controller.settingsConfig) {
        val c = controller.settingsConfig ?: return@LaunchedEffect
        if (loaded) return@LaunchedEffect
        // 只接本房间的配置，另一间房/另一台服务器的配置不填进来
        if (controller.settingsRoomId != roomId) return@LaunchedEffect
        val i = buildRoomSettingsInit(c, controller.settingsGlobal, room?.providerId ?: "")
        remarks = i.remarks
        remarksSaved = i.remarks
        autoRecord = i.autoRecord
        onlyAudio = i.onlyAudio
        notify = i.notify
        sendToWebhook = i.sendToWebhook
        recorderType = i.recorderType
        videoFormat = i.videoFormat
        segment = i.segment
        convert2Mp4 = i.convert2Mp4
        quality = i.quality
        formatName = i.formatName
        timeWindowEnabled = i.timeWindowEnabled
        timeStart = i.timeStart
        timeEnd = i.timeEnd
        loaded = true
    }

    /** 单项设置立即提交后端（PUT 完整配置）；失败时回滚 UI 由调用方传 revert */
    fun patch(field: String, value: Any?, revert: () -> Unit, onOk: () -> Unit = {}) {
        if (pending) { revert(); return }
        pending = true
        scope.launch {
            val ok = controller.patchSettingsConfig(roomId, JSONObject().put(field, value))
            pending = false
            if (ok) onOk() else revert()
        }
    }

    /** 修改「跟随全局」字段时同时写入 noGlobalFollowFields，否则后端仍读全局值，改了不生效 */
    fun patchGlobal(field: String, value: Any?, revert: () -> Unit) {
        if (pending) { revert(); return }
        val ngArr = (controller.roomSettingsCache[roomId]
            ?: controller.settingsConfig)?.optJSONArray("noGlobalFollowFields")
        val set = LinkedHashSet<String>()
        if (ngArr != null) {
            for (i in 0 until ngArr.length()) {
                val k = ngArr.optString(i, "")
                if (k.isNotEmpty()) set.add(k)
            }
        }
        set.add(field)
        pending = true
        scope.launch {
            val body = JSONObject()
                .put(field, value)
                .put("noGlobalFollowFields", JSONArray(set.toList()))
            val ok = controller.patchSettingsConfig(roomId, body)
            pending = false
            if (!ok) revert()
        }
    }

    fun patchHandleTime(enabled: Boolean, a: String, b: String, revert: () -> Unit) {
        if (pending) { revert(); return }
        val arr = JSONArray().apply {
            if (enabled) {
                put(if (a.isBlank()) JSONObject.NULL else a.trim())
                put(if (b.isBlank()) JSONObject.NULL else b.trim())
            } else {
                put(JSONObject.NULL)
                put(JSONObject.NULL)
            }
        }
        pending = true
        scope.launch {
            val ok = controller.patchSettingsConfig(roomId, JSONObject().put("handleTime", arr))
            pending = false
            if (!ok) revert()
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
                    text = "直播间设置",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = paddingValues.calculateTopPadding()),
        ) {
            if (controller.settingsLoading || !loaded) {
                val err = controller.settingsError
                if (err != null) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = err,
                            fontSize = 13.sp,
                            color = colors.error,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "点击重试",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                            modifier = Modifier.clickable {
                                scope.launch { controller.loadSettingsConfig(roomId) }
                            },
                        )
                    }
                } else {
                    Text(
                        text = "正在加载设置…",
                        fontSize = 13.sp,
                        color = colors.onSurfaceVariantSummary,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .fadingTopEdge(listState, 26.dp),
                    state = listState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        // 主播信息
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            insideMargin = PaddingValues(16.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val avatar = room?.avatarUrl
                                if (!avatar.isNullOrEmpty()) {
                                    AsyncImage(
                                        model = avatar,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp)),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(colors.surfaceContainerHigh),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = (room?.ownerName ?: "直").take(1),
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onSurfaceVariantSummary,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = room?.ownerName ?: "直播间",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        val st = room?.statusLabel ?: ""
                                        if (st.isNotEmpty()) {
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = st,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.primary,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(colors.primary.copy(alpha = 0.12f))
                                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = "房间号 ${room?.channelId ?: roomId.take(8)}",
                                        fontSize = 12.sp,
                                        color = colors.onSurfaceVariantSummary,
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CompactInput(
                                    value = remarks,
                                    onValueChange = { remarks = it },
                                    placeholder = "备注",
                                    modifier = Modifier.weight(1f),
                                )
                                MiuixButton(
                                    onClick = {
                                        val target = remarks.trim()
                                        val prev = remarksSaved
                                        remarks = target
                                        patch("remarks", target, { remarks = prev }, { remarksSaved = target })
                                    },
                                    enabled = !pending,
                                    modifier = Modifier.height(46.dp),
                                    colors = ButtonDefaults.buttonColorsPrimary(),
                                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                ) {
                                    Text(text = "保存", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    item { SettingsHeader("监听") }
                    item {
                        SettingsCard {
                            ToggleRow(
                                label = "开播自动录制",
                                checked = autoRecord,
                                onToggle = { next ->
                                    autoRecord = next
                                    patch("disableAutoCheck", !next, { autoRecord = !next })
                                },
                            )
                            SettingDivider()
                            ToggleRow(
                                label = "仅录音频",
                                checked = onlyAudio,
                                onToggle = { next ->
                                    onlyAudio = next
                                    patch("onlyAudio", next, { onlyAudio = !next })
                                },
                            )
                            SettingDivider()
                            ToggleRow(
                                label = "仅在时间段内监听",
                                checked = timeWindowEnabled,
                                onToggle = { next ->
                                    if (next && (!TIME_RE.matches(timeStart.trim()) || !TIME_RE.matches(timeEnd.trim()))) {
                                        toast("时间格式为 HH:mm")
                                    } else {
                                        val prev = timeWindowEnabled
                                        timeWindowEnabled = next
                                        patchHandleTime(next, timeStart, timeEnd) { timeWindowEnabled = prev }
                                    }
                                },
                            )
                            if (timeWindowEnabled) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CompactInput(
                                        value = timeStart,
                                        onValueChange = { timeStart = it },
                                        placeholder = "开始 HH:mm",
                                        modifier = Modifier.weight(1f),
                                    )
                                    CompactInput(
                                        value = timeEnd,
                                        onValueChange = { timeEnd = it },
                                        placeholder = "结束 HH:mm",
                                        modifier = Modifier.weight(1f),
                                    )
                                    MiuixButton(
                                        onClick = {
                                            if (!TIME_RE.matches(timeStart.trim()) || !TIME_RE.matches(timeEnd.trim())) {
                                                toast("时间格式为 HH:mm")
                                            } else {
                                                patchHandleTime(true, timeStart, timeEnd) {}
                                            }
                                        },
                                        enabled = !pending,
                                        modifier = Modifier.height(46.dp),
                                        colors = ButtonDefaults.buttonColorsPrimary(),
                                        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    ) {
                                        Text(text = "应用", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    item { SettingsHeader("录制") }
                    item {
                        SettingsCard {
                            SelectRow(
                                label = "录制器",
                                value = labelOf(RECORDER_TYPES, recorderType),
                                onClick = { picker = "recorderType" to RECORDER_TYPES },
                            )
                            SettingDivider()
                            SelectRow(
                                label = "画质",
                                value = labelOf(QUALITIES, quality),
                                onClick = { picker = "quality" to QUALITIES },
                            )
                            SettingDivider()
                            SelectRow(
                                label = "流格式",
                                value = labelOf(STREAM_FORMATS, formatName),
                                onClick = { picker = "formatName" to STREAM_FORMATS },
                            )
                            SettingDivider()
                            SelectRow(
                                label = "视频格式",
                                value = labelOf(VIDEO_FORMATS, videoFormat),
                                onClick = { picker = "videoFormat" to VIDEO_FORMATS },
                            )
                            SettingDivider()
                            SelectRow(
                                label = "分段",
                                value = segmentLabel(segment),
                                onClick = {
                                    val opts = mutableListOf(
                                        "0" to "不分段", "15" to "15 分钟", "30" to "30 分钟",
                                        "60" to "60 分钟", "120" to "120 分钟",
                                    )
                                    if (opts.none { it.first == segment }) opts.add(segment to segmentLabel(segment))
                                    picker = "segment" to opts
                                },
                            )
                            SettingDivider()
                            ToggleRow(
                                label = "转封装为 MP4",
                                checked = convert2Mp4,
                                onToggle = { next ->
                                    convert2Mp4 = next
                                    patchGlobal("convert2Mp4", next, { convert2Mp4 = !next })
                                },
                            )
                        }
                    }

                    item { SettingsHeader("通知") }
                    item {
                        SettingsCard {
                            ToggleRow(
                                label = "开播提醒",
                                checked = notify,
                                onToggle = { next ->
                                    if (!pending) {
                                        notify = next
                                        pending = true
                                        scope.launch {
                                            val p = JSONObject()
                                                .put("liveStartNotification", next)
                                                .put("liveEndNotification", next)
                                            val ok = controller.patchSettingsConfig(roomId, p)
                                            pending = false
                                            if (!ok) notify = !next
                                        }
                                    }
                                },
                            )
                            SettingDivider()
                            ToggleRow(
                                label = "录制完成通知 Webhook",
                                checked = sendToWebhook,
                                onToggle = { next ->
                                    sendToWebhook = next
                                    patch("sendToWebhook", next, { sendToWebhook = !next })
                                },
                            )
                        }
                    }

                    item {
                        Spacer(Modifier.height(4.dp))
                        Card(
                            onClick = { confirmDelete = true },
                            modifier = Modifier.fillMaxWidth(),
                            insideMargin = PaddingValues(vertical = 14.dp),
                        ) {
                            Text(
                                text = "删除直播间",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.error,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }

    val currentPicker = picker
    WindowDialog(
        show = currentPicker != null,
        title = when (currentPicker?.first) {
            "recorderType" -> "录制器"
            "videoFormat" -> "视频格式"
            "quality" -> "画质"
            "formatName" -> "流格式"
            "segment" -> "分段"
            else -> "选择"
        },
        summary = null,
        onDismissRequest = { picker = null },
        onDismissFinished = { picker = null },
    ) {
        val dismiss = LocalDismissState.current
        val key = currentPicker?.first ?: ""
        val options = currentPicker?.second ?: emptyList()
        val selectedValue = when (key) {
            "recorderType" -> recorderType
            "videoFormat" -> videoFormat
            "quality" -> quality
            "formatName" -> formatName
            "segment" -> segment
            else -> ""
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            options.forEach { (value, label) ->
                val selected = value == selectedValue
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) colors.primary.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable {
                            picker = null
                            dismiss?.invoke()
                            when (key) {
                                "recorderType" -> {
                                    val prev = recorderType
                                    recorderType = value
                                    patchGlobal(key, value, { recorderType = prev })
                                }
                                "videoFormat" -> {
                                    val prev = videoFormat
                                    videoFormat = value
                                    patchGlobal(key, value, { videoFormat = prev })
                                }
                                "quality" -> {
                                    val prev = quality
                                    quality = value
                                    patchGlobal(key, value, { quality = prev })
                                }
                                "formatName" -> {
                                    val prev = formatName
                                    formatName = value
                                    patchGlobal(key, value, { formatName = prev })
                                }
                                "segment" -> {
                                    val prev = segment
                                    segment = value
                                    patchGlobal(key, value, { segment = prev })
                                }
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) colors.primary else colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) {
                        Text(text = "✓", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.primary)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            MiuixButton(
                onClick = { picker = null; dismiss?.invoke() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    color = colors.surfaceContainerHigh,
                    contentColor = colors.onSurfaceContainer,
                ),
                insideMargin = PaddingValues(vertical = 10.dp, horizontal = 14.dp),
            ) {
                Text(text = "取消", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    WindowDialog(
        show = confirmDelete,
        title = "删除直播间",
        summary = "删除后不再检查这个直播间，往期录像保留。",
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
                        if (controller.rooms.none { it.id == roomId }) onDeleted()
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
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
    ) {
        Column {
            content()
        }
    }
}

@Composable
private fun SettingsHeader(title: String) {
    val colors = MiuixTheme.colorScheme
    Text(
        text = title,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = colors.onSurfaceVariantSummary,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun SettingDivider() {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(colors.surfaceContainerHigh.copy(alpha = 0.6f)),
    )
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = { onToggle(!checked) })
    }
}

@Composable
private fun SelectRow(label: String, value: String, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            fontSize = 14.sp,
            color = colors.onSurfaceVariantSummary,
        )
        Spacer(Modifier.width(6.dp))
        Image(
            painter = painterResource(TablerOutline.drawable.tabler_ic_chevron_down_outline),
            contentDescription = null,
            colorFilter = ColorFilter.tint(colors.onSurfaceVariantSummary),
            modifier = Modifier.size(14.dp),
        )
    }
}


private data class RoomSettingsInit(
    val remarks: String,
    val autoRecord: Boolean,
    val onlyAudio: Boolean,
    val notify: Boolean,
    val sendToWebhook: Boolean,
    val recorderType: String,
    val videoFormat: String,
    val segment: String,
    val convert2Mp4: Boolean,
    val quality: String,
    val formatName: String,
    val timeWindowEnabled: Boolean,
    val timeStart: String,
    val timeEnd: String,
)

/** 与网页一致：不在 noGlobalFollowFields 里的字段取全局 recorder 的生效值 */
private fun buildRoomSettingsInit(c: JSONObject?, g: JSONObject?, providerId: String): RoomSettingsInit {
    val defaults = RoomSettingsInit(
        remarks = "", autoRecord = true, onlyAudio = false, notify = true, sendToWebhook = false,
        recorderType = "auto", videoFormat = "auto", segment = "30", convert2Mp4 = false,
        quality = "origin", formatName = "auto", timeWindowEnabled = false,
        timeStart = "00:00", timeEnd = "23:59",
    )
    if (c == null) return defaults
    val ngArr = c.optJSONArray("noGlobalFollowFields")
    val follow = HashSet<String>()
    if (ngArr != null) for (i in 0 until ngArr.length()) follow.add(ngArr.optString(i))
    fun effective(field: String, def: String): String {
        if (field in follow) return c.optString(field, def).ifEmpty { def }
        if (g == null) return c.optString(field, def).ifEmpty { def }
        if (field == "quality" || field == "formatName") {
            val v = g.optJSONObject(providerKeyOf(providerId))?.optString(field, "").orEmpty()
            if (v.isNotEmpty()) return v
        }
        val v = g.optString(field, "")
        return v.ifEmpty { c.optString(field, def).ifEmpty { def } }
    }
    var tw = false
    var ts = "00:00"
    var te = "23:59"
    val ht = c.optJSONArray("handleTime")
    if (ht != null && ht.length() >= 2) {
        val a = if (ht.isNull(0)) "" else ht.optString(0, "")
        val b = if (ht.isNull(1)) "" else ht.optString(1, "")
        tw = a.isNotEmpty() || b.isNotEmpty()
        if (a.isNotEmpty()) ts = a
        if (b.isNotEmpty()) te = b
    }
    val convert = if ("convert2Mp4" in follow) c.optBoolean("convert2Mp4", false)
    else g?.optBoolean("convert2Mp4", false) ?: c.optBoolean("convert2Mp4", false)
    return RoomSettingsInit(
        remarks = c.optString("remarks", ""),
        autoRecord = !c.optBoolean("disableAutoCheck", false),
        onlyAudio = c.optBoolean("onlyAudio", false),
        notify = c.optBoolean("liveStartNotification", true),
        sendToWebhook = c.optBoolean("sendToWebhook", false),
        recorderType = effective("recorderType", "ffmpeg"),
        videoFormat = effective("videoFormat", "auto"),
        segment = effective("segment", "30"),
        convert2Mp4 = convert,
        quality = effective("quality", "origin"),
        formatName = effective("formatName", "auto"),
        timeWindowEnabled = tw,
        timeStart = ts,
        timeEnd = te,
    )
}

private fun providerKeyOf(providerId: String): String = when {
    providerId.contains("douyin", true) -> "douyin"
    providerId.contains("bili", true) -> "bilibili"
    providerId.contains("douyu", true) -> "douyu"
    providerId.contains("huy", true) -> "huya"
    providerId.contains("tiktok", true) -> "tiktok"
    providerId.contains("xhs", true) -> "xhs"
    else -> ""
}

/** 扁平紧凑输入框（高度和按钮一致） */
@Composable
private fun CompactInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceContainerHigh)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(fontSize = 14.sp, color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            fontSize = 14.sp,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                    inner()
                }
            },
        )
    }
}
