package com.example.nc_app.ui

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.WindowManager
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nc_app.util.AlertMode
import com.example.nc_app.util.ContinuousAlertManager
import com.example.nc_app.util.SharedPreferencesManager
import java.text.SimpleDateFormat
import java.util.*

/**
 * 全屏提醒Activity
 * 当检测到挪车短信时，显示全屏强提醒
 */
class FullScreenAlertActivity : ComponentActivity() {

    private var flashAnimation: AlphaAnimation? = null
    private var handler = Handler(Looper.getMainLooper())
    private var flashRunnable: Runnable? = null
    private var alertMode = AlertMode.PERSISTENT
    private var alertDuration = 30
    private var isVibrationEnabled = true
    private var isSoundEnabled = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 获取提醒配置
        alertMode = SharedPreferencesManager.getAlertMode(this)
        alertDuration = SharedPreferencesManager.getAlertDuration(this)
        isVibrationEnabled = SharedPreferencesManager.isVibrationEnabled(this)
        isSoundEnabled = SharedPreferencesManager.isSoundEnabled(this)

        // 设置窗口标志，确保在锁屏状态下也能显示
        setupLockScreenDisplay()

        val content = intent.getStringExtra("content") ?: ""
        val keyword = intent.getStringExtra("keyword") ?: ""
        val sender = intent.getStringExtra("sender") ?: ""
        val timestamp = intent.getLongExtra("timestamp", System.currentTimeMillis())

        setContent {
            MaterialTheme {
                AlertScreen(
                    content = content,
                    keyword = keyword,
                    sender = sender,
                    timestamp = timestamp,
                    alertMode = alertMode,
                    alertDuration = alertDuration,
                    onDismiss = { dismissAlert() },
                    onCallBack = { phoneNumber -> callBack(phoneNumber) }
                )
            }
        }

        // 如果是可关闭模式，启用返回键
        if (alertMode == AlertMode.DISMISSABLE) {
            onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    dismissAlert()
                }
            })
        }

        // 启动闪烁效果
        startFlashEffect()

        // 如果是定时模式，设置自动关闭
        if (alertMode == AlertMode.TIMED) {
            startAutoDismissTimer()
        }

        // 启动持续提醒（震动+声音）
        startContinuousAlert()
    }

    /**
     * 设置锁屏显示增强
     * 针对不同Android版本和国产ROM进行适配
     */
    private fun setupLockScreenDisplay() {
        window.apply {
            // 保持屏幕常亮
            addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

            // 允许在锁屏上显示
            addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
            addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)

            // 设置窗口属性
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                setShowWhenLocked(true)
                setTurnScreenOn(true)

                // 解锁键盘锁（如果可能）
                val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                keyguardManager.requestDismissKeyguard(this@FullScreenAlertActivity, null)
            }

            // 设置亮度为最亮
            setAttributes(attributes.apply {
                screenBrightness = 1.0f
            })
        }
    }

    /**
     * 启动持续提醒（震动+声音）
     */
    private fun startContinuousAlert() {
        ContinuousAlertManager.startAlert(this, isVibrationEnabled, isSoundEnabled)
    }

    /**
     * 停止持续提醒
     */
    private fun stopContinuousAlert() {
        ContinuousAlertManager.stopAlert()
    }

    /**
     * 启动屏幕闪烁效果
     */
    private fun startFlashEffect() {
        flashAnimation = AlphaAnimation(1.0f, 0.3f).apply {
            duration = 500
            repeatMode = Animation.REVERSE
            repeatCount = Animation.INFINITE
        }
    }

    /**
     * 关闭提醒
     */
    private fun dismissAlert() {
        // 停止持续提醒
        stopContinuousAlert()

        handler.removeCallbacksAndMessages(null)
        flashAnimation?.cancel()
        finish()
    }

    /**
     * 启动自动关闭定时器
     */
    private fun startAutoDismissTimer() {
        handler.postDelayed({
            dismissAlert()
        }, alertDuration * 1000L)
    }

    /**
     * 回拨电话
     */
    private fun callBack(phoneNumber: String) {
        if (phoneNumber.isNotEmpty()) {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse("tel:$phoneNumber")
            }
            startActivity(intent)
        } else {
            Toast.makeText(this, "未找到电话号码", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onBackPressed() {
        // 只有可关闭模式才允许返回键关闭
        if (alertMode == AlertMode.DISMISSABLE) {
            super.onBackPressed()
        }
        // 其他模式忽略返回键
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        flashAnimation?.cancel()

        // 确保停止提醒
        stopContinuousAlert()
    }
}

@Composable
fun AlertScreen(
    content: String,
    keyword: String,
    sender: String,
    timestamp: Long,
    alertMode: AlertMode,
    alertDuration: Int,
    onDismiss: () -> Unit,
    onCallBack: (String) -> Unit
) {
    var isFlashing by remember { mutableStateOf(true) }
    var remainingTime by remember { mutableStateOf(if (alertMode == AlertMode.TIMED) alertDuration else 0) }
    
    // 定时模式倒计时
    if (alertMode == AlertMode.TIMED) {
        LaunchedEffect(Unit) {
            for (i in alertDuration downTo 1) {
                remainingTime = i
                kotlinx.coroutines.delay(1000)
                if (i == 1) break
            }
        }
    }
    
    // 提取电话号码（如果有的话）
    val phoneNumber = if (sender.isNotEmpty()) sender else extractPhoneNumber(content)
    val timeString = formatTimestamp(timestamp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // 提醒图标
            Text(
                text = "🚗",
                fontSize = 80.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 提醒标题
            Text(
                text = "挪车提醒",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Red,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 时间信息
            Text(
                text = "收到时间: $timeString",
                fontSize = 14.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 提醒模式信息
            if (alertMode == AlertMode.TIMED) {
                Text(
                    text = "将在 ${remainingTime} 秒后自动关闭",
                    fontSize = 16.sp,
                    color = Color(0xFFFF9800),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
            } else if (alertMode == AlertMode.DISMISSABLE) {
                Text(
                    text = "按返回键可关闭提醒",
                    fontSize = 14.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            // 发送者信息
            if (sender.isNotEmpty()) {
                Text(
                    text = "发送者: $sender",
                    fontSize = 16.sp,
                    color = Color(0xFF4CAF50),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 短信内容卡片
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF333333)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "短信内容",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = content,
                        fontSize = 18.sp,
                        color = Color.White,
                        lineHeight = 28.sp
                    )
                    if (keyword.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "匹配关键词: $keyword",
                            fontSize = 14.sp,
                            color = Color.Red
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            // 回拨电话按钮（如果有电话号码）
            if (phoneNumber.isNotEmpty()) {
                Button(
                    onClick = { onCallBack(phoneNumber) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4CAF50)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = "回拨电话",
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "回拨: $phoneNumber",
                        fontSize = 18.sp,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // 关闭提醒按钮
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2196F3)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "我知道了",
                    fontSize = 18.sp,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 提示信息
            Text(
                text = "请尽快处理，避免影响他人",
                fontSize = 14.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * 从内容中提取电话号码
 */
fun extractPhoneNumber(content: String): String {
    // 简单的电话号码匹配正则
    val phoneRegex = Regex("""1[3-9]\d{9}""")
    return phoneRegex.find(content)?.value ?: ""
}

/**
 * 格式化时间戳
 */
fun formatTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
