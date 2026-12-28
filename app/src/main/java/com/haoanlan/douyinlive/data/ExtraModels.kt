package com.haoanlan.douyinlive.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class QueueTaskItem(
    val taskId: String,
    val pid: String?,
    val name: String,
    val type: String,
    val status: String,
    val progress: Double,
    val durationMs: Long,
    val startTimeMs: Long?,
    val output: String?,
    val error: String?,
    val customProgressMsg: String?,
    val fileSizeBytes: Long?,
    val actions: List<String>,
    val children: List<QueueTaskItem> = emptyList(),
) {
    val isRunning get() = status == "running"
    val isPaused get() = status == "paused"
    val isPending get() = status == "pending"
    val isCompleted get() = status == "completed"
    val isError get() = status == "error" || status == "canceled"
    val isActive get() = isRunning || isPaused || isPending || isError
    val canPause get() = isRunning && (actions.contains("pause") || actions.isEmpty())
    val canResume get() = isPaused && (actions.contains("pause") || actions.isEmpty())
    val canKill get() = (isRunning || isPaused || isPending) &&
        (actions.isEmpty() || actions.contains("kill") || actions.contains("interrupt"))
    val canRestart get() = isError && (actions.contains("restart") || actions.isEmpty())

    val effectiveProgress: Double
        get() = if (children.isNotEmpty()) {
            (children.sumOf { it.progress } / children.size).coerceIn(0.0, 100.0)
        } else progress.coerceIn(0.0, 100.0)

    val statusLabel: String
        get() = when {
            isError -> error?.trim()?.takeIf { it.isNotEmpty() }?.let { "出错" } ?: "执行异常"
            isPaused -> if (children.size > 1) "已暂停" else "已暂停"
            isPending -> "排队中"
            isCompleted -> if (startTimeMs != null) {
                val dt = java.util.Calendar.getInstance().apply { timeInMillis = startTimeMs + durationMs }
                String.format(Locale.US, "%02d:%02d 已完成", dt.get(java.util.Calendar.HOUR_OF_DAY), dt.get(java.util.Calendar.MINUTE))
            } else "已完成"
            isRunning -> customProgressMsg?.trim()?.takeIf { it.isNotEmpty() } ?: "进行中"
            else -> status
        }

    val percentLabel: String
        get() = if (isCompleted) "" else String.format(Locale.US, "%.0f%%", effectiveProgress)
}

fun parseTask(o: JSONObject): QueueTaskItem {
    val extra = o.optJSONObject("extra")
    val acts = mutableListOf<String>()
    o.optJSONArray("action")?.let { arr ->
        for (i in 0 until arr.length()) acts.add(arr.optString(i))
    }
    val rawProgress = o.optDouble("progress", 0.0)
    val rawDuration = o.optLong("duration", 0)
    return QueueTaskItem(
        taskId = o.optString("taskId", ""),
        pid = o.optString("pid", "").takeIf { it.isNotEmpty() && it != "null" },
        name = o.optString("name", "").ifEmpty { "后台任务" },
        type = o.optString("type", ""),
        status = o.optString("status", "pending"),
        progress = if (rawProgress.isNaN()) 0.0 else rawProgress,
        durationMs = rawDuration,
        startTimeMs = if (o.has("startTime") && !o.isNull("startTime")) o.optLong("startTime") else null,
        output = o.optString("output", "").ifEmpty { null },
        error = o.optString("error", "").ifEmpty { null },
        customProgressMsg = (o.optString("customProgressMsg", "").ifEmpty { o.optString("custsomProgressMsg", "") }).ifEmpty { null },
        fileSizeBytes = extra?.optLong("fileSize")?.takeIf { it > 0 },
        actions = acts,
    )
}

fun groupTasksByPid(raw: List<QueueTaskItem>): List<QueueTaskItem> {
    val ids = raw.map { it.taskId }.toSet()
    val childrenByPid = HashMap<String, MutableList<QueueTaskItem>>()
    for (item in raw) {
        val pid = item.pid
        if (pid != null && ids.contains(pid)) {
            childrenByPid.getOrPut(pid) { mutableListOf() }.add(item)
        }
    }
    return raw
        .filter { item -> item.pid == null || !ids.contains(item.pid) }
        .map { item ->
            val children = childrenByPid[item.taskId]
            if (children != null) item.copy(children = children) else item
        }
}

data class DiskSpaceInfo(
    val totalGb: Double,
    val freeGb: Double,
    val usedGb: Double,
    val usedPercentage: Double,
) {
    val usedFraction: Double
        get() = if (totalGb <= 0) (usedPercentage / 100.0).coerceIn(0.0, 1.0)
        else (usedGb / totalGb).coerceIn(0.0, 1.0)

    val estimatedRecordHours: Int
        get() = (freeGb / 3.3).toInt().coerceAtLeast(0)
}

fun parseDiskSpace(o: JSONObject): DiskSpaceInfo {
    fun d(name: String): Double = o.optDouble(name, 0.0).let { if (it.isNaN()) 0.0 else it }
    var total = d("total")
    var free = d("free")
    var used = d("used")
    if (total > 1024.0 * 1024.0) {
        val gb = 1024.0 * 1024.0 * 1024.0
        total /= gb
        free /= gb
        used /= gb
    }
    var pct = d("usedPercentage")
    if (pct <= 0.0 && total > 0.0) pct = used / total * 100.0
    return DiskSpaceInfo(totalGb = total, freeGb = free, usedGb = used, usedPercentage = pct)
}

private val VIDEO_EXT = listOf(".mp4", ".flv", ".ts", ".mkv", ".m4v", ".webm", ".m4s")
private val TEXT_EXT = listOf(".ass", ".xml", ".srt", ".txt", ".json")

data class ServerFile(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val mtimeMs: Long,
    val size: Long?,
    val canDelete: Boolean,
    val fileKind: String?,
) {
    val isVideo: Boolean
        get() = !isDirectory && VIDEO_EXT.any { name.endsWith(it, ignoreCase = true) }

    val isText: Boolean
        get() = !isDirectory && TEXT_EXT.any { name.endsWith(it, ignoreCase = true) }
}

data class ServerFileListing(
    val rootPath: String,
    val currentPath: String,
    val parentPath: String?,
    val deleteEnabled: Boolean,
    val files: List<ServerFile>,
) {
    val displayPath: String
        get() {
            if (currentPath == rootPath) return "录制目录"
            val relative = if (currentPath.startsWith(rootPath)) currentPath.substring(rootPath.length) else currentPath
            val parts = relative.split("/", "\\").filter { it.isNotBlank() }
            return "录制目录 / " + parts.joinToString(" / ")
        }
}

fun parseFileListing(o: JSONObject): ServerFileListing {
    val list = mutableListOf<ServerFile>()
    val arr = o.optJSONArray("list") ?: JSONArray()
    for (i in 0 until arr.length()) {
        val f = arr.optJSONObject(i) ?: continue
        val type = f.optString("type", "")
        if (f.optString("name", "").isEmpty() || f.optString("path", "").isEmpty()) continue
        if (type != "file" && type != "directory") continue
        list.add(
            ServerFile(
                name = f.optString("name"),
                path = f.optString("path"),
                isDirectory = type == "directory",
                mtimeMs = f.optLong("mtimeMs", 0),
                size = if (f.has("size") && !f.isNull("size")) f.optLong("size") else null,
                canDelete = type == "file" && f.optBoolean("canDelete", false),
                fileKind = f.optString("fileKind", "").ifEmpty { null },
            )
        )
    }
    return ServerFileListing(
        rootPath = if (o.isNull("rootPath")) "" else o.optString("rootPath", ""),
        currentPath = if (o.isNull("currentPath")) "" else o.optString("currentPath", ""),
        parentPath = (if (o.isNull("parentPath")) "" else o.optString("parentPath", "")).ifEmpty { null },
        deleteEnabled = o.optBoolean("deleteEnabled", false),
        files = list,
    )
}

data class DanmuMessage(
    val user: String,
    val text: String,
    val isHighlight: Boolean = false,
    val badge: String? = null,
    /** 唯一序号（pushDanmu 里自增）。列表 key 用这个，不能用内容哈希：同一个人刷同一句话会重复 key 崩溃 */
    val id: Long = 0,
) {
    val isGift get() = badge == "礼物"
}

fun parseDanmuSse(json: JSONObject): DanmuMessage? {
    val type = json.optString("type", "comment")
    if (type == "error") return null
    val sender = json.optJSONObject("sender")
    val name = (sender?.optString("name", "")?.ifEmpty { null }
        ?: json.optString("user", "").ifEmpty { null }
        ?: json.optString("username", "").ifEmpty { null }
        ?: "观众")
    val rawText = json.optString("text", "").ifEmpty {
        json.optString("content", "").ifEmpty { json.optString("name", "") }
    }
    val content = convertEmoticons(rawText)
    val price = if (json.has("price")) json.optDouble("price", 0.0) else json.optDouble("cost", 0.0)
    if (type == "give_gift" || type == "gift") {
        val giftName = json.optString("name", "礼物")
        val count = json.optInt("count", 1)
        return DanmuMessage(user = "[礼物] $name", text = "投喂了 $giftName × $count", isHighlight = true, badge = "礼物")
    }
    if (type == "super_chat" || type == "sc" || (price > 0 && !price.isNaN())) {
        val tag = if (price > 0) "[SC ¥${Math.round(price)}] " else "[SC] "
        return DanmuMessage(user = "$tag$name", text = content.ifEmpty { "发送了醒目留言" }, isHighlight = true, badge = "SC")
    }
    if (content.isEmpty()) return null
    return DanmuMessage(user = name, text = content)
}

private val EMOTICON_MAP = mapOf(
    "[捂脸]" to "🤦", "[笑哭]" to "😂", "[doge]" to "🐶", "[微笑]" to "🙂", "[大笑]" to "😄",
    "[呲牙]" to "😁", "[灵机一动]" to "💡", "[赞]" to "👍", "[点赞]" to "👍", "[鼓掌]" to "👏",
    "[比心]" to "🫶", "[爱心]" to "❤️", "[心]" to "❤️", "[流泪]" to "😢", "[大哭]" to "😭",
    "[害羞]" to "😳", "[尴尬]" to "😅", "[生气]" to "😠", "[白眼]" to "🙄", "[思考]" to "🤔",
    "[疑问]" to "❓", "[懵]" to "😵", "[困]" to "😪", "[睡]" to "😴", "[吃瓜]" to "🍉",
    "[666]" to "🙌", "[玫瑰]" to "🌹", "[强]" to "👍", "[弱]" to "🫤", "[OK]" to "👌",
)

fun convertEmoticons(text: String): String {
    var out = text
    for ((key, value) in EMOTICON_MAP) {
        if (out.contains(key)) out = out.replace(key, value)
    }
    return out
}


data class ServerProfile(
    val id: String,
    val name: String,
    val url: String,
    val passkey: String,
    val version: String = "",
) {
    val displayName: String get() = name.ifBlank { url }
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("url", url)
        put("passkey", passkey)
        put("version", version)
    }

    companion object {
        fun fromJson(o: JSONObject) = ServerProfile(
            id = o.optString("id"),
            name = o.optString("name"),
            url = o.optString("url"),
            passkey = o.optString("passkey"),
            version = o.optString("version"),
        )
    }
}
