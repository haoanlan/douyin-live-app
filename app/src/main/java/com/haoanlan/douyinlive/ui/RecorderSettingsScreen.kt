package com.haoanlan.douyinlive.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haoanlan.douyinlive.AppController
import com.haoanlan.douyinlive.net.Api
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import androidx.activity.compose.BackHandler
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.LocalDismissState
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

private enum class FieldKind { SWITCH, INVERTED_SWITCH, SELECT, TEXT, PASSWORD, NUMBER }

private data class RecField(
    val path: String,
    val label: String,
    val kind: FieldKind,
    val desc: String = "",
    val options: List<Pair<String, String>> = emptyList(),
    val min: Int = 0,
    val max: Int = 99999,
    val step: Int = 1,
    val unit: String = "",
    val defaultInt: Int = 0,
    val numericOption: Boolean = false,
)

private data class RecTab(val label: String, val fields: List<RecField>)

private val videoFormatOptions = listOf(
    "auto" to "自动", "ts" to "TS", "mkv" to "MKV", "flv" to "FLV", "mp4" to "MP4",
)
private val recorderTypeOptions = listOf(
    "auto" to "自动", "ffmpeg" to "ffmpeg优先", "mesio" to "mesio优先", "bililive" to "录播姬引擎优先",
)
private val debugLevelOptions = listOf(
    "none" to "关闭", "basic" to "基础", "verbose" to "详细",
)
private val douyinQualityOptions = listOf(
    "origin" to "原画", "uhd" to "蓝光", "hd" to "超清", "sd" to "高清", "ld" to "标清",
    "ao" to "音频流", "real_origin" to "真原画",
)
private val douyinFormatOptions = listOf(
    "auto" to "自动", "flv" to "优先flv", "hls" to "优先hls", "flv_only" to "强制flv", "hls_only" to "强制hls",
)
private val douyinApiOptions = listOf(
    "random" to "随机", "web" to "web接口", "mobile" to "mobile接口",
    "webHTML" to "直播html解析", "userHTML" to "用户html解析", "balance" to "测试：负载均衡",
)
private val cookieModeOptions = listOf(
    "all" to "全部", "stream" to "仅直播流", "danma" to "仅弹幕",
)
private val biliQualityOptions = listOf(
    "25000" to "原画真彩(25000)", "10000" to "原画(10000)", "30000" to "杜比(30000)",
    "20000" to "4K(20000)", "15000" to "2K(15000)", "400" to "蓝光(400)",
    "250" to "超清(250)", "150" to "高清(150)", "80" to "流畅(80)",
)
private val biliFormatOptions = listOf(
    "auto" to "自动", "flv" to "优先flv", "fmp4" to "优先hls(fmp4)", "hls" to "优先hls(ts)",
    "flv_only" to "强制flv", "fmp4_only" to "强制hls(fmp4)", "hls_only" to "强制hls(ts)",
)
private val biliCodecOptions = listOf(
    "auto" to "自动", "avc" to "优先avc", "hevc" to "优先hevc", "av1" to "优先av1",
    "avc_only" to "强制avc", "hevc_only" to "强制hevc", "av1_only" to "强制av1",
)
private val douyuQualityOptions = listOf(
    "0" to "原画", "8" to "蓝光8M", "4" to "蓝光4M", "3" to "超清", "2" to "高清",
)
private val douyuSourceOptions = listOf(
    "auto" to "自动", "scdnctshh" to "线路1(scdnctshh)", "tctc-h5" to "线路4(tctc-h5)",
    "tct-h5" to "线路5(tct-h5)", "ali-h5" to "线路6(ali-h5)", "hw-h5" to "线路7(hw-h5)",
    "hs-h5" to "线路13(hs-h5)",
)
private val douyuApiOptions = listOf("auto" to "自动", "newAPI" to "新接口", "oldAPI" to "旧接口")
private val douyuCodecOptions = listOf("auto" to "自动", "avc" to "优先avc", "hevc" to "优先hevc")
private val huyaQualityOptions = listOf(
    "0" to "原画", "-1" to "真原画", "20000" to "蓝光20M", "10000" to "蓝光10M",
    "8000" to "蓝光8M", "4000" to "蓝光4M", "2000" to "超清", "500" to "流畅",
    "14100" to "2K HDR", "14000" to "2K", "4200" to "HDR(10M)",
)
private val huyaSourceOptions = listOf(
    "auto" to "自动", "AL" to "阿里(AL)", "TX" to "腾讯(TX)", "HW" to "华为(HW)",
    "HS" to "火山(HS)", "WS" to "网宿(WS)", "AL13" to "阿里13(AL13)", "TX15" to "腾讯15(TX15)",
    "HW16" to "华为16(HW16)", "HYZJ" to "虎牙自建(HYZJ)",
)
private val huyaApiOptions = listOf("auto" to "自动", "web" to "web", "mp" to "mp", "wup" to "wup")
private val tiktokQualityOptions = listOf(
    "origin" to "原画", "uhd" to "蓝光", "hd" to "超清", "sd" to "高清", "ld" to "标清", "ao" to "音频流",
)
private val tiktokApiOptions = listOf(
    "auto" to "自动", "random" to "随机", "web" to "web接口", "webHTML" to "直播html解析",
)

private fun numFields(prefix: String) = listOf(
    RecField("$prefix.checkInterval", "录制检查间隔", FieldKind.NUMBER, "留空继承全局", min = 10, step = 10, unit = "秒", defaultInt = 30),
    RecField("$prefix.maxThreadCount", "并发数", FieldKind.NUMBER, "留空继承全局", min = 1, max = 10, step = 1, unit = "个", defaultInt = 2),
    RecField("$prefix.waitTime", "等待时间", FieldKind.NUMBER, "留空继承全局", min = 0, step = 1, unit = "毫秒", defaultInt = 500),
)

private val recTabs: List<RecTab> = listOf(
    RecTab(
        "基础",
        listOf(
            RecField("recorder.savePath", "保存文件夹", FieldKind.TEXT, "录制文件保存目录（服务器路径）"),
            RecField("recorder.nameRule", "文件命名规则", FieldKind.TEXT),
            RecField("recorder.checkInterval", "录制检查间隔", FieldKind.NUMBER, "太快容易被风控", min = 10, step = 10, unit = "秒", defaultInt = 30),
            RecField("recorder.maxThreadCount", "并发数", FieldKind.NUMBER, min = 1, max = 10, step = 1, unit = "个", defaultInt = 2),
            RecField("recorder.waitTime", "等待时间", FieldKind.NUMBER, min = 0, step = 1, unit = "毫秒", defaultInt = 500),
            RecField("recorder.segment", "分段", FieldKind.TEXT, "分钟；0 不分段；可写 B/KB/MB/GB 按大小"),
            RecField("recorder.saveCover", "保存封面", FieldKind.SWITCH),
            RecField("recorder.convert2Mp4", "转封装为 MP4", FieldKind.SWITCH, "录制完成后转 mp4 并删除原始文件"),
            RecField("recorder.videoFormat", "视频格式", FieldKind.SELECT, options = videoFormatOptions),
            RecField("recorder.recorderType", "录制器", FieldKind.SELECT, "影响最底层录制", options = recorderTypeOptions),
            RecField("recorder.qualityRetry", "流匹配重试次数", FieldKind.NUMBER, "-1 为强制匹配", min = -1, step = 1),
            RecField("recorder.recordRetryImmediately", "录制结束立即重试", FieldKind.SWITCH),
            RecField("recorder.debugLevel", "调试等级", FieldKind.SELECT, options = debugLevelOptions),
            RecField("recorder.disableProvideCommentsWhenRecording", "弹幕录制", FieldKind.INVERTED_SWITCH, "关闭后不录制弹幕"),
            RecField("recorder.saveGiftDanma", "保存礼物", FieldKind.SWITCH),
            RecField("recorder.saveSCDanma", "高能弹幕(SC)", FieldKind.SWITCH),
            RecField("recorder.useServerTimestamp", "服务端时间戳", FieldKind.SWITCH, "使用服务端返回的弹幕时间戳"),
            RecField("recorder.saveDanmaStats2DB", "弹幕统计入库", FieldKind.SWITCH),
            RecField("trash", "删除文件到回收站", FieldKind.SWITCH, "浏览器端删除文件时先进回收站"),
        ),
    ),
    RecTab(
        "抖音",
        listOf(
            RecField("recorder.douyin.quality", "画质", FieldKind.SELECT, options = douyinQualityOptions),
            RecField("recorder.douyin.formatName", "流格式", FieldKind.SELECT, options = douyinFormatOptions),
            RecField("recorder.douyin.api", "请求接口", FieldKind.SELECT, options = douyinApiOptions),
            RecField("recorder.douyin.cookie", "Cookie", FieldKind.PASSWORD, "mobile 接口时 Cookie 不生效"),
            RecField("recorder.douyin.cookieMode", "Cookie 模式", FieldKind.SELECT, options = cookieModeOptions),
            RecField("recorder.douyin.doubleScreen", "双屏直播流", FieldKind.SWITCH, "双屏直播使用拼接的流"),
        ) + numFields("recorder.douyin"),
    ),
    RecTab(
        "B站",
        listOf(
            RecField("recorder.bilibili.quality", "画质", FieldKind.SELECT, options = biliQualityOptions, numericOption = true),
            RecField("recorder.bilibili.formatName", "流格式", FieldKind.SELECT, options = biliFormatOptions),
            RecField("recorder.bilibili.codecName", "流编码", FieldKind.SELECT, options = biliCodecOptions),
            RecField("recorder.bilibili.useM3U8Proxy", "避免 hls 自动分段", FieldKind.SWITCH),
            RecField("recorder.bilibili.customHost", "自定义 Host", FieldKind.TEXT, "留空用 B 站原始 host"),
            RecField("recorder.bilibili.segmentOnTitleChange", "标题变更时分段", FieldKind.SWITCH),
            RecField("recorder.bilibili.useBatchQuery", "批量检查直播状态", FieldKind.SWITCH, "直播多时可减少风控"),
        ) + numFields("recorder.bilibili"),
    ),
    RecTab(
        "斗鱼",
        listOf(
            RecField("recorder.douyu.quality", "画质", FieldKind.SELECT, options = douyuQualityOptions, numericOption = true),
            RecField("recorder.douyu.source", "线路", FieldKind.SELECT, options = douyuSourceOptions),
            RecField("recorder.douyu.api", "请求接口", FieldKind.SELECT, options = douyuApiOptions),
            RecField("recorder.douyu.codecName", "流编码", FieldKind.SELECT, options = douyuCodecOptions),
        ) + numFields("recorder.douyu"),
    ),
    RecTab(
        "虎牙",
        listOf(
            RecField("recorder.huya.quality", "画质", FieldKind.SELECT, options = huyaQualityOptions, numericOption = true),
            RecField("recorder.huya.formatName", "流格式", FieldKind.SELECT, options = douyinFormatOptions),
            RecField("recorder.huya.source", "线路", FieldKind.SELECT, options = huyaSourceOptions),
            RecField("recorder.huya.api", "请求接口", FieldKind.SELECT, options = huyaApiOptions),
        ) + numFields("recorder.huya"),
    ),
    RecTab(
        "小红书",
        listOf(
            RecField("recorder.xhs.cookie", "Cookie", FieldKind.PASSWORD, "用于自动监听"),
        ) + numFields("recorder.xhs"),
    ),
    RecTab(
        "TikTok",
        listOf(
            RecField("recorder.tiktok.quality", "画质", FieldKind.SELECT, options = tiktokQualityOptions),
            RecField("recorder.tiktok.formatName", "流格式", FieldKind.SELECT, options = douyinFormatOptions),
            RecField("recorder.tiktok.codecName", "流编码", FieldKind.SELECT, options = biliCodecOptions),
            RecField("recorder.tiktok.api", "请求接口", FieldKind.SELECT, options = tiktokApiOptions),
            RecField("recorder.tiktok.cookie", "Cookie", FieldKind.PASSWORD, "年龄限制/风控时填写"),
            RecField("recorder.tiktok.proxy", "代理", FieldKind.TEXT, "例如 http://127.0.0.1:7890"),
        ) + numFields("recorder.tiktok"),
    ),
)

private fun recGet(cfg: JSONObject, path: String): Any? {
    var cur: Any? = cfg
    for (k in path.split(".")) {
        val obj = cur as? JSONObject ?: return null
        if (!obj.has(k) || obj.isNull(k)) return null
        cur = obj.opt(k)
    }
    return cur
}

private fun recBool(cfg: JSONObject, path: String, def: Boolean): Boolean = when (val v = recGet(cfg, path)) {
    is Boolean -> v
    is Number -> v.toInt() != 0
    is String -> v == "true" || v == "1"
    else -> def
}

private fun recStr(cfg: JSONObject, path: String): String = when (val v = recGet(cfg, path)) {
    null -> ""
    is String -> v
    else -> v.toString()
}

private fun recNumOrNull(cfg: JSONObject, path: String): Int? = when (val v = recGet(cfg, path)) {
    is Number -> v.toInt()
    is String -> v.toIntOrNull()
    else -> null
}

private fun recSet(cfg: JSONObject, path: String, value: Any): JSONObject {
    val copy = JSONObject(cfg.toString())
    val keys = path.split(".")
    var cur = copy
    for (i in 0 until keys.size - 1) {
        val next = cur.optJSONObject(keys[i]) ?: JSONObject().also { cur.put(keys[i], it) }
        cur = next
    }
    cur.put(keys.last(), value)
    return copy
}

@Composable
fun RecorderSettingsScreen(controller: AppController, onBack: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    val backIcon = MiuixIcons.Symbol.ChevronBackward.toImageVector()
    val cachedCfg = controller.toolConfigCache ?: controller.globalConfig
    var cfg by remember { mutableStateOf<JSONObject?>(cachedCfg?.let { JSONObject(it.toString()) }) }
    var dirty by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var savedMsg by remember { mutableStateOf<String?>(null) }
    var savedOk by remember { mutableStateOf(true) }
    var tabIndex by remember { mutableIntStateOf(0) }
    val settingsScroll = rememberScrollState()
    var pickerField by remember { mutableStateOf<RecField?>(null) }
    var confirmLeave by remember { mutableStateOf(false) }

    // 有未保存修改时拦截返回，别静默丢掉
    BackHandler(enabled = dirty) { confirmLeave = true }
    // 切 Tab 回到顶部，别继承上一个 Tab 的滚动位置
    LaunchedEffect(tabIndex) { settingsScroll.scrollTo(0) }

    LaunchedEffect(Unit) {
        try {
            // 先用缓存立刻渲染；后台再拉最新配置（用户没改过才更新，避免覆盖正在编辑的内容）
            val fresh = withContext(Dispatchers.IO) { Api.getConfig() }
            if (fresh.length() > 0 && !dirty) cfg = fresh
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (cfg == null) loadError = e.message ?: "读取配置失败"
        }
    }

    Scaffold(
        containerColor = colors.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .statusBarsPadding()
                    .padding(start = 8.dp, end = 16.dp, top = 4.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(onClick = { if (dirty) confirmLeave = true else onBack() }) {
                    Image(
                        imageVector = backIcon,
                        contentDescription = "返回",
                        colorFilter = ColorFilter.tint(colors.onSurface),
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "录制设置", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                    Text(
                        text = "大部分设置需重新开始一次录制才生效",
                        fontSize = 11.sp,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                savedMsg?.let { msg ->
                    Text(
                        text = msg,
                        fontSize = 12.sp,
                        color = if (savedOk) Color(0xFF10B981) else colors.error,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                MiuixButton(
                    onClick = {
                        val c = cfg ?: return@MiuixButton
                        if (saving) return@MiuixButton
                        saving = true
                        savedMsg = null
                        scope.launch {
                            val err = controller.saveConfig(c)
                            saving = false
                            savedOk = err == null
                            if (err == null) dirty = false
                            savedMsg = err ?: "已保存（大部分设置需重新开始录制才生效）"
                        }
                    },
                    enabled = !saving && cfg != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = if (saving) "保存中…" else "保存",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .padding(bottom = padding.calculateBottomPadding())
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                recTabs.forEachIndexed { i, t ->
                    val selected = i == tabIndex
                    Text(
                        text = t.label,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) colors.onPrimary else colors.onSurfaceVariantSummary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) colors.primary else colors.surfaceContainerHigh)
                            .clickable {
                                tabIndex = i
                                pickerField = null
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
            val c = cfg
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when {
                c == null && loadError == null -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "正在读取配置…", fontSize = 13.sp, color = colors.onSurfaceVariantSummary)
                }
                c == null -> Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(text = loadError ?: "读取配置失败", fontSize = 13.sp, color = colors.error)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "点击重试",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                loadError = null
                                scope.launch {
                                    try {
                                        cfg = withContext(Dispatchers.IO) { Api.getConfig() }
                                    } catch (e: kotlinx.coroutines.CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        loadError = e.message ?: "读取配置失败"
                                    }
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                else -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .fadingTopEdge(settingsScroll, 26.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(settingsScroll),
                    ) {
                    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                            recTabs[tabIndex].fields.forEachIndexed { idx, field ->
                                if (idx > 0) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(colors.surfaceContainerHigh),
                                    )
                                }
                                RecFieldRow(
                                    field = field,
                                    cfg = c,
                                    onOpenPicker = { pickerField = field },
                                    onChange = {
                                        cfg = it
                                        dirty = true
                                    },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    }
                }
            }
            }
        }
    }

    pickerField?.let { field ->
        WindowDialog(
            show = true,
            title = field.label,
            summary = null,
            insideMargin = DpSize(22.dp, 16.dp),
            onDismissRequest = { pickerField = null },
            onDismissFinished = { pickerField = null },
        ) {
            val dismiss = LocalDismissState.current
            val current = cfg?.let { recStr(it, field.path) } ?: ""
            Column {
            Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                field.options.forEach { (value, label) ->
                    val selected = value == current
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) colors.primary.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable {
                                val cur = cfg
                                if (cur != null) {
                                    val v: Any = if (field.numericOption) value.toIntOrNull() ?: value else value
                                    cfg = recSet(cur, field.path, v)
                                    dirty = true
                                }
                                pickerField = null
                                dismiss?.invoke()
                            }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) colors.primary else colors.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (selected) {
                            Text(text = "✓", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.primary)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            MiuixButton(
                onClick = { pickerField = null; dismiss?.invoke() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    color = colors.surfaceContainerHigh,
                    contentColor = colors.onSurfaceContainer,
                ),
                insideMargin = PaddingValues(vertical = 10.dp, horizontal = 12.dp),
            ) { Text(text = "取消", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }

    if (confirmLeave) {
        WindowDialog(
            show = true,
            title = "有未保存的修改",
            summary = "离开后本次修改会丢失",
            insideMargin = DpSize(22.dp, 16.dp),
            onDismissRequest = { confirmLeave = false },
            onDismissFinished = { confirmLeave = false },
        ) {
            val dismiss = LocalDismissState.current
            Column {
                MiuixButton(
                    onClick = {
                        confirmLeave = false
                        dismiss?.invoke()
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(vertical = 10.dp, horizontal = 12.dp),
                ) { Text(text = "放弃修改", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                Spacer(Modifier.height(10.dp))
                MiuixButton(
                    onClick = { confirmLeave = false; dismiss?.invoke() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        color = colors.surfaceContainerHigh,
                        contentColor = colors.onSurfaceContainer,
                    ),
                    insideMargin = PaddingValues(vertical = 10.dp, horizontal = 12.dp),
                ) { Text(text = "继续编辑", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun RecFieldRow(
    field: RecField,
    cfg: JSONObject,
    onOpenPicker: () -> Unit,
    onChange: (JSONObject) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    when (field.kind) {
        FieldKind.SWITCH, FieldKind.INVERTED_SWITCH -> {
            val raw = recBool(cfg, field.path, false)
            val checked = if (field.kind == FieldKind.INVERTED_SWITCH) !raw else raw
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = field.label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
                    if (field.desc.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(text = field.desc, fontSize = 11.sp, color = colors.onSurfaceVariantSummary)
                    }
                }
                Switch(
                    checked = checked,
                    onCheckedChange = { v ->
                        val stored = if (field.kind == FieldKind.INVERTED_SWITCH) !v else v
                        onChange(recSet(cfg, field.path, stored))
                    },
                )
            }
        }
        FieldKind.SELECT -> {
            val cur = recStr(cfg, field.path)
            val label = field.options.firstOrNull { it.first == cur }?.second ?: (cur.ifEmpty { "未设置" })
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenPicker() }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = field.label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
                    if (field.desc.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(text = field.desc, fontSize = 11.sp, color = colors.onSurfaceVariantSummary)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(text = label, fontSize = 13.sp, color = colors.primary)
                Spacer(Modifier.width(2.dp))
                Image(
                    painter = androidx.compose.ui.res.painterResource(com.composables.icons.tabler.outline.R.drawable.tabler_ic_chevron_right_outline),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colors.onSurfaceVariantSummary),
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        FieldKind.NUMBER -> {
            val present = recNumOrNull(cfg, field.path)
            val shown = present?.toString() ?: "继承"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = field.label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
                    if (field.desc.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(text = field.desc, fontSize = 11.sp, color = colors.onSurfaceVariantSummary)
                    }
                }
                RecStepChip("−") {
                    val cur = present ?: field.defaultInt
                    val next = (cur - field.step).coerceIn(field.min, field.max)
                    onChange(recSet(cfg, field.path, next))
                }
                Text(
                    text = shown,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (present == null) colors.onSurfaceVariantSummary else colors.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .width(52.dp)
                        .padding(horizontal = 4.dp),
                )
                RecStepChip("+") {
                    val cur = present ?: field.defaultInt
                    val next = (cur + field.step).coerceIn(field.min, field.max)
                    onChange(recSet(cfg, field.path, next))
                }
            }
        }
        FieldKind.TEXT, FieldKind.PASSWORD -> {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                Text(text = field.label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
                if (field.desc.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(text = field.desc, fontSize = 11.sp, color = colors.onSurfaceVariantSummary)
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceContainerHigh)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    val value = recStr(cfg, field.path)
                    BasicTextField(
                        value = value,
                        onValueChange = { onChange(recSet(cfg, field.path, it)) },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 14.sp, color = colors.onSurface),
                        cursorBrush = SolidColor(colors.primary),
                        visualTransformation = if (field.kind == FieldKind.PASSWORD) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (value.isEmpty()) {
                                    Text(text = "未设置", fontSize = 14.sp, color = colors.onSurfaceVariantSummary)
                                }
                                inner()
                            }
                        },
                    )
                }
            }
        }
    }
}


@Composable
private fun RecStepChip(text: String, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(colors.surfaceContainerHigh)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
    }
}
