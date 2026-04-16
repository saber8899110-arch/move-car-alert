package com.example.nc_app.util

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

/**
 * 持续提醒管理器
 * 管理持续的震动和声音提醒
 * 单例模式，确保全局只有一个实例
 */
object ContinuousAlertManager {

    private const val TAG = "ContinuousAlertManager"

    // 震动模式：[延迟, 震动时长, 静止时长, 震动时长, 静止时长, 震动时长]
    // 循环从索引 0 开始（传入 0 表示循环）
    private val VIBRATION_PATTERN = longArrayOf(0, 500, 200, 500, 200, 500, 300, 500)
    private const val VIBRATION_REPEAT = 0  // 0 表示从第一个元素循环

    private var vibrator: Vibrator? = null
    private var mediaPlayer: MediaPlayer? = null
    private var isVibrating = false
    private var isPlaying = false

    /**
     * 开始持续震动
     */
    fun startVibration(context: Context) {
        if (isVibrating) {
            Log.d(TAG, "震动已在运行中")
            return
        }

        try {
            val appContext = context.applicationContext
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }

            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(
                        VibrationEffect.createWaveform(VIBRATION_PATTERN, VIBRATION_REPEAT)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(VIBRATION_PATTERN, VIBRATION_REPEAT)
                }
                isVibrating = true
                Log.d(TAG, "持续震动已启动")
            }
        } catch (e: Exception) {
            Log.e(TAG, "启动震动失败", e)
        }
    }

    /**
     * 开始持续声音提醒
     */
    fun startSound(context: Context) {
        if (isPlaying) {
            Log.d(TAG, "声音已在播放中")
            return
        }

        try {
            val appContext = context.applicationContext

            // 使用闹钟铃声，更加紧急
            val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)  // 使用闹钟音量
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(appContext, ringtoneUri)
                isLooping = true  // 循环播放
                setVolume(1.0f, 1.0f)  // 最大音量
                prepare()
                start()
            }
            isPlaying = true
            Log.d(TAG, "持续声音已启动")
        } catch (e: Exception) {
            Log.e(TAG, "启动声音失败", e)
        }
    }

    /**
     * 开始所有提醒（震动+声音）
     */
    fun startAlert(context: Context, enableVibration: Boolean = true, enableSound: Boolean = true) {
        if (enableVibration) {
            startVibration(context)
        }
        if (enableSound) {
            startSound(context)
        }
    }

    /**
     * 停止震动
     */
    fun stopVibration() {
        try {
            vibrator?.cancel()
            vibrator = null
            isVibrating = false
            Log.d(TAG, "震动已停止")
        } catch (e: Exception) {
            Log.e(TAG, "停止震动失败", e)
        }
    }

    /**
     * 停止声音
     */
    fun stopSound() {
        try {
            mediaPlayer?.apply {
                if (isPlaying) {
                    stop()
                }
                release()
            }
            mediaPlayer = null
            isPlaying = false
            Log.d(TAG, "声音已停止")
        } catch (e: Exception) {
            Log.e(TAG, "停止声音失败", e)
        }
    }

    /**
     * 停止所有提醒
     */
    fun stopAlert() {
        stopVibration()
        stopSound()
        Log.d(TAG, "所有提醒已停止")
    }

    /**
     * 检查是否正在提醒
     */
    fun isAlerting(): Boolean {
        return isVibrating || isPlaying
    }

    /**
     * 释放所有资源
     */
    fun release() {
        stopAlert()
    }
}