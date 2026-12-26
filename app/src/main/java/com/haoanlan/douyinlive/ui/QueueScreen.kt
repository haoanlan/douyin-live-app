package com.haoanlan.douyinlive.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haoanlan.douyinlive.AppController
import com.haoanlan.douyinlive.data.QueueTaskItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.LocalDismissState
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
fun QueueContent(
    controller: AppController,
    listState: LazyListState,
    scrollBehavior: ScrollBehavior,
    contentPadding: PaddingValues,
) {
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    var killTarget by remember { mutableStateOf<QueueTaskItem?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        controller.refreshTasks(silent = false)
        while (true) {
            delay(3000)
            controller.refreshTasks(silent = true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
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
        if (controller.tasks.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "共 ${controller.tasks.size} 个任务",
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariantSummary,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                    )
                    if (controller.tasks.any { it.isCompleted || it.isError }) {
                        MiuixButton(
                            onClick = { confirmClear = true },
                            colors = ButtonDefaults.buttonColors(
                                color = colors.tertiaryContainer,
                                contentColor = colors.onTertiaryContainer,
                            ),
                            minHeight = 32.dp,
                            insideMargin = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(text = "清空已完成", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        items(controller.tasks, key = { it.taskId }) { task ->
            TaskCard(
                task = task,
                busy = controller.busyTaskId == task.taskId,
                onAction = { action ->
                    if (action == "kill") killTarget = task
                    else scope.launch { controller.taskAction(task, action) }
                },
            )
        }
        if (controller.tasks.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(18.dp)) {
                    Text(
                        text = if (controller.tasksLoaded) "队列是空的" else "正在加载…",
                        fontSize = 14.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }
        }
    }

    WindowDialog(
        show = killTarget != null,
        title = "中止任务",
        summary = "确定中止「${killTarget?.name ?: ""}」吗？",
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
            ) { Text(text = "中止", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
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
        title = "清空已完成",
        summary = "移除所有已完成和失败的任务记录，不影响已完成文件。",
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
private fun TaskCard(task: QueueTaskItem, busy: Boolean, onAction: (String) -> Unit) {
    val colors = MiuixTheme.colorScheme
    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(14.dp)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = task.name,
                    style = MiuixTheme.textStyles.title4,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (task.percentLabel.isNotEmpty()) {
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = task.percentLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (task.isError) colors.error else colors.primary,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = task.statusLabel,
                fontSize = 12.sp,
                color = if (task.isError) colors.error else colors.onSurfaceVariantSummary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (task.isActive && !task.isError && !task.isCompleted) {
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
                            .background(if (task.isPaused) colors.onSurfaceVariantSummary else colors.primary),
                    )
                }
            }
            val actions = buildList {
                if (task.canPause) add("pause" to "暂停")
                if (task.canResume) add("resume" to "继续")
                if (task.canKill) add("kill" to "中止")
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
                                ButtonDefaults.buttonColors(color = colors.errorContainer, contentColor = colors.onErrorContainer)
                            } else {
                                ButtonDefaults.buttonColors(color = colors.tertiaryContainer, contentColor = colors.onTertiaryContainer)
                            },
                            minHeight = 32.dp,
                            insideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
