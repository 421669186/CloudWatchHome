package com.cloudwatchhome.viewer.alert

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 告警事件数据结构
 */
data class AlertItem(
    val alertId: String,
    val deviceId: String,
    val message: String,
    val timestamp: Long,
    val imageUrl: String?
) {
    val formattedTime: String
        get() {
            val sdf = SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault())
            return sdf.format(Date(timestamp))
        }
}

/**
 * 告警列表 RecyclerView Adapter
 */
class AlertAdapter(
    private val onItemClick: (AlertItem) -> Unit
) : ListAdapter<AlertItem, AlertAdapter.AlertViewHolder>(AlertDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AlertViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_2, parent, false)
        return AlertViewHolder(view)
    }

    override fun onBindViewHolder(holder: AlertViewHolder, position: Int) {
        val alert = getItem(position)
        holder.bind(alert, onItemClick)
    }

    class AlertViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val titleView: TextView = itemView.findViewById(android.R.id.text1)
        private val subtitleView: TextView = itemView.findViewById(android.R.id.text2)

        fun bind(alert: AlertItem, onClick: (AlertItem) -> Unit) {
            titleView.text = alert.message
            subtitleView.text = "设备: ${alert.deviceId} | ${alert.formattedTime}"
            itemView.setOnClickListener { onClick(alert) }
        }
    }

    private class AlertDiffCallback : DiffUtil.ItemCallback<AlertItem>() {
        override fun areItemsTheSame(oldItem: AlertItem, newItem: AlertItem): Boolean {
            return oldItem.alertId == newItem.alertId
        }

        override fun areContentsTheSame(oldItem: AlertItem, newItem: AlertItem): Boolean {
            return oldItem == newItem
        }
    }
}
