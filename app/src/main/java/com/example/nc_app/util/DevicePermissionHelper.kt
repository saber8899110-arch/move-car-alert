package com.example.nc_app.util

import android.app.AlertDialog
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import java.util.Locale

/**
 * 国产ROM权限引导工具类
 * 处理华为、小米、OPPO、VIVO等系统的特殊权限
 */
object DevicePermissionHelper {

    private const val TAG = "DevicePermissionHelper"

    /**
     * 设备厂商枚举
     */
    enum class DeviceManufacturer {
        XIAOMI,      // 小米
        HUAWEI,      // 华为
        OPPO,        // OPPO
        VIVO,        // VIVO
        MEIZU,       // 魅族
        SAMSUNG,     // 三星
        ONEPLUS,     // 一加
        REALME,      // Realme
        OTHER        // 其他
    }

    /**
     * 获取当前设备厂商
     */
    fun getDeviceManufacturer(): DeviceManufacturer {
        val manufacturer = Build.MANUFACTURER.lowercase(Locale.getDefault())
        val brand = Build.BRAND?.lowercase(Locale.getDefault()) ?: ""

        return when {
            manufacturer.contains("xiaomi") || brand.contains("xiaomi") ||
                manufacturer.contains("redmi") || brand.contains("redmi") ||
                manufacturer.contains("poco") -> DeviceManufacturer.XIAOMI

            manufacturer.contains("huawei") || brand.contains("huawei") ||
                manufacturer.contains("honor") || brand.contains("honor") -> DeviceManufacturer.HUAWEI

            manufacturer.contains("oppo") || brand.contains("oppo") ||
                manufacturer.contains("realme") -> DeviceManufacturer.OPPO

            manufacturer.contains("vivo") || brand.contains("vivo") -> DeviceManufacturer.VIVO

            manufacturer.contains("meizu") || brand.contains("meizu") -> DeviceManufacturer.MEIZU

            manufacturer.contains("samsung") -> DeviceManufacturer.SAMSUNG

            manufacturer.contains("oneplus") || brand.contains("oneplus") -> DeviceManufacturer.ONEPLUS

            else -> DeviceManufacturer.OTHER
        }
    }

    /**
     * 检查是否已忽略电池优化
     */
    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            powerManager.isIgnoringBatteryOptimizations(context.packageName)
        } else {
            true
        }
    }

    /**
     * 请求忽略电池优化
     */
    fun requestIgnoreBatteryOptimizations(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                Log.e(TAG, "请求忽略电池优化失败", e)
                // 打开电池优化设置页面
                try {
                    context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                } catch (e2: Exception) {
                    Toast.makeText(context, "请手动设置忽略电池优化", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    /**
     * 检查是否有悬浮窗权限
     */
    fun hasOverlayPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    }

    /**
     * 请求悬浮窗权限
     */
    fun requestOverlayPermission(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
                context.startActivity(intent)
            } catch (e: Exception) {
                Log.e(TAG, "请求悬浮窗权限失败", e)
                Toast.makeText(context, "请手动开启悬浮窗权限", Toast.LENGTH_LONG).show()
            }
        }
    }

    /**
     * 打开自启动权限设置页面（根据不同厂商）
     */
    fun openAutoStartSettings(context: Context) {
        val manufacturer = getDeviceManufacturer()
        var intent: Intent? = null

        try {
            when (manufacturer) {
                DeviceManufacturer.XIAOMI -> {
                    intent = Intent().apply {
                        component = ComponentName(
                            "com.miui.securitycenter",
                            "com.miui.permcenter.autostart.AutoStartManagementActivity"
                        )
                    }
                }
                DeviceManufacturer.HUAWEI -> {
                    intent = Intent().apply {
                        component = ComponentName(
                            "com.huawei.systemmanager",
                            "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
                        )
                    }
                    if (!isIntentAvailable(context, intent)) {
                        intent = Intent().apply {
                            component = ComponentName(
                                "com.huawei.systemmanager",
                                "com.huawei.systemmanager.optimize.bootstart.BootStartActivity"
                            )
                        }
                    }
                }
                DeviceManufacturer.OPPO -> {
                    intent = Intent().apply {
                        component = ComponentName(
                            "com.coloros.safecenter",
                            "com.coloros.safecenter.permission.startup.StartupAppListActivity"
                        )
                    }
                    if (!isIntentAvailable(context, intent)) {
                        intent = Intent().apply {
                            component = ComponentName(
                                "com.oppo.safe",
                                "com.oppo.safe.permission.startup.StartupAppListActivity"
                            )
                        }
                    }
                }
                DeviceManufacturer.VIVO -> {
                    intent = Intent().apply {
                        component = ComponentName(
                            "com.vivo.permissionmanager",
                            "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"
                        )
                    }
                    if (!isIntentAvailable(context, intent)) {
                        intent = Intent().apply {
                            component = ComponentName(
                                "com.iqoo.secure",
                                "com.iqoo.secure.ui.phoneoptimize.AddWiteActivity"
                            )
                        }
                    }
                }
                DeviceManufacturer.MEIZU -> {
                    intent = Intent().apply {
                        component = ComponentName(
                            "com.meizu.safe",
                            "com.meizu.safe.security.SHOW_APPSEC"
                        )
                        putExtra("packageName", context.packageName)
                    }
                }
                else -> {
                    // 其他设备，打开应用详情页
                    intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                }
            }

            if (intent != null && isIntentAvailable(context, intent)) {
                context.startActivity(intent)
            } else {
                // 回退到应用详情页
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                })
            }
        } catch (e: Exception) {
            Log.e(TAG, "打开自启动设置失败", e)
            // 回退到应用详情页
            try {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                })
            } catch (e2: Exception) {
                Toast.makeText(context, "请手动开启自启动权限", Toast.LENGTH_LONG).show()
            }
        }
    }

    /**
     * 打开后台弹出界面权限设置（小米/华为等）
     */
    fun openBackgroundPopupSettings(context: Context) {
        val manufacturer = getDeviceManufacturer()
        var intent: Intent? = null

        try {
            when (manufacturer) {
                DeviceManufacturer.XIAOMI -> {
                    intent = Intent().apply {
                        component = ComponentName(
                            "com.miui.securitycenter",
                            "com.miui.permcenter.permissions.PermissionsEditorActivity"
                        )
                        putExtra("extra_pkgname", context.packageName)
                    }
                }
                DeviceManufacturer.HUAWEI -> {
                    intent = Intent().apply {
                        component = ComponentName(
                            "com.huawei.systemmanager",
                            "com.huawei.permissionmanager.ui.MainActivity"
                        )
                    }
                }
                else -> {
                    intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                }
            }

            if (intent != null && isIntentAvailable(context, intent)) {
                context.startActivity(intent)
            } else {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                })
            }
        } catch (e: Exception) {
            Log.e(TAG, "打开后台弹出设置失败", e)
            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            })
        }
    }

    /**
     * 检查Intent是否可用
     */
    private fun isIntentAvailable(context: Context, intent: Intent): Boolean {
        return try {
            context.packageManager.queryIntentActivities(intent, 0).isNotEmpty()
        } catch (e: Exception) {
            false
        }
    }

    /**
     * 显示权限引导对话框
     */
    fun showPermissionGuideDialog(context: Context) {
        val manufacturer = getDeviceManufacturer()
        val manufacturerName = when (manufacturer) {
            DeviceManufacturer.XIAOMI -> "小米"
            DeviceManufacturer.HUAWEI -> "华为"
            DeviceManufacturer.OPPO -> "OPPO"
            DeviceManufacturer.VIVO -> "VIVO"
            DeviceManufacturer.MEIZU -> "魅族"
            DeviceManufacturer.SAMSUNG -> "三星"
            DeviceManufacturer.ONEPLUS -> "一加"
            else -> "您的"
        }

        val message = buildString {
            append("为确保挪车提醒在锁屏状态下正常工作，请开启以下权限：\n\n")

            if (!isIgnoringBatteryOptimizations(context)) {
                append("1. 电池优化白名单 - 防止应用被系统休眠\n")
            }

            if (!hasOverlayPermission(context)) {
                append("2. 悬浮窗权限 - 允许在锁屏上显示提醒\n")
            }

            append("3. 自启动权限 - 允许应用开机自启动\n")
            append("4. 后台弹出界面权限 - 允许应用在后台弹出提醒界面\n")

            append("\n设备厂商：$manufacturerName\n")
        }

        AlertDialog.Builder(context)
            .setTitle("权限设置引导")
            .setMessage(message)
            .setPositiveButton("去设置") { _, _ ->
                showPermissionStepsDialog(context)
            }
            .setNegativeButton("稍后再说", null)
            .show()
    }

    /**
     * 显示权限设置步骤对话框
     */
    private fun showPermissionStepsDialog(context: Context) {
        val items = arrayOf(
            "忽略电池优化",
            "悬浮窗权限",
            "自启动权限",
            "后台弹出界面权限"
        )

        AlertDialog.Builder(context)
            .setTitle("选择要设置的权限")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> requestIgnoreBatteryOptimizations(context)
                    1 -> requestOverlayPermission(context)
                    2 -> openAutoStartSettings(context)
                    3 -> openBackgroundPopupSettings(context)
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    /**
     * 检查所有必要权限
     */
    fun checkAllPermissions(context: Context): Boolean {
        val batteryOptimized = isIgnoringBatteryOptimizations(context)
        val hasOverlay = hasOverlayPermission(context)

        Log.d(TAG, "电池优化白名单: $batteryOptimized, 悬浮窗权限: $hasOverlay")

        return batteryOptimized && hasOverlay
    }

    /**
     * 获取缺失权限的描述
     */
    fun getMissingPermissionsDescription(context: Context): List<String> {
        val missing = mutableListOf<String>()

        if (!isIgnoringBatteryOptimizations(context)) {
            missing.add("电池优化白名单（防止应用被系统休眠）")
        }

        if (!hasOverlayPermission(context)) {
            missing.add("悬浮窗权限（允许在锁屏上显示提醒）")
        }

        missing.add("自启动权限（允许应用开机自启动）")
        missing.add("后台弹出界面权限（允许应用在后台弹出提醒）")

        return missing
    }

    /**
     * 获取厂商名称
     */
    fun getManufacturerName(): String {
        return when (getDeviceManufacturer()) {
            DeviceManufacturer.XIAOMI -> "小米"
            DeviceManufacturer.HUAWEI -> "华为"
            DeviceManufacturer.OPPO -> "OPPO"
            DeviceManufacturer.VIVO -> "VIVO"
            DeviceManufacturer.MEIZU -> "魅族"
            DeviceManufacturer.SAMSUNG -> "三星"
            DeviceManufacturer.ONEPLUS -> "一加"
            else -> "其他"
        }
    }
}