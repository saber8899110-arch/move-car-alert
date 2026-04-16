package com.example.nc_app.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nc_app.util.AlertMode
import com.example.nc_app.util.DevicePermissionHelper
import com.example.nc_app.util.SharedPreferencesManager

/**
 * 设置界面
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var keywords by remember { mutableStateOf(SharedPreferencesManager.getKeywords(context).joinToString(",")) }
    var vibrationEnabled by remember { mutableStateOf(SharedPreferencesManager.isVibrationEnabled(context)) }
    var soundEnabled by remember { mutableStateOf(SharedPreferencesManager.isSoundEnabled(context)) }
    var flashEnabled by remember { mutableStateOf(SharedPreferencesManager.isFlashEnabled(context)) }
    var alertMode by remember { mutableStateOf(SharedPreferencesManager.getAlertMode(context)) }
    var alertDuration by remember { mutableStateOf(SharedPreferencesManager.getAlertDuration(context)) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // 关键词设置
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "关键词设置",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "当短信包含以下关键词时触发提醒（用逗号分隔）",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    BasicTextField(
                        value = keywords,
                        onValueChange = { keywords = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                    ) { innerTextField ->
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Box(modifier = Modifier.padding(8.dp)) {
                                innerTextField()
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val keywordList = keywords.split(",")
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                            SharedPreferencesManager.setKeywords(context, keywordList)
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("保存关键词")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 提醒方式设置
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "提醒方式",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // 提醒模式
                    Text(
                        text = "提醒模式",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // 持续模式
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("持续模式")
                            Text(
                                text = "不点击确定一直存在",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        RadioButton(
                            selected = alertMode == AlertMode.PERSISTENT,
                            onClick = {
                                alertMode = AlertMode.PERSISTENT
                                SharedPreferencesManager.setAlertMode(context, alertMode)
                            }
                        )
                    }

                    Divider(modifier = Modifier.padding(vertical = 8.dp))

                    // 定时模式
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("定时模式")
                            Text(
                                text = "${alertDuration}秒后自动关闭",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (alertMode == AlertMode.TIMED) {
                                Button(
                                    onClick = {
                                        alertDuration = if (alertDuration >= 60) 10 else alertDuration + 10
                                        SharedPreferencesManager.setAlertDuration(context, alertDuration)
                                    },
                                    modifier = Modifier.size(36.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("+", fontSize = 20.sp)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            RadioButton(
                                selected = alertMode == AlertMode.TIMED,
                                onClick = {
                                    alertMode = AlertMode.TIMED
                                    SharedPreferencesManager.setAlertMode(context, alertMode)
                                }
                            )
                        }
                    }

                    Divider(modifier = Modifier.padding(vertical = 8.dp))

                    // 可关闭模式
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("可关闭模式")
                            Text(
                                text = "可用返回键关闭",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        RadioButton(
                            selected = alertMode == AlertMode.DISMISSABLE,
                            onClick = {
                                alertMode = AlertMode.DISMISSABLE
                                SharedPreferencesManager.setAlertMode(context, alertMode)
                            }
                        )
                    }

                    Divider(modifier = Modifier.padding(vertical = 12.dp))

                    // 震动开关
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("震动提醒")
                        Switch(
                            checked = vibrationEnabled,
                            onCheckedChange = {
                                vibrationEnabled = it
                                SharedPreferencesManager.setVibrationEnabled(context, it)
                            }
                        )
                    }

                    Divider(modifier = Modifier.padding(vertical = 8.dp))

                    // 声音开关
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("声音提醒")
                        Switch(
                            checked = soundEnabled,
                            onCheckedChange = {
                                soundEnabled = it
                                SharedPreferencesManager.setSoundEnabled(context, it)
                            }
                        )
                    }

                    Divider(modifier = Modifier.padding(vertical = 8.dp))

                    // 闪烁开关
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("屏幕闪烁")
                        Switch(
                            checked = flashEnabled,
                            onCheckedChange = {
                                flashEnabled = it
                                SharedPreferencesManager.setFlashEnabled(context, it)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 通知使用权引导
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "通知使用权",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "需要开启通知使用权来读取通知栏中的短信通知",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { openNotificationListenerSettings(context) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("前往设置")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 锁屏提醒权限引导
            val hasAllPermissions = DevicePermissionHelper.checkAllPermissions(context)
            val missingPermissions = DevicePermissionHelper.getMissingPermissionsDescription(context)
            val manufacturerName = DevicePermissionHelper.getManufacturerName()

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (hasAllPermissions)
                        Color(0xFFE8F5E9)  // 绿色背景表示权限完整
                    else
                        Color(0xFFFFF3E0)  // 橙色背景表示需要设置
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "锁屏提醒权限",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (hasAllPermissions) "权限已完整设置" else "需要设置部分权限",
                                fontSize = 12.sp,
                                color = if (hasAllPermissions)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.error
                            )
                        }
                        Icon(
                            imageVector = if (hasAllPermissions)
                                Icons.Default.CheckCircle
                            else
                                Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (hasAllPermissions)
                                Color(0xFF4CAF50)
                            else
                                Color(0xFFFF9800)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    if (!hasAllPermissions) {
                        missingPermissions.take(4).forEach { permission ->
                            Text(
                                text = "• $permission",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "设备厂商：$manufacturerName",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { DevicePermissionHelper.showPermissionGuideDialog(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("设置权限")
                    }
                }
            }
        }
    }
}

/**
 * 打开通知使用权设置页面
 */
fun openNotificationListenerSettings(context: Context) {
    val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    context.startActivity(intent)
}
