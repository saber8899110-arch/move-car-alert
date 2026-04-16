package com.example.nc_app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 提醒记录实体
 */
@Entity(tableName = "alert_records")
data class AlertRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    // 短信内容
    val content: String,
    
    // 匹配的关键词
    val keyword: String,
    
    // 发送者号码（如果有）
    val sender: String = "",
    
    // 提醒时间戳
    val timestamp: Long = System.currentTimeMillis(),
    
    // 是否已处理
    val isHandled: Boolean = false,
    
    // 处理时间戳
    val handledAt: Long? = null
)
