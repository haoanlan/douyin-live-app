package com.haoanlan.douyinlive

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.haoanlan.douyinlive.data.RecordHistoryEntry
import com.haoanlan.douyinlive.data.RecorderItem
import com.haoanlan.douyinlive.data.ResolvedChannel
import com.haoanlan.douyinlive.net.Api
import com.haoanlan.douyinlive.net.ApiException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppController(app: Application) {
    private val prefs = app.getSharedPreferences("douyinlive", Context.MODE_PRIVATE)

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

    init {
        Api.baseUrl = server
        Api.passkey = passkey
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

    suspend fun connect(serverRaw: String, key: String): String? = withContext(Dispatchers.IO) {
        val s = normalizeServer(serverRaw)
        if (s.isEmpty()) return@withContext "请输入服务器地址"
        val prevServer = server
        val prevKey = passkey
        Api.baseUrl = s
        Api.passkey = key
        try {
            val v = Api.pingVersion()
            if (v.isEmpty()) throw ApiException("服务器没有返回版本信息")
            prefs.edit().putString("server", s).putString("passkey", key).putString("version", v).apply()
            server = s
            passkey = key
            version = v.take(60)
            loggedIn = true
            null
        } catch (e: Exception) {
            Api.baseUrl = prevServer
            Api.passkey = prevKey
            e.message ?: "连接失败"
        }
    }

    fun logout() {
        prefs.edit().remove("server").remove("passkey").remove("version").apply()
        server = ""
        passkey = ""
        version = ""
        Api.baseUrl = ""
        Api.passkey = ""
        rooms = emptyList()
        roomsLoaded = false
        loggedIn = false
    }

    suspend fun refreshRooms(fetchLive: Boolean, silent: Boolean = false) {
        if (!silent) refreshing = true
        listError = null
        try {
            val list = withContext(Dispatchers.IO) { Api.listRooms(fetchLive) }
            rooms = list.sortedBy { it.visualSortRank }
            roomsLoaded = true
        } catch (e: Exception) {
            if (isAuthError(e)) logout() else listError = e.message ?: "加载失败"
        } finally {
            refreshing = false
        }
    }

    suspend fun startRecord(id: String) = roomAction(id) { Api.startRecord(id) }

    suspend fun stopRecord(id: String) = roomAction(id) { Api.stopRecord(id) }

    private suspend fun roomAction(id: String, block: () -> Unit) {
        busyRoomId = id
        actionError = null
        try {
            withContext(Dispatchers.IO) { block() }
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

    suspend fun loadDetail(id: String, channelId: String, providerId: String) {
        detailBusy = true
        try {
            autoRecord = withContext(Dispatchers.IO) {
                val cfg = Api.getRecorderConfig(id)
                !cfg.optBoolean("disableAutoCheck", false)
            }
        } catch (e: Exception) {
            autoRecord = null
        }
        detailBusy = false
        historyLoading = true
        try {
            history = withContext(Dispatchers.IO) { Api.recordHistory(channelId, providerId) }
        } catch (e: Exception) {
            history = emptyList()
        }
        historyLoading = false
    }

    suspend fun setAutoRecord(id: String, value: Boolean) {
        detailBusy = true
        actionError = null
        try {
            withContext(Dispatchers.IO) { Api.setAutoRecord(id, value) }
            autoRecord = value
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
        } catch (e: Exception) {
            if (isAuthError(e)) logout() else actionError = e.message ?: "添加失败"
            false
        }
    }
}
