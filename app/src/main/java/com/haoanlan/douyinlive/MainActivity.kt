package com.haoanlan.douyinlive

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashLogger()
        inPip.value = false
        // 启动窗底色跟着保存的主题走（清单里的 windowBackground 现在按系统深浅给，这里是应用内强制了另一种主题时兜底）
        val mode = getSharedPreferences("douyinlive", MODE_PRIVATE).getString("theme_mode", "system") ?: "system"
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val dark = when (mode) {
            "dark" -> true
            "light" -> false
            else -> night
        }
        window.setBackgroundDrawable(
            android.graphics.drawable.ColorDrawable(if (dark) 0xFF0B0E13.toInt() else 0xFFF7F8FA.toInt())
        )
        enableEdgeToEdge()
        setContent {
            AppRoot()
        }
    }

    /** 未捕获异常写到应用外部目录 crash.log，方便定位闪退 */
    private fun installCrashLogger() {
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val dir = getExternalFilesDir(null) ?: filesDir
                val sw = java.io.StringWriter()
                throwable.printStackTrace(java.io.PrintWriter(sw))
                val ts = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
                    .format(java.util.Date())
                java.io.File(dir, "crash.log").appendText("\n===== $ts =====\n$sw\n")
            } catch (_: Throwable) {
            }
            prev?.uncaughtException(thread, throwable)
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPip.value = isInPictureInPictureMode
    }

    companion object {
        /** 画中画模式：只显示视频画面，不显示整页 UI */
        val inPip = mutableStateOf(false)
    }
}
