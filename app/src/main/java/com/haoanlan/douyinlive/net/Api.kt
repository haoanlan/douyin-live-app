package com.haoanlan.douyinlive.net

import com.haoanlan.douyinlive.data.RecordHistoryEntry
import com.haoanlan.douyinlive.data.RecorderItem
import com.haoanlan.douyinlive.data.ResolvedChannel
import com.haoanlan.douyinlive.data.parseHistory
import com.haoanlan.douyinlive.data.parseRecorder
import com.haoanlan.douyinlive.data.parseResolvedChannel
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.util.concurrent.TimeUnit

class ApiException(message: String) : Exception(message)

object Api {
    @Volatile var baseUrl: String = ""
    @Volatile var passkey: String = ""

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = InsecureTls.builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    /** 文本预览用：newBuilder 复用同一个连接池/调度器，只把读超时放宽（以前每次预览都新建一个 client） */
    fun textPreviewClient(): OkHttpClient =
        client.newBuilder().readTimeout(20, TimeUnit.SECONDS).build()

    fun request(
        method: String,
        path: String,
        query: Map<String, String> = emptyMap(),
        body: JSONObject? = null,
        timeoutSeconds: Long = 25,
        baseOverride: String? = null,
        keyOverride: String? = null,
        connectTimeoutSeconds: Long? = null,
    ): Any? {
        val base = (baseOverride ?: baseUrl).trim().trimEnd('/')
        if (base.isEmpty()) throw ApiException("未配置服务器地址")
        val urlBuilder = (base + path).toHttpUrlOrNull()?.newBuilder() ?: throw ApiException("服务器地址无效")
        query.forEach { (k, v) -> urlBuilder.addQueryParameter(k, v) }
        val builder = Request.Builder()
            .url(urlBuilder.build())
            .header("Accept", "application/json, text/plain, */*")
        val key = keyOverride ?: passkey
        if (key.isNotEmpty()) builder.header("Authorization", key)
        if (method == "GET") {
            builder.get()
        } else {
            val payload = body?.toString() ?: ""
            builder.method(method, payload.toRequestBody(jsonType))
        }
        val callClient = if (timeoutSeconds == 25L && connectTimeoutSeconds == null) client else client.newBuilder()
            .readTimeout(timeoutSeconds, TimeUnit.SECONDS)
            .apply {
                if (connectTimeoutSeconds != null) {
                    connectTimeout(connectTimeoutSeconds, TimeUnit.SECONDS)
                }
            }
            .build()
        val res = try {
            callClient.newCall(builder.build()).execute()
        } catch (e: java.io.IOException) {
            throw ApiException(netErrorMessage(e))
        }
        res.use {
            val text = it.body?.string().orEmpty()
            if (it.code == 401) throw ApiException("密钥不正确或已失效")
            if (!it.isSuccessful) {
                throw ApiException(httpErrorMessage(it.code, text))
            }
            if (text.isBlank()) return null
            return try {
                JSONTokener(text).nextValue()
            } catch (e: Exception) {
                text
            }
        }
    }

    private fun netErrorMessage(e: java.io.IOException): String {
        val m = e.message.orEmpty()
        return when {
            m.contains("Unable to resolve host") || m.contains("UnknownHost") -> "找不到服务器地址，请检查地址是否填写正确"
            m.contains("timeout", ignoreCase = true) || e is java.net.SocketTimeoutException ->
                if (m.contains("failed to connect", ignoreCase = true) || m.contains("connect timed out", ignoreCase = true)) {
                    "连接服务器超时，请检查网络或服务器是否在线"
                } else {
                    "服务器响应超时（已连上但太久没返回），稍后再试"
                }
            m.contains("refused", ignoreCase = true) -> "服务器拒绝连接，请确认服务已启动"
            else -> "连不上服务器，请检查网络或服务器地址"
        }
    }

    private fun httpErrorMessage(code: Int, text: String): String {
        val t = text.trim()
        val m = Regex("^Request failed with status code (\\d+)$").find(t)
        if (m != null) {
            val c = m.groupValues[1].toIntOrNull() ?: code
            return when {
                c == 404 -> "接口不存在（404），可能后端版本不匹配"
                c == 400 -> "请求参数不对（400）"
                c >= 500 -> "服务器出错了（$c）"
                else -> "请求失败（$c）"
            }
        }
        return when {
            code == 403 -> "服务器拒绝访问（403）"
            t.isNotBlank() && t.length < 120 -> t
            code == 404 -> "接口不存在（404）"
            code >= 500 -> "服务器出错了（$code）"
            else -> "请求失败（$code）"
        }
    }

    fun unwrap(raw: Any?): Any? {
        if (raw is JSONObject && raw.has("payload")) {
            if (!raw.isNull("payload")) return raw.opt("payload")
            return null
        }
        return raw
    }

    fun pingVersion(): String = request("GET", "/common/version")?.toString()?.trim().orEmpty()

    fun pingVersionAt(base: String, key: String): String =
        request(
            "GET", "/common/version",
            timeoutSeconds = 4,
            baseOverride = base,
            keyOverride = key,
            connectTimeoutSeconds = 4,
        )?.toString()?.trim().orEmpty()

    fun getConfig(): JSONObject {
        val raw = request("GET", "/config")
        // 非 JSON（登录页/反代错误页/截断响应）时不能当空配置返回，否则保存会把整份配置清空
        return raw as? JSONObject ?: throw ApiException("服务器返回的配置格式不正确")
    }

    fun putConfig(config: JSONObject) {
        request("POST", "/config", body = config)
    }

    fun listRooms(fetchLiveInfo: Boolean = false): List<RecorderItem> {
        val items = LinkedHashMap<String, RecorderItem>()
        // 翻页期间固定服务器与密钥：中途切服不会把两台服务器的房间混成一份
        val pinnedBase = baseUrl
        val pinnedKey = passkey
        var page = 1
        while (page <= 50) {
            val raw = request(
                "GET", "/recorder/list", mapOf("page" to page.toString(), "pageSize" to "100"),
                baseOverride = pinnedBase, keyOverride = pinnedKey,
            )
            val payload = unwrap(raw)
            val rows: JSONArray
            var total = -1
            if (payload is JSONObject) {
                rows = payload.optJSONArray("data") ?: break
                total = payload.optJSONObject("pagination")?.optInt("total", -1) ?: -1
            } else if (payload is JSONArray) {
                rows = payload
            } else {
                throw ApiException("房间列表格式异常")
            }
            val before = items.size
            for (i in 0 until rows.length()) {
                val o = rows.optJSONObject(i) ?: continue
                val item = parseRecorder(o)
                if (item.id.isNotEmpty() && !items.containsKey(item.id)) items[item.id] = item
            }
            if (total >= 0 && items.size >= total) break
            if (items.size == before) break
            if (total < 0 && rows.length() < 100) break
            page++
        }
        val base = items.values.toList()
        if (!fetchLiveInfo || base.isEmpty()) return base

        return try {
            val body = JSONObject().apply {
                put("ids", JSONArray(base.map { it.id }))
                put("forceRequest", false)
            }
            val payload = unwrap(request("POST", "/recorder/manager/live-info", body = body))
            if (payload !is JSONArray) return base
            val byChannel = HashMap<String, JSONObject>()
            for (i in 0 until payload.length()) {
                val o = payload.optJSONObject(i) ?: continue
                val cid = o.optString("channelId", "")
                if (cid.isNotEmpty()) byChannel[cid] = o
            }
            base.map { r ->
                val info = byChannel[r.channelId] ?: return@map r
                val owner = info.optString("owner", "").trim()
                val title = info.optString("title", "").trim()
                val living = info.optBoolean("living", false)
                val avatar = info.optString("avatar", "").trim()
                val cover = info.optString("cover", "").trim()
                r.copy(
                    ownerName = if (r.ownerName.startsWith("直播间 ") && owner.isNotEmpty()) owner else r.ownerName,
                    roomTitle = if (r.roomTitle.isEmpty() && title.isNotEmpty()) title else r.roomTitle,
                    living = r.living || living,
                    avatarUrl = if (avatar.startsWith("http")) avatar else r.avatarUrl,
                    coverUrl = if (cover.startsWith("http")) cover else r.coverUrl,
                )
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            base
        }
    }

    fun getRecorderConfig(id: String): JSONObject =
        unwrap(request("GET", "/recorder/$id")) as? JSONObject ?: JSONObject()

    fun startRecord(id: String) {
        request("POST", "/recorder/$id/start", body = JSONObject().put("id", id))
    }

    fun stopRecord(id: String) {
        request("POST", "/recorder/$id/stop", body = JSONObject().put("id", id))
    }

    fun cutRecord(id: String) {
        request("POST", "/recorder/$id/cut", body = JSONObject().put("id", id))
    }

    fun setAutoRecord(id: String, autoRecord: Boolean) {
        val current = JSONObject(getRecorderConfig(id).toString())
        current.put("id", id)
        current.put("disableAutoCheck", !autoRecord)
        request("PUT", "/recorder/$id", body = current)
    }

    fun deleteRecorder(id: String) {
        request("DELETE", "/recorder/$id")
    }

    fun resolveChannel(url: String): ResolvedChannel {
        val payload = unwrap(request("GET", "/recorder/manager/resolve-channel", mapOf("url" to url)))
        if (payload is JSONObject && payload.optString("channelId", "").isNotEmpty()) {
            return parseResolvedChannel(payload, url)
        }
        throw ApiException("解析失败，请检查链接或房间号")
    }

    fun addRecorder(channel: ResolvedChannel, autoRecord: Boolean) {
        val body = JSONObject().apply {
            put("providerId", channel.providerId)
            put("channelId", channel.channelId)
            put("remarks", channel.owner)
            put("segment", "60")
            put("quality", "highest")
            put("disableProvideCommentsWhenRecording", false)
            put("saveGiftDanma", false)
            put("saveSCDanma", true)
            put("saveDanmaStats2DB", false)
            put("streamPriorities", JSONArray())
            put("sourcePriorities", JSONArray())
            put("disableAutoCheck", !autoRecord)
            put("sendToWebhook", false)
            put("noGlobalFollowFields", JSONArray())
            put("saveCover", false)
            put("convert2Mp4", false)
            put("extra", JSONObject().put("owner", channel.owner))
            put("qualityRetry", 0)
            put("formatName", "auto")
            put("useM3U8Proxy", false)
            put("codecName", "auto")
            put("titleKeywords", "")
            put("segmentOnTitleChange", false)
            put("liveStartNotification", true)
            put("chargeLiveNotification", true)
            put("liveEndNotification", false)
            put("weight", 10)
            put("source", "auto")
            put("videoFormat", "auto")
            put("recorderType", "ffmpeg")
            put("cookie", "")
            put("proxy", "")
            put("cookieMode", "all")
            put("doubleScreen", true)
            put("useServerTimestamp", false)
            put("handleTime", JSONArray().put(JSONObject.NULL).put(JSONObject.NULL))
            put("debugLevel", "none")
            put("api", "web")
        }
        request("POST", "/recorder/add", body = body)
    }

    fun recordHistory(channelId: String, providerId: String): List<RecordHistoryEntry> {
        val raw = request(
            "GET", "/record-history/list",
            mapOf("room_id" to channelId, "platform" to providerId, "page" to "1", "pageSize" to "20")
        )
        val data = when {
            raw is JSONObject && raw.optJSONArray("data") != null -> raw.optJSONArray("data")
            unwrap(raw) is JSONObject -> (unwrap(raw) as JSONObject).optJSONArray("data")
            else -> null
        } ?: return emptyList()
        val out = mutableListOf<RecordHistoryEntry>()
        for (i in 0 until data.length()) {
            val o = data.optJSONObject(i) ?: continue
            out.add(parseHistory(o))
        }
        return out
    }
}
