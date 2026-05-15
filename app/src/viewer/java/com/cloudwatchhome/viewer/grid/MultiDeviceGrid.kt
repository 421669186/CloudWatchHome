package com.cloudwatchhome.viewer.grid

import android.content.Context
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.GridLayout
import org.webrtc.SurfaceViewRenderer

/**
 * 多设备分屏网格视图
 *
 * 支持同时观看最多 4 路监控画面。
 * 布局策略：
 * - 1 路: 全屏
 * - 2 路: 左右分屏
 * - 3-4 路: 2x2 网格
 *
 * 使用方式:
 * ```
 * val grid = MultiDeviceGrid(context)
 * container.addView(grid)
 * grid.addDeviceStream("device_001", renderer1)
 * grid.addDeviceStream("device_002", renderer2)
 * ```
 */
class MultiDeviceGrid(context: Context) : FrameLayout(context) {

    private val gridLayout = GridLayout(context)
    private val renderers = mutableMapOf<String, SurfaceViewRenderer>()
    private var columns = 1

    init {
        addView(gridLayout, LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ))
    }

    /**
     * 添加一路设备画面
     */
    fun addDeviceStream(deviceId: String, renderer: SurfaceViewRenderer) {
        renderers[deviceId] = renderer
        updateGrid()
    }

    /**
     * 移除一路设备画面
     */
    fun removeDeviceStream(deviceId: String) {
        renderers.remove(deviceId)?.let { renderer ->
            gridLayout.removeView(renderer)
        }
        updateGrid()
    }

    /**
     * 清空所有画面
     */
    fun clear() {
        gridLayout.removeAllViews()
        renderers.clear()
    }

    private fun updateGrid() {
        gridLayout.removeAllViews()

        val count = renderers.size
        columns = when {
            count <= 1 -> 1
            count == 2 -> 2
            else -> 2 // 2x2 grid for 3-4 devices
        }

        gridLayout.columnCount = columns
        val rows = if (count <= 2) 1 else 2
        gridLayout.rowCount = rows

        val cellSize = if (columns == 1) {
            Pair(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        } else {
            Pair(0, 0) // Will be calculated based on available space
        }

        renderers.values.forEach { renderer ->
            val params = GridLayout.LayoutParams().apply {
                width = if (cellSize.first == 0) 0 else cellSize.first
                height = if (cellSize.second == 0) 0 else cellSize.second
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1, 1f)
                rowSpec = GridLayout.spec(GridLayout.UNDEFINED, 1, 1f)
                setMargins(2, 2, 2, 2)
            }
            gridLayout.addView(renderer, params)
        }
    }
}
