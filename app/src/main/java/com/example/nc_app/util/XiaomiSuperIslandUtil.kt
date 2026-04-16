package com.example.nc_app.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.provider.Settings
import android.util.Log
import org.json.JSONObject

/**
 * 小米超级岛通知工具类
 * 用于在小米设备上发送超级岛样式的通知
 */
object XiaomiSuperIslandUtil {

    private const val TAG = "XiaomiSuperIsland"
    private const val CHANNEL_ID = "super_island_channel"
    private const val CHANNEL_NAME = "超级岛通知"

    /**
     * 检查设备是否支持超级岛
     */
    fun isSupportSuperIsland(context: Context): Boolean {
        return try {
            val systemProperties = Class.forName("android.os.SystemProperties")
            val method = systemProperties.getMethod("getBoolean", String::class.java, Boolean::class.java)
            method.invoke(null, "persist.sys.feature.island", false) as Boolean
        } catch (e: Exception) {
            Log.d(TAG, "设备不支持超级岛: ${e.message}")
            false
        }
    }

    /**
     * 检查焦点通知协议版本
     * @return 1: OS1模板, 2: OS2模板, 3: OS3(支持超级岛)
     */
    fun getFocusProtocolVersion(context: Context): Int {
        return try {
            Settings.System.getInt(
                context.contentResolver,
                "notification_focus_protocol",
                0
            )
        } catch (e: Exception) {
            Log.d(TAG, "获取协议版本失败: ${e.message}")
            0
        }
    }

    /**
     * 检查是否有焦点通知权限
     */
    fun canShowFocusNotification(context: Context): Boolean {
        return try {
            val uri = android.net.Uri.parse("content://miui.statusbar.notification.public")
            val bundle = context.contentResolver.call(uri, "canShowFocus", null, null)
            bundle?.getBoolean("canShowFocus", false) ?: false
        } catch (e: Exception) {
            Log.d(TAG, "检查焦点通知权限失败: ${e.message}")
            false
        }
    }

    /**
     * 检查是否支持超级岛（综合判断）
     */
    fun isSuperIslandAvailable(context: Context): Boolean {
        val supportIsland = isSupportSuperIsland(context)
        val protocolVersion = getFocusProtocolVersion(context)
        val hasPermission = canShowFocusNotification(context)

        Log.d(TAG, "超级岛检查结果: supportIsland=$supportIsland, protocolVersion=$protocolVersion, hasPermission=$hasPermission")

        return supportIsland && protocolVersion >= 3 && hasPermission
    }

    /**
     * 构建超级岛通知的 JSON 配置
     * @param title 通知标题
     * @param content 通知内容
     * @param isFirstFloat 首次显示时是否自动展开
     * @param timeoutMinutes 自动消失时间（分钟）
     */
    fun buildSuperIslandParams(
        title: String,
        content: String,
        isFirstFloat: Boolean = true,
        timeoutMinutes: Int = 720
    ): String {
        val params = JSONObject().apply {
            put("param_v2", JSONObject().apply {
                put("business", "move_car_reminder")
                put("islandFirstFloat", isFirstFloat)
                put("enableFloat", false)
                put("timeout", timeoutMinutes)
                put("updatable", false)
                put("filterWhenNoPermission", true)

                // 超级岛配置
                put("param_island", JSONObject().apply {
                    put("islandProperty", 1) // 1=展示型, 2=操作型
                    put("islandTimeout", 3600) // 秒
                    put("islandOrder", 1)

                    // 大岛区域配置
                    put("bigIslandArea", JSONObject().apply {
                        put("title", title)
                        put("content", content)
                    })

                    // 小岛区域配置
                    put("smallIslandArea", JSONObject().apply {
                        put("title", title)
                        put("content", content.take(20)) // 小岛显示较短内容
                    })
                })
            })
        }

        return params.toString()
    }

    /**
     * 创建通知渠道（需要在 Application 或首次使用前调用）
     */
    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "挪车提醒超级岛通知"
                setShowBadge(true)
            }

            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * 构建支持超级岛的通知
     * @param context 上下文
     * @param notificationId 通知ID
     * @param title 标题
     * @param content 内容
     * @return Notification 对象
     */
    fun buildSuperIslandNotification(
        context: Context,
        notificationId: Int,
        title: String,
        content: String
    ): Notification? {
        // 如果不支持超级岛，返回 null
        if (!isSuperIslandAvailable(context)) {
            Log.d(TAG, "当前设备不支持超级岛")
            return null
        }

        // 确保通知渠道已创建
        createNotificationChannel(context)

        // 构建通知
        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(content)
            .setAutoCancel(true)
            .setPriority(Notification.PRIORITY_MAX)

        // 添加超级岛配置
        val islandParams = buildSuperIslandParams(title, content)
        builder.extras.putString("miui.focus.param", islandParams)

        return builder.build()
    }

    /**
     * 发送超级岛通知
     * @return 是否发送成功（如果不支持超级岛则返回 false）
     */
    fun sendSuperIslandNotification(
        context: Context,
        notificationId: Int,
        title: String,
        content: String
    ): Boolean {
        val notification = buildSuperIslandNotification(context, notificationId, title, content)
            ?: return false

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(notificationId, notification)

        Log.d(TAG, "超级岛通知已发送: id=$notificationId")
        return true
    }
}
