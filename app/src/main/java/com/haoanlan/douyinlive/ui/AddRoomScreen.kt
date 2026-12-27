package com.haoanlan.douyinlive.ui

import android.widget.Toast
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.haoanlan.douyinlive.AppController
import com.haoanlan.douyinlive.data.ResolvedChannel
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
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
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var resolved by remember { mutableStateOf<ResolvedChannel?>(null) }

    fun toast(msg: String) {
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    fun add(channel: ResolvedChannel, autoRecord: Boolean, dismiss: (() -> Unit)?) {
        if (adding) return
        adding = true
        scope.launch {
            val ok = controller.addRoom(channel, autoRecord = autoRecord)
            adding = false
            if (ok) {
                onAdded()
                onDismiss()
                dismiss?.invoke()
            } else {
                toast(controller.actionError ?: "添加失败")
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
            // 紧凑输入框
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
                    value = input,
                    onValueChange = { input = it; resolved = null },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 15.sp, color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (input.isEmpty()) {
                                Text(
                                    text = "直播间链接或房间号",
                                    fontSize = 15.sp,
                                    color = colors.onSurfaceVariantSummary,
                                )
                            }
                            inner()
                        }
                    },
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MiuixButton(
                    onClick = {
                        if (busy || input.isBlank()) return@MiuixButton
                        busy = true
                        resolved = null
                        scope.launch {
                            val channel = controller.resolve(input)
                            busy = false
                            if (channel != null) {
                                resolved = channel
                            } else {
                                toast(controller.actionError ?: "解析失败，请检查链接或房间号")
                            }
                        }
                    },
                    enabled = input.isNotBlank() && !busy,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(vertical = 10.dp, horizontal = 14.dp),
                ) {
                    Text(text = if (busy) "解析中…" else "解析", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                MiuixButton(
                    onClick = { onDismiss(); dismiss?.invoke() },
                    enabled = !adding,
                    modifier = Modifier.height(46.dp),
                    colors = ButtonDefaults.buttonColors(
                        color = colors.surfaceContainerHigh,
                        contentColor = colors.onSurfaceContainer,
                    ),
                    insideMargin = PaddingValues(vertical = 10.dp, horizontal = 18.dp),
                ) {
                    Text(text = "取消", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            resolved?.let { channel ->
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.primary.copy(alpha = 0.08f))
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.primary.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        val avatar = channel.avatarUrl
                        if (!avatar.isNullOrEmpty()) {
                            AsyncImage(
                                model = avatar,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Text(
                                text = channel.owner.trim().take(1).ifEmpty { "播" },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.primary,
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = channel.owner.ifBlank { "未知主播" },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "抖音 · 房间号 ${channel.channelId}",
                            fontSize = 11.sp,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                MiuixButton(
                    onClick = { add(channel, true, dismiss) },
                    enabled = !adding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(vertical = 11.dp, horizontal = 14.dp),
                ) {
                    Text(
                        text = if (adding) "添加中…" else "添加（开播自动录制）",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(8.dp))
                MiuixButton(
                    onClick = { add(channel, false, dismiss) },
                    enabled = !adding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    colors = ButtonDefaults.buttonColors(
                        color = colors.surfaceContainerHigh,
                        contentColor = colors.onSurfaceContainer,
                    ),
                    insideMargin = PaddingValues(vertical = 10.dp, horizontal = 14.dp),
                ) {
                    Text(text = "仅添加，手动录制", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
