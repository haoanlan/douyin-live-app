package com.haoanlan.douyinlive

import android.app.Application
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.haoanlan.douyinlive.data.QueueTaskItem
import com.haoanlan.douyinlive.data.DanmuMessage
import com.haoanlan.douyinlive.data.DiskSpaceInfo
import org.json.JSONArray
import com.haoanlan.douyinlive.data.ServerProfile
import org.json.JSONObject
import com.haoanlan.douyinlive.data.RecordHistoryEntry
import com.haoanlan.douyinlive.data.RecorderItem
import com.haoanlan.douyinlive.data.ResolvedChannel
import com.haoanlan.douyinlive.data.ServerFile
import com.haoanlan.douyinlive.data.ServerFileListing
import com.haoanlan.douyinlive.net.Api
import com.haoanlan.douyinlive.net.ApiException
import com.haoanlan.douyinlive.net.assetsDownloadUrl
import com.haoanlan.douyinlive.net.applyVideoId
import com.haoanlan.douyinlive.net.biliUsers
import com.haoanlan.douyinlive.net.cancelTask
import com.haoanlan.douyinlive.net.createFileDownload
import com.haoanlan.douyinlive.net.deleteFile
import com.haoanlan.douyinlive.net.danmuPresets
import com.haoanlan.douyinlive.net.diskSpace
import com.haoanlan.douyinlive.net.ffmpegPresetOptions
import com.haoanlan.douyinlive.net.liveInfo
import com.haoanlan.douyinlive.net.putRecorder
import com.haoanlan.douyinlive.net.liveStreamUrl
import com.haoanlan.douyinlive.net.fullUrl
import com.haoanlan.douyinlive.net.listFiles
import com.haoanlan.douyinlive.net.listTasks
import com.haoanlan.douyinlive.net.pauseTask
import com.haoanlan.douyinlive.net.previewFileText
import com.haoanlan.douyinlive.net.recordHistoryFileInfo
import com.haoanlan.douyinlive.net.recordHistoryFileUrl
import com.haoanlan.douyinlive.net.removeTasks
import com.haoanlan.douyinlive.net.resumeTask
import com.haoanlan.douyinlive.net.restartTask
import com.haoanlan.douyinlive.net.startTask
import com.haoanlan.douyinlive.net.videoPresets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 目录缓存：带抓取时间（TTL）与递增序号（乱序返回时旧的不能覆盖新的） */
class DirCache {
    data class Entry(val listing: ServerFileListing, val fetchedAt: Long, val seq: Long)

    private val map = java.util.concurrent.ConcurrentHashMap<String, Entry>()
    private val seqCounter = java.util.concurrent.atomic.AtomicLong(0)

    fun nextSeq(): Long = seqCounter.incrementAndGet()

    operator fun get(path: String?): ServerFileListing? = map[key(path)]?.listing

    /** 兼容写法：直接赋值（自动带当前时间和递增序号） */
    operator fun set(path: String?, listing: ServerFileListing) {
        put(path, listing, nextSeq())
    }

    fun entry(path: String?): Entry? = map[key(path)]

    /** 只接受序号更新的写入 */
    fun put(path: String?, listing: ServerFileListing, seq: Long) {
        val k = key(path)
        map.merge(k, Entry(listing, System.currentTimeMillis(), seq)) { old, new ->
            if (new.seq >= old.seq) new else old
        }
    }

    fun isFresh(path: String?, ttlMs: Long = TTL_MS): Boolean {
        val e = entry(path) ?: return false
        return System.currentTimeMillis() - e.fetchedAt <= ttlMs
    }

    fun invalidate(path: String?) { map.remove(key(path)) }
    fun clear() { map.clear() }

    companion object {
        const val TTL_MS = 15_000L
        fun key(p: String?): String = p ?: "\u0000root"
    }
}

/** 文件页的单一视图状态：界面只读这一个快照，不再自己拼 pending/listing/loading */
sealed interface FilesView {
    val path: String?
    data class Loading(override val path: String?) : FilesView
    data class Ready(override val path: String?, val listing: ServerFileListing) : FilesView
    data class Failed(override val path: String?) : FilesView
}

class AppController(private val app: Application) {
    companion object {
        @Volatile private var instance: AppController? = null

        /** 全局单例：旋转屏幕 / Activity 重建时沿用同一个控制器，状态不丢（否则重建后详情页是空的） */
        fun get(app: Application): AppController =
            instance ?: synchronized(this) { instance ?: AppController(app).also { instance = it } }
    }

    private val prefs = app.getSharedPreferences("douyinlive", Context.MODE_PRIVATE)

    /** live-info 缓存（按 channelId），只在首屏/手动刷新更新，避免轮询把开播状态和封面冲掉 */
    private var liveCache: Map<String, JSONObject> = emptyMap()

    /** 服务器代次：每次清空服务器数据自增，跨 await 的旧响应靠它丢弃，避免写回新服务器 */
    private var serverEpoch = 0

    /** 房间列表请求序号：并发的刷新（手动 + 8s 轮询）里只认最新一次的结果，旧响应直接丢 */
    private var roomsSeq = 0

    /** 没有页面在场时也要继续的收尾工作（删服务器切到下一台后刷新首屏） */
    private val bgScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.Main.immediate)

    /** 开播状态防抖：连续若干次明确 false 才把「直播中」降级，避免来回横跳 */
    private val liveFalseStreak = HashMap<String, Int>()

    var server by mutableStateOf(prefs.getString("server", "") ?: "")
        private set
    var passkey by mutableStateOf(prefs.getString("passkey", "") ?: "")
        private set
    var version by mutableStateOf(prefs.getString("version", "") ?: "")
        private set
    var loggedIn by mutableStateOf(prefs.getString("server", "").orEmpty().isNotEmpty())
        private set
    var themeMode by mutableStateOf(prefs.getString("theme_mode", "system") ?: "system")
        private set

    // ---- 多服务器 ----
    var servers by mutableStateOf<List<ServerProfile>>(emptyList())
        private set
    var activeServerId by mutableStateOf(prefs.getString("active_server_id", "") ?: "")
        private set
    /** id -> true 在线 / false 离线 / null 检测中（无记录=未检测） */
    var serverStatus by mutableStateOf<Map<String, Boolean?>>(emptyMap())
        private set
    var serverChecking by mutableStateOf(false)
        private set

    // ---- 工具全局配置（/config） ----
    var globalConfig by mutableStateOf<JSONObject?>(null)
        private set
    var globalConfigLoading by mutableStateOf(false)
        private set
    var globalConfigSaving by mutableStateOf(false)
        private set
    var globalConfigError by mutableStateOf<String?>(null)
    /** 工具页预热缓存：进入工具页时同步出选项，不用等网络 */
    var toolConfigCache by mutableStateOf<JSONObject?>(null)
        private set
    var ffPresetCache by mutableStateOf<List<com.haoanlan.douyinlive.net.FFmpegPresetItem>?>(null)
        private set
    var danmuPresetCache by mutableStateOf<List<JSONObject>?>(null)
        private set
    var biliUsersCache by mutableStateOf<List<JSONObject>?>(null)
        private set
    var videoPresetsCache by mutableStateOf<List<JSONObject>?>(null)
        private set
    /** 直播间设置缓存：进直播间详情时预取，打开设置页直接用 */
    var roomSettingsCache by mutableStateOf<Map<String, JSONObject>>(emptyMap())
        private set
    /** 文件/目录缓存（null = 根目录），带 TTL 与写入序号；文件页、文件选择器共用 */
    val dirCache = DirCache()

    private var warmingCaches = false

    suspend fun warmToolCaches(force: Boolean = false) {
        if (warmingCaches) return
        if (!force && toolConfigCache != null && ffPresetCache != null && danmuPresetCache != null &&
            biliUsersCache != null && videoPresetsCache != null
        ) return
        warmingCaches = true
        try {
            warmToolCachesInner()
        } finally {
            warmingCaches = false
        }
    }

    private suspend fun warmToolCachesInner() {
        try {
            toolConfigCache = withContext(Dispatchers.IO) { Api.getConfig() }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
        try {
            ffPresetCache = withContext(Dispatchers.IO) { Api.ffmpegPresetOptions() }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
        try {
            danmuPresetCache = withContext(Dispatchers.IO) { Api.danmuPresets() }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
        try {
            biliUsersCache = withContext(Dispatchers.IO) { Api.biliUsers() }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
        try {
            videoPresetsCache = withContext(Dispatchers.IO) { Api.videoPresets() }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
        try {
            // 预取根目录，文件选择器第一次打开也不闪“正在读取”
            if (dirCache[null] == null) {
                dirCache[null] = withContext(Dispatchers.IO) { Api.listFiles(null) }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun prefetchRoomSettings(id: String) {
        if (roomSettingsCache.containsKey(id)) return
        val epoch = serverEpoch
        try {
            val cfg = withContext(Dispatchers.IO) { Api.getRecorderConfig(id) }
            // 只写按 id 索引的缓存：绝不改全局 settingsConfig，否则快速切换房间时 A 的配置会填进 B 的设置页
            if (cfg.length() > 0 && epoch == serverEpoch) {
                roomSettingsCache = roomSettingsCache + (id to cfg)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    val appVersion: String = runCatching {
        app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: ""
    }.getOrDefault("")

    var rooms by mutableStateOf<List<RecorderItem>>(emptyList())
        private set
    var roomsLoaded by mutableStateOf(false)
        private set
    var refreshing by mutableStateOf(false)
        private set
    var listError by mutableStateOf<String?>(null)

    var busyRoomId by mutableStateOf<String?>(null)
        private set
    var actionError by mutableStateOf<String?>(null)

    var history by mutableStateOf<List<RecordHistoryEntry>>(emptyList())
        private set
    var historyLoading by mutableStateOf(false)
        private set
    var autoRecord by mutableStateOf<Boolean?>(null)
        private set
    var detailBusy by mutableStateOf(false)
        private set

    var diskSpace by mutableStateOf<DiskSpaceInfo?>(null)
        private set

    // ---- 队列 ----
    var tasks by mutableStateOf<List<QueueTaskItem>>(emptyList())
        private set
    var tasksLoaded by mutableStateOf(false)
        private set
    var tasksError by mutableStateOf<String?>(null)
    var busyTaskId by mutableStateOf<String?>(null)
        private set

    // ---- 文件 ----
    /** 文件页唯一视图状态（加载中 / 已就绪 / 失败），界面只读它 */
    var filesView by mutableStateOf<FilesView>(FilesView.Loading(null))
        private set
    val fileListing: ServerFileListing?
        get() = (filesView as? FilesView.Ready)?.listing
    val filesLoading: Boolean
        get() = filesView is FilesView.Loading
    /** 根目录前缀：加载中显示相对路径用 */
    private var filesRootPath: String? = null
    var filesError by mutableStateOf<String?>(null)
    var filesSelectMode by mutableStateOf(false)
    var selectedPaths by mutableStateOf<Set<String>>(emptySet())
    var filesQuery by mutableStateOf("")
    var filesScrollIndex by mutableStateOf(0)
    var filesScrollOffset by mutableStateOf(0)

    // ---- 播放 ----
    var playerUrl by mutableStateOf<String?>(null)
    var playerTitle by mutableStateOf("")

    // ---- 文本预览 ----
    var textPreviewTitle by mutableStateOf<String?>(null)
    var textPreviewBody by mutableStateOf("")
    /** 文本预览 / 打开视频的请求令牌：连点 A→B 时晚到的 A 结果不能覆盖 B */
    private var textPreviewToken = 0
    private var playerToken = 0

    // ---- 直播间设置（网页标准配置） ----
    var settingsConfig by mutableStateOf<JSONObject?>(null)
    var settingsRoomId by mutableStateOf<String?>(null)
    var settingsLoading by mutableStateOf(false)
        private set
    var settingsSaving by mutableStateOf(false)
        private set
    var settingsError by mutableStateOf<String?>(null)
    /** 全局 recorder 配置（/config 的 recorder 段），用于计算「跟随全局」字段的实际生效值 */
    var settingsGlobal by mutableStateOf<JSONObject?>(null)
        private set

    suspend fun loadSettingsConfig(id: String) {
        val epoch = serverEpoch
        settingsError = null
        settingsRoomId = id
        val cachedRoom = roomSettingsCache[id]
        val cachedGlobal = toolConfigCache?.optJSONObject("recorder")
        if (cachedRoom != null) {
            // 有预取缓存就同步渲染（全局配置还没预热也先出页面，别退化成“正在加载设置…”）
            settingsLoading = false
            settingsGlobal = cachedGlobal ?: settingsGlobal
            settingsConfig = JSONObject(cachedRoom.toString())
            return
        }
        settingsLoading = true
        settingsConfig = null
        try {
            settingsGlobal = cachedGlobal ?: withContext(Dispatchers.IO) {
                runCatching { Api.getConfig().optJSONObject("recorder") }.getOrNull()
            }
            val cfg = cachedRoom?.let { JSONObject(it.toString()) } ?: withContext(Dispatchers.IO) {
                JSONObject(Api.getRecorderConfig(id).toString())
            }
            // 已被另一个房间/另一台服务器接管时丢弃旧响应
            if (epoch != serverEpoch || settingsRoomId != id) return
            settingsConfig = cfg
            if (roomSettingsCache[id] == null) roomSettingsCache = roomSettingsCache + (id to JSONObject(cfg.toString()))
        } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
            if (isAuthError(e)) logout() else settingsError = e.message ?: "加载设置失败"
        } finally {
            if (settingsRoomId == id) settingsLoading = false
        }
    }

    /** 单项设置立即生效：GET 完整配置 → 合并 patch → PUT 回去（不打断页面，不回 loading） */
    suspend fun patchSettingsConfig(id: String, patch: JSONObject): Boolean {
        val epoch = serverEpoch
        settingsError = null
        try {
            val updated = withContext(Dispatchers.IO) {
                val current = JSONObject(Api.getRecorderConfig(id).toString())
                current.put("id", id)
                val it = patch.keys()
                while (it.hasNext()) {
                    val k = it.next()
                    current.put(k, patch.get(k))
                }
                Api.putRecorder(id, current)
                current
            }
            if (epoch != serverEpoch) return false
            if (settingsRoomId == id) settingsConfig = updated
            roomSettingsCache = roomSettingsCache + (id to JSONObject(updated.toString()))
            refreshRooms(false, silent = true)
            return true
        } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
            if (isAuthError(e)) logout() else settingsError = e.message ?: "保存失败"
            return false
        }
    }

    // ---- 实时弹幕 ----
    var danmus by mutableStateOf<List<DanmuMessage>>(emptyList())
        private set
    /** 每收到一条弹幕自增，用于触发弹幕飘屏动画（同文本重复也能触发） */
    var danmuTick by mutableStateOf(0)
        private set
    var danmuConnected by mutableStateOf(false)
    var danmuRetries by mutableStateOf(0)
    private var danmuSeq = 0L

    fun pushDanmu(msg: DanmuMessage) {
        val stamped = if (msg.id != 0L) msg else msg.copy(id = ++danmuSeq)
        val next = ArrayList<DanmuMessage>(danmus.size + 1)
        next.add(stamped)
        next.addAll(danmus.take(149))
        danmus = next
        danmuTick++
    }

    fun clearDanmus() {
        danmus = emptyList()
        danmuRetries = 0
    }

    init {
        migrateLegacyServer()
        Api.baseUrl = server
        Api.passkey = passkey
    }

    private fun loadServers() {
        val raw = prefs.getString("servers", "") ?: ""
        if (raw.isBlank()) return
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return
        val list = ArrayList<ServerProfile>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val p = ServerProfile.fromJson(o)
            if (p.id.isNotEmpty() && p.url.isNotEmpty()) list.add(p)
        }
        servers = list
    }

    private fun persistServers() {
        val arr = JSONArray()
        servers.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("servers", arr.toString()).apply()
    }

    /** 老版本只有一个 server/passkey，迁移成一条记录 */
    private fun migrateLegacyServer() {
        loadServers()
        val legacyUrl = prefs.getString("server", "") ?: ""
        if (servers.isEmpty() && legacyUrl.isNotEmpty()) {
            val p = ServerProfile(
                id = "s" + System.currentTimeMillis(),
                name = legacyUrl.substringAfter("://", legacyUrl).substringBefore("/"),
                url = legacyUrl,
                passkey = prefs.getString("passkey", "") ?: "",
                version = prefs.getString("version", "") ?: "",
            )
            servers = listOf(p)
            activeServerId = p.id
            prefs.edit().putString("active_server_id", p.id).apply()
            persistServers()
        }
    }

    fun updateThemeMode(mode: String) {
        themeMode = mode
        prefs.edit().putString("theme_mode", mode).apply()
    }

    private fun normalizeServer(raw: String): String {
        val t = raw.trim().trimEnd('/')
        if (t.isEmpty()) return ""
        return if (t.startsWith("http://") || t.startsWith("https://")) t else "http://$t"
    }

    private fun isAuthError(e: Exception): Boolean {
        val msg = e.message ?: ""
        return msg.contains("密钥")
    }

    private fun hostOf(url: String): String = url.substringAfter("://", url).substringBefore("/")

    suspend fun connect(serverRaw: String, key: String, name: String? = null): String? = withContext(Dispatchers.IO) {
        val s = normalizeServer(serverRaw)
        if (s.isEmpty()) return@withContext "请输入服务器地址"
        try {
            // 探活走 baseOverride/keyOverride，不动全局 Api.baseUrl —— 否则并发的 8s 轮询会拿新地址+旧密钥去请求，误判 401 被登出
            val v = Api.pingVersionAt(s, key)
            if (v.isEmpty()) throw ApiException("服务器没有返回版本信息")
            val label = name?.trim().orEmpty().ifEmpty { hostOf(s) }
            val existing = servers.firstOrNull { it.url == s }
            val profile = existing?.copy(name = label, passkey = key, version = v.take(60))
                ?: ServerProfile(
                    id = "s" + System.currentTimeMillis(),
                    name = label,
                    url = s,
                    passkey = key,
                    version = v.take(60),
                )
            servers = if (existing != null) servers.map { if (it.id == existing.id) profile else it }
            else servers + profile
            activeServerId = profile.id
            persistServers()
            prefs.edit()
                .putString("server", s)
                .putString("passkey", key)
                .putString("version", v.take(60))
                .putString("active_server_id", profile.id)
                .apply()
            server = s
            passkey = key
            version = v.take(60)
            Api.baseUrl = s
            Api.passkey = key
            loggedIn = true
            // 换成（或重新连上）服务器后，上一台的房间/队列/预设/目录缓存全部作废，重新拉首屏
            clearServerData()
            lastPingAt = 0
            refreshRooms(true)
            warmToolCaches()
            null
        } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
            e.message ?: "连接失败"
        }
    }

    private fun clearServerData() {
        serverEpoch += 1
        rooms = emptyList()
        roomsLoaded = false
        history = emptyList()
        tasks = emptyList()
        tasksLoaded = false
        filesSelectMode = false
        selectedPaths = emptySet()
        filesScrollIndex = 0
        filesScrollOffset = 0
        dirCache.clear()
        dirFetches.values.forEach { it.cancel() }
        dirFetches.clear()
        prefetchJob?.cancel()
        filesNavToken += 1
        filesView = FilesView.Loading(null)
        filesRootPath = null
        filesError = null
        filesQuery = ""
        diskSpace = null
        globalConfig = null
        globalConfigError = null
        globalConfigLoading = false
        toolConfigCache = null
        ffPresetCache = null
        danmuPresetCache = null
        biliUsersCache = null
        videoPresetsCache = null
        roomSettingsCache = emptyMap()
        settingsConfig = null
        settingsGlobal = null
        settingsRoomId = null
        listError = null
        listErrorStreak = 0
        tasksError = null
        actionError = null
        settingsError = null
        refreshing = false
        liveCache = emptyMap()
        liveFalseStreak.clear()
    }

    /** 切换到已保存的服务器（切完整个流程，不因页面离开/协程取消而中断） */
    suspend fun switchServer(id: String): String? = kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
        val p = servers.firstOrNull { it.id == id } ?: return@withContext "服务器不存在"
        val prevServer = server
        val prevKey = passkey
        Api.baseUrl = p.url
        Api.passkey = p.passkey
        val v = withContext(Dispatchers.IO) {
            runCatching { Api.pingVersion() }.getOrNull()
        }
        // 离线也允许切过去（页面会显示连不上，方便改设置/等它恢复），不再拦着
        serverStatus = serverStatus + (id to (!v.isNullOrEmpty()))
        clearServerData()
        activeServerId = id
        server = p.url
        passkey = p.passkey
        version = v?.take(60) ?: p.version
        loggedIn = true
        persistServers()
        prefs.edit()
            .putString("server", p.url)
            .putString("passkey", p.passkey)
            .putString("version", v?.take(60) ?: p.version)
            .putString("active_server_id", id)
            .apply()
        serverStatus = serverStatus + (id to (!v.isNullOrEmpty()))
        lastPingAt = 0
        refreshRooms(true)
        warmToolCaches()
        return@withContext null
    }

    fun renameServer(id: String, name: String) {
        val label = name.trim()
        if (label.isEmpty()) return
        servers = servers.map { if (it.id == id) it.copy(name = label) else it }
        persistServers()
    }

    fun removeServer(id: String) {
        val rest = servers.filter { it.id != id }
        servers = rest
        persistServers()
        serverStatus = serverStatus - id
        if (activeServerId == id) {
            val next = rest.firstOrNull()
            if (next == null) {
                logout()
            } else {
                activeServerId = next.id
                server = next.url
                passkey = next.passkey
                version = next.version
                Api.baseUrl = next.url
                Api.passkey = next.passkey
                clearServerData()
                persistServers()
                prefs.edit()
                    .putString("server", next.url)
                    .putString("passkey", next.passkey)
                    .putString("version", next.version)
                    .putString("active_server_id", next.id)
                    .apply()
                // 和 switchServer 一样补上首屏：切到下一台后立刻拉列表+开播信息，不然首页一直没封面
                lastPingAt = 0
                bgScope.launch {
                    refreshRooms(true)
                    warmToolCaches()
                }
            }
        }
    }

    private var lastPingAt = 0L

    /** 检测所有已保存服务器的在线状态（默认 60 秒内不重复检测，避免每次进页面都闪一下） */
    suspend fun pingServers(force: Boolean = false) {
        if (serverChecking) return
        val now = System.currentTimeMillis()
        if (!force && serverStatus.isNotEmpty() && now - lastPingAt < 60_000L) return
        serverChecking = true
        // 保留上一次结果，只把新增/未知的置为检测中
        val prev = serverStatus
        serverStatus = servers.associate { it.id to prev[it.id] }
        try {
            val targets = servers
            coroutineScope {
                targets.forEach { p ->
                    launch {
                        val ok = withContext(Dispatchers.IO) {
                            runCatching { Api.pingVersionAt(p.url, p.passkey).isNotEmpty() }.getOrDefault(false)
                        }
                        withContext(Dispatchers.Main.immediate) {
                            serverStatus = serverStatus + (p.id to ok)
                        }
                    }
                }
            }
        } finally {
            serverChecking = false
            lastPingAt = System.currentTimeMillis()
        }
    }

    suspend fun loadGlobalConfig() {
        val epoch = serverEpoch
        globalConfigLoading = true
        globalConfigError = null
        try {
            val cfg = withContext(Dispatchers.IO) { Api.getConfig() }
            if (epoch == serverEpoch) globalConfig = cfg
        } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
            if (isAuthError(e)) logout() else globalConfigError = e.message ?: "读取配置失败"
        } finally {
            if (epoch == serverEpoch) globalConfigLoading = false
        }
    }

    /** 整份 /config 保存（录制设置页用） */
    suspend fun saveConfig(config: JSONObject): String? {
        globalConfigSaving = true
        globalConfigError = null
        try {
            withContext(Dispatchers.IO) { Api.putConfig(config) }
            globalConfig = config
            toolConfigCache = config
            return null
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isAuthError(e)) logout() else globalConfigError = e.message ?: "保存失败"
            return e.message ?: "保存失败"
        } finally {
            globalConfigSaving = false
        }
    }

    /** 修改 /config 里的单个键（其余键原样回传） */
    suspend fun saveGlobalConfig(key: String, value: Any): Boolean {
        globalConfigSaving = true
        globalConfigError = null
        try {
            return withContext(Dispatchers.IO) {
                val current = JSONObject(Api.getConfig().toString())
                current.put(key, value)
                Api.putConfig(current)
                globalConfig = current
                true
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
            if (isAuthError(e)) logout() else globalConfigError = e.message ?: "保存失败"
            false
        } finally {
            globalConfigSaving = false
        }
        return false
    }

    fun logout() {
        prefs.edit().remove("server").remove("passkey").remove("version").remove("active_server_id").apply()
        server = ""
        passkey = ""
        version = ""
        activeServerId = ""
        Api.baseUrl = ""
        Api.passkey = ""
        // 清掉浮层状态，否则重新登录会直接弹回旧播放器/文本预览
        playerUrl = null
        playerTitle = ""
        textPreviewTitle = null
        textPreviewBody = ""
        danmus = emptyList()
        danmuConnected = false
        clearServerData()
        loggedIn = false
    }

    private var listErrorStreak = 0

    suspend fun refreshRooms(fetchLive: Boolean, silent: Boolean = false) {
        val epoch = serverEpoch
        val mySeq = ++roomsSeq
        if (!silent) {
            refreshing = true
            listError = null
        }
        try {
            val list = withContext(Dispatchers.IO) { Api.listRooms(false) }
            if (epoch != serverEpoch || mySeq != roomsSeq) return
            if (fetchLive) {
                try {
                    val live = withContext(Dispatchers.IO) { Api.liveInfo(list.map { it.id }) }
                    if (epoch != serverEpoch || mySeq != roomsSeq) return
                    // 合并而不是整份替换：live-info 偶发空响应时不要把已缓存的封面/标题/开播状态清掉
                    if (live.isNotEmpty()) liveCache = liveCache + live
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                }
            }
            // 参考上游：录制中 → 直播中 → 监听中 → 已暂停；同组内保持后端顺序（稳定排序，不抖动）
            rooms = list.map { r -> applyLive(r, updateLiving = fetchLive) }.sortedBy { it.visualSortRank }
            roomsLoaded = true
            listErrorStreak = 0
            listError = null
            // 首页/我的页的实时状态：队列任务数 + 服务器磁盘
            try {
                val disk = withContext(Dispatchers.IO) { Api.diskSpace() }
                if (disk != null && epoch == serverEpoch) diskSpace = disk
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
            }
            try {
                val list2 = withContext(Dispatchers.IO) { Api.listTasks() }
                if (epoch == serverEpoch) {
                    tasks = sortTasks(list2)
                    tasksLoaded = true
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isAuthError(e)) {
                logout()
            } else if (!silent) {
                listErrorStreak = 0
                listError = e.message ?: "加载失败"
            } else {
                // 静默轮询偶尔一次网络抖动不弹错误条（连续 2 次才提示），避免老弹“连不上·重试”
                listErrorStreak += 1
                if (listErrorStreak >= 2) listError = e.message ?: "加载失败"
            }
        } finally {
            if (!silent) refreshing = false
        }
    }

    suspend fun startRecord(id: String) = roomAction(id) { Api.startRecord(id) }

    suspend fun stopRecord(id: String) = roomAction(id) { Api.stopRecord(id) }

    suspend fun cutRecord(id: String) = roomAction(id) { Api.cutRecord(id) }

    /** 停止监控：停止录制并把房间置为「已暂停」，下次开播也不再自动录 */
    suspend fun stopMonitoring(id: String) = roomAction(id) {
        runCatching { Api.stopRecord(id) }
        Api.setAutoRecord(id, false)
    }

    /** 开启监控：恢复自动检查开播并自动录制 */
    suspend fun startMonitoring(id: String) = roomAction(id) { Api.setAutoRecord(id, true) }

    /** 跳过本场：只停这次录制，监控保持不变，下场开播仍会自动录 */
    suspend fun skipCurrent(id: String) = roomAction(id) { Api.stopRecord(id) }

    private suspend fun roomAction(id: String, block: () -> Unit) {
        busyRoomId = id
        actionError = null
        try {
            withContext(Dispatchers.IO) { block() }
        } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
            if (isAuthError(e)) logout() else actionError = e.message ?: "操作失败"
        } finally {
            busyRoomId = null
        }
        if (loggedIn) {
            kotlinx.coroutines.delay(600)
            refreshRooms(false, silent = true)
        }
    }

    /** 详情请求序号：房间快速切换时，旧请求晚返回不得覆盖新房间的数据 */
    private var detailLoadToken = 0

    suspend fun loadDetail(id: String, channelId: String, providerId: String) {
        val token = ++detailLoadToken
        val epoch = serverEpoch
        // 进了新房间立刻清掉上一个房间的共享状态，避免详情页先闪一下旧数据
        history = emptyList()
        historyLoading = true
        autoRecord = null
        detailBusy = true
        try {
            val auto = try {
                withContext(Dispatchers.IO) {
                    val cfg = Api.getRecorderConfig(id)
                    !cfg.optBoolean("disableAutoCheck", false)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            if (token != detailLoadToken || epoch != serverEpoch) return
            autoRecord = auto
            val hist = try {
                withContext(Dispatchers.IO) { Api.recordHistory(channelId, providerId) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList()
            }
            if (token != detailLoadToken || epoch != serverEpoch) return
            history = hist
        } finally {
            if (token == detailLoadToken && epoch == serverEpoch) {
                detailBusy = false
                historyLoading = false
            }
        }
    }

    suspend fun setAutoRecord(id: String, value: Boolean) {
        detailBusy = true
        actionError = null
        try {
            withContext(Dispatchers.IO) { Api.setAutoRecord(id, value) }
            autoRecord = value
        } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
            if (isAuthError(e)) logout() else actionError = e.message ?: "操作失败"
        } finally {
            detailBusy = false
        }
        if (loggedIn) refreshRooms(false, silent = true)
    }

    suspend fun deleteRoom(id: String) {
        detailBusy = true
        actionError = null
        try {
            withContext(Dispatchers.IO) { Api.deleteRecorder(id) }
            rooms = rooms.filter { it.id != id }
        } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
            if (isAuthError(e)) logout() else actionError = e.message ?: "删除失败"
        } finally {
            detailBusy = false
        }
    }

    suspend fun resolve(input: String): ResolvedChannel? {
        actionError = null
        return try {
            withContext(Dispatchers.IO) { Api.resolveChannel(input.trim()) }
        } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
            if (isAuthError(e)) logout() else actionError = e.message ?: "解析失败"
            null
        }
    }

    suspend fun addRoom(channel: ResolvedChannel, autoRecord: Boolean): Boolean {
        actionError = null
        return try {
            withContext(Dispatchers.IO) { Api.addRecorder(channel, autoRecord) }
            refreshRooms(true)
            true
        } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
            if (isAuthError(e)) logout() else actionError = e.message ?: "添加失败"
            false
        }
    }

    // ---------------- 队列 ----------------

    private fun applyLive(
        r: com.haoanlan.douyinlive.data.RecorderItem,
        updateLiving: Boolean,
    ): com.haoanlan.douyinlive.data.RecorderItem {
        val info = liveCache[r.channelId]
        val owner = info?.optString("owner", "")?.trim().orEmpty()
        val title = info?.optString("title", "")?.trim().orEmpty()
        val avatar = info?.optString("avatar", "")?.trim().orEmpty()
        val cover = info?.optString("cover", "")?.trim().orEmpty()
        val prevLiving = rooms.firstOrNull { it.channelId == r.channelId }?.living
        val freshLiving = info?.optBoolean("living", false)
        val living = when {
            !updateLiving || freshLiving == null -> prevLiving ?: r.living
            freshLiving -> {
                liveFalseStreak[r.channelId] = 0
                true
            }
            else -> {
                val n = (liveFalseStreak[r.channelId] ?: 0) + 1
                liveFalseStreak[r.channelId] = n
                // 之前是直播中，需要连续 2 次明确 false 才降级
                if ((prevLiving ?: false) && n < 2) true else false
            }
        }
        val baseAvatar = if (avatar.startsWith("http")) avatar else r.avatarUrl
        return r.copy(
            ownerName = if (owner.isNotEmpty() && (r.ownerName.startsWith("直播间 ") || r.ownerName.isBlank())) owner else r.ownerName,
            roomTitle = if (title.isNotEmpty()) title else r.roomTitle,
            living = living,
            avatarUrl = upgradeAvatar(baseAvatar),
            coverUrl = if (cover.startsWith("http")) cover else r.coverUrl,
        )
    }

    private fun upgradeAvatar(url: String?): String? {
        if (url.isNullOrEmpty()) return url
        return if (url.contains("/100x100/")) url.replace("/100x100/", "/720x720/") else url
    }

    private fun sortTasks(list: List<QueueTaskItem>): List<QueueTaskItem> =
        list.sortedWith(
            compareBy<QueueTaskItem> {
                when {
                    it.isRunning -> 0
                    it.isPaused -> 1
                    it.isPending -> 2
                    it.isError -> 3
                    else -> 4
                }
            }.thenByDescending { it.startTimeMs ?: 0L }
        )

    suspend fun refreshTasks(silent: Boolean = true) {
        val epoch = serverEpoch
        if (!silent) tasksError = null
        try {
            val list = withContext(Dispatchers.IO) { Api.listTasks() }
            if (epoch != serverEpoch) return
            tasks = sortTasks(list)
            tasksLoaded = true
            tasksError = null
        } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
            if (isAuthError(e)) logout() else if (!silent) tasksError = e.message ?: "加载队列失败"
        }
    }

    suspend fun taskAction(item: QueueTaskItem, action: String) {
        busyTaskId = item.taskId
        tasksError = null
        try {
            withContext(Dispatchers.IO) {
                when (action) {
                    "pause" -> Api.pauseTask(item.taskId)
                    "resume" -> if (item.isPending) Api.startTask(item.taskId) else Api.resumeTask(item.taskId)
                    "kill" -> Api.cancelTask(item)
                    "restart" -> Api.restartTask(item.taskId)
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
            if (isAuthError(e)) logout() else tasksError = e.message ?: "操作失败"
        } finally {
            busyTaskId = null
        }
        refreshTasks(silent = true)
    }

    suspend fun clearFinishedTasks() {
        val ids = tasks.filter { it.isCompleted || it.isError }.map { it.taskId }
        if (ids.isEmpty()) return
        try {
            withContext(Dispatchers.IO) { Api.removeTasks(ids) }
        } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
            if (isAuthError(e)) logout() else tasksError = e.message ?: "清理失败"
        }
        refreshTasks(silent = true)
    }

    // ---------------- 文件 ----------------

    /** 每次导航自增：只有最新一次 loadFiles 的结果能写 filesView */
    private var filesNavToken = 0

    /** 同一目录的 in-flight 请求合并（预取和手动点击共用同一次请求） */
    private val dirFetches = java.util.concurrent.ConcurrentHashMap<String, Deferred<Pair<ServerFileListing, Long>>>()

    private var prefetchJob: Job? = null

    private fun fetchDir(path: String?): Deferred<Pair<ServerFileListing, Long>> {
        val k = DirCache.key(path)
        dirFetches[k]?.let { if (it.isActive) return it }
        val seq = dirCache.nextSeq()
        val d = bgScope.async(Dispatchers.IO) { Api.listFiles(path) to seq }
        dirFetches[k] = d
        d.invokeOnCompletion { dirFetches.remove(k, d) }
        return d
    }

    /** 空闲 300ms 后只预取下一层（最多 12 个，并发 2），和点击共用 in-flight 请求 */
    private fun schedulePrefetch(listing: ServerFileListing) {
        prefetchJob?.cancel()
        val dirs = listing.files.filter { it.isDirectory }.take(12).map { it.path }
        if (dirs.isEmpty()) return
        prefetchJob = bgScope.launch {
            delay(300)
            val sem = Semaphore(2)
            coroutineScope {
                for (dir in dirs) {
                    launch {
                        if (dirCache.isFresh(dir)) return@launch
                        sem.acquire()
                        try {
                            if (!dirCache.isFresh(dir)) {
                                val (child, seq) = fetchDir(dir).await()
                                dirCache.put(dir, child, seq)
                            }
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (_: Exception) {
                        } finally {
                            sem.release()
                        }
                    }
                }
            }
        }
    }

    /** 写操作（删除、导出、切片）后清缓存：文件列表/上级目录可能是旧数据 */
    fun invalidateFileCaches() {
        dirCache.clear()
        prefetchJob?.cancel()
    }

    /** 加载中/失败时按 path 拼一个可读路径（根目录前缀来自最近一次 listing） */
    fun filesDisplayPath(path: String?): String {
        if (path.isNullOrBlank()) return "录制目录"
        val root = filesRootPath ?: ""
        val rel = if (root.isNotEmpty() && path.startsWith(root)) path.substring(root.length) else path
        val parts = rel.split("/", "\\").filter { it.isNotBlank() }
        return if (parts.isEmpty()) "录制目录" else "录制目录 / " + parts.joinToString(" / ")
    }

    suspend fun loadFiles(path: String?) {
        val epoch = serverEpoch
        filesError = null
        filesQuery = ""
        selectedPaths = emptySet()
        val token = ++filesNavToken
        // 命中缓存：立刻出内容；缓存新鲜（TTL 内）就不再打网络，过期才后台刷新
        val entry = dirCache.entry(path)
        if (entry != null) {
            filesView = FilesView.Ready(path, entry.listing)
            filesRootPath = entry.listing.rootPath
            if (dirCache.isFresh(path)) return
        } else {
            filesView = FilesView.Loading(path)
        }
        try {
            val (listing, seq) = fetchDir(path).await()
            // 旧导航的响应直接丢：不接受乱序结果
            if (epoch != serverEpoch || token != filesNavToken) return
            dirCache.put(path, listing, seq)
            filesRootPath = listing.rootPath
            filesView = FilesView.Ready(path, listing)
            filesError = null
            schedulePrefetch(listing)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isAuthError(e)) {
                logout()
            } else if (epoch == serverEpoch && token == filesNavToken) {
                filesError = e.message ?: "加载文件失败"
                if (filesView is FilesView.Loading) filesView = FilesView.Failed(path)
            }
        }
    }

    suspend fun refreshFiles() {
        val epoch = serverEpoch
        val cur = filesView
        val path = cur.path
        val token = ++filesNavToken
        val keepSelect = filesSelectMode
        try {
            val (listing, seq) = fetchDir(path).await()
            if (epoch != serverEpoch || token != filesNavToken) return
            dirCache.put(path, listing, seq)
            filesRootPath = listing.rootPath
            filesView = FilesView.Ready(path, listing)
            filesError = null
            schedulePrefetch(listing)
            if (!keepSelect) selectedPaths = emptySet()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isAuthError(e)) logout() else if (epoch == serverEpoch && token == filesNavToken) {
                filesError = e.message ?: "加载文件失败"
            }
        }
    }

    suspend fun deleteFiles(files: List<ServerFile>): String? {
        var failed: String? = null
        withContext(Dispatchers.IO) {
            for (f in files) {
                try {
                    Api.deleteFile(f.path)
                } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
                    if (isAuthError(e)) { logout(); return@withContext }
                    failed = e.message ?: "删除失败"
                    break
                }
            }
        }
        selectedPaths = emptySet()
        // 当前目录和上一级都可能变
        dirCache.invalidate(filesView.path)
        dirCache.invalidate((filesView as? FilesView.Ready)?.listing?.parentPath)
        refreshFiles()
        return failed
    }

    suspend fun downloadFile(file: ServerFile): String? = withContext(Dispatchers.IO) {
        try {
            val fileId = Api.createFileDownload(file.path)
            val url = Api.assetsDownloadUrl(fileId)
            val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val name = file.name.replace(Regex("[\\\\/:*?\"<>|]"), "_")
            val req = DownloadManager.Request(Uri.parse(url))
                .setTitle(name)
                .setDescription("录播tools")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "录播tools/$name")
            if (passkey.isNotEmpty()) req.addRequestHeader("Authorization", passkey)
            dm.enqueue(req)
            null
        } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
            if (isAuthError(e)) { logout(); null } else e.message ?: "下载失败"
        }
    }

    // ---------------- 播放 ----------------

    /** 解析往期录播的播放地址：优先走 /common/video（支持 Range 拖动进度），兜底 assets 下载 */
    suspend fun resolveVodUrl(entry: RecordHistoryEntry): String? = withContext(Dispatchers.IO) {
        try {
            val info = runCatching { Api.recordHistoryFileInfo(entry.id) }.getOrNull()
            val path = info?.first ?: entry.videoFilePath
            val fileId = info?.second
            if (!path.isNullOrEmpty()) {
                val viaId = runCatching { Api.applyVideoId(path) }.getOrNull()
                if (!viaId.isNullOrEmpty()) return@withContext viaId
            }
            if (!fileId.isNullOrEmpty()) return@withContext Api.assetsDownloadUrl(fileId)
            actionError = "录像文件不存在"
            null
        } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
            if (isAuthError(e)) logout() else actionError = e.message ?: "无法播放"
            null
        }
    }

    /** 下载往期录播到本机 */
    suspend fun downloadHistoryEntry(entry: RecordHistoryEntry): String? = withContext(Dispatchers.IO) {
        try {
            val info = runCatching { Api.recordHistoryFileInfo(entry.id) }.getOrNull()
            val path = info?.first ?: entry.videoFilePath
            val fid = info?.second ?: throw ApiException("找不到录像文件")
            val url = Api.assetsDownloadUrl(fid)
            val name = (path?.substringAfterLast('/')
                ?: (entry.title.trim().ifEmpty { "录像" } + entry.id.toString() + ".flv"))
                .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val req = DownloadManager.Request(Uri.parse(url))
                .setTitle(name)
                .setDescription("录播tools")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "录播tools/$name")
            if (passkey.isNotEmpty()) req.addRequestHeader("Authorization", passkey)
            dm.enqueue(req)
            null
        } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
            if (isAuthError(e)) { logout(); null } else e.message ?: "下载失败"
        }
    }

    suspend fun prepareVod(entry: RecordHistoryEntry): Boolean = withContext(Dispatchers.IO) {
        try {
            var url: String? = null
            val path = entry.videoFilePath
            if (!path.isNullOrEmpty()) url = Api.applyVideoId(path)
            if (url == null && entry.id > 0) url = Api.recordHistoryFileUrl(entry.id)
            if (url == null) {
                actionError = "找不到录像文件"
                return@withContext false
            }
            playerTitle = entry.dateTitle
            playerUrl = url
            true
        } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
            actionError = e.message ?: "无法播放"
            false
        }
    }

    private fun translateStreamError(msg: String): String {
        val m = msg.trim()
        return when {
            m.isEmpty() -> "获取直播流失败，点重试"
            m.contains("when living", ignoreCase = true) -> "主播当前未在直播（可能刚下播），点重试刷新"
            m.contains("未找到对应的流") -> "暂时没有可用的直播流（可能画质不可用），点重试"
            m.contains("未找到录制器") -> "直播间记录不存在，重新加载看看"
            m.length > 60 -> "获取直播流失败：" + m.take(40) + "…"
            else -> m
        }
    }

    /** 详情页内嵌播放用：只取直播流地址，不切全屏播放器。返回 (地址, 失败原因)，失败原因透传给界面显示 */
    suspend fun fetchLiveStreamUrl(roomId: String): Pair<String?, String?> = withContext(Dispatchers.IO) {
        try {
            Api.liveStreamUrl(roomId) to null
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isAuthError(e)) logout()
            null to translateStreamError(e.message ?: "")
        }
    }

    suspend fun prepareLive(room: RecorderItem): Boolean = withContext(Dispatchers.IO) {
        try {
            val url = Api.liveStreamUrl(room.id)
            if (url == null) {
                actionError = "当前暂无可用直播流"
                return@withContext false
            }
            playerTitle = room.ownerName
            playerUrl = url
            true
        } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
            actionError = e.message ?: "无法播放"
            false
        }
    }

    fun closePlayer() {
        playerUrl = null
    }


    suspend fun openTextPreview(file: ServerFile) {
        val token = ++textPreviewToken
        textPreviewTitle = file.name
        textPreviewBody = "读取中…"
        try {
            val text = withContext(Dispatchers.IO) { Api.previewFileText(file.path) }
            if (token == textPreviewToken) textPreviewBody = text
        } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
            if (token != textPreviewToken) return
            if (isAuthError(e)) logout() else textPreviewBody = e.message ?: "读取失败"
        }
    }

    fun closeTextPreview() {
        textPreviewToken++
        textPreviewTitle = null
        textPreviewBody = ""
    }


    suspend fun openFile(file: ServerFile) {
        if (file.isText) {
            openTextPreview(file)
            return
        }
        actionError = null
        val token = ++playerToken
        try {
            withContext(Dispatchers.IO) {
                val url = Api.applyVideoId(file.path)
                if (token != playerToken) return@withContext
                if (url == null) {
                    actionError = "无法打开视频"
                } else {
                    playerTitle = file.name
                    playerUrl = url
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
     throw e
 } catch (e: Exception) {
            if (token != playerToken) return
            if (isAuthError(e)) logout() else actionError = e.message ?: "无法打开视频"
        }
    }

}
