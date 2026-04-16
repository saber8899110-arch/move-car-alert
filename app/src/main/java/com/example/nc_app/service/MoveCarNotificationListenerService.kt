package com.example.nc_app.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.nc_app.data.AlertRecord
import com.example.nc_app.data.AlertRecordDatabase
import com.example.nc_app.ui.FullScreenAlertActivity
import com.example.nc_app.util.SharedPreferencesManager
import com.example.nc_app.util.XiaomiSuperIslandUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 通知监听服务 - 监听通知栏中的短信通知
 * 当检测到包含挪车关键词的短信通知时，触发强提醒
 * 支持小米超级岛通知样式
 */
class MoveCarNotificationListenerService : NotificationListenerService() {

    private val TAG = "MoveCarNotificationListener"
    private val SUPER_ISLAND_NOTIFICATION_ID = 1001
    private val FULL_SCREEN_NOTIFICATION_ID = 1002
    private lateinit var database: AlertRecordDatabase

    override fun onCreate() {
        super.onCreate()
        database = AlertRecordDatabase.getDatabase(this)
        Log.d(TAG, "通知监听服务已创建")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return

        try {
            val packageName = sbn.packageName
            val notification = sbn.notification
            
            // 从通知中提取内容
            val title = notification.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
            val text = notification.extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
            val bigText = notification.extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString() ?: ""
            
            // 合并内容
            val content = if (bigText.isNotEmpty()) bigText else text
            
            Log.d(TAG, "收到通知: package=$packageName, title=$title, content=$content")

            // 检查是否是短信通知
            if (isSmsNotification(packageName, title)) {
                checkAndAlert(content, title)
            }

        } catch (e: Exception) {
            Log.e(TAG, "处理通知时出错", e)
        }
    }

    /**
     * 判断是否是短信通知
     */
    private fun isSmsNotification(packageName: String, title: String): Boolean {
        // 常见短信应用包名
        val smsPackages = listOf(
            "com.google.android.apps.messaging",  // Google Messages
            "com.android.mms",                     // 原生短信
            "com.miui.mms",                        // 小米短信
            "com.samsung.android.messaging",       // 三星短信
            "com.huawei.android.mms",              // 华为短信
            "com.coloros.mcs",                     // OPPO短信
            "com.zte.heartyservice.sms"            // 中兴短信
        )

        // 检查包名
        if (smsPackages.any { packageName.contains(it, ignoreCase = true) }) {
            return true
        }

        // 检查标题是否包含短信相关关键词
        val smsKeywords = listOf("短信", "信息", "message", "SMS", "106", "新消息")
        return smsKeywords.any { keyword ->
            title.contains(keyword, ignoreCase = true)
        }
    }

    /**
     * 检查内容是否包含挪车关键词，如果包含则触发提醒
     */
    private fun checkAndAlert(content: String, title: String) {
        val keywords = SharedPreferencesManager.getKeywords(this)
        val matchedKeyword = keywords.find { keyword ->
            content.contains(keyword, ignoreCase = true)
        }

        if (matchedKeyword != null) {
            Log.d(TAG, "匹配到挪车关键词: $matchedKeyword")
            triggerAlert(content, matchedKeyword)
        } else {
            Log.d(TAG, "未匹配到挪车关键词，当前关键词列表: $keywords")
        }
    }

    /**
     * 触发强提醒
     */
    private fun triggerAlert(content: String, matchedKeyword: String) {
        // 保存记录到数据库
        CoroutineScope(Dispatchers.IO).launch {
            val record = AlertRecord(
                content = content,
                keyword = matchedKeyword,
                sender = ""
            )
            database.alertRecordDao().insert(record)
            SharedPreferencesManager.incrementAlertCount(this@MoveCarNotificationListenerService)
        }

        // 创建全屏Activity的Intent
        val fullScreenIntent = Intent(this, FullScreenAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            putExtra("content", content)
            putExtra("keyword", matchedKeyword)
            putExtra("sender", "")
            putExtra("timestamp", System.currentTimeMillis())
        }

        // 发送高优先级通知配合 fullScreenIntent，确保锁屏下能拉起
        sendFullScreenNotification(fullScreenIntent, content)

        // 启动全屏Activity（立即启动，不等待通知）
        try {
            startActivity(fullScreenIntent)
            Log.d(TAG, "已启动全屏提醒Activity")
        } catch (e: Exception) {
            Log.e(TAG, "启动Activity失败", e)
        }

        // 尝试发送小米超级岛通知
        val superIslandSent = XiaomiSuperIslandUtil.sendSuperIslandNotification(
            context = this,
            notificationId = SUPER_ISLAND_NOTIFICATION_ID,
            title = "挪车提醒",
            content = content
        )

        if (superIslandSent) {
            Log.d(TAG, "超级岛通知已发送成功")
        }
    }

    /**
     * 发送全屏通知
     * 使用高优先级通知配合 fullScreenIntent，确保锁屏下能拉起
     */
    private fun sendFullScreenNotification(intent: Intent, content: String) {
        try {
            // 创建 PendingIntent
            val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }

            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                pendingIntentFlags
            )

            // 确保通知渠道已创建
            createFullScreenNotificationChannel()

            // 构建全屏通知
            val notification = Notification.Builder(this, "full_screen_alert_channel")
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("挪车提醒")
                .setContentText(content)
                .setPriority(Notification.PRIORITY_MAX)
                .setCategory(Notification.CATEGORY_ALARM)
                .setFullScreenIntent(pendingIntent, true)  // 关键：设置全屏Intent
                .setAutoCancel(true)
                .setTimeoutAfter(60000)  // 60秒后自动取消
                .build()

            val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.notify(FULL_SCREEN_NOTIFICATION_ID, notification)

            Log.d(TAG, "全屏通知已发送")

        } catch (e: Exception) {
            Log.e(TAG, "发送全屏通知失败", e)
        }
    }

    /**
     * 创建全屏通知渠道
     */
    private fun createFullScreenNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                "full_screen_alert_channel",
                "挪车强提醒",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "挪车提醒强提醒通知"
                enableLights(true)
                enableVibration(true)
                setBypassDnd(true)  // 绕过勿扰模式
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }

            val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // 通知被移除时的回调，可选实现
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "通知监听服务已销毁")
    }
}
