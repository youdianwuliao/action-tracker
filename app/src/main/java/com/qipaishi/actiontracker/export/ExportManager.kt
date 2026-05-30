package com.qipaishi.actiontracker.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.serialization.json.*
import java.io.File

class ExportManager(private val context: Context) {

    fun exportJson(frames: List<com.qipaishi.actiontracker.data.FrameRecord>, sessionName: String): Uri {
        val json = buildJsonArray {
            frames.forEach { f ->
                addJsonObject {
                    put("elapsed", f.elapsed)
                    put("app", f.app)
                    put("action", f.action)
                    put("touches", f.touches)
                }
            }
        }
        val dir = File(context.cacheDir, "exports").also { it.mkdirs() }
        val file = File(dir, "${sessionName}.json")
        file.writeText(json.toString())
        return FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    }

    fun shareFile(uri: Uri, mimeType: String = "application/json") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "分享回放记录"))
    }

    fun generateReport(frames: List<com.qipaishi.actiontracker.data.FrameRecord>): String {
        val byApp = frames.groupBy { it.app }
        return buildString {
            appendLine("📊 行为报告")
            appendLine("总操作: ${frames.size} 次")
            appendLine()
            byApp.forEach { (app, actions) ->
                val top3 = actions.groupBy { it.action }
                    .mapValues { it.value.size }
                    .entries.sortedByDescending { it.value }
                    .take(3)
                    .joinToString(", ") { "${it.key}×${it.value}" }
                appendLine("$app: ${actions.size}次 → $top3")
            }
        }
    }
}