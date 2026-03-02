package com.yukon.litewebtv

import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yukon.litewebtv.engine.LiteWebViewEngine
import com.yukon.litewebtv.ui.components.ChannelSidebar
import com.yukon.litewebtv.ui.components.LoadingCurtain
import com.yukon.litewebtv.ui.components.ProgramSidebar
import com.yukon.litewebtv.ui.theme.LiteWebTVTheme
import com.yukon.litewebtv.ui.theme.PureBlack

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            LiteWebTVTheme {
                val viewModel: MainViewModel = viewModel()

                val isLoading by viewModel.isLoading.collectAsState()
                val currentChannelName by viewModel.currentChannelName.collectAsState()
                val channels by viewModel.channels.collectAsState()
                val programs by viewModel.programs.collectAsState()
                val showChannelSidebar by viewModel.showChannelSidebar.collectAsState()
                val showProgramSidebar by viewModel.showProgramSidebar.collectAsState()

                val rootFocusRequester = remember { FocusRequester() }

                LaunchedEffect(Unit) {
                    rootFocusRequester.requestFocus()
                }

                LaunchedEffect(showChannelSidebar, showProgramSidebar) {
                    if (!showChannelSidebar && !showProgramSidebar) {
                        try { rootFocusRequester.requestFocus() } catch (e: Exception) {}
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PureBlack)
                        .focusRequester(rootFocusRequester)
                        .focusable()
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyUp) {
                                val keyCode = event.nativeKeyEvent.keyCode
                                when (keyCode) {
                                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                                        if (showProgramSidebar) { viewModel.toggleProgramSidebar(false); true }
                                        else if (!showChannelSidebar) { viewModel.toggleChannelSidebar(true); true }
                                        else { viewModel.toggleChannelSidebar(false); true }
                                    }
                                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                        if (showChannelSidebar) { viewModel.toggleChannelSidebar(false); true }
                                        else if (!showProgramSidebar) { viewModel.toggleProgramSidebar(true); true }
                                        else { viewModel.toggleProgramSidebar(false); true }
                                    }
                                    KeyEvent.KEYCODE_DPAD_UP -> {
                                        if (!showChannelSidebar && !showProgramSidebar) {
                                            viewModel.switchChannelOffset(-1)
                                            true
                                        } else false
                                    }
                                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                                        if (!showChannelSidebar && !showProgramSidebar) {
                                            viewModel.switchChannelOffset(1)
                                            true
                                        } else false
                                    }
                                    KeyEvent.KEYCODE_BACK -> {
                                        if (showChannelSidebar) { viewModel.toggleChannelSidebar(false); true }
                                        else if (showProgramSidebar) { viewModel.toggleProgramSidebar(false); true }
                                        else false
                                    }
                                    else -> false
                                }
                            } else false
                        }
                ) {
                    LiteWebViewEngine(
                        modifier = Modifier.fillMaxSize(),
                        url = "https://www.yangshipin.cn/tv/home",
                        jsCommandFlow = viewModel.jsCommand,
                        onPageLoaded = { Log.d("LiteWebTV", "引擎已就绪") },
                        onVideoReady = { viewModel.setVideoReady() },
                        onChannelListExtracted = { viewModel.parseChannelList(it) },
                        onProgramListExtracted = { viewModel.parseProgramList(it) }
                    )

                    ChannelSidebar(
                        isVisible = showChannelSidebar,
                        channels = channels,
                        currentChannelName = currentChannelName, // 补全状态下发
                        onChannelSelected = { channel ->
                            viewModel.switchToChannel(channel)
                        }
                    )

                    ProgramSidebar(isVisible = showProgramSidebar, programs = programs)
                    LoadingCurtain(isVisible = isLoading, channelName = currentChannelName)
                }
            }
        }
    }
}