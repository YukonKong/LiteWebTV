package com.yukon.litewebtv

import android.util.Log
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

data class Channel(val name: String, val domIndex: Int)
data class Program(val time: String, val title: String, val isPlaying: Boolean)

class MainViewModel : ViewModel() {
    private val _isLoading = MutableStateFlow(true)
    val isLoading = _isLoading.asStateFlow()

    private val _currentChannelName = MutableStateFlow("加载中...")
    val currentChannelName = _currentChannelName.asStateFlow()

    private val _channels = MutableStateFlow<List<Channel>>(emptyList())
    val channels = _channels.asStateFlow()

    private val _programs = MutableStateFlow<List<Program>>(emptyList())
    val programs = _programs.asStateFlow()

    private val _showChannelSidebar = MutableStateFlow(false)
    val showChannelSidebar = _showChannelSidebar.asStateFlow()

    private val _showProgramSidebar = MutableStateFlow(false)
    val showProgramSidebar = _showProgramSidebar.asStateFlow()

    // --- 核心：原生到 JS 的指令流通道 ---
    private val _jsCommand = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val jsCommand = _jsCommand.asSharedFlow()

    // 记录当前频道在列表中的索引，用于快捷上下切台
    private var currentListIndex = 0

    fun setVideoReady() {
        _isLoading.value = false // 收到 JS 出帧信号，收起幕布
    }

    fun parseChannelList(jsonString: String) {
        try {
            val list = mutableListOf<Channel>()
            val array = JSONArray(jsonString)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(Channel(obj.getString("name"), obj.getInt("domIndex")))
            }
            _channels.value = list
            // 首次加载初始化当前频道名
            if (list.isNotEmpty() && _currentChannelName.value == "加载中...") {
                _currentChannelName.value = list[0].name
            }
        } catch (e: Exception) {
            Log.e("MainViewModel", "解析频道列表失败", e)
        }
    }

    fun parseProgramList(jsonString: String) {
        try {
            val list = mutableListOf<Program>()
            val array = JSONArray(jsonString)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(Program(obj.getString("time"), obj.getString("title"), obj.getBoolean("isPlaying")))
            }
            _programs.value = list
        } catch (e: Exception) {
            Log.e("MainViewModel", "解析节目单失败", e)
        }
    }

    fun toggleChannelSidebar(show: Boolean) {
        _showChannelSidebar.value = show
        if (show) _showProgramSidebar.value = false
    }

    fun toggleProgramSidebar(show: Boolean) {
        _showProgramSidebar.value = show
        if (show) {
            _showChannelSidebar.value = false
            // 每次打开节目单，都主动呼叫 JS 重新抓取最新数据
            _jsCommand.tryEmit("window.LiteWebTV.extractPrograms();")
        }
    }

    // --- 遥控器快捷切台逻辑 (上/下 键触发) ---
    fun switchChannelOffset(offset: Int) {
        val list = _channels.value
        if (list.isEmpty()) return

        currentListIndex += offset
        // 循环首尾衔接
        if (currentListIndex < 0) currentListIndex = list.size - 1
        if (currentListIndex >= list.size) currentListIndex = 0

        switchToChannel(list[currentListIndex], currentListIndex)
    }

    // --- 频道列表精确切台逻辑 (侧边栏点击触发) ---
    fun switchToChannel(channel: Channel, listIndex: Int? = null) {
        if (listIndex != null) {
            currentListIndex = listIndex
        } else {
            currentListIndex = _channels.value.indexOf(channel).takeIf { it >= 0 } ?: 0
        }

        // 1. 更新 UI 状态
        _currentChannelName.value = channel.name
        _isLoading.value = true // 下降加载幕布，遮盖黑屏
        _showChannelSidebar.value = false // 自动收起侧边栏

        // 2. 发送指令给底层 Web 引擎模拟点击
        _jsCommand.tryEmit("window.LiteWebTV.switchChannel(${channel.domIndex});")
    }
}