package com.haoanlan.douyinlive.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haoanlan.douyinlive.AppController
import com.haoanlan.douyinlive.data.ResolvedChannel
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AddRoomScreen(controller: AppController, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val backdrop = rememberLayerBackdrop()
    val colors = MiuixTheme.colorScheme
    val backIcon = MiuixIcons.Symbol.ChevronBackward.toImageVector()
    var input by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var resolved by remember { mutableStateOf<ResolvedChannel?>(null) }

    Scaffold(
        containerColor = colors.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            GlassTopAppBar(
                title = "添加直播间",
                expandable = false,
                backdrop = backdrop,
                isContentScrolled = true,
                navigationIcon = {
                    GlassIconButton(onClick = onBack) {
                        Image(
                            imageVector = backIcon,
                            contentDescription = "返回",
                            colorFilter = ColorFilter.tint(colors.onSurface),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                },
            )
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = paddingValues.calculateTopPadding())
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextField(
                    value = input,
                    onValueChange = { input = it; resolved = null; error = null },
                    label = "直播间链接或房间号",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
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
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                ) {
                    Text(text = if (busy) "解析中…" else "解析", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }

                if (error != null) {
                    Text(
                        text = error ?: "",
                        fontSize = 12.sp,
                        color = colors.error,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }

                resolved?.let { channel ->
                    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
                        Column {
                            Text(
                                text = channel.owner,
                                style = MiuixTheme.textStyles.title4,
                                color = colors.onSurface,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "抖音 · 房间号 ${channel.channelId}",
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariantSummary,
                            )
                        }
                    }
                    MiuixButton(
                        onClick = {
                            if (busy) return@MiuixButton
                            busy = true
                            error = null
                            scope.launch {
                                val ok = controller.addRoom(channel, autoRecord = true)
                                busy = false
                                if (ok) onBack() else error = controller.actionError
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        insideMargin = PaddingValues(vertical = 13.dp, horizontal = 16.dp),
                    ) {
                        Text(text = "添加（开播自动录制）", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    MiuixButton(
                        onClick = {
                            if (busy) return@MiuixButton
                            busy = true
                            error = null
                            scope.launch {
                                val ok = controller.addRoom(channel, autoRecord = false)
                                busy = false
                                if (ok) onBack() else error = controller.actionError
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            color = colors.tertiaryContainer,
                            contentColor = colors.onTertiaryContainer,
                        ),
                        insideMargin = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                    ) {
                        Text(text = "仅添加，手动录制", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
