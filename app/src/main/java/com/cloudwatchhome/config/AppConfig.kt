package com.cloudwatchhome.config

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "cloudwatchhome_config")

object AppConfig {
    private val SIGNALING_SERVER_KEY = stringPreferencesKey("signaling_server")
    private val DEVICE_ID_KEY = stringPreferencesKey("device_id")

    fun getSignalingServer(context: Context): Flow<String?> {
        return context.dataStore.data.map { it[SIGNALING_SERVER_KEY] }
    }

    suspend fun setSignalingServer(context: Context, url: String) {
        context.dataStore.edit { it[SIGNALING_SERVER_KEY] = url }
    }

    fun getDeviceId(context: Context): Flow<String?> {
        return context.dataStore.data.map { it[DEVICE_ID_KEY] }
    }

    suspend fun setDeviceId(context: Context, deviceId: String) {
        context.dataStore.edit { it[DEVICE_ID_KEY] = deviceId }
    }

    const val DEFAULT_SIGNALING_URL = "ws://192.168.1.100:8080/ws/signal"
    const val HEARTBEAT_INTERVAL_MS = 30000L
}
