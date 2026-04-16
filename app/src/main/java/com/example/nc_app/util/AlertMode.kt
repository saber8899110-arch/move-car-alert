package com.example.nc_app.util

/**
 * 提醒模式枚举
 */
enum class AlertMode(val value: Int, val displayName: String) {
    PERSISTENT(1, "持续模式"),       // 不点击确定一直存在
    TIMED(2, "定时模式"),            // 30秒后自动关闭
    DISMISSABLE(3, "可关闭模式");    // 可用返回键关闭

    companion object {
        fun fromValue(value: Int): AlertMode {
            return values().find { it.value == value } ?: PERSISTENT
        }
    }
}
