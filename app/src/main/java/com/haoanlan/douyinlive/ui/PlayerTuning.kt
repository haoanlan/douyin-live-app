package com.haoanlan.douyinlive.ui

import androidx.media3.exoplayer.DefaultLoadControl

/** 远程 HTTP 视频起播更快：调低首播缓冲门槛；卡顿时也能较快回填 */
fun fastLoadControl(): DefaultLoadControl =
    DefaultLoadControl.Builder()
        .setBufferDurationsMs(1500, 8000, 500, 600)
        .build()
