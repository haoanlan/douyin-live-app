package com.haoanlan.douyinlive.ui

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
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
    onOpenPage: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    var adding by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<ServerProfile?>(null) }
    var deleting by remember { mutableStateOf<ServerProfile?>(null) }
    var switching by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    fun toast(msg: String) {
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }
    // 检测图标：自己用 Animatable 转圈；检测结束时把剩下的小半圈转完再归位，不再瞬间回 0（会闪一下）
    val spinAngle = remember { Animatable(0f) }
    LaunchedEffect(controller.serverChecking) {
        if (controller.serverChecking) {
            while (true) {
                spinAngle.snapTo(0f)
                spinAngle.animateTo(360f, tween(800, easing = LinearEasing))
            }
        } else if (spinAngle.value > 0f) {
            val deg = spinAngle.value
            spinAngle.animateTo(
                targetValue = 360f,
                animationSpec = tween(
                    durationMillis = ((360f - deg) / 360f * 800f).toInt().coerceAtLeast(60),
                    easing = LinearEasing,
                ),
            )
            spinAngle.snapTo(0f)
        }
    }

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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${controller.servers.size} 台",
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariantSummary,
                        modifier = Modifier.padding(end = 10.dp),
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(11.dp))
                            .background(colors.primary.copy(alpha = 0.10f))
                            .clickable(enabled = !controller.serverChecking) {
                                scope.launch {
                                    controller.pingServers(force = true)
                                    toast("服务器状态已更新")
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(TablerOutline.drawable.tabler_ic_refresh_outline),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(
                                if (controller.serverChecking) colors.primary.copy(alpha = 0.45f) else colors.primary
                            ),
                            modifier = Modifier
                                .size(13.dp)
                                .rotate(spinAngle.value),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "检测状态",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.primary,
                        )
                    }
                    }
                },
            )
        }
        item {
            val active = controller.servers.firstOrNull { it.id == controller.activeServerId }
            val others = controller.servers.filter { it.id != controller.activeServerId }
            Column {
                if (active != null) {
                    val status = controller.serverStatus[active.id]
                    val statusText = when {
                        switching == active.id -> "连接中…"
                        status == true -> "在线" + (if (active.version.isNotEmpty()) " · ${active.version}" else "")
                        status == false -> "离线"
                        else -> "检测中…"
                    }
                    val statusColor = when {
                        status == true -> OnlineGreen
                        status == false -> colors.error
                        else -> colors.onSurfaceVariantSummary
                    }
                    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(colors.primary.copy(alpha = 0.16f), colors.primary.copy(alpha = 0.03f))
                                    )
                                )
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(colors.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                status == true -> OnlineGreen
                                                status == false -> colors.error
                                                else -> colors.onSurfaceVariantSummary.copy(alpha = 0.6f)
                                            }
                                        ),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = active.displayName,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "当前",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.primary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(colors.primary.copy(alpha = 0.14f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = statusText,
                                    fontSize = 12.sp,
                                    color = statusColor,
                                    maxLines = 1,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = active.url.substringAfter("://", active.url),
                                    fontSize = 11.sp,
                                    color = colors.onSurfaceVariantSummary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            SmallIconAction(TablerOutline.drawable.tabler_ic_pencil_outline, "重命名") { renaming = active }
                            SmallIconAction(TablerOutline.drawable.tabler_ic_trash_outline, "删除") { deleting = active }
                        }
                    }
                }
                if (others.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "其他服务器 · ${others.size}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceVariantSummary,
                        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        others.forEach { p ->
                            val status = controller.serverStatus[p.id]
                            val interaction = remember { MutableInteractionSource() }
                            val pressed by interaction.collectIsPressedAsState()
                            // 只对“按下进度”做动画，底色直接跟主题色走。
                            // 原来对整条颜色做 animateColorAsState：主题渐变时它在追一个每帧都在变的目标 → 卡片颜色慢半拍还发花
                            val pressFrac by animateFloatAsState(
                                targetValue = if (pressed) 1f else 0f,
                                animationSpec = tween(120),
                                label = "serverRowPress",
                            )
                            val rowBg = androidx.compose.ui.graphics.lerp(
                                colors.surfaceContainer,
                                colors.primary.copy(alpha = 0.08f),
                                pressFrac,
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(rowBg)
                                    .clickable(
                                        enabled = switching == null,
                                        interactionSource = interaction,
                                        indication = null,
                                    ) {
                                        switching = p.id
                                        scope.launch {
                                            val err = controller.switchServer(p.id)
                                            switching = null
                                            if (err != null) toast(err)
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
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
                                                    else -> colors.onSurfaceVariantSummary.copy(alpha = 0.5f)
                                                }
                                            ),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = p.displayName,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = p.url.substringAfter("://", p.url),
                                                fontSize = 11.sp,
                                                color = colors.onSurfaceVariantSummary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = when {
                                                    switching == p.id -> "连接中…"
                                                    status == true -> "在线"
                                                    status == false -> "离线"
                                                    else -> "检测中…"
                                                },
                                                fontSize = 11.sp,
                                                color = when {
                                                    status == true -> OnlineGreen
                                                    status == false -> colors.error
                                                    else -> colors.onSurfaceVariantSummary
                                                },
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    SmallIconAction(TablerOutline.drawable.tabler_ic_pencil_outline, "重命名") { renaming = p }
                                    SmallIconAction(TablerOutline.drawable.tabler_ic_trash_outline, "删除") { deleting = p }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { adding = true }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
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
            val diskFrac by animateFloatAsState(
                targetValue = (disk?.usedFraction ?: 0.0).toFloat().coerceIn(0f, 1f),
                animationSpec = tween(700),
                label = "mineDiskFrac",
            )
            val pulse = rememberInfiniteTransition(label = "mineDiskLoad")
            val loadingAlpha by pulse.animateFloat(
                initialValue = 0.35f,
                targetValue = 0.8f,
                animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                label = "mineDiskPulse",
            )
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
                            .background(
                                if (disk == null) colors.surfaceContainerHigh.copy(alpha = loadingAlpha)
                                else colors.surfaceContainerHigh
                            ),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(diskFrac)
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

        // ---------------- 录播工具 ----------------
        item { SectionHeader(title = "录播工具") }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MineToolTile(
                    title = "录制设置",
                    desc = "录制器、画质、格式等",
                    iconRes = TablerOutline.drawable.tabler_ic_settings_outline,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenPage("recorder-settings") },
                )
                MineToolTile(
                    title = "日志",
                    desc = "查看服务端运行日志",
                    iconRes = TablerOutline.drawable.tabler_ic_list_check_outline,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenPage("logs") },
                )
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
                        text = "录播tools",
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
private fun MineToolTile(
    title: String,
    desc: String,
    iconRes: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceContainerHigh)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 13.dp),
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = null,
            colorFilter = ColorFilter.tint(colors.primary),
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
        Spacer(Modifier.height(2.dp))
        Text(text = desc, fontSize = 11.sp, color = colors.onSurfaceVariantSummary, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surfaceContainerHigh)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                BasicTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 15.sp, color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (name.isEmpty()) {
                                Text(
                                    text = "服务器名称",
                                    fontSize = 15.sp,
                                    color = colors.onSurfaceVariantSummary,
                                )
                            }
                            inner()
                        }
                    },
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = profile.url.substringAfter("://", profile.url),
                fontSize = 11.sp,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiuixButton(
                    onClick = { onDismiss(); dismiss?.invoke() },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    colors = ButtonDefaults.buttonColors(color = colors.surfaceContainerHigh, contentColor = colors.onSurfaceContainer),
                    insideMargin = PaddingValues(vertical = 12.dp, horizontal = 12.dp),
                ) { Text(text = "取消", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
                MiuixButton(
                    onClick = {
                        if (name.isNotBlank()) {
                            onSave(name.trim())
                            dismiss?.invoke()
                        }
                    },
                    enabled = name.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(vertical = 12.dp, horizontal = 12.dp),
                ) { Text(text = "保存", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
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
