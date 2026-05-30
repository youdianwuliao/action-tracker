package com.qipaishi.actiontracker

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.room.Room
import com.qipaishi.actiontracker.data.*
import com.qipaishi.actiontracker.export.ExportManager
import com.qipaishi.actiontracker.recorder.ActionRecorder
import com.qipaishi.actiontracker.replay.ReplayViewModel
import com.qipaishi.actiontracker.service.ActionMonitorService
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { AppScreen() } }
    }
}

@Composable
fun AppScreen() {
    val db = remember { Room.databaseBuilder(
        android.app.Application(), AppDatabase::class.java, "action_tracker.db").build() }
    val dao = remember { db.sessionDao() }
    val recorder = remember { ActionRecorder(android.app.Application()) }
    val exportMgr = remember { ExportManager(android.app.Application()) }
    val scope = rememberCoroutineScope()

    var isRecording by remember { mutableStateOf(false) }
    var sessions by remember { mutableStateOf<List<RecordingSession>>(emptyList()) }
    var selectedSession by remember { mutableStateOf<SessionWithFrames?>(null) }
    var showReplay by remember { mutableStateOf(false) }
    var reportText by remember { mutableStateOf("") }
    val replayVM = remember { ReplayViewModel(dao) }

    LaunchedEffect(Unit) {
        sessions = dao.getAllSessions()
        ActionMonitorService.recorder = recorder
    }

    if (showReplay && selectedSession != null) {
        ReplayScreen(
            sessionId = selectedSession!!.session.id,
            viewModel = replayVM,
            onBack = { showReplay = false }
        )
    } else {
        Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp)) {
            // 标题
            Text("📊 行为记录", fontSize = 24.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(16.dp))

            // 录制按钮
            Button(
                onClick = {
                    if (isRecording) {
                        scope.launch {
                            recorder.stop()
                            isRecording = false
                            sessions = dao.getAllSessions()
                        }
                    } else {
                        recorder.start("录制 ${sessions.size + 1}")
                        isRecording = true
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRecording) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    if (isRecording) "⏹ 停止录制" else "🔴 开始录制",
                    fontSize = 18.sp, fontWeight = FontWeight.Bold
                )
            }

            if (isRecording) {
                Text("录制中... 打开其他 APP 开始记录",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
            }

            Spacer(Modifier.height(16.dp))

            // 无障碍服务提示
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(8.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("⚠️ 首次使用需要开启无障碍服务",
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = {
                        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        android.app.Application().startActivity(intent)
                    }) { Text("去设置", fontSize = 13.sp) }
                }
            }

            Spacer(Modifier.height(16.dp))

            // 历史记录
            Text("📁 历史记录", fontSize = 18.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(8.dp))

            if (sessions.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text("还没有录制记录", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f))
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sessions) { session ->
                        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(10.dp)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(session.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text("${session.duration / 1000}秒 · ${java.text.SimpleDateFormat("MM-dd HH:mm").format(java.util.Date(session.startTime))}",
                                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = {
                                        scope.launch {
                                            selectedSession = dao.getSessionWithFrames(session.id)
                                            if (selectedSession != null) {
                                                replayVM.loadSession(session.id)
                                                showReplay = true
                                            }
                                        }
                                    }) { Text("▶ 回放") }
                                    TextButton(onClick = {
                                        scope.launch {
                                            val s = dao.getSessionWithFrames(session.id)
                                            s?.let {
                                                val uri = exportMgr.exportJson(it.frames, session.name)
                                                exportMgr.shareFile(uri)
                                            }
                                        }
                                    }) { Text("📤 导出") }
                                    TextButton(onClick = {
                                        scope.launch {
                                            val s = dao.getSessionWithFrames(session.id)
                                            s?.let { reportText = exportMgr.generateReport(it.frames) }
                                        }
                                    }) { Text("📋 报告") }
                                    TextButton(onClick = {
                                        scope.launch {
                                            dao.deleteSession(session)
                                            sessions = dao.getAllSessions()
                                        }
                                    }) { Text("🗑", color = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 报告弹窗
        if (reportText.isNotEmpty()) {
            AlertDialog(
                onDismissRequest = { reportText = "" },
                title = { Text("行为报告") },
                text = { Text(reportText) },
                confirmButton = { TextButton(onClick = { reportText = "" }) { Text("关闭") } }
            )
        }
    }
}