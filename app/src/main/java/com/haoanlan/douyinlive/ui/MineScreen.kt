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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.composables.icons.tabler.outline.R as TablerOutline
import com.haoanlan.douyinlive.AppController
import com.haoanlan.douyinlive.data.ServerProfile
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.LocalDismissState
import top.yukonga.miuix.kmp.window.WindowDialog
import java.util.Locale

private val OnlineGreen = Color(0xFF22C55E)

@Composable
fun MineContent(
    controller: AppController,
    listState: LazyListState,
    contentPadding: PaddingValues,
) {
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    var adding by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<ServerProfile?>(null) }
    var deleting by remember { mutableStateOf<ServerProfile?>(null) }
    var switching by remember { mutableStateOf<String?>(null) }
    var toast by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(controller.servers.size, controller.activeServerId) {
        controller.pingServers()
        if (controller.globalConfig == null && !controller.globalConfigLoading) {
            controller.loadGlobalConfig()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // ---------------- 服务器 ----------------
        item {
            SectionHeader(
                title = "服务器",
                trailing = {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .clickable(enabled = !controller.serverChecking) {
                                scope.launch { controller.pingServers(force = true) }
                            }
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(TablerOutline.drawable.tabler_ic_refresh_outline),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colors.primary),
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = if (controller.serverChecking) "检测中" else "检测状态",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.primary,
                        )
                    }
                },
            )
        }
        item {
            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    controller.servers.forEach { p ->
                        val active = p.id == controller.activeServerId
                        val status = controller.serverStatus[p.id]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !active && switching == null) {
                                    if (!active) {
                                        switching = p.id
                                        scope.launch {
                                            val err = controller.switchServer(p.id)
                                            switching = null
                                            if (err != null) toast = err
                                        }
                                    }
                                }
                                .padding(horizontal = 2.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // 状态点
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (status) {
                                            true -> OnlineGreen.copy(alpha = 0.16f)
                                            false -> colors.error.copy(alpha = 0.14f)
                                            else -> colors.surfaceContainerHigh
                                        }
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                switching == p.id -> colors.primary
                                                status == true -> OnlineGreen
                                                status == false -> colors.error
                                                else -> colors.onSurfaceVariantSummary.copy(alpha = 0.6f)
                                            }
                                        ),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = p.displayName,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (active) {
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "当前",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.primary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(colors.primary.copy(alpha = 0.12f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = p.url.substringAfter("://", p.url),
                                        fontSize = 12.sp,
                                        color = colors.onSurfaceVariantSummary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = when {
                                            switching == p.id -> "连接中…"
                                            status == true -> "在线" + (if (p.version.isNotEmpty()) " · ${p.version}" else "")
                                            status == false -> "离线"
                                            else -> "检测中…"
                                        },
                                        fontSize = 12.sp,
                                        color = when (status) {
                                            true -> OnlineGreen
                                            false -> colors.error
                                            else -> colors.onSurfaceVariantSummary
                                        },
                                        maxLines = 1,
                                    )
                                }
                            }
                            // 重命名 / 删除
                            SmallIconAction(TablerOutline.drawable.tabler_ic_pencil_outline, "重命名") { renaming = p }
                            Spacer(Modifier.width(2.dp))
                            SmallIconAction(TablerOutline.drawable.tabler_ic_trash_outline, "删除") { deleting = p }
                        }
                        if (p != controller.servers.last()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 30.dp)
                                    .height(1.dp)
                                    .background(colors.surfaceContainerHigh),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { adding = true }
                            .padding(horizontal = 2.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(TablerOutline.drawable.tabler_ic_circle_plus_outline),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colors.primary),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "添加服务器",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.primary,
                        )
                    }
                }
            }
        }

        // ---------------- 存储空间 ----------------
        item { SectionHeader(title = "存储空间") }
        item {
            val disk = controller.diskSpace
            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
                Column {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = disk?.let { String.format(Locale.US, "可用 %.1f GB", it.freeGb) } ?: "读取中…",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (disk != null && disk.freeGb < 15.0) colors.error else colors.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = disk?.let { String.format(Locale.US, "共 %.0f GB", it.totalGb) } ?: "-- GB",
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(colors.surfaceContainerHigh),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((disk?.usedFraction ?: 0.0).toFloat().coerceIn(0f, 1f))
                                .height(6.dp)
                                .background(if (disk != null && disk.freeGb < 15.0) colors.error else colors.primary),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = disk?.let {
                            String.format(
                                Locale.US, "已用 %.1f GB · %.0f%% · 按 1080p 约可录 %d 小时",
                                it.usedGb, it.usedPercentage, it.estimatedRecordHours,
                            )
                        } ?: "服务器磁盘信息",
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }
        }

        // ---------------- 录播工具设置 ----------------
        item { SectionHeader(title = "录播工具") }
        item {
            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    val cfg = controller.globalConfig
                    when {
                        controller.globalConfigLoading && cfg == null -> Text(
                            text = "正在读取配置…",
                            fontSize = 13.sp,
                            color = colors.onSurfaceVariantSummary,
                            modifier = Modifier.padding(vertical = 6.dp),
                        )
                        cfg == null -> Column {
                            Text(
                                text = controller.globalConfigError ?: "读取配置失败",
                                fontSize = 13.sp,
                                color = colors.error,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "点击重试",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { scope.launch { controller.loadGlobalConfig() } }
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                            )
                        }
                        else -> {
                            ConfigSwitch("删除文件到回收站", "浏览器端删除文件时先进回收站", cfg.optBoolean("trash", false)) { v ->
                                scope.launch { controller.saveGlobalConfig("trash", v) }
                            }
                            Divider()
                            ConfigSwitch("自动检查更新", "有新版本时提示", cfg.optBoolean("autoUpdate", true)) { v ->
                                scope.launch { controller.saveGlobalConfig("autoUpdate", v) }
                            }
                            Divider()
                            ConfigSwitch("录制时请求主播信息", "开播时拉取主播名、封面等信息", cfg.optBoolean("requestInfoForRecord", true)) { v ->
                                scope.launch { controller.saveGlobalConfig("requestInfoForRecord", v) }
                            }
                            Divider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = "回调 / 上传后处理", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "自动转 mp4、删源文件、上传等规则在网页端设置",
                                        fontSize = 11.sp,
                                        color = colors.onSurfaceVariantSummary,
                                    )
                                }
                                val whOpen = cfg.optJSONObject("webhook")?.optBoolean("open", false) ?: false
                                Switch(
                                    checked = whOpen,
                                    onCheckedChange = { v ->
                                        scope.launch {
                                            val cur = controller.globalConfig ?: return@launch
                                            val wh = org.json.JSONObject(cur.optJSONObject("webhook")?.toString() ?: "{}")
                                            wh.put("open", v)
                                            controller.saveGlobalConfig("webhook", wh)
                                        }
                                    },
                                )
                            }
                            if (controller.globalConfigSaving) {
                                Spacer(Modifier.height(4.dp))
                                Text(text = "保存中…", fontSize = 11.sp, color = colors.onSurfaceVariantSummary)
                            }
                            controller.globalConfigError?.let {
                                Spacer(Modifier.height(4.dp))
                                Text(text = it, fontSize = 11.sp, color = colors.error)
                            }
                        }
                    }
                }
            }
        }

        // ---------------- 外观 ----------------
        item { SectionHeader(title = "外观") }
        item {
            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ThemeOption("跟随系统", "system", controller, Modifier.weight(1f))
                    ThemeOption("浅色", "light", controller, Modifier.weight(1f))
                    ThemeOption("深色", "dark", controller, Modifier.weight(1f))
                }
            }
        }

        // ---------------- 关于 ----------------
        item { SectionHeader(title = "关于") }
        item {
            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
                Column {
                    Text(
                        text = "抖音录播",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "版本 ${controller.appVersion.ifEmpty { "—" }} · 后端 ${controller.version.ifEmpty { "未知" }}",
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }
        }
        item { Spacer(Modifier.height(6.dp)) }
    }

    if (adding) {
        ServerEditDialog(
            controller = controller,
            onDismiss = { adding = false },
            onConnected = {
                adding = false
                scope.launch { controller.pingServers(force = true) }
            },
        )
    }

    renaming?.let { p ->
        RenameDialog(
            profile = p,
            onDismiss = { renaming = null },
            onSave = { newName ->
                controller.renameServer(p.id, newName)
                renaming = null
            },
        )
    }

    deleting?.let { p ->
        ConfirmDialog(
            title = "删除服务器",
            message = "确定删除「${p.displayName}」？" + if (p.id == controller.activeServerId) "这是当前连接的服务器，删除后会切换到其他服务器。" else "",
            confirmText = "删除",
            onDismiss = { deleting = null },
            onConfirm = {
                controller.removeServer(p.id)
                deleting = null
                scope.launch { controller.pingServers(force = true) }
            },
        )
    }

    toast?.let { msg ->
        WindowDialog(
            show = true,
            title = "提示",
            summary = null,
            insideMargin = DpSize(22.dp, 16.dp),
            onDismissRequest = { toast = null },
            onDismissFinished = { toast = null },
        ) {
            val dismiss = LocalDismissState.current
            Column {
                Text(text = msg, fontSize = 14.sp, color = colors.onSurface)
                Spacer(Modifier.height(12.dp))
                MiuixButton(
                    onClick = { toast = null; dismiss?.invoke() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(vertical = 11.dp, horizontal = 14.dp),
                ) { Text(text = "知道了", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, trailing: (@Composable () -> Unit)? = null) {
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
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

@Composable
private fun Divider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp)
            .height(1.dp)
            .background(MiuixTheme.colorScheme.surfaceContainerHigh),
    )
}

@Composable
private fun ConfigSwitch(label: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
            Spacer(Modifier.height(2.dp))
            Text(text = desc, fontSize = 11.sp, lineHeight = 15.sp, color = colors.onSurfaceVariantSummary)
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SmallIconAction(icon: Int, label: String, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = label,
            colorFilter = ColorFilter.tint(colors.onSurfaceVariantSummary),
            modifier = Modifier.size(15.dp),
        )
    }
}

@Composable
private fun ServerEditDialog(
    controller: AppController,
    onDismiss: () -> Unit,
    onConnected: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("http://") }
    var key by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    WindowDialog(
        show = true,
        title = "添加服务器",
        summary = null,
        insideMargin = DpSize(22.dp, 16.dp),
        onDismissRequest = { if (!busy) onDismiss() },
        onDismissFinished = { if (!busy) onDismiss() },
    ) {
        val dismiss = LocalDismissState.current
        Column {
            TextField(value = name, onValueChange = { name = it }, label = "名称（可留空）", singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            TextField(value = url, onValueChange = { url = it }, label = "服务器地址", singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            TextField(value = key, onValueChange = { key = it }, label = "访问密钥", singleLine = true, modifier = Modifier.fillMaxWidth())
            if (error != null) {
                Spacer(Modifier.height(8.dp))
                Text(text = error ?: "", fontSize = 12.sp, color = colors.error)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiuixButton(
                    onClick = { onDismiss(); dismiss?.invoke() },
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(color = colors.surfaceContainerHigh, contentColor = colors.onSurfaceContainer),
                    insideMargin = PaddingValues(vertical = 11.dp, horizontal = 12.dp),
                ) { Text(text = "取消", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                MiuixButton(
                    onClick = {
                        if (busy) return@MiuixButton
                        busy = true
                        error = null
                        scope.launch {
                            val err = controller.connect(url, key, name)
                            busy = false
                            if (err == null) {
                                onConnected()
                                dismiss?.invoke()
                            } else {
                                error = err
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(vertical = 11.dp, horizontal = 12.dp),
                ) { Text(text = if (busy) "连接中…" else "连接并保存", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun RenameDialog(
    profile: ServerProfile,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    var name by remember { mutableStateOf(profile.name) }
    WindowDialog(
        show = true,
        title = "重命名",
        summary = null,
        insideMargin = DpSize(22.dp, 16.dp),
        onDismissRequest = onDismiss,
        onDismissFinished = onDismiss,
    ) {
        val dismiss = LocalDismissState.current
        Column {
            TextField(value = name, onValueChange = { name = it }, label = "服务器名称", singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(4.dp))
            Text(text = profile.url.substringAfter("://", profile.url), fontSize = 11.sp, color = colors.onSurfaceVariantSummary)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiuixButton(
                    onClick = { onDismiss(); dismiss?.invoke() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(color = colors.surfaceContainerHigh, contentColor = colors.onSurfaceContainer),
                    insideMargin = PaddingValues(vertical = 11.dp, horizontal = 12.dp),
                ) { Text(text = "取消", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                MiuixButton(
                    onClick = {
                        if (name.isNotBlank()) {
                            onSave(name.trim())
                            dismiss?.invoke()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(vertical = 11.dp, horizontal = 12.dp),
                ) { Text(text = "保存", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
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
            Text(text = message, fontSize = 13.sp, lineHeight = 19.sp, color = colors.onSurface)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiuixButton(
                    onClick = { onDismiss(); dismiss?.invoke() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(color = colors.surfaceContainerHigh, contentColor = colors.onSurfaceContainer),
                    insideMargin = PaddingValues(vertical = 11.dp, horizontal = 12.dp),
                ) { Text(text = "取消", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                MiuixButton(
                    onClick = { onConfirm(); dismiss?.invoke() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        color = colors.error,
                        contentColor = colors.onError,
                    ),
                    insideMargin = PaddingValues(vertical = 11.dp, horizontal = 12.dp),
                ) { Text(text = confirmText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun ThemeOption(
    label: String,
    mode: String,
    controller: AppController,
    modifier: Modifier = Modifier,
) {
    val selected = controller.themeMode == mode
    val colors = MiuixTheme.colorScheme
    MiuixButton(
        onClick = { controller.updateThemeMode(mode) },
        modifier = modifier,
        colors = if (selected) {
            ButtonDefaults.buttonColorsPrimary()
        } else {
            ButtonDefaults.buttonColors(
                color = colors.surfaceContainerHigh,
                contentColor = colors.onSurfaceContainer,
            )
        },
        minHeight = 36.dp,
        insideMargin = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
