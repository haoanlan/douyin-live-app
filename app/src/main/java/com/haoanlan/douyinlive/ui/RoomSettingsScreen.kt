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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haoanlan.douyinlive.AppController
import kotlinx.coroutines.launch
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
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
import top.yukonga.miuix.kmp.window.WindowDialog

private val RECORDER_TYPES = listOf("auto" to "自动", "ffmpeg" to "ffmpeg 优先", "mesio" to "mesio 优先", "bililive" to "录播姬引擎优先")
private val VIDEO_FORMATS = listOf("auto" to "自动", "ts" to "TS", "mkv" to "MKV", "flv" to "FLV", "mp4" to "MP4")
private val QUALITIES = listOf(
    "origin" to "原画", "real_origin" to "真原画", "uhd" to "蓝光", "hd" to "超清",
    "sd" to "高清", "ld" to "标清", "ao" to "音频流",
)
private val STREAM_FORMATS = listOf(
    "auto" to "自动", "flv" to "优先 flv", "hls" to "优先 hls",
    "flv_only" to "强制 flv", "hls_only" to "强制 hls",
)

private fun labelOf(options: List<Pair<String, String>>, value: String): String =
    options.firstOrNull { it.first == value }?.second ?: value

@Composable
fun RoomSettingsScreen(controller: AppController, roomId: String, onBack: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val backIcon = MiuixIcons.Symbol.ChevronBackward.toImageVector()
    val room = controller.rooms.firstOrNull { it.id == roomId }

    var loaded by remember { mutableStateOf(false) }
    var remarks by remember { mutableStateOf("") }
    var autoRecord by remember { mutableStateOf(true) }
    var sendToWebhook by remember { mutableStateOf(false) }
    var recorderType by remember { mutableStateOf("auto") }
    var videoFormat by remember { mutableStateOf("auto") }
    var segment by remember { mutableStateOf("30") }
    var convert2Mp4 by remember { mutableStateOf(false) }
    var quality by remember { mutableStateOf("origin") }
    var formatName by remember { mutableStateOf("auto") }
    var picker by remember { mutableStateOf<Pair<String, List<Pair<String, String>>>?>(null) }
    var timeWindowEnabled by remember { mutableStateOf(false) }
    var timeStart by remember { mutableStateOf("00:00") }
    var timeEnd by remember { mutableStateOf("23:59") }

    LaunchedEffect(roomId) { controller.loadSettingsConfig(roomId) }
    LaunchedEffect(controller.settingsError) {
        val err = controller.settingsError
        if (err != null) {
            android.widget.Toast.makeText(context, err, android.widget.Toast.LENGTH_SHORT).show()
            controller.settingsError = null
        }
    }
    LaunchedEffect(controller.settingsConfig) {
        val c = controller.settingsConfig ?: return@LaunchedEffect
        if (!loaded) {
            remarks = c.optString("remarks", "")
            autoRecord = !c.optBoolean("disableAutoCheck", false)
            sendToWebhook = c.optBoolean("sendToWebhook", false)
            recorderType = c.optString("recorderType", "auto").ifEmpty { "auto" }
            videoFormat = c.optString("videoFormat", "auto").ifEmpty { "auto" }
            segment = c.optString("segment", "30").ifEmpty { "30" }
            convert2Mp4 = c.optBoolean("convert2Mp4", false)
            quality = c.optString("quality", "origin").ifEmpty { "origin" }
            formatName = c.optString("formatName", "auto").ifEmpty { "auto" }
            val ht = c.optJSONArray("handleTime")
            if (ht != null && ht.length() >= 2) {
                val a = if (ht.isNull(0)) "" else ht.optString(0, "")
                val b = if (ht.isNull(1)) "" else ht.optString(1, "")
                timeWindowEnabled = a.isNotEmpty() || b.isNotEmpty()
                if (a.isNotEmpty()) timeStart = a
                if (b.isNotEmpty()) timeEnd = b
            }
            loaded = true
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
                Text(
                    text = if (controller.settingsError != null) controller.settingsError ?: "" else "正在加载设置…",
                    fontSize = 13.sp,
                    color = if (controller.settingsError != null) colors.error else colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(20.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item { SettingsHeader("基本信息") }
                    item {
                        Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
                            Column {
                                Text(
                                    text = "房间号",
                                    fontSize = 12.sp,
                                    color = colors.onSurfaceVariantSummary,
                                )
                                Text(
                                    text = room?.channelId ?: "—",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.onSurface,
                                )
                                Spacer(Modifier.height(10.dp))
                                TextField(
                                    value = remarks,
                                    onValueChange = { remarks = it },
                                    label = "备注",
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(Modifier.height(10.dp))
                                ToggleRow(
                                    label = "自动监控开播",
                                    desc = "关闭后房间变为「已暂停」，开播不再检测、不再自动录",
                                    checked = autoRecord,
                                    onToggle = { autoRecord = !autoRecord },
                                )
                                Spacer(Modifier.height(8.dp))
                                ToggleRow(
                                    label = "录制完成通知 webhook",
                                    desc = "录完把文件信息推给 webhook（转码/上传等规则在网页端）",
                                    checked = sendToWebhook,
                                    onToggle = { sendToWebhook = !sendToWebhook },
                                )
                            }
                        }
                    }
                    item { SettingsHeader("文件") }
                    item {
                        Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
                            Column {
                                SelectRow(
                                    label = "录制器",
                                    value = labelOf(RECORDER_TYPES, recorderType),
                                    onClick = { picker = "recorderType" to RECORDER_TYPES },
                                )
                                Spacer(Modifier.height(8.dp))
                                SelectRow(
                                    label = "视频格式",
                                    value = labelOf(VIDEO_FORMATS, videoFormat),
                                    onClick = { picker = "videoFormat" to VIDEO_FORMATS },
                                )
                                Spacer(Modifier.height(10.dp))
                                TextField(
                                    value = segment,
                                    onValueChange = { segment = it.filter { ch -> ch.isDigit() } },
                                    label = "分段（分钟，0 表示不分段）",
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(Modifier.height(10.dp))
                                ToggleRow(
                                    label = "转封装为 MP4",
                                    desc = null,
                                    checked = convert2Mp4,
                                    onToggle = { convert2Mp4 = !convert2Mp4 },
                                )
                            }
                        }
                    }
                    item { SettingsHeader("监控时间段") }
                    item {
                        Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
                            Column {
                                ToggleRow(
                                    label = "仅在此时间段监控",
                                    desc = "只在这个时间段检查开播，可减少风控；不是录制时间段",
                                    checked = timeWindowEnabled,
                                    onToggle = { timeWindowEnabled = !timeWindowEnabled },
                                )
                                if (timeWindowEnabled) {
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextField(
                                            value = timeStart,
                                            onValueChange = { timeStart = it },
                                            label = "开始 (HH:mm)",
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                        )
                                        TextField(
                                            value = timeEnd,
                                            onValueChange = { timeEnd = it },
                                            label = "结束 (HH:mm)",
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item { SettingsHeader("直播流") }
                    item {
                        Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
                            Column {
                                SelectRow(
                                    label = "画质",
                                    value = labelOf(QUALITIES, quality),
                                    onClick = { picker = "quality" to QUALITIES },
                                )
                                Spacer(Modifier.height(8.dp))
                                SelectRow(
                                    label = "流格式",
                                    value = labelOf(STREAM_FORMATS, formatName),
                                    onClick = { picker = "formatName" to STREAM_FORMATS },
                                )
                            }
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MiuixButton(
                                onClick = onBack,
                                modifier = Modifier.weight(1f).height(46.dp),
                                colors = ButtonDefaults.buttonColors(
                                    color = colors.surfaceContainerHigh,
                                    contentColor = colors.onSurfaceContainer,
                                ),
                                insideMargin = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Text(text = "取消", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            }
                            MiuixButton(
                                onClick = {
                                    if (controller.settingsSaving) return@MiuixButton
                                    val seg = segment.toIntOrNull() ?: 30
                                    val patch = JSONObject().apply {
                                        put("remarks", remarks)
                                        put("disableAutoCheck", !autoRecord)
                                        put("sendToWebhook", sendToWebhook)
                                        put("recorderType", recorderType)
                                        put("videoFormat", videoFormat)
                                        put("segment", seg.toString())
                                        put("convert2Mp4", convert2Mp4)
                                        put("quality", quality)
                                        put("formatName", formatName)
                                        put(
                                            "handleTime",
                                            if (timeWindowEnabled) {
                                                org.json.JSONArray().apply {
                                                    put(if (timeStart.isBlank()) JSONObject.NULL else timeStart.trim())
                                                    put(if (timeEnd.isBlank()) JSONObject.NULL else timeEnd.trim())
                                                }
                                            } else {
                                                org.json.JSONArray().apply {
                                                    put(JSONObject.NULL)
                                                    put(JSONObject.NULL)
                                                }
                                            },
                                        )
                                    }
                                    scope.launch {
                                        if (controller.saveSettingsConfig(roomId, patch)) onBack()
                                    }
                                },
                                enabled = !controller.settingsSaving,
                                modifier = Modifier.weight(1f).height(46.dp),
                                colors = ButtonDefaults.buttonColorsPrimary(),
                                insideMargin = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = if (controller.settingsSaving) "保存中…" else "保存",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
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
                            when (key) {
                                "recorderType" -> recorderType = value
                                "videoFormat" -> videoFormat = value
                                "quality" -> quality = value
                                "formatName" -> formatName = value
                            }
                            picker = null
                            dismiss?.invoke()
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
                    if (selected) Text(text = "✓", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.primary)
                }
            }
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
}

@Composable
private fun SettingsHeader(title: String) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun ToggleRow(label: String, desc: String?, checked: Boolean, onToggle: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
            if (!desc.isNullOrEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(text = desc, fontSize = 11.sp, color = colors.onSurfaceVariantSummary)
            }
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}

@Composable
private fun SelectRow(label: String, value: String, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surfaceContainerHigh)
                .padding(horizontal = 12.dp, vertical = 7.dp),
        ) {
            Text(
                text = "$value ▾",
                fontSize = 13.sp,
                color = colors.onSurface,
            )
        }
    }
}
