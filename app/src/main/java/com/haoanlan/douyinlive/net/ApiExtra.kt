package com.haoanlan.douyinlive.net

import com.haoanlan.douyinlive.data.DiskSpaceInfo
import com.haoanlan.douyinlive.data.QueueTaskItem
import com.haoanlan.douyinlive.data.ServerFileListing
import com.haoanlan.douyinlive.data.groupTasksByPid
import com.haoanlan.douyinlive.data.parseDiskSpace
import com.haoanlan.douyinlive.data.parseFileListing
import com.haoanlan.douyinlive.data.parseTask
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

private fun Api.base(): String = baseUrl.trim().trimEnd('/')

fun Api.fullUrl(path: String): String {
    val p = path.trim()
    // 协议相对地址（//host/x）和小写/大写 scheme 都要认
    if (p.startsWith("//")) return "https:" + p
    if (p.startsWith("http://", ignoreCase = true) || p.startsWith("https://", ignoreCase = true)) return p
    return base() + (if (p.startsWith("/")) p else "/$p")
}

fun Api.diskSpace(): DiskSpaceInfo? {
    val raw = request("GET", "/common/diskSpace")
    val o = raw as? JSONObject ?: return null
    return parseDiskSpace(o)
}

// ---------------- Task queue ----------------

fun Api.listTasks(): List<QueueTaskItem> {
    val raw = request("GET", "/task")
    val arr: JSONArray = when {
        raw is JSONObject && raw.optJSONArray("list") != null -> raw.optJSONArray("list")!!
        unwrap(raw) is JSONObject && (unwrap(raw) as JSONObject).optJSONArray("list") != null ->
            (unwrap(raw) as JSONObject).optJSONArray("list")!!
        unwrap(raw) is JSONArray -> unwrap(raw) as JSONArray
        else -> return emptyList()
    }
    val out = mutableListOf<QueueTaskItem>()
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        out.add(parseTask(o))
    }
    return groupTasksByPid(out)
}

fun Api.pauseTask(taskId: String) { request("POST", "/task/$taskId/pause") }
fun Api.resumeTask(taskId: String) { request("POST", "/task/$taskId/resume") }
fun Api.startTask(taskId: String) { request("POST", "/task/$taskId/start") }
fun Api.restartTask(taskId: String) { request("POST", "/task/$taskId/restart") }

fun Api.cancelTask(item: QueueTaskItem) {
    if (item.type == "ffmpeg") request("POST", "/task/${item.taskId}/interrupt")
    else request("POST", "/task/${item.taskId}/kill")
}

fun Api.removeTasks(ids: List<String>) {
    if (ids.isEmpty()) return
    request("POST", "/task/removeBatch", body = JSONObject().put("ids", JSONArray(ids)))
}

fun Api.removeTaskFile(taskId: String) { request("POST", "/task/$taskId/removeFile") }

fun Api.putRecorder(id: String, body: JSONObject) {
    request("PUT", "/recorder/$id", body = body)
}

fun Api.liveInfo(ids: List<String>): Map<String, JSONObject> {
    if (ids.isEmpty()) return emptyMap()
    val body = JSONObject().apply {
        put("ids", JSONArray(ids))
        put("forceRequest", false)
    }
    val payload = unwrap(request("POST", "/recorder/manager/live-info", body = body))
    val out = HashMap<String, JSONObject>()
    if (payload is JSONArray) {
        for (i in 0 until payload.length()) {
            val o = payload.optJSONObject(i) ?: continue
            val cid = o.optString("channelId", "")
            if (cid.isNotEmpty()) out[cid] = o
        }
    }
    return out
}

// ---------------- Files ----------------

fun Api.listFiles(path: String?): ServerFileListing {
    val raw = if (path.isNullOrEmpty()) request("GET", "/files/list")
    else request("GET", "/files/list", mapOf("path" to path))
    val o = when {
        raw is JSONObject -> raw
        unwrap(raw) is JSONObject -> unwrap(raw) as JSONObject
        else -> throw ApiException("文件列表格式异常")
    }
    return parseFileListing(o)
}

fun Api.createFileDownload(path: String): String {
    val raw = request("POST", "/files/download", body = JSONObject().put("path", path))
    val id = (raw as? JSONObject)?.optString("fileId", "").orEmpty()
    if (id.isEmpty()) throw ApiException("无法创建下载")
    return id
}

fun Api.deleteFile(path: String) {
    val raw = request("POST", "/files/delete", body = JSONObject().put("path", path))
    val o = raw as? JSONObject
    // 服务端会 path.resolve 归一化（盘符大小写、末尾斜杠、..），所以按归一化后的路径比，不要求字符串完全一样
    fun norm(s: String): String = s.trim().trimEnd('/', '\\').replace('\\', '/').lowercase()
    val serverPath = o?.optString("path").orEmpty()
    val pathOk = serverPath.isEmpty() || norm(serverPath) == norm(path)
    if (o == null || o.optString("message") != "删除成功" || !pathOk) {
        throw ApiException("服务器未确认删除成功")
    }
}

fun Api.assetsDownloadUrl(fileId: String): String = base() + "/assets/download/" + URLEncoder.encode(fileId, "UTF-8")

fun Api.previewFileText(path: String): String {
    val id = createFileDownload(path)
    val url = base() + "/assets/download/" + URLEncoder.encode(id, "UTF-8")
    val client = textPreviewClient()
    val req = okhttp3.Request.Builder().url(url).apply {
        if (passkey.isNotEmpty()) header("Authorization", passkey)
    }.build()
    client.newCall(req).execute().use { res ->
        if (!res.isSuccessful) throw ApiException("无法读取文件")
        val bytes = ByteArray(512 * 1024)
        var read = 0
        res.body?.byteStream()?.use { input ->
            while (read < bytes.size) {
                val n = input.read(bytes, read, bytes.size - read)
                if (n <= 0) break
                read += n
            }
        }
        val text = String(bytes, 0, read, Charsets.UTF_8)
        return if (read >= bytes.size) "$text\n\n…仅预览前 512 KB，完整内容请下载" else text
    }
}

// ---------------- Playback ----------------

fun Api.applyVideoId(videoPath: String): String? {
    val raw = request("POST", "/common/applyVideoId", body = JSONObject().put("videoPath", videoPath))
    val id = (raw as? JSONObject)?.optString("videoId", "").orEmpty()
    if (id.isEmpty()) return null
    return base() + "/common/video/" + URLEncoder.encode(id, "UTF-8")
}

/** 服务端按记录 id 定位录像文件：返回 (实际文件路径, 可下载的 fileId) */
fun Api.recordHistoryFileInfo(id: Long): Pair<String?, String?> {
    val info = request("GET", "/record-history/file/$id") as? JSONObject ?: return null to null
    val path = info.optString("videoFilePath", "").trim().ifEmpty { null }
    val fid = info.optString("videoFileId", "").trim().ifEmpty { null }
    return path to fid
}

fun Api.recordHistoryFileUrl(id: Long): String? {
    val info = request("GET", "/record-history/file/$id") as? JSONObject ?: return null
    val fid = info.optString("videoFileId", "")
    if (fid.isEmpty()) return null
    return base() + "/assets/download/" + URLEncoder.encode(fid, "UTF-8")
}

fun Api.liveStreamUrl(recorderId: String): String? {
    val payload = unwrap(request("POST", "/recorder/$recorderId/stream"))
    val u = (payload as? JSONObject)?.optString("url", "").orEmpty()
    if (u.isEmpty()) return null
    return fullUrl(u)
}

// ---------------- SSE ----------------

fun Api.danmaSseUrl(recorderId: String): String {
    // 密钥走 Authorization 头（后端 authMiddleware 先读 header），不放进 URL，避免出现在日志/代理记录里
    return base() + "/sse/recorder/danma?id=" + URLEncoder.encode(recorderId, "UTF-8")
}

// ---------------- 视频处理工具 ----------------

private fun Api.postTask(path: String, body: JSONObject): String {
    val raw = request("POST", path, body = body, timeoutSeconds = 40)
    val o = (unwrap(raw) as? JSONObject) ?: (raw as? JSONObject) ?: throw ApiException("返回格式异常")
    val id = o.optString("taskId", "")
    // 没拿到任务 ID 就别让界面说「已提交」——后端可能返回了 {code:0} 之类的包装
    if (id.isBlank()) throw ApiException("服务器未返回任务ID")
    return id
}

fun Api.mergeVideos(
    inputVideos: List<String>,
    keepFirstVideoMeta: Boolean = true,
    saveOriginPath: Boolean = true,
    output: String? = null,
): String {
    val opts = JSONObject()
        .put("saveOriginPath", saveOriginPath)
        .put("keepFirstVideoMeta", keepFirstVideoMeta)
    if (!output.isNullOrBlank()) opts.put("output", output)
    return postTask(
        "/task/mergeVideo",
        JSONObject()
            .put("inputVideos", JSONArray(inputVideos))
            .put("options", opts)
    )
}

fun Api.mergeXml(inputFiles: List<Pair<String, String>>, saveOriginPath: Boolean, output: String?, saveMeta: Boolean = true) {
    val arr = JSONArray()
    inputFiles.forEach { (video, danma) ->
        arr.put(JSONObject().put("videoPath", video).put("danmakuPath", danma))
    }
    val opts = JSONObject().put("saveOriginPath", saveOriginPath).put("saveMeta", saveMeta)
    if (!output.isNullOrBlank()) opts.put("output", output)
    request("POST", "/danma/mergeXml", body = JSONObject().put("inputFiles", arr).put("options", opts))
}

fun Api.transcodeVideo(
    input: String,
    outputName: String,
    ffmpegOptions: JSONObject,
    removeOrigin: Boolean = false,
    override: Boolean = true,
    saveType: Int = 1,
    savePath: String? = null,
): String {
    val opts = JSONObject()
        .put("saveType", saveType)
        .put("override", override)
        .put("removeOrigin", removeOrigin)
    if (!savePath.isNullOrBlank()) opts.put("savePath", savePath)
    return postTask(
        "/task/transcode",
        JSONObject()
            .put("input", input)
            .put("outputName", outputName)
            .put("ffmpegOptions", ffmpegOptions)
            .put("options", opts)
    )
}

fun Api.burnVideo(
    videoPath: String,
    subtitlePath: String,
    outputName: String,
    ffmpegOptions: JSONObject,
    danmaOptions: JSONObject,
    hasHotProgress: Boolean,
    hotProgressOptions: JSONObject,
    override: Boolean,
    removeOrigin: Boolean,
    saveType: Int,
    savePath: String?,
): String {
    val opts = JSONObject()
        .put("danmaOptions", danmaOptions)
        .put("ffmpegOptions", ffmpegOptions)
        .put("hotProgressOptions", hotProgressOptions)
        .put("hasHotProgress", hasHotProgress)
        .put("override", override)
        .put("removeOrigin", removeOrigin)
        .put("saveType", saveType)
    if (!savePath.isNullOrBlank()) opts.put("savePath", savePath)
    return postTask(
        "/task/burn",
        JSONObject()
            .put("files", JSONObject().put("videoFilePath", videoPath).put("subtitleFilePath", subtitlePath))
            .put("output", outputName)
            .put("options", opts)
    )
}

fun Api.flvRepairFile(
    input: String,
    output: String,
    type: String = "bililive",
    saveRadio: Int = 1,
    savePath: String? = null,
): String {
    val opts = JSONObject().put("type", type).put("saveRadio", saveRadio)
    if (!savePath.isNullOrBlank()) opts.put("savePath", savePath)
    return postTask(
        "/task/flvRepair",
        JSONObject()
            .put("input", input)
            .put("output", output)
            .put("options", opts)
    )
}

fun Api.danmuPresets(): List<JSONObject> = objList("/preset/danmu")

/** 切片：ffmpegOptions 必须是完整视频预设（含 encoder），只给 ss/to 会报「未知的编码器: undefined」 */
fun Api.cutVideo(
    input: String,
    output: String,
    ffmpegOptions: JSONObject,
    saveType: Int = 1,
    savePath: String? = null,
    override: Boolean = true,
): String {
    val opts = JSONObject()
        .put("saveType", saveType)
        .put("override", override)
    if (saveType == 2 && !savePath.isNullOrBlank()) opts.put("savePath", savePath)
    return postTask(
        "/task/cut",
        JSONObject()
            .put("files", JSONObject().put("videoFilePath", input))
            .put("output", output)
            .put("ffmpegOptions", ffmpegOptions)
            .put("options", opts)
    )
}

fun Api.syncFile(file: String, type: String, targetPath: String, aliyunpanDriveType: String?, removeOrigin: Boolean): String {
    val body = JSONObject()
        .put("file", file)
        .put("type", type)
        .put("targetPath", targetPath)
        .put("options", JSONObject().put("removeOrigin", removeOrigin))
    if (!aliyunpanDriveType.isNullOrBlank()) body.put("aliyunpanDriveType", aliyunpanDriveType)
    val raw = request("POST", "/sync/sync", body = body, timeoutSeconds = 40)
    return when (raw) {
        is String -> raw
        is JSONObject -> raw.optString("taskId", raw.toString())
        is Number -> raw.toString()
        else -> ""
    }
}

private fun Api.objList(path: String): List<JSONObject> {
    val raw = request("GET", path)
    val arr = when {
        raw is JSONArray -> raw
        unwrap(raw) is JSONArray -> unwrap(raw) as JSONArray
        else -> return emptyList()
    }
    val out = mutableListOf<JSONObject>()
    for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out.add(it) }
    return out
}

fun Api.biliUsers(): List<JSONObject> = objList("/user/list")
fun Api.videoPresets(): List<JSONObject> = objList("/preset/video")
fun Api.ffmpegPresets(): List<JSONObject> = objList("/preset/ffmpeg")

data class FFmpegPresetItem(
    val id: String,
    val label: String,
    val config: JSONObject,
)

/** 网页「视频预设」下拉的完整列表（基础/自定义分组，带内置预设配置） */
fun Api.ffmpegPresetOptions(): List<FFmpegPresetItem> {
    val raw = request("GET", "/preset/ffmpeg/options")
    val arr = unwrap(raw) as? JSONArray ?: return emptyList()
    val out = mutableListOf<FFmpegPresetItem>()
    for (i in 0 until arr.length()) {
        val group = arr.optJSONObject(i) ?: continue
        val groupLabel = group.optString("label", "")
        val children = group.optJSONArray("children") ?: continue
        for (j in 0 until children.length()) {
            val c = children.optJSONObject(j) ?: continue
            val id = c.optString("value", c.optString("id", ""))
            if (id.isEmpty()) continue
            val label = c.optString("label", id)
            out.add(
                FFmpegPresetItem(
                    id = id,
                    label = if (groupLabel.isNotEmpty() && groupLabel != "基础") "$groupLabel / $label" else label,
                    config = c.optJSONObject("config") ?: JSONObject(),
                )
            )
        }
    }
    return out
}

/** 切片页波形：POST /task/extractPeaks，返回 min/max 成对的波形数据 */
fun Api.extractPeaks(input: String): DoubleArray {
    val raw = request("POST", "/task/extractPeaks", body = JSONObject().put("input", input), timeoutSeconds = 90)
    val top = unwrap(raw) as? JSONObject ?: return DoubleArray(0)
    val output = top.optJSONObject("output") ?: top
    val arr = output.optJSONArray("data") ?: return DoubleArray(0)
    val out = DoubleArray(arr.length())
    for (i in 0 until arr.length()) out[i] = arr.optDouble(i, 0.0)
    return out
}

fun Api.uploadToBili(uid: Int, videos: List<String>, config: JSONObject): String =
    postTask(
        "/bili/upload",
        JSONObject()
            .put("uid", uid)
            .put("videos", JSONArray(videos))
            .put("config", config)
    )


/** 服务端日志全文（/common/getLogContent） */
fun Api.logContent(): String {
    val raw = request("GET", "/common/getLogContent", timeoutSeconds = 30)
    return when (raw) {
        is String -> raw
        is JSONObject -> raw.optString("log", raw.toString())
        else -> raw?.toString().orEmpty()
    }
}
