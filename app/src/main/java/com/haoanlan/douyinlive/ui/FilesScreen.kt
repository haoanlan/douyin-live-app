package com.haoanlan.douyinlive.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import com.haoanlan.douyinlive.AppController
import com.haoanlan.douyinlive.FilesView
import com.haoanlan.douyinlive.data.ServerFile
import com.haoanlan.douyinlive.data.formatBytes
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.theme.LocalDismissState
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.window.WindowDialog
import java.util.Locale

@Composable
fun FilesContent(
    controller: AppController,
    listState: LazyListState,
    contentPadding: PaddingValues,
) {
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    fun toast(msg: String) {
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
    }
    var pendingDelete by remember { mutableStateOf<List<ServerFile>?>(null) }
    var downloadingPath by remember { mutableStateOf<String?>(null) }
    var refreshing by remember { mutableStateOf(false) }

    LaunchedEffect(controller.activeServerId) {
        if (controller.fileListing == null) controller.loadFiles(null)
    }
    var scrollRestored by remember { mutableStateOf(false) }
    LaunchedEffect(controller.fileListing) {
        if (!scrollRestored && controller.fileListing != null) {
            scrollRestored = true
            val idx = controller.filesScrollIndex
            val off = controller.filesScrollOffset
            if (idx > 0 || off > 0) listState.scrollToItem(idx, off)
        }
    }
    LaunchedEffect(listState, scrollRestored) {
        if (!scrollRestored) return@LaunchedEffect
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (i, o) ->
                controller.filesScrollIndex = i
                controller.filesScrollOffset = o
            }
    }

    val query = controller.filesQuery.trim()
    val view = controller.filesView
    val loading = view is FilesView.Loading
    // 只有一份列表：切目录时对整块做一次淡入（不保留旧内容叠影）
    val listAlpha = remember { Animatable(1f) }
    var firstPath by remember { mutableStateOf(true) }
    LaunchedEffect(view.path) {
        if (firstPath) {
            firstPath = false
        } else {
            listAlpha.snapTo(0f)
            listAlpha.animateTo(1f, tween(220))
        }
    }

    val ptrState = rememberPullToRefreshState()
    val topInset = contentPadding.calculateTopPadding()
    Box(modifier = Modifier.fillMaxSize()) {
    PullToRefresh(
        isRefreshing = refreshing,
        onRefresh = {
            scope.launch {
                refreshing = true
                controller.refreshFiles()
                refreshing = false
            }
        },
        pullToRefreshState = ptrState,
        refreshTexts = listOf("下拉刷新", "松开刷新", "正在刷新", "刷新完成"),
        color = colors.primary,
        contentPadding = PaddingValues(top = topInset),
        modifier = Modifier.fillMaxSize(),
    ) {
        val curListing = (view as? FilesView.Ready)?.listing
        val curFiles = (curListing?.files ?: emptyList()).filter { f ->
            query.isEmpty() || f.name.contains(query, ignoreCase = true)
        }.sortedWith(compareBy<ServerFile> { !it.isDirectory }.thenByDescending { it.mtimeMs })
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = listAlpha.value },
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            val shownPath = when (view) {
                is FilesView.Ready -> view.listing.displayPath ?: "录制目录"
                is FilesView.Loading -> controller.filesDisplayPath(view.path)
                is FilesView.Failed -> controller.filesDisplayPath(view.path)
            }
            Text(
                text = shownPath + if (view is FilesView.Loading) "　·　读取中…" else "",
                fontSize = 12.sp,
                color = colors.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        if (loading) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(18.dp)) {
                    Text(
                        text = "读取中…",
                        fontSize = 14.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }
        } else if (view is FilesView.Failed) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(18.dp)) {
                    Text(
                        text = "加载失败，下拉刷新重试",
                        fontSize = 14.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }
        } else {
        if (curListing?.deleteEnabled == false) {
            item {
                Text(
                    text = "服务器未开启文件删除（服务端未配置 BILILIVE_TOOLS_DELETE_DIRS）",
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (curListing?.parentPath != null) {
                    MiuixButton(
                        onClick = { scope.launch { listState.scrollToItem(0); controller.loadFiles(curListing.parentPath) } },
                        colors = ButtonDefaults.buttonColors(color = colors.tertiaryContainer, contentColor = colors.onTertiaryContainer),
                        minHeight = 34.dp,
                        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) { Text(text = "上一级", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                }
                MiuixButton(
                    onClick = {
                        controller.filesSelectMode = !controller.filesSelectMode
                        if (!controller.filesSelectMode) controller.selectedPaths = emptySet()
                    },
                    colors = if (controller.filesSelectMode) {
                        ButtonDefaults.buttonColorsPrimary()
                    } else {
                        ButtonDefaults.buttonColors(color = colors.surfaceContainerHigh, contentColor = colors.onSurfaceContainer)
                    },
                    minHeight = 34.dp,
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) { Text(text = if (controller.filesSelectMode) "完成" else "多选", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
        item {
            Column {
                TextField(
                    value = controller.filesQuery,
                    onValueChange = { controller.filesQuery = it },
                    label = "搜索当前目录",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                AnimatedVisibility(
                    visible = controller.filesSelectMode && curFiles.isNotEmpty(),
                    enter = fadeIn(tween(160)),
                    exit = fadeOut(tween(120)),
                ) {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        val selectable = curFiles.filter { !it.isDirectory }
                        val allSelected = selectable.isNotEmpty() && selectable.all { it.path in controller.selectedPaths }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiuixButton(
                                onClick = {
                                    controller.selectedPaths = if (allSelected) emptySet() else selectable.map { it.path }.toSet()
                                },
                                colors = ButtonDefaults.buttonColors(color = colors.surfaceContainerHigh, contentColor = colors.onSurfaceContainer),
                                minHeight = 32.dp,
                                insideMargin = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            ) { Text(text = if (allSelected) "取消全选" else "全选", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                            if (controller.selectedPaths.isNotEmpty()) {
                                MiuixButton(
                                    onClick = {
                                        val sel = selectable.filter { it.path in controller.selectedPaths }
                                        scope.launch {
                                            var firstErr: String? = null
                                            for (f in sel) {
                                                val err = controller.downloadFile(f)
                                                if (err != null) { firstErr = err; break }
                                            }
                                            toast(firstErr ?: "已加入下载")
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColorsPrimary(),
                                    minHeight = 32.dp,
                                    insideMargin = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                ) { Text(text = "下载所选 (${controller.selectedPaths.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                                MiuixButton(
                                    onClick = {
                                        val deletable = selectable.filter { it.path in controller.selectedPaths && it.canDelete }
                                        if (deletable.isEmpty()) {
                                            if (curListing?.deleteEnabled == false) toast("服务器未开启删除（BILILIVE_TOOLS_DELETE_DIRS）")
                                            else toast("所选文件不允许删除")
                                        } else {
                                            pendingDelete = deletable
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        color = colors.error.copy(alpha = 0.14f),
                                        contentColor = colors.error,
                                    ),
                                    minHeight = 32.dp,
                                    insideMargin = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                ) { Text(text = "删除所选", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                            }
                        }
                    }
                }
            }
        }
        if (controller.filesError != null) {
            item {
                Text(
                    text = controller.filesError ?: "",
                    fontSize = 12.sp,
                    color = colors.error,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
        items(curFiles, key = { it.path }) { file ->
            val selected = file.path in controller.selectedPaths
            FileRow(
                file = file,
                selecting = controller.filesSelectMode,
                selected = selected,
                downloading = downloadingPath == file.path,
                onClick = {
                    if (controller.filesSelectMode) {
                        if (!file.isDirectory) {
                            controller.selectedPaths = if (selected) controller.selectedPaths - file.path else controller.selectedPaths + file.path
                        }
                    } else if (file.isDirectory) {
                        scope.launch { listState.scrollToItem(0); controller.loadFiles(file.path) }
                    } else {
                        scope.launch { controller.openFile(file) }
                    }
                },
                onDownload = {
                    if (downloadingPath == null) {
                        downloadingPath = file.path
                        scope.launch {
                            val err = controller.downloadFile(file)
                            downloadingPath = null
                            toast(err ?: "已加入下载")
                        }
                    }
                },
                onDelete = {
                    if (file.canDelete) pendingDelete = listOf(file)
                    else toast("此文件不允许删除")
                },
            )
        }
        if (curFiles.isEmpty() && curListing != null) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(18.dp)) {
                    Text(
                        text = if (query.isNotEmpty()) "没有匹配的文件" else "这个目录是空的",
                        fontSize = 14.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }
        }
        }
    }
    }
    }

    val toDelete = pendingDelete
    WindowDialog(
        show = toDelete != null,
        title = "删除文件",
        summary = if ((toDelete?.size ?: 0) > 1) "确定删除选中的 ${toDelete?.size ?: 0} 个文件吗？删除后不可恢复。"
        else "确定删除「${toDelete?.firstOrNull()?.name ?: ""}」吗？删除后不可恢复。",
        onDismissRequest = { pendingDelete = null },
        onDismissFinished = { pendingDelete = null },
    ) {
        val dismiss = LocalDismissState.current
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MiuixButton(
                onClick = {
                    val filesToDelete = pendingDelete
                    pendingDelete = null
                    dismiss?.invoke()
                    if (filesToDelete != null) {
                        scope.launch {
                            val err = controller.deleteFiles(filesToDelete)
                            toast(err ?: "已删除")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(color = colors.error, contentColor = colors.onError),
                insideMargin = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
            ) { Text(text = "删除", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
            MiuixButton(
                onClick = { pendingDelete = null; dismiss?.invoke() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(color = colors.surfaceContainerHigh, contentColor = colors.onSurfaceContainer),
                insideMargin = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
            ) { Text(text = "取消", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun FileRow(
    file: ServerFile,
    selecting: Boolean,
    selected: Boolean,
    downloading: Boolean,
    onClick: () -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        pressFeedbackType = PressFeedbackType.Sink,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selecting) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (selected) colors.primary else colors.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Text(text = "✓", fontSize = 12.sp, color = colors.onPrimary, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.size(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = fileMeta(file),
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!selecting && !file.isDirectory) {
                Spacer(Modifier.size(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiuixButton(
                        onClick = onDownload,
                        enabled = !downloading,
                        colors = ButtonDefaults.buttonColors(color = colors.tertiaryContainer, contentColor = colors.onTertiaryContainer),
                        minHeight = 30.dp,
                        insideMargin = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) { Text(text = if (downloading) "…" else "下载", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                    if (file.canDelete) {
                        MiuixButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.buttonColors(color = colors.errorContainer, contentColor = colors.onErrorContainer),
                            minHeight = 30.dp,
                            insideMargin = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) { Text(text = "删除", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
    }
}

private fun fileMeta(file: ServerFile): String {
    val parts = mutableListOf<String>()
    if (file.isDirectory) {
        parts.add("文件夹")
    } else {
        file.size?.let { parts.add(formatBytes(it)) }
        val dot = file.name.lastIndexOf('.')
        if (dot > 0 && dot < file.name.length - 1) {
            parts.add(file.name.substring(dot + 1).uppercase(Locale.US))
        }
    }
    if (file.mtimeMs > 0) {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = file.mtimeMs }
        parts.add(
            String.format(
                Locale.US, "%02d-%02d %02d:%02d",
                cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH),
                cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE),
            )
        )
    }
    return parts.joinToString(" · ")
}
