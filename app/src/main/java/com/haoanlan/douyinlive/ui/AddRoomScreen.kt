package com.haoanlan.douyinlive.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haoanlan.douyinlive.AppController
import com.haoanlan.douyinlive.data.ResolvedChannel
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.LocalDismissState
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
fun AddRoomDialog(
    controller: AppController,
    onDismiss: () -> Unit,
    onAdded: () -> Unit = {},
) {
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var resolved by remember { mutableStateOf<ResolvedChannel?>(null) }

    fun add(channel: ResolvedChannel, autoRecord: Boolean, dismiss: (() -> Unit)?) {
        if (adding) return
        adding = true
        error = null
        scope.launch {
            val ok = controller.addRoom(channel, autoRecord = autoRecord)
            adding = false
            if (ok) {
                onAdded()
                onDismiss()
                dismiss?.invoke()
            } else {
                error = controller.actionError ?: "添加失败"
            }
        }
    }

    WindowDialog(
        show = true,
        title = "添加直播间",
        summary = null,
        insideMargin = DpSize(22.dp, 16.dp),
        onDismissRequest = { if (!adding) onDismiss() },
        onDismissFinished = { if (!adding) onDismiss() },
    ) {
        val dismiss = LocalDismissState.current
        Column {
            TextField(
                value = input,
                onValueChange = { input = it; resolved = null; error = null },
                label = "直播间链接或房间号",
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                MiuixButton(
                    onClick = {
                        if (busy || input.isBlank()) return@MiuixButton
                        busy = true
                        error = null
                        resolved = null
                        scope.launch {
                            val channel = controller.resolve(input)
                            busy = false
                            if (channel != null) resolved = channel else error = controller.actionError
                        }
                    },
                    enabled = input.isNotBlank() && !busy,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(vertical = 10.dp, horizontal = 14.dp),
                ) {
                    Text(text = if (busy) "解析中…" else "解析", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                MiuixButton(
                    onClick = { onDismiss(); dismiss?.invoke() },
                    enabled = !adding,
                    modifier = Modifier.height(42.dp),
                    colors = ButtonDefaults.buttonColors(
                        color = colors.surfaceContainerHigh,
                        contentColor = colors.onSurfaceContainer,
                    ),
                    insideMargin = PaddingValues(vertical = 10.dp, horizontal = 16.dp),
                ) {
                    Text(text = "取消", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (error != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = error ?: "",
                    fontSize = 12.sp,
                    color = colors.error,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }

            resolved?.let { channel ->
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceContainerHigh)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = channel.owner.ifBlank { "未知主播" },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "抖音 · 房间号 ${channel.channelId}",
                        fontSize = 11.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
                Spacer(Modifier.height(10.dp))
                MiuixButton(
                    onClick = { add(channel, true, dismiss) },
                    enabled = !adding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(vertical = 11.dp, horizontal = 14.dp),
                ) {
                    Text(text = if (adding) "添加中…" else "添加（开播自动录制）", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp))
                MiuixButton(
                    onClick = { add(channel, false, dismiss) },
                    enabled = !adding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp),
                    colors = ButtonDefaults.buttonColors(
                        color = colors.surfaceContainerHigh,
                        contentColor = colors.onSurfaceContainer,
                    ),
                    insideMargin = PaddingValues(vertical = 10.dp, horizontal = 14.dp),
                ) {
                    Text(text = "仅添加，手动录制", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
