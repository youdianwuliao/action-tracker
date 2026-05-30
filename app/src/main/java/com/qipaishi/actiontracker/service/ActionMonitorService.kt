package com.qipaishi.actiontracker.service

import android.accessibilityservice.AccessibilityService
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import androidx.core.app.NotificationCompat
import com.qipaishi.actiontracker.MainActivity
import com.qipaishi.actiontracker.recorder.ActionRecorder
import com.qipaishi.actiontracker.data.ActionData
import java.util.concurrent.ConcurrentLinkedQueue

class ActionMonitorService : AccessibilityService() {

    companion object {
        var instance: ActionMonitorService? = null
        val touchQueue = ConcurrentLinkedQueue<Pair<Float, Float>>()
        var recorder: ActionRecorder? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        startForegroundNotification()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val pkg = event.packageName?.toString() ?: return

        val action = parseEvent(event, pkg) ?: return
        val source = event.source
        var x = 0f; var y = 0f
        if (source != null) {
            val rect = android.graphics.Rect()
            source.getBoundsInScreen(rect)
            x = rect.centerX().toFloat()
            y = rect.centerY().toFloat()
            source.recycle()
        }
        touchQueue.add(Pair(x, y))

        recorder?.log(ActionData(
            timestamp = System.currentTimeMillis(),
            app = pkg,
            action = action,
            touches = listOf(Pair(x, y))
        ))
    }

    private fun parseEvent(event: AccessibilityEvent, pkg: String): String? {
        val text = event.text?.joinToString("") ?: ""
        val cls = event.className?.toString() ?: ""

        return when {
            pkg == "com.ss.android.ugc.aweme" || pkg.contains("douyin") ->
                parseDouyin(event, text)
            pkg == "com.smile.gifmaker" || pkg.contains("kuaishou") ->
                parseKuaishou(event, text)
            pkg == "com.tencent.mm" || pkg.contains("wechat") ->
                parseWechat(event, text, cls)
            event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED -> "滚动"
            event.eventType == AccessibilityEvent.TYPE_VIEW_CLICKED ->
                if (text.isNotEmpty()) "点击(${text.take(20)})" else "点击"
            event.eventType == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED -> "输入文本"
            event.eventType == AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED -> "通知"
            else -> null
        }
    }

    private fun parseDouyin(event: AccessibilityEvent, text: String): String {
        return when {
            event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED -> "抖音滑动"
            text.contains("点赞") || text.contains("赞") -> "点赞"
            text.contains("评论") -> "打开评论"
            text.contains("分享") -> "分享"
            text.contains("关注") -> "关注"
            text.contains("收藏") -> "收藏"
            else -> "抖音操作"
        }
    }

    private fun parseKuaishou(event: AccessibilityEvent, text: String): String {
        return when {
            event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED -> "快手滑动"
            text.contains("喜欢") || text.contains("赞") -> "点赞"
            text.contains("评论") -> "评论"
            text.contains("分享") -> "分享"
            else -> "快手操作"
        }
    }

    private fun parseWechat(event: AccessibilityEvent, text: String, cls: String): String {
        return when {
            text.contains("发送") && event.eventType == AccessibilityEvent.TYPE_VIEW_CLICKED -> "发送消息"
            cls.contains("EditText") && event.eventType == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED -> "编辑消息"
            event.eventType == AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED && text.contains("语音") -> "语音通话"
            cls.contains("ViewPager") && event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED -> "刷朋友圈"
            event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED -> "微信滑动"
            else -> "微信操作"
        }
    }

    private fun startForegroundNotification() {
        val channel = NotificationChannel("action_tracker", "行为记录",
            NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        val intent = Intent(this, MainActivity::class.java)
        val pending = PendingIntent.getActivity(this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        startForeground(1, NotificationCompat.Builder(this, "action_tracker")
            .setContentTitle("行为记录运行中")
            .setContentText("正在记录操作...")
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .setContentIntent(pending)
            .build())
    }

    override fun onInterrupt() {}
    override fun onDestroy() { instance = null; super.onDestroy() }
}