package com.haoanlan.douyinlive

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import com.haoanlan.douyinlive.ui.theme.lerpColors
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

@Composable
fun AppRoot() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val controller = remember { AppController(context.applicationContext as android.app.Application) }
    val systemDark = isSystemInDarkTheme()
    val dark = when (controller.themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }
    val view = LocalView.current

    SideEffect {
        if (!view.isInEditMode) {
            (view.context as? Activity)?.window?.let { window ->
                val insets = WindowCompat.getInsetsController(window, view)
                insets.isAppearanceLightStatusBars = !dark
                insets.isAppearanceLightNavigationBars = !dark
            }
        }
    }

    val lightController = remember { ThemeController(colorSchemeMode = ColorSchemeMode.Light, isDark = false) }
    val darkController = remember { ThemeController(colorSchemeMode = ColorSchemeMode.Dark, isDark = true) }
    val lightColors = lightController.currentColors()
    val darkColors = darkController.currentColors()
    val fraction by animateFloatAsState(
        targetValue = if (dark) 1f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "themeFraction",
    )
    val colors = remember(lightColors, darkColors, fraction) {
        lerpColors(lightColors, darkColors, fraction)
    }

    MiuixTheme(colors = colors) {
        var route by rememberSaveable { mutableStateOf("home") }
        var tab by rememberSaveable { mutableStateOf(0) }
        val overlay = when {
            !controller.loggedIn -> "login"
            controller.playerUrl != null -> "player"
            controller.textPreviewTitle != null -> "textpreview"
            else -> null
        }
        BackHandler(enabled = overlay != null || route != "home") {
            when {
                controller.playerUrl != null -> controller.closePlayer()
                controller.textPreviewTitle != null -> controller.closeTextPreview()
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
                    } else if (targetState != "home") {
                        (slideInHorizontally(tween(280)) { it } + fadeIn(tween(160))) togetherWith
                            (slideOutHorizontally(tween(280)) { -it / 4 } + fadeOut(tween(160)))
                    } else {
                        (slideInHorizontally(tween(280)) { -it / 4 } + fadeIn(tween(160))) togetherWith
                            (slideOutHorizontally(tween(280)) { it } + fadeOut(tween(160)))
                    }
                },
                label = "route",
            ) { current ->
                when {
                    current == "login" -> LoginScreen(controller)
                    current == "player" -> PlayerScreen(controller)
                    current == "textpreview" -> TextPreviewScreen(controller)
                    current.startsWith("detail:") -> {
                        val id = current.removePrefix("detail:")
                        RoomDetailScreen(
                            controller,
                            roomId = id,
                            onBack = { route = "home" },
                            onOpenSettings = { rid -> route = "roomsettings:$rid" },
                        )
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
