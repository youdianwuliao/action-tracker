package com.qipaishi.actiontracker

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qipaishi.actiontracker.data.FrameRecord
import com.qipaishi.actiontracker.data.SessionWithFrames
import com.qipaishi.actiontracker.replay.ReplayViewModel

@Composable
fun ReplayScreen(sessionId: String, viewModel: ReplayViewModel, onBack: () -> Unit) {
    val session by viewModel.session.collectAsState()
    val currentFrame by viewModel.currentFrame.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val progress by viewModel.progress.collectAsState()

    LaunchedEffect(sessionId) { viewModel.loadSession(sessionId) }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF1A1A2E))) {
        // 顶部
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← 返回", color = Color.White) }
            Text(session?.session?.name ?: "回放", color = Color.White, fontWeight = FontWeight.Bold)
            Text("${(progress * 100).toInt()}%", color = Color.White.copy(alpha = 0.6f))
        }

        // 主画面
        Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black)) {
            // 当前操作信息
            currentFrame?.let { frame ->
                Column(modifier = Modifier.align(Alignment.Center).padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🎯 ${frame.app}", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(frame.action, color = Color(0xFF00D4AA), fontSize = 20.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("${frame.elapsed / 1000}.${(frame.elapsed % 1000) / 100}s",
                        color = Color.White.copy(alpha = 0.5f), fontSize = 14.sp)
                }
            }

            // 触摸轨迹
            Canvas(modifier = Modifier.fillMaxSize()) {
                currentFrame?.let { frame ->
                    if (frame.touches.isNotEmpty()) {
                        val parts = frame.touches.split(";")
                        parts.forEach { touch ->
                            val coords = touch.split(",")
                            if (coords.size == 2) {
                                val x = coords[0].toFloatOrNull() ?: 0f
                                val y = coords[1].toFloatOrNull() ?: 0f
                                drawCircle(Color.Red.copy(alpha = 0.5f), radius = 25f,
                                    center = Offset(x % size.width, y % size.height))
                            }
                        }
                    }
                }
            }
        }

        // 进度条
        Slider(
            value = progress,
            onValueChange = { viewModel.seekTo(it) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF00D4AA),
                activeTrackColor = Color(0xFF00D4AA)
            )
        )

        // 控制按钮
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly) {
            IconButton(onClick = { viewModel.stepBack() }) {
                Text("⏮", color = Color.White, fontSize = 24.sp)
            }
            IconButton(onClick = { viewModel.togglePlay() }) {
                Text(if (isPlaying) "⏸" else "▶️", color = Color(0xFF00D4AA), fontSize = 32.sp)
            }
            IconButton(onClick = { viewModel.stepForward() }) {
                Text("⏭", color = Color.White, fontSize = 24.sp)
            }
        }

        // 底部时间线
        LazyRow(modifier = Modifier.fillMaxWidth().height(50.dp).padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            items(session?.frames ?: emptyList()) { frame ->
                Box(modifier = Modifier.width(6.dp).height(40.dp)
                    .background(
                        if (frame == currentFrame) Color(0xFF00D4AA)
                        else Color.White.copy(alpha = 0.3f),
                        RoundedCornerShape(2.dp)
                    ).clickable { viewModel.jumpTo(frame) })
            }
        }
    }
}