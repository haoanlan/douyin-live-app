package com.haoanlan.douyinlive.data

import org.json.JSONObject
import java.util.Locale

data class RecorderItem(
    val id: String,
    val providerId: String,
    val channelId: String,
    val ownerName: String,
    val roomTitle: String,
    val channelUrl: String,
    val state: String,
    val living: Boolean,
    val disableAutoCheck: Boolean,
    val tempStopIntervalCheck: Boolean,
    val onlyAudio: Boolean,
    val recordStartTimeMs: Long?,
    val progressTimeText: String?,
    val recordedSizeBytes: Long?,
    val usedStream: String?,
    val avatarUrl: String?,
    val coverUrl: String?,
) {
    val isRecording: Boolean get() = state == "recording"

    val isPaused: Boolean get() = disableAutoCheck

    val platformLabel: String
        get() = when {
            providerId.contains("douyin", true) -> "抖音"
            providerId.contains("bili", true) -> "B站"
            providerId.contains("douyu", true) -> "斗鱼"
            providerId.contains("huya", true) -> "虎牙"
            providerId.contains("xhs", true) -> "小红书"
            providerId.contains("tiktok", true) -> "TikTok"
            else -> providerId
        }

    /** 置顶顺序（同上游）：录制中(0) -> 直播中(1) -> 监听中(2) -> 已暂停(3) */
    val visualSortRank: Int
        get() = when {
            isRecording -> 0
            living -> 1
            disableAutoCheck -> 3
            else -> 2
        }

    /** 只保留四种状态：录制中 / 直播中 / 已暂停 / 监听中 */
    val statusLabel: String
        get() = when {
            isRecording -> "录制中"
            living -> "直播中"
            disableAutoCheck -> "已暂停"
            else -> "监听中"
        }

    fun elapsedText(nowMs: Long): String {
        if (isRecording) {
            val start = recordStartTimeMs
            if (start != null && start > 0) {
                val sec = ((nowMs - start) / 1000).coerceAtLeast(0)
                return formatHms(sec)
            }
            if (!progressTimeText.isNullOrEmpty()) return progressTimeText
            return "录制中"
        }
        if (living) return "直播中"
        return if (disableAutoCheck) "已暂停" else "监听中"
    }

    val metaSummary: String
        get() {
            val parts = mutableListOf<String>()
            if (onlyAudio) {
                parts.add("纯音频")
            } else if (!usedStream.isNullOrEmpty()) {
                parts.add(usedStream)
            } else if (isRecording) {
                parts.add("原画")
            }
            val size = recordedSizeBytes
            if (size != null && size > 0) parts.add(formatBytes(size))
            if (parts.isEmpty()) {
                return roomTitle.ifEmpty { "房间号 $channelId" }
            }
            return parts.joinToString(" · ")
        }
}

data class ResolvedChannel(
    val providerId: String,
    val channelId: String,
    val owner: String,
    val sourceUrl: String,
    val avatarUrl: String? = null,
)

data class RecordHistoryEntry(
    val id: Long,
    val title: String,
    val startTimeMs: Long,
    val endTimeMs: Long?,
    val durationSec: Long?,
    val videoFilePath: String?,
    val danmaNum: Int?,
) {
    val dateTitle: String
        get() {
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = startTimeMs }
            val m = String.format(Locale.US, "%02d", cal.get(java.util.Calendar.MONTH) + 1)
            val d = String.format(Locale.US, "%02d", cal.get(java.util.Calendar.DAY_OF_MONTH))
            val clean = title.trim().ifEmpty { "直播录像" }
            return "${m}月${d}日 $clean"
        }

    /** 具体时间段：01月01日 20:00 – 21:30 */
    val timeLine: String
        get() {
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = startTimeMs }
            val date = String.format(
                Locale.US,
                "%02d月%02d日",
                cal.get(java.util.Calendar.MONTH) + 1,
                cal.get(java.util.Calendar.DAY_OF_MONTH),
            )
            val start = String.format(
                Locale.US,
                "%02d:%02d",
                cal.get(java.util.Calendar.HOUR_OF_DAY),
                cal.get(java.util.Calendar.MINUTE),
            )
            val endAt = endTimeMs ?: durationSec?.let { startTimeMs + it * 1000 }
            if (endAt != null && endAt > startTimeMs) {
                val endCal = java.util.Calendar.getInstance().apply { timeInMillis = endAt }
                val end = String.format(
                    Locale.US,
                    "%02d:%02d",
                    endCal.get(java.util.Calendar.HOUR_OF_DAY),
                    endCal.get(java.util.Calendar.MINUTE),
                )
                return "$date $start – $end"
            }
            return "$date $start 开始"
        }

    val metaLine: String
        get() {
            val parts = mutableListOf<String>()
            val dur = durationSec
            if (dur != null && dur > 0) {
                val hours = dur / 3600.0
                if (hours >= 0.1) {
                    parts.add(String.format(Locale.US, "%.1f 小时", hours))
                } else {
                    parts.add("${((dur + 59) / 60)} 分钟")
                }
            }
            val dn = danmaNum
            if (dn != null && dn > 0) parts.add("$dn 弹幕")
            return parts.joinToString(" · ")
        }
}

fun formatHms(totalSeconds: Long): String {
    val h = (totalSeconds / 3600).toString().padStart(2, '0')
    val m = ((totalSeconds % 3600) / 60).toString().padStart(2, '0')
    val s = (totalSeconds % 60).toString().padStart(2, '0')
    return "$h:$m:$s"
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}

private fun JSONObject.str(name: String): String =
    if (isNull(name)) "" else optString(name, "").trim()

private fun JSONObject.obj(name: String): JSONObject? =
    if (isNull(name)) null else optJSONObject(name)

private fun JSONObject.longOrNull(name: String): Long? {
    if (!has(name) || isNull(name)) return null
    val v = opt(name)
    if (v is Number) return v.toLong()
    if (v is String) return v.trim().toLongOrNull()
    return null
}

private fun JSONObject.bool(name: String): Boolean = optBoolean(name, false)

fun parseRecorder(json: JSONObject): RecorderItem {
    val liveInfo = json.obj("liveInfo") ?: JSONObject()
    val handle = json.obj("recordHandle")
    val extra = json.obj("extra") ?: JSONObject()

    val remarks = json.str("remarks")
    val liveOwner = liveInfo.str("owner")
    val extraOwner = extra.str("owner")
    val channelId = json.str("channelId")

    val ownerName = when {
        liveOwner.isNotEmpty() -> liveOwner
        remarks.isNotEmpty() -> remarks
        extraOwner.isNotEmpty() -> extraOwner
        else -> "直播间 $channelId"
    }

    val progressMap = handle?.obj("progress")
    var progressTime: String? = null
    if (progressMap != null) {
        val raw = progressMap.str("time")
        if (raw.isNotEmpty()) progressTime = raw.substringBefore(".")
    }

    var startMs: Long? = null
    val rawStart: Any? = handle?.opt("startTime")?.takeIf { it != JSONObject.NULL }
        ?: handle?.opt("recordStartTime")?.takeIf { it != JSONObject.NULL }
        ?: extra.opt("recordStartTime")?.takeIf { it != JSONObject.NULL }
    if (rawStart is Number) {
        val v = rawStart.toLong()
        startMs = if (v > 100_000_000_000L) v else v * 1000
    } else if (rawStart is String) {
        val parsed = rawStart.trim().toLongOrNull()
        if (parsed != null) {
            startMs = if (parsed > 100_000_000_000L) parsed else parsed * 1000
        }
    }

    var sizeBytes: Long? = null
    val rawSize = handle?.opt("size")?.takeIf { it != JSONObject.NULL }
        ?: handle?.opt("downloadedBytes")?.takeIf { it != JSONObject.NULL }
    if (rawSize is Number) sizeBytes = rawSize.toLong()

    val rawAvatar = liveInfo.str("avatar").ifEmpty { extra.str("avatar") }
    val rawCover = liveInfo.str("cover").ifEmpty { extra.str("cover") }

    return RecorderItem(
        id = json.str("id"),
        providerId = json.str("providerId").ifEmpty { "DouYin" },
        channelId = channelId,
        ownerName = ownerName,
        roomTitle = liveInfo.str("title"),
        channelUrl = json.str("channelURL"),
        state = json.str("state").ifEmpty { "idle" },
        living = liveInfo.bool("living"),
        disableAutoCheck = json.bool("disableAutoCheck"),
        tempStopIntervalCheck = json.bool("tempStopIntervalCheck"),
        onlyAudio = json.bool("onlyAudio"),
        recordStartTimeMs = startMs,
        progressTimeText = progressTime,
        recordedSizeBytes = sizeBytes,
        usedStream = handle?.str("streamName")?.ifEmpty { null } ?: liveInfo.str("usedStream").ifEmpty { null },
        avatarUrl = rawAvatar.takeIf { it.startsWith("http") },
        coverUrl = rawCover.takeIf { it.startsWith("http") },
    )
}

fun parseResolvedChannel(json: JSONObject, sourceUrl: String): ResolvedChannel =
    ResolvedChannel(
        providerId = json.str("providerId").ifEmpty { "DouYin" },
        channelId = json.str("channelId"),
        owner = json.str("owner").ifEmpty { "直播间 ${json.str("channelId")}" },
        sourceUrl = sourceUrl,
        avatarUrl = json.str("avatar").ifEmpty { null }?.replace("/100x100/", "/720x720/"),
    )

fun parseHistory(json: JSONObject): RecordHistoryEntry {
    val start = json.longOrNull("record_start_time")
        ?: json.longOrNull("start_time")
        ?: json.longOrNull("startTime")
        ?: json.longOrNull("live_start_time")
        ?: 0L
    val end = json.longOrNull("record_end_time") ?: json.longOrNull("end_time")
    val dur = json.longOrNull("video_duration") ?: json.longOrNull("duration") ?: json.longOrNull("duration_sec")
    return RecordHistoryEntry(
        id = json.optLong("id", 0),
        title = json.str("title"),
        startTimeMs = if (start > 100_000_000_000L) start else start * 1000,
        endTimeMs = end?.let { if (it > 100_000_000_000L) it else it * 1000 },
        durationSec = dur,
        videoFilePath = json.str("video_file").ifEmpty { json.str("video_file_path") }
            .ifEmpty { json.str("videoFilePath") }.ifEmpty { null },
        danmaNum = json.optInt("danma_num", json.optInt("danmaNum", 0)).takeIf { it > 0 },
    )
}
