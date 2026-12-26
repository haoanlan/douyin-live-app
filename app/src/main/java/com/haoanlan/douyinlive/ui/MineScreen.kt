package com.haoanlan.douyinlive.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import com.haoanlan.douyinlive.AppController
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun MineContent(
    controller: AppController,
    listState: LazyListState,
    scrollBehavior: ScrollBehavior,
    contentPadding: PaddingValues,
) {
    val colors = MiuixTheme.colorScheme
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { SmallTitle(text = "服务器") }
        item {
            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
                Column {
                    Text(
                        text = controller.server.ifEmpty { "未连接" },
                        style = MiuixTheme.textStyles.title4,
                        color = colors.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "后端版本 ${controller.version.ifEmpty { "未知" }}",
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }
        }
        item { SmallTitle(text = "存储空间") }
        item {
            val disk = controller.diskSpace
            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
                Column {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = disk?.let { String.format(Locale.US, "可用 %.1f GB", it.freeGb) } ?: "读取中…",
                            style = MiuixTheme.textStyles.title4,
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
        item {
            MiuixButton(
                onClick = { controller.logout() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    color = colors.tertiaryContainer,
                    contentColor = colors.onTertiaryContainer,
                ),
                insideMargin = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
            ) {
                Text(text = "退出登录 / 更换服务器", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        item { SmallTitle(text = "外观") }
        item {
            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(14.dp)) {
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

        item { SmallTitle(text = "关于") }
        item {
            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
                Column {
                    Text(
                        text = "抖音录播",
                        style = MiuixTheme.textStyles.title4,
                        color = colors.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "版本 0.1.0",
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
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
