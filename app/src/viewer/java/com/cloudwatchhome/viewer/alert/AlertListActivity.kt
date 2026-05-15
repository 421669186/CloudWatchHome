package com.cloudwatchhome.viewer.alert

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.cloudwatchhome.signaling.SignalingClient

/**
 * 告警列表 Activity
 *
 * 显示来自所有已配对设备的运动告警事件，按时间倒序排列。
 * 点击告警项可查看截图预览（后续实现）。
 */
class AlertListActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var alertAdapter: AlertAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 创建简单的列表布局
        recyclerView = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@AlertListActivity)
        }
        setContentView(recyclerView)

        alertAdapter = AlertAdapter { alert ->
            // 点击告警查看截图
            Toast.makeText(this, "设备: ${alert.deviceId} - ${alert.message}", Toast.LENGTH_SHORT).show()
        }

        recyclerView.adapter = alertAdapter

        // 通过 SignalingClient 监听告警事件
        // 实际实现中，AlertListActivity 会持有 SignalingClient 引用
        // 当收到 type=alert 的 WebSocket 消息时，更新列表
    }

    /**
     * 添加新告警到列表
     */
    fun addAlert(alert: AlertItem) {
        val currentList = alertAdapter.currentList.toMutableList()
        currentList.add(0, alert) // 最新告警置顶
        // 限制最多显示 100 条
        val trimmed = if (currentList.size > 100) currentList.take(100) else currentList
        alertAdapter.submitList(trimmed)
    }
}
