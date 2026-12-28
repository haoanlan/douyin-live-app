package com.haoanlan.douyinlive

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.haoanlan.douyinlive.ui.HomeScreen
import com.haoanlan.douyinlive.ui.LoginScreen
import com.haoanlan.douyinlive.ui.LogsScreen
import com.haoanlan.douyinlive.ui.RecorderSettingsScreen
import com.haoanlan.douyinlive.ui.PlayerScreen
import com.haoanlan.douyinlive.ui.RoomDetailScreen
import com.haoanlan.douyinlive.ui.RoomSettingsScreen
import com.haoanlan.douyinlive.ui.ToolScreen
import com.haoanlan.douyinlive.ui.TextPreviewScreen
import com.haoanlan.douyinlive.ui.theme.LocalTargetColors
import com.haoanlan.douyinlive.ui.theme.lerpColors
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

@Composable
fun AppRoot() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val controller = remember { AppController.get(context.applicationContext as android.app.Application) }
    val systemDark = isSystemInDarkTheme()
    val dark = when (controller.themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }
    val view = LocalView.current

    val lightController = remember { ThemeController(colorSchemeMode = ColorSchemeMode.Light, isDark = false) }
    val darkController = remember { ThemeController(colorSchemeMode = ColorSchemeMode.Dark, isDark = true) }
    val lightColors = lightController.currentColors()
    val darkColors = darkController.currentColors()
    val fraction by animateFloatAsState(
        targetValue = if (dark) 1f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "themeFraction",
    )

    SideEffect {
        if (!view.isInEditMode) {
            (view.context as? Activity)?.window?.let { window ->
                val insets = WindowCompat.getInsetsController(window, view)
                // 系统栏图标跟着渐变走（过半才切），避免背景还在动画、图标先跳
                insets.isAppearanceLightStatusBars = fraction < 0.5f
                insets.isAppearanceLightNavigationBars = fraction < 0.5f
            }
        }
    }
    val colors = remember(lightColors, darkColors, fraction) {
        lerpColors(lightColors, darkColors, fraction)
    }

    val stateHolder = rememberSaveableStateHolder()
    androidx.compose.runtime.CompositionLocalProvider(
        LocalTargetColors provides if (dark) darkColors else lightColors,
    ) {
    MiuixTheme(colors = colors) {
        var route by rememberSaveable { mutableStateOf("home") }
        var tab by rememberSaveable { mutableStateOf(0) }
        // 直播间设置叠在详情页之上（不换 route），详情页保持存活：视频不黑屏、往期列表和弹幕不重来
        var settingsId by rememberSaveable { mutableStateOf<String?>(null) }
        val overlay = when {
            !controller.loggedIn -> "login"
            controller.playerUrl != null -> "player"
            controller.textPreviewTitle != null -> "textpreview"
            else -> null
        }
        BackHandler(enabled = (overlay != null && overlay != "login") || settingsId != null || route != "home") {
            when {
                controller.playerUrl != null -> controller.closePlayer()
                controller.textPreviewTitle != null -> controller.closeTextPreview()
                settingsId != null -> settingsId = null
                route != "home" -> route = "home"
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.surface),
        ) {
            AnimatedContent(
                targetState = overlay ?: route,
                transitionSpec = {
                    if (targetState == "login" || initialState == "login") {
                        fadeIn(tween(200)) togetherWith fadeOut(tween(160))
                    } else if (navDepth(targetState) > navDepth(initialState) ||
                        (targetState == "player" || targetState == "textpreview")
                    ) {
                        // 进二级页 / 打开覆盖层（详情→播放器、详情→文本预览是同深度）：新页从右进，旧页往左退
                        (slideInHorizontally(tween(280)) { it } + fadeIn(tween(160))) togetherWith
                            (slideOutHorizontally(tween(280)) { -it / 4 } + fadeOut(tween(280)))
                    } else {
                        // 返回/关闭：新页从屏外完整滑入，旧页往右退
                        (slideInHorizontally(tween(280)) { -it } + fadeIn(tween(160))) togetherWith
                            (slideOutHorizontally(tween(280)) { it / 4 } + fadeOut(tween(280)))
                    }
                },
                label = "route",
            ) { current ->
                // 按 route 保存可保存状态：进详情/预览再回来，首页的滚动位置、搜索词、各页滚动位置都还在
                stateHolder.SaveableStateProvider(current) {
                when {
                    current == "login" -> LoginScreen(controller)
                    current == "player" -> PlayerScreen(controller)
                    current == "textpreview" -> TextPreviewScreen(controller)
                    current.startsWith("detail:") -> {
                        val id = current.removePrefix("detail:")
                        val settingsOpen = settingsId == id
                        // 与 route 切换一致：进设置时详情退到 -1/4；关闭时详情要从屏外整屏滑入，不能从 -1/4 起步（会盖住设置页=闪一下）
                        val shift = remember { Animatable(0f) }
                        LaunchedEffect(settingsOpen) {
                            if (settingsOpen) {
                                shift.animateTo(-0.25f, tween(280, easing = FastOutSlowInEasing))
                            } else if (shift.value != 0f) {
                                shift.snapTo(-1f)
                                shift.animateTo(0f, tween(280, easing = FastOutSlowInEasing))
                            }
                        }
                        Box(Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { translationX = shift.value * size.width },
                            ) {
                                RoomDetailScreen(
                                    controller,
                                    roomId = id,
                                    obscured = settingsOpen,
                                    onBack = { route = "home" },
                                    onOpenSettings = { rid -> settingsId = rid },
                                )
                            }
                            AnimatedVisibility(
                                visible = settingsOpen,
                                enter = slideInHorizontally(tween(280)) { it } + fadeIn(tween(160)),
                                exit = slideOutHorizontally(tween(280)) { it / 4 } + fadeOut(tween(160)),
                            ) {
                                RoomSettingsScreen(
                                    controller,
                                    roomId = id,
                                    onBack = { settingsId = null },
                                    onDeleted = {
                                        settingsId = null
                                        route = "home"
                                    },
                                )
                            }
                        }
                    }
                    current.startsWith("tool:") -> {
                        val key = current.removePrefix("tool:")
                        ToolScreen(controller, tool = key, onBack = { route = "home" })
                    }
                    current.startsWith("roomsettings:") -> {
                        val id = current.removePrefix("roomsettings:")
                        RoomSettingsScreen(
                            controller,
                            roomId = id,
                            onBack = { route = "detail:$id" },
                            onDeleted = { route = "home" },
                        )
                    }
                    current == "recorder-settings" -> {
                        RecorderSettingsScreen(controller, onBack = { route = "home" })
                    }
                    current == "logs" -> {
                        LogsScreen(controller, onBack = { route = "home" })
                    }
                    else -> HomeScreen(
                        controller = controller,
                        initialTab = tab,
                        onTabSelected = { tab = it },
                        onOpenRoom = { id -> route = "detail:$id" },
                        onOpenTool = { key -> route = "tool:$key" },
                        onOpenPage = { page -> route = page },
                    )
                }
                }
            }
        }
    }
    }
}


/** 二级页面层级：0 首页/登录，1 一级子页（详情/工具/播放），2 二级子页（直播间设置） */
private fun navDepth(state: String): Int = when {
    state == "home" || state == "login" -> 0
    state.startsWith("roomsettings:") -> 2
    state.startsWith("detail:") -> 1
    state.startsWith("tool:") -> 1
    state == "player" || state == "textpreview" || state == "recorder-settings" || state == "logs" -> 1
    else -> 1
}
