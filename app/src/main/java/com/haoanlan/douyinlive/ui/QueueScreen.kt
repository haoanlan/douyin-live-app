package com.haoanlan.douyinlive.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haoanlan.douyinlive.AppController
import com.haoanlan.douyinlive.data.QueueTaskItem
import com.composables.icons.tabler.outline.R as TablerOutline
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.LocalDismissState
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

private val QUEUE_TABS = listOf("全部", "进行中", "暂停中", "错误")

@Composable
fun QueueContent(
    controller: AppController,
    listState: LazyListState,
    contentPadding: PaddingValues,
) {
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var killTarget by remember { mutableStateOf<QueueTaskItem?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        controller.refreshTasks(silent = false)
        while (true) {
            delay(3000)
            controller.refreshTasks(silent = true)
        }
    }

    val all = controller.tasks
    val runningList = all.filter { it.isRunning || it.isPending }
    val pausedList = all.filter { it.isPaused }
    val errorList = all.filter { it.isError }
    val counts = listOf(all.size, runningList.size, pausedList.size, errorList.size)
    val shown = when (tab) {
        1 -> runningList
        2 -> pausedList
        3 -> errorList
        else -> all
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QUEUE_TABS.forEachIndexed { index, label ->
                    QueueTab(
                        label = label,
                        count = counts[index],
                        selected = tab == index,
                        onClick = { tab = index },
                    )
                    if (index != QUEUE_TABS.lastIndex) Spacer(Modifier.width(18.dp))
                }
                Spacer(Modifier.weight(1f))
                if (all.any { it.isCompleted || it.isError }) {
                    MiuixButton(
                        onClick = { confirmClear = true },
                        colors = ButtonDefaults.buttonColors(
                            color = colors.tertiaryContainer,
                            contentColor = colors.onTertiaryContainer,
                        ),
                        minHeight = 32.dp,
                        insideMargin = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(text = "清空记录", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        if (controller.tasksError != null) {
            item {
                Text(
                    text = controller.tasksError ?: "",
                    fontSize = 12.sp,
                    color = colors.error,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
        items(shown, key = { it.taskId }) { task ->
            TaskCard(
                task = task,
                busy = controller.busyTaskId == task.taskId,
                onAction = { action ->
                    if (action == "kill") killTarget = task
                    else scope.launch { controller.taskAction(task, action) }
                },
            )
        }
        if (shown.isEmpty()) {
            item {
                when {
                    !controller.tasksLoaded -> EmptyState(
                        iconRes = TablerOutline.drawable.tabler_ic_list_check_outline,
                        title = "正在加载任务…",
                    )
                    tab == 0 -> EmptyState(
                        iconRes = TablerOutline.drawable.tabler_ic_list_check_outline,
                        title = "队列是空的",
                        subtitle = "有压制、弹幕、上传任务时会出现在这里",
                    )
                    tab == 1 -> EmptyState(
                        iconRes = TablerOutline.drawable.tabler_ic_list_check_outline,
                        title = "没有进行中的任务",
                        subtitle = "当前没有在排队或运行的任务",
                    )
                    tab == 2 -> EmptyState(
                        iconRes = TablerOutline.drawable.tabler_ic_list_check_outline,
                        title = "没有暂停中的任务",
                        subtitle = "暂停的任务会留在这里，随时可以继续",
                    )
                    else -> EmptyState(
                        iconRes = TablerOutline.drawable.tabler_ic_circle_check_outline,
                        title = "没有出错的任务",
                        subtitle = "一切顺利，没有需要重试的任务",
                    )
                }
            }
        }
    }

    WindowDialog(
        show = killTarget != null,
        title = "终止任务",
        summary = "确定终止「${killTarget?.name ?: ""}」吗？已生成的文件不会删除。",
        onDismissRequest = { killTarget = null },
        onDismissFinished = { killTarget = null },
    ) {
        val dismiss = LocalDismissState.current
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MiuixButton(
                onClick = {
                    val target = killTarget
                    killTarget = null
                    dismiss?.invoke()
                    if (target != null) scope.launch { controller.taskAction(target, "kill") }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(color = colors.error, contentColor = colors.onError),
                insideMargin = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
            ) { Text(text = "终止", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
            MiuixButton(
                onClick = { killTarget = null; dismiss?.invoke() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(color = colors.surfaceContainerHigh, contentColor = colors.onSurfaceContainer),
                insideMargin = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
            ) { Text(text = "取消", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
        }
    }

    WindowDialog(
        show = confirmClear,
        title = "清空记录",
        summary = "移除所有已结束（完成 / 失败）的任务记录，不影响已生成的文件，也不会影响进行中的任务。",
        onDismissRequest = { confirmClear = false },
        onDismissFinished = { confirmClear = false },
    ) {
        val dismiss = LocalDismissState.current
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MiuixButton(
                onClick = {
                    confirmClear = false
                    dismiss?.invoke()
                    scope.launch { controller.clearFinishedTasks() }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColorsPrimary(),
                insideMargin = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
            ) { Text(text = "清空", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
            MiuixButton(
                onClick = { confirmClear = false; dismiss?.invoke() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(color = colors.surfaceContainerHigh, contentColor = colors.onSurfaceContainer),
                insideMargin = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
            ) { Text(text = "取消", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
fun ProcessContent(
    controller: AppController,
    listState: LazyListState,
    contentPadding: PaddingValues,
) {
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    var killTarget by remember { mutableStateOf<QueueTaskItem?>(null) }

    LaunchedEffect(Unit) {
        controller.refreshTasks(silent = false)
        while (true) {
            delay(3000)
            controller.refreshTasks(silent = true)
        }
    }

    val shown = controller.tasks.filter { isVideoTask(it.type) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(shown, key = { it.taskId }) { task ->
            TaskCard(
                task = task,
                busy = controller.busyTaskId == task.taskId,
                onAction = { action ->
                    if (action == "kill") killTarget = task
                    else scope.launch { controller.taskAction(task, action) }
                },
            )
        }
        if (shown.isEmpty()) {
            item {
                EmptyState(
                    iconRes = TablerOutline.drawable.tabler_ic_inbox_outline,
                    title = if (!controller.tasksLoaded) "正在加载任务…" else "没有视频处理任务",
                    subtitle = "压制、转码、上传类任务都会出现在这里",
                )
            }
        }
    }

    WindowDialog(
        show = killTarget != null,
        title = "终止任务",
        summary = "确定终止「${killTarget?.name ?: ""}」吗？已生成的文件不会删除。",
        onDismissRequest = { killTarget = null },
        onDismissFinished = { killTarget = null },
    ) {
        val dismiss = LocalDismissState.current
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MiuixButton(
                onClick = {
                    val target = killTarget
                    killTarget = null
                    dismiss?.invoke()
                    if (target != null) scope.launch { controller.taskAction(target, "kill") }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(color = colors.error, contentColor = colors.onError),
                insideMargin = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
            ) { Text(text = "终止", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
            MiuixButton(
                onClick = { killTarget = null; dismiss?.invoke() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(color = colors.surfaceContainerHigh, contentColor = colors.onSurfaceContainer),
                insideMargin = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
            ) { Text(text = "取消", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun QueueTab(label: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = Modifier
            .height(32.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) colors.onSurface else colors.onSurfaceVariantSummary,
            )
            if (count > 0) {
                Spacer(Modifier.width(2.dp))
                Text(
                    text = "$count",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) colors.primary else colors.onSurfaceVariantSummary,
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(18.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(if (selected) colors.primary else Color.Transparent),
        )
    }
}

/** 视频处理 = 压制/转码 + 文件上传，都属于处理类任务 */
private fun isVideoTask(type: String): Boolean =
    type.contains("ffmpeg", true) ||
        type.contains("upload", true) ||
        type.contains("bili", true) ||
        type.contains("video", true) ||
        type.contains("transcode", true) ||
        type.contains("convert", true) ||
        type.contains("handle", true)

private val TASK_PREFIX = Regex("^[^:：]{1,10}[:：]\\s*")

private fun cleanTaskName(name: String): String = name.replace(TASK_PREFIX, "").trim().ifEmpty { name }

private fun statusTextOf(task: QueueTaskItem): String = when {
    task.isCompleted && task.startTimeMs != null -> {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = task.startTimeMs!! + task.durationMs }
        String.format(java.util.Locale.US, "%02d:%02d 完成", cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE))
    }
    else -> task.statusLabel
}

private fun taskTypeLabel(type: String): String = when {
    type.contains("biliUpload", true) -> "上传"
    type.contains("bili", true) -> "B站"
    type.contains("danmu", true) || type.contains("danma", true) -> "弹幕"
    type.contains("ffmpeg", true) -> "压制"
    type.contains("download", true) -> "下载"
    type.contains("file", true) -> "文件"
    type.isEmpty() -> "任务"
    else -> type
}

@Composable
private fun TaskCard(task: QueueTaskItem, busy: Boolean, onAction: (String) -> Unit) {
    val colors = MiuixTheme.colorScheme
    val stateColor = when {
        task.isRunning -> colors.primary
        task.isPaused -> Color(0xFFF59E0B)
        task.isError -> colors.error
        task.isCompleted -> colors.onSurfaceVariantSummary
        else -> colors.onSurfaceVariantSummary
    }
    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(14.dp)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(stateColor.copy(alpha = 0.14f))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = taskTypeLabel(task.type),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = stateColor,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = cleanTaskName(task.name),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (task.isCompleted) colors.onSurfaceVariantSummary else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (task.percentLabel.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = task.percentLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = stateColor,
                    )
                }
                if (task.isCompleted) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF10B981).copy(alpha = 0.16f))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "已完成",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981),
                        )
                    }
                } else if (task.isError) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.error.copy(alpha = 0.16f))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "失败",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.error,
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (task.isError && !task.error.isNullOrEmpty()) task.error ?: "" else statusTextOf(task),
                fontSize = 11.sp,
                color = if (task.isError) colors.error else colors.onSurfaceVariantSummary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!task.isCompleted) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(colors.surfaceContainerHigh),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((task.effectiveProgress / 100.0).toFloat().coerceIn(0f, 1f))
                            .height(4.dp)
                            .background(stateColor),
                    )
                }
            }
            val actions = buildList {
                if (task.canPause) add("pause" to "暂停")
                if (task.canResume) add("resume" to "继续")
                if (task.canKill) add("kill" to "终止")
                if (task.canRestart) add("restart" to "重试")
            }
            if (actions.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((key, label) in actions) {
                        MiuixButton(
                            onClick = { if (!busy) onAction(key) },
                            enabled = !busy,
                            colors = if (key == "kill") {
                                ButtonDefaults.buttonColors(
                                    color = colors.errorContainer,
                                    contentColor = colors.onErrorContainer,
                                )
                            } else {
                                ButtonDefaults.buttonColors(
                                    color = colors.tertiaryContainer,
                                    contentColor = colors.onTertiaryContainer,
                                )
                            },
                            minHeight = 32.dp,
                            insideMargin = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
