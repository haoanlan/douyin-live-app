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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haoanlan.douyinlive.AppController
import com.haoanlan.douyinlive.data.ServerFile
import com.haoanlan.douyinlive.net.Api
import com.haoanlan.douyinlive.net.biliUsers
import com.haoanlan.douyinlive.net.cutVideo
import com.haoanlan.douyinlive.net.ffmpegPresets
import com.haoanlan.douyinlive.net.flvRepairFile
import com.haoanlan.douyinlive.net.listFiles
import com.haoanlan.douyinlive.net.mergeVideos
import com.haoanlan.douyinlive.net.syncFile
import com.haoanlan.douyinlive.net.transcodeVideo
import com.haoanlan.douyinlive.net.uploadToBili
import com.haoanlan.douyinlive.net.videoPresets
import com.composables.icons.tabler.outline.R as TablerOutline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
            .padding(vertical = 10.dp)
            .height(1.dp)
            .background(colors.surfaceContainerHigh),
    )
}

@Composable
private fun ToolSection(title: String, content: @Composable () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(10.dp))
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
            Spacer(Modifier.height(8.dp))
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
    val def = TOOLS.firstOrNull { it.key == tool }
    val backIcon = MiuixIcons.Symbol.ChevronBackward.toImageVector()
    val multi = def?.multi ?: true
    val onlyFlv = tool == "flv"

    var picked by remember { mutableStateOf(listOf<ServerFile>()) }
    var pickerOpen by remember { mutableStateOf(false) }
    var ss by remember { mutableStateOf("") }
    var to by remember { mutableStateOf("") }
    var keepFirstMeta by remember { mutableStateOf(true) }
    var removeOrigin by remember { mutableStateOf(false) }
    var flvType by remember { mutableStateOf("bililive") }
    var ffPresets by remember { mutableStateOf(listOf<JSONObject>()) }
    var ffPresetId by remember { mutableStateOf<String?>(null) }
    var syncType by remember { mutableStateOf("aliyunpan") }
    var driveType by remember { mutableStateOf("resource") }
    var targetPath by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var users by remember { mutableStateOf(listOf<JSONObject>()) }
    var presets by remember { mutableStateOf(listOf<JSONObject>()) }
    var uid by remember { mutableStateOf<Int?>(null) }
    var presetId by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    var resultOk by remember { mutableStateOf<Boolean?>(null) }
    var resultMsg by remember { mutableStateOf("") }

    LaunchedEffect(tool) {
        try {
            when (tool) {
                "transcode" -> {
                    val p = withContext(Dispatchers.IO) { Api.ffmpegPresets() }
                    ffPresets = p
                    ffPresetId = p.firstOrNull()?.optString("id")
                }
                "upload" -> {
                    val (u, p) = withContext(Dispatchers.IO) { Api.biliUsers() to Api.videoPresets() }
                    users = u
                    presets = p
                    uid = (u.firstOrNull()?.optInt("uid") ?: 0).takeIf { it != 0 }
                    presetId = p.firstOrNull()?.optString("id")
                }
            }
        } catch (e: Exception) {
            resultOk = false
            resultMsg = e.message ?: "加载预设失败"
        }
    }

    fun submit() {
        if (running) return
        val first = picked.firstOrNull()
        if (first == null) {
            resultOk = false
            resultMsg = "先选择文件"
            return
        }
        if (tool == "merge" && picked.size < 2) {
            resultOk = false
            resultMsg = "合并至少需要两个文件"
            return
        }
        if (tool == "cut" && ss.isBlank()) {
            resultOk = false
            resultMsg = "切片需要填写开始时间"
            return
        }
        if (tool == "transcode" && ffPresetId == null) {
            resultOk = false
            resultMsg = "还没有视频预设，请先在网页端创建"
            return
        }
        if (tool == "upload" && (uid == null || presetId == null)) {
            resultOk = false
            resultMsg = "需要选择投稿账号和预设"
            return
        }
        running = true
        resultOk = null
        resultMsg = ""
        scope.launch {
            try {
                val count = picked.size
                withContext(Dispatchers.IO) {
                    when (tool) {
                        "merge" -> Api.mergeVideos(picked.map { it.path }, keepFirstMeta)
                        "transcode" -> {
                            val cfg = ffPresets.firstOrNull { it.optString("id") == ffPresetId }
                                ?.optJSONObject("config") ?: JSONObject()
                            picked.forEach { f ->
                                Api.transcodeVideo(f.path, baseName(f.path) + ".mp4", cfg, removeOrigin)
                            }
                        }
                        "flv" -> picked.forEach { f ->
                            Api.flvRepairFile(f.path, baseName(f.path) + ".mp4", flvType)
                        }
                        "cut" -> Api.cutVideo(first.path, baseName(first.path) + "-cut.mp4", ss.trim(), to.trim())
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
                resultOk = true
                resultMsg = "已提交 $count 个任务，在「队列」里看进度"
            } catch (e: Exception) {
                resultOk = false
                resultMsg = e.message ?: "提交失败"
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
                if (resultMsg.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background((if (resultOk == true) Color(0xFF10B981) else colors.error).copy(alpha = 0.10f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (resultOk == true) "✓" else "!",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (resultOk == true) Color(0xFF10B981) else colors.error,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = resultMsg,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = if (resultOk == true) Color(0xFF10B981) else colors.error,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                val verb = when (tool) {
                    "merge" -> "开始合并"
                    "transcode" -> "开始转码"
                    "flv" -> "开始修复"
                    "cut" -> "开始切片"
                    "sync" -> "开始上传"
                    else -> "开始上传"
                }
                MiuixButton(
                    onClick = { submit() },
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
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(208.dp),
                    ) {
                        if (picked.isEmpty()) {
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
                                picked.forEachIndexed { index, f ->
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
                    val outputHint: String? = when (tool) {
                        "merge" -> "输出到首个视频所在文件夹，不删除原始文件"
                        "transcode", "flv", "cut" -> "输出到源文件所在文件夹"
                        else -> null
                    }
                    if (outputHint != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = outputHint,
                            fontSize = 11.sp,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                ToolSection(title = "设置") {
                    when (tool) {
                        "merge" -> {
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
                                options = ffPresets.map { it.optString("id") to it.optString("name", it.optString("id")) },
                                value = ffPresetId,
                                emptyHint = "没有预设",
                                onSelect = { ffPresetId = it },
                            )
                            RowDivider()
                            SwitchRow(
                                label = "完成后移除源文件",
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
                        }
                        "cut" -> {
                            CompactField(value = ss, onValueChange = { ss = it }, label = "开始时间（00:00:10 或秒）")
                            Spacer(Modifier.height(8.dp))
                            CompactField(value = to, onValueChange = { to = it }, label = "结束时间（留空到结尾）")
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

    if (pickerOpen) {
        FilePickerDialog(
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

@Composable
private fun FilePickerDialog(
    multi: Boolean,
    onlyFlv: Boolean,
    initialPicked: List<ServerFile>,
    onDismiss: () -> Unit,
    onConfirm: (List<ServerFile>) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    var currentPath by remember { mutableStateOf<String?>(null) }
    var parentPath by remember { mutableStateOf<String?>(null) }
    var entries by remember { mutableStateOf(listOf<ServerFile>()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf(initialPicked) }

    LaunchedEffect(currentPath) {
        loading = true
        error = null
        try {
            val listing = withContext(Dispatchers.IO) { Api.listFiles(currentPath) }
            entries = listing.files
            parentPath = listing.parentPath
            currentPath = listing.currentPath
        } catch (e: Exception) {
            error = e.message ?: "读取目录失败"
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
