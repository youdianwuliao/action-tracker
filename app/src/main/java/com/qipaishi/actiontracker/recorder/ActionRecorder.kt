package com.qipaishi.actiontracker.recorder

import android.content.Context
import androidx.room.Room
import com.qipaishi.actiontracker.data.*
import kotlinx.coroutines.*
import java.util.*
import java.util.concurrent.ConcurrentLinkedQueue

class ActionRecorder(private val context: Context) {
    private val db = Room.databaseBuilder(context, AppDatabase::class.java, "action_tracker.db").build()
    private val dao = db.sessionDao()
    private val pendingFrames = ConcurrentLinkedQueue<FrameRecord>()
    private var sessionId = ""
    private var startTime = 0L
    private var isRecording = false

    fun start(sessionName: String) {
        sessionId = UUID.randomUUID().toString()
        startTime = System.currentTimeMillis()
        isRecording = true
        pendingFrames.clear()

        CoroutineScope(Dispatchers.IO).launch {
            dao.insertSession(RecordingSession(
                id = sessionId, name = sessionName,
                startTime = startTime, duration = 0
            ))
            while (isRecording) {
                delay(2000)
                flush()
            }
        }
    }

    fun log(data: ActionData) {
        if (!isRecording) return
        val touches = data.touches.joinToString(";") { "${it.first},${it.second}" }
        pendingFrames.add(FrameRecord(
            sessionId = sessionId,
            elapsed = System.currentTimeMillis() - startTime,
            app = simplifyPkg(data.app),
            action = data.action,
            touches = touches
        ))
        if (pendingFrames.size >= 20) flush()
    }

    private fun simplifyPkg(pkg: String): String {
        return when {
            pkg.contains("douyin") || pkg.contains("aweme") -> "抖音"
            pkg.contains("kuaishou") || pkg.contains("gifmaker") -> "快手"
            pkg.contains("tencent.mm") || pkg.contains("wechat") -> "微信"
            pkg.contains("android.launcher") -> "桌面"
            pkg.contains("android.settings") -> "设置"
            else -> pkg.substringAfterLast(".").take(10)
        }
    }

    suspend fun stop(): RecordingSession {
        isRecording = false
        flush()
        val duration = System.currentTimeMillis() - startTime
        dao.insertSession(RecordingSession(
            id = sessionId, name = dao.getAllSessions().firstOrNull()?.name ?: "未命名",
            startTime = startTime, duration = duration
        ))
        return dao.getAllSessions().first()
    }

    private fun flush() {
        val batch = mutableListOf<FrameRecord>()
        while (pendingFrames.isNotEmpty()) {
            pendingFrames.poll()?.let { batch.add(it) }
        }
        if (batch.isNotEmpty()) {
            CoroutineScope(Dispatchers.IO).launch { dao.insertFrames(batch) }
        }
    }

    fun isActive() = isRecording
}