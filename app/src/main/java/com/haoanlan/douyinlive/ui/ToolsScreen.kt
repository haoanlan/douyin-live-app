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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haoanlan.douyinlive.AppController
import com.haoanlan.douyinlive.data.ServerFile
import com.haoanlan.douyinlive.net.Api
import com.haoanlan.douyinlive.net.biliUsers
import com.haoanlan.douyinlive.net.cutVideo
import com.haoanlan.douyinlive.net.flvRepair
import com.haoanlan.douyinlive.net.listFiles
import com.haoanlan.douyinlive.net.mergeVideos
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
)

val TOOLS = listOf(
    ToolDef("merge", "视频合并", "把同一场的分段录像合并成一个文件", TablerOutline.drawable.tabler_ic_git_merge_outline),
    ToolDef("transcode", "视频转码", "重新编码转成 mp4 等格式", TablerOutline.drawable.tabler_ic_transform_outline),
    ToolDef("flv", "FLV 修复", "修复异常中断的 flv 录制文件", TablerOutline.drawable.tabler_ic_tool_outline),
    ToolDef("cut", "视频切片", "按起止时间剪出一段", TablerOutline.drawable.tabler_ic_cut_outline),
    ToolDef("upload", "文件上传", "用投稿预设上传视频到 B 站", TablerOutline.drawable.tabler_ic_upload_outline),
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

private fun defaultOutput(tool: String, firstPath: String): String = when (tool) {
    "transcode" -> baseName(firstPath) + ".mp4"
    "flv" -> baseName(firstPath) + "-fixed.mp4"
    "cut" -> baseName(firstPath) + "-cut.mp4"
    else -> ""
}

@Composable
fun ToolScreen(controller: AppController, tool: String, onBack: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    val def = TOOLS.firstOrNull { it.key == tool }
    val backIcon = MiuixIcons.Symbol.ChevronBackward.toImageVector()
    val multi = tool == "merge"

    var picked by remember { mutableStateOf(listOf<ServerFile>()) }
    var pickerOpen by remember { mutableStateOf(false) }
    var outputName by remember { mutableStateOf("") }
    var ss by remember { mutableStateOf("") }
    var to by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var users by remember { mutableStateOf(listOf<JSONObject>()) }
    var presets by remember { mutableStateOf(listOf<JSONObject>()) }
    var uid by remember { mutableStateOf<Int?>(null) }
    var presetId by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    var resultOk by remember { mutableStateOf<Boolean?>(null) }
    var resultMsg by remember { mutableStateOf("") }

    LaunchedEffect(tool) {
        if (tool == "upload") {
            try {
                val (u, p) = withContext(Dispatchers.IO) { Api.biliUsers() to Api.videoPresets() }
                users = u
                presets = p
                uid = (u.firstOrNull()?.optInt("uid") ?: 0).takeIf { it != 0 }
                presetId = p.firstOrNull()?.optString("id")
            } catch (e: Exception) {
                resultOk = false
                resultMsg = e.message ?: "加载账号/预设失败"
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
                    text = def?.title ?: "处理",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = paddingValues.calculateTopPadding()),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(14.dp)) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (multi) "分段文件（按顺序合并）" else "选择文件",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            MiuixButton(
                                onClick = { pickerOpen = true },
                                colors = ButtonDefaults.buttonColors(
                                    color = colors.tertiaryContainer,
                                    contentColor = colors.onTertiaryContainer,
                                ),
                                minHeight = 32.dp,
                                insideMargin = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                            ) {
                                Text(text = if (picked.isEmpty()) "选择" else "重选", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (picked.isEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (tool == "upload") "还没选择要上传的视频" else "还没选择文件",
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariantSummary,
                            )
                        } else {
                            picked.forEachIndexed { index, f ->
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (multi) {
                                        Text(
                                            text = "${index + 1}.",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.primary,
                                        )
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = f.name,
                                        fontSize = 12.sp,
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
            }

            if (tool == "transcode" || tool == "flv" || tool == "cut") {
                item {
                    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(14.dp)) {
                        Column {
                            TextField(
                                value = outputName,
                                onValueChange = { outputName = it },
                                label = "输出文件名（不含目录）",
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (tool == "cut") {
                                Spacer(Modifier.height(10.dp))
                                TextField(
                                    value = ss,
                                    onValueChange = { ss = it },
                                    label = "开始时间（00:00:10 或秒）",
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(Modifier.height(10.dp))
                                TextField(
                                    value = to,
                                    onValueChange = { to = it },
                                    label = "结束时间（留空表示到结尾）",
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }

            if (tool == "upload") {
                item {
                    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(14.dp)) {
                        Column {
                            TextField(
                                value = title,
                                onValueChange = { title = it },
                                label = "稿件标题（留空用预设标题）",
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(text = "投稿账号", fontSize = 12.sp, color = colors.onSurfaceVariantSummary)
                            Spacer(Modifier.height(6.dp))
                            if (users.isEmpty()) {
                                Text(text = "网页端还没有登录 B 站账号", fontSize = 12.sp, color = colors.error)
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    users.forEach { u ->
                                        val uId = u.optInt("uid")
                                        val selected = uid == uId
                                        MiuixButton(
                                            onClick = { uid = uId },
                                            colors = if (selected) ButtonDefaults.buttonColorsPrimary() else ButtonDefaults.buttonColors(
                                                color = colors.surfaceContainerHigh,
                                                contentColor = colors.onSurfaceContainer,
                                            ),
                                            minHeight = 32.dp,
                                            insideMargin = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                                        ) {
                                            Text(text = u.optString("name", "UID $uId"), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(text = "投稿预设", fontSize = 12.sp, color = colors.onSurfaceVariantSummary)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                presets.forEach { p ->
                                    val pid = p.optString("id")
                                    val selected = presetId == pid
                                    MiuixButton(
                                        onClick = { presetId = pid },
                                        colors = if (selected) ButtonDefaults.buttonColorsPrimary() else ButtonDefaults.buttonColors(
                                            color = colors.surfaceContainerHigh,
                                            contentColor = colors.onSurfaceContainer,
                                        ),
                                        minHeight = 32.dp,
                                        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                                    ) {
                                        Text(text = p.optString("name", pid), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                MiuixButton(
                    onClick = {
                        if (running) return@MiuixButton
                        val first = picked.firstOrNull()
                        if (first == null) {
                            resultOk = false
                            resultMsg = "先选择文件"
                            return@MiuixButton
                        }
                        if (multi && picked.size < 2) {
                            resultOk = false
                            resultMsg = "合并至少需要两个文件"
                            return@MiuixButton
                        }
                        if (tool == "cut" && ss.isBlank()) {
                            resultOk = false
                            resultMsg = "切片需要填写开始时间"
                            return@MiuixButton
                        }
                        if (tool == "upload" && (uid == null || presetId == null)) {
                            resultOk = false
                            resultMsg = "需要选择投稿账号和预设"
                            return@MiuixButton
                        }
                        running = true
                        resultOk = null
                        resultMsg = ""
                        scope.launch {
                            try {
                                val taskId = withContext(Dispatchers.IO) {
                                    when (tool) {
                                        "merge" -> Api.mergeVideos(picked.map { it.path })
                                        "transcode" -> Api.transcodeVideo(
                                            first.path,
                                            outputName.ifBlank { defaultOutput(tool, first.path) },
                                        )
                                        "flv" -> Api.flvRepair(
                                            first.path,
                                            outputName.ifBlank { defaultOutput(tool, first.path) },
                                        )
                                        "cut" -> Api.cutVideo(
                                            first.path,
                                            outputName.ifBlank { defaultOutput(tool, first.path) },
                                            ss.trim(),
                                            to.trim(),
                                        )
                                        else -> {
                                            val preset = presets.firstOrNull { it.optString("id") == presetId }
                                            val config = JSONObject(preset?.optJSONObject("config")?.toString() ?: "{}")
                                            if (title.isNotBlank()) config.put("title", title.trim())
                                            Api.uploadToBili(uid!!, first.path, config)
                                        }
                                    }
                                }
                                resultOk = true
                                resultMsg = if (taskId.isNotBlank()) "已加入队列（任务 ${taskId.take(8)}…），进度看队列页" else "已加入队列，进度看队列页"
                            } catch (e: Exception) {
                                resultOk = false
                                resultMsg = e.message ?: "提交失败"
                            } finally {
                                running = false
                            }
                        }
                    },
                    enabled = !running,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = when {
                            running -> "提交中…"
                            tool == "merge" -> "开始合并"
                            tool == "transcode" -> "开始转码"
                            tool == "flv" -> "开始修复"
                            tool == "cut" -> "开始切片"
                            else -> "开始上传"
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            if (resultMsg.isNotEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(14.dp)) {
                        Text(
                            text = resultMsg,
                            fontSize = 12.sp,
                            color = if (resultOk == true) Color(0xFF10B981) else colors.error,
                        )
                    }
                }
            }
        }
    }

    if (pickerOpen) {
        FilePickerDialog(
            multi = multi,
            initialPicked = picked,
            onDismiss = { pickerOpen = false },
            onConfirm = { files ->
                picked = files
                pickerOpen = false
                val f = files.firstOrNull()
                if (f != null && outputName.isBlank()) outputName = defaultOutput(tool, f.path)
                if (f != null && title.isBlank() && tool == "upload") title = baseName(f.path)
            },
        )
    }
}

@Composable
private fun FilePickerDialog(
    multi: Boolean,
    initialPicked: List<ServerFile>,
    onDismiss: () -> Unit,
    onConfirm: (List<ServerFile>) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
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
        summary = "",
        onDismissRequest = onDismiss,
        onDismissFinished = onDismiss,
    ) {
        val dismiss = LocalDismissState.current
        Column {
            if (parentPath != null) {
                Text(
                    text = "‹ 返回上级",
                    fontSize = 12.sp,
                    color = colors.primary,
                    modifier = Modifier
                        .clickable { currentPath = parentPath }
                        .padding(vertical = 6.dp),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 360.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                when {
                    loading -> Text(text = "正在读取…", fontSize = 12.sp, color = colors.onSurfaceVariantSummary, modifier = Modifier.padding(10.dp))
                    error != null -> Text(text = error ?: "", fontSize = 12.sp, color = colors.error, modifier = Modifier.padding(10.dp))
                    entries.isEmpty() -> Text(text = "空目录", fontSize = 12.sp, color = colors.onSurfaceVariantSummary, modifier = Modifier.padding(10.dp))
                    else -> entries.forEach { f ->
                        if (f.isDirectory) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { currentPath = f.path }
                                    .padding(vertical = 9.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(text = "📁", fontSize = 13.sp)
                                Spacer(Modifier.width(6.dp))
                                Text(text = f.name, fontSize = 13.sp, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        } else if (f.isVideo) {
                            val index = selected.indexOfFirst { it.path == f.path }
                            val isSel = index >= 0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) colors.primary.copy(alpha = 0.12f) else Color.Transparent)
                                    .clickable {
                                        if (multi) {
                                            selected = if (isSel) selected.filter { it.path != f.path } else selected + f
                                        } else {
                                            selected = listOf(f)
                                        }
                                    }
                                    .padding(vertical = 9.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (isSel) {
                                    Text(
                                        text = if (multi) "${index + 1}" else "✓",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.primary,
                                        modifier = Modifier.width(18.dp),
                                    )
                                } else {
                                    Spacer(Modifier.width(18.dp))
                                }
                                Text(
                                    text = f.name,
                                    fontSize = 12.sp,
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
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiuixButton(
                    onClick = { onDismiss(); dismiss?.invoke() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        color = colors.surfaceContainerHigh,
                        contentColor = colors.onSurfaceContainer,
                    ),
                    insideMargin = PaddingValues(vertical = 10.dp, horizontal = 12.dp),
                ) { Text(text = "取消", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                MiuixButton(
                    onClick = {
                        onConfirm(selected)
                        dismiss?.invoke()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(vertical = 10.dp, horizontal = 12.dp),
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
