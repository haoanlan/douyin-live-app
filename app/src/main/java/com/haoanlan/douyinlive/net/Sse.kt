package com.haoanlan.douyinlive.net

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/** 极简 SSE 订阅：2s→4s→8s→16s→30s 退避重连。 */
class SseConnection(
    private val url: String,
    private val onEvent: (String) -> Unit,
    private val onConnected: (Boolean) -> Unit = {},
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()
    private var job: Job? = null
    @Volatile private var closed = false

    fun start(scope: CoroutineScope) {
        if (job != null) return
        closed = false
        job = scope.launch(Dispatchers.IO) {
            var attempt = 0
            while (!closed) {
                try {
                    val req = Request.Builder()
                        .url(url)
                        .header("Accept", "text/event-stream")
                        .header("Cache-Control", "no-cache")
                        .build()
                    client.newCall(req).execute().use { res ->
                        if (!res.isSuccessful) throw IllegalStateException("http ${res.code}")
                        onConnected(true)
                        attempt = 0
                        val source = res.body?.source() ?: return@use
                        val data = StringBuilder()
                        while (!closed) {
                            val line = source.readUtf8Line() ?: break
                            when {
                                line.isEmpty() -> {
                                    val payload = data.toString().trim()
                                    data.setLength(0)
                                    if (payload.isNotEmpty()) onEvent(payload)
                                }
                                line.startsWith("data:") -> {
                                    if (data.isNotEmpty()) data.append("\n")
                                    data.append(line.removePrefix("data:").trimStart())
                                }
                            }
                        }
                    }
                } catch (_: Exception) {
                    // fallthrough to reconnect
                }
                onConnected(false)
                if (closed) break
                val waitSec = (1 shl minOf(attempt + 1, 5)).coerceIn(2, 30)
                attempt = minOf(attempt + 1, 5)
                delay(waitSec * 1000L)
            }
        }
    }

    fun close() {
        closed = true
        job?.cancel()
        job = null
    }
}
