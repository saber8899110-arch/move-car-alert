package com.example.nc_app.util

import android.content.Context
import android.content.SharedPreferences

/**
 * SharedPreferences 管理工具
 * 用于保存和读取应用设置
 */
object SharedPreferencesManager {

    private const val PREFS_NAME = "move_car_prefs"
    private const val KEY_KEYWORDS = "keywords"
    private const val KEY_VIBRATION = "vibration_enabled"
    private const val KEY_SOUND = "sound_enabled"
    private const val KEY_FLASH = "flash_enabled"
    private const val KEY_SERVICE_ENABLED = "service_enabled"
    private const val KEY_ALERT_COUNT = "alert_count"
    private const val KEY_ALERT_MODE = "alert_mode"
    private const val KEY_ALERT_DURATION = "alert_duration"

    private const val DEFAULT_KEYWORDS = "挪车,移车,请移车,请挪车,麻烦挪车"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    /**
     * 获取关键词列表
     */
    fun getKeywords(context: Context): List<String> {
        val keywordsStr = getPrefs(context).getString(KEY_KEYWORDS, DEFAULT_KEYWORDS) ?: DEFAULT_KEYWORDS
        return keywordsStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }

    /**
     * 保存关键词
     */
    fun setKeywords(context: Context, keywords: List<String>) {
        getPrefs(context).edit().apply {
            putString(KEY_KEYWORDS, keywords.joinToString(","))
            apply()
        }
    }

    /**
     * 是否启用震动提醒
     */
    fun isVibrationEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_VIBRATION, true)
    }

    /**
     * 设置震动开关
     */
    fun setVibrationEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().apply {
            putBoolean(KEY_VIBRATION, enabled)
            apply()
        }
    }

    /**
     * 是否启用声音提醒
     */
    fun isSoundEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_SOUND, true)
    }

    /**
     * 设置声音开关
     */
    fun setSoundEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().apply {
            putBoolean(KEY_SOUND, enabled)
            apply()
        }
    }

    /**
     * 是否启用闪烁提醒
     */
    fun isFlashEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_FLASH, true)
    }

    /**
     * 设置闪烁开关
     */
    fun setFlashEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().apply {
            putBoolean(KEY_FLASH, enabled)
            apply()
        }
    }

    /**
     * 是否启用服务
     */
    fun isServiceEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_SERVICE_ENABLED, false)
    }

    /**
     * 设置服务开关
     */
    fun setServiceEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().apply {
            putBoolean(KEY_SERVICE_ENABLED, enabled)
            apply()
        }
    }

    /**
     * 获取提醒次数
     */
    fun getAlertCount(context: Context): Int {
        return getPrefs(context).getInt(KEY_ALERT_COUNT, 0)
    }

    /**
     * 增加提醒次数
     */
    fun incrementAlertCount(context: Context) {
        val prefs = getPrefs(context)
        val count = prefs.getInt(KEY_ALERT_COUNT, 0)
        prefs.edit().apply {
            putInt(KEY_ALERT_COUNT, count + 1)
            apply()
        }
    }

    /**
     * 重置提醒次数
     */
    fun resetAlertCount(context: Context) {
        getPrefs(context).edit().apply {
            putInt(KEY_ALERT_COUNT, 0)
            apply()
        }
    }

    /**
     * 获取提醒模式
     */
    fun getAlertMode(context: Context): AlertMode {
        val value = getPrefs(context).getInt(KEY_ALERT_MODE, AlertMode.PERSISTENT.value)
        return AlertMode.fromValue(value)
    }

    /**
     * 设置提醒模式
     */
    fun setAlertMode(context: Context, mode: AlertMode) {
        getPrefs(context).edit().apply {
            putInt(KEY_ALERT_MODE, mode.value)
            apply()
        }
    }

    /**
     * 获取提醒持续时间（秒）
     */
    fun getAlertDuration(context: Context): Int {
        return getPrefs(context).getInt(KEY_ALERT_DURATION, 30)
    }

    /**
     * 设置提醒持续时间（秒）
     */
    fun setAlertDuration(context: Context, duration: Int) {
        getPrefs(context).edit().apply {
            putInt(KEY_ALERT_DURATION, duration)
            apply()
        }
    }
}
