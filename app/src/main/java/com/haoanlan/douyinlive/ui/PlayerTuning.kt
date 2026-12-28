package com.haoanlan.douyinlive.ui

import android.content.Context
import android.view.LayoutInflater
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.ui.PlayerView
import com.haoanlan.douyinlive.R

/** 远程 HTTP 视频起播更快：调低首播缓冲门槛；卡顿时也能较快回填 */
fun fastLoadControl(): DefaultLoadControl =
    DefaultLoadControl.Builder()
        .setBufferDurationsMs(1500, 8000, 500, 600)
        .build()

/**
 * 用 TextureView 渲染的 PlayerView（surface_type=texture_view）。
 * SurfaceView 是独立窗口表面，不受页面转场 alpha/clip 影响，会在转场时盖在上层页面之上。
 */
fun createTexturePlayerView(ctx: Context): PlayerView =
    LayoutInflater.from(ctx).inflate(R.layout.view_player_texture, null) as PlayerView
