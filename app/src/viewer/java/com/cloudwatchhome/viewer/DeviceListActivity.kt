package com.cloudwatchhome.viewer

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.cloudwatchhome.viewer.device.DeviceManager

class DeviceListActivity : AppCompatActivity() {
    private lateinit var deviceManager: DeviceManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_device_list)

        // 初始化设备管理器
        // 显示设备列表
        // 扫码添加功能
    }
}
