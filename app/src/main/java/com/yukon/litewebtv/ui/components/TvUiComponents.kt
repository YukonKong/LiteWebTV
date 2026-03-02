package com.yukon.litewebtv.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yukon.litewebtv.Channel
import com.yukon.litewebtv.Program
import com.yukon.litewebtv.ui.theme.*
import kotlinx.coroutines.delay

val NeonBrush = Brush.linearGradient(
    colors = listOf(NeonPurple, NeonRed, NeonPink)
)

@Composable
fun LoadingCurtain(
    isVisible: Boolean,
    channelName: String
) {
    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(initialOffsetY = { -it }, animationSpec = tween(500)),
        exit = slideOutVertically(targetOffsetY = { -it }, animationSpec = tween(600))
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(PureBlack),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "LiteWebTV", fontSize = 48.sp, fontWeight = FontWeight.Bold, color = Color.Transparent,
                    modifier = Modifier.background(NeonBrush, shape = RoundedCornerShape(8.dp)).background(Color.Transparent)
                )
                Text(text = "LiteWebTV", fontSize = 48.sp, fontWeight = FontWeight.Black, color = NeonRed)
                Spacer(modifier = Modifier.height(32.dp))
                CircularProgressIndicator(color = NeonPink, strokeWidth = 4.dp)
                Spacer(modifier = Modifier.height(32.dp))
                Text(text = "正在进入 $channelName ...", fontSize = 24.sp, color = TextPrimary)
            }
        }
    }
}

@Composable
fun ChannelSidebar(
    isVisible: Boolean,
    channels: List<Channel>,
    currentChannelName: String, // 【核心新增】：接收当前播放的频道名
    onChannelSelected: (Channel) -> Unit
) {
    val listState = rememberLazyListState() // 引入列表状态控制器
    val targetFocusRequester = remember { FocusRequester() }

    // 动态计算当前频道的索引位置
    val targetIndex = remember(channels, currentChannelName) {
        channels.indexOfFirst { it.name == currentChannelName }.coerceAtLeast(0)
    }

    LaunchedEffect(isVisible) {
        if (isVisible && channels.isNotEmpty()) {
            // 1. 列表瞬间滚动到目标上方，确保目标进入屏幕渲染区
            val scrollIndex = (targetIndex - 3).coerceAtLeast(0)
            listState.scrollToItem(scrollIndex)

            // 2. 稍微延迟等待 UI 树重组完毕
            delay(150)

            // 3. 精准吸附焦点
            try { targetFocusRequester.requestFocus() } catch (e: Exception) { e.printStackTrace() }
        }
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(300)),
        exit = slideOutHorizontally(targetOffsetX = { -it }, animationSpec = tween(300))
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(300.dp)
                .background(DarkFrostedBackground)
        ) {
            LazyColumn(
                state = listState, // 【核心修改】：绑定控制器
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp)
            ) {
                itemsIndexed(channels) { index, channel ->
                    var isFocused by remember { mutableStateOf(false) }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            // 仅给目标条目挂载焦点请求器
                            .then(if (index == targetIndex) Modifier.focusRequester(targetFocusRequester) else Modifier)
                            .onFocusChanged { isFocused = it.isFocused }
                            .clickable { onChannelSelected(channel) }
                            .background(if (isFocused) FocusBorderLight else Color.Transparent, RoundedCornerShape(8.dp))
                            .border(
                                width = if (isFocused) 2.dp else 0.dp,
                                brush = if (isFocused) NeonBrush else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(16.dp)
                    ) {
                        Text(
                            text = channel.name,
                            color = if (isFocused || index == targetIndex) TextPrimary else TextSecondary,
                            fontSize = 20.sp,
                            fontWeight = if (isFocused || index == targetIndex) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProgramSidebar(
    isVisible: Boolean,
    programs: List<Program>
) {
    val listState = rememberLazyListState()
    val targetFocusRequester = remember { FocusRequester() }

    // 动态计算当前正在播放的节目索引
    val targetIndex = remember(programs) {
        programs.indexOfFirst { it.isPlaying }.coerceAtLeast(0)
    }

    // 注意：这里的 key 必须包含 programs，因为节目单数据是从 JS 异步获取后更新的
    LaunchedEffect(isVisible, programs) {
        if (isVisible && programs.isNotEmpty()) {
            val scrollIndex = (targetIndex - 3).coerceAtLeast(0)
            listState.scrollToItem(scrollIndex)

            delay(150)
            try { targetFocusRequester.requestFocus() } catch (e: Exception) { e.printStackTrace() }
        }
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)),
        exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(350.dp)
                    .background(DarkFrostedBackground)
            ) {
                LazyColumn(
                    state = listState, // 【核心修改】：绑定控制器
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    itemsIndexed(programs) { index, program ->
                        var isFocused by remember { mutableStateOf(false) }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .onFocusChanged { isFocused = it.isFocused }
                                .then(if (index == targetIndex) Modifier.focusRequester(targetFocusRequester) else Modifier)
                                .focusable()
                                .background(if (isFocused) FocusBorderLight else Color.Transparent, RoundedCornerShape(8.dp))
                                .border(
                                    width = if (isFocused) 2.dp else 0.dp,
                                    brush = if (isFocused) NeonBrush else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(16.dp)
                        ) {
                            Column {
                                Text(
                                    text = program.time,
                                    color = if (program.isPlaying) NeonPink else TextHint,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = program.title,
                                    color = if (program.isPlaying) TextPrimary else TextSecondary,
                                    fontSize = 18.sp,
                                    fontWeight = if (program.isPlaying || isFocused) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}