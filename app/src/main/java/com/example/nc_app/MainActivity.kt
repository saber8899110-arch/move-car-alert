package com.example.nc_app

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nc_app.data.AlertRecord
import com.example.nc_app.data.AlertRecordDatabase
import com.example.nc_app.ui.SettingsScreen
import com.example.nc_app.ui.formatTimestamp
import com.example.nc_app.util.SharedPreferencesManager
import com.example.nc_app.ui.theme.NC_APPTheme
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * 主Activity
 */
class MainActivity : ComponentActivity() {

    private val database by lazy { AlertRecordDatabase.getDatabase(this) }
    private val dao by lazy { database.alertRecordDao() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NC_APPTheme {
                MainScreen(
                    dao = dao,
                    context = this
                )
            }
        }
    }
}

/**
 * 主界面
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(dao: com.example.nc_app.data.AlertRecordDao, context: Context) {
    var showSettings by remember { mutableStateOf(false) }
    var records by remember { mutableStateOf<List<AlertRecord>>(emptyList()) }
    val scope = rememberCoroutineScope()

    if (showSettings) {
        SettingsScreen(onBack = { showSettings = false })
        return
    }

    // 监听数据库变化
    LaunchedEffect(Unit) {
        dao.getAllRecords().collectLatest { recordList ->
            records = recordList
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("挪车提醒") },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "设置")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 服务状态卡片
            ServiceStatusCard(context)

            Spacer(modifier = Modifier.height(16.dp))

            // 提醒记录标题
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.History, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "提醒记录",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (records.isNotEmpty()) {
                    TextButton(onClick = {
                        scope.launch {
                            dao.deleteAllRecords()
                        }
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "清空")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("清空")
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 提醒记录列表
            if (records.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "暂无提醒记录",
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(records) { record ->
                        AlertRecordItem(record, onDelete = {
                            scope.launch {
                                dao.deleteRecord(record.id)
                            }
                        })
                    }
                }
            }
        }
    }
}

/**
 * 服务状态卡片
 */
@Composable
fun ServiceStatusCard(context: Context) {
    var isServiceEnabled by remember { mutableStateOf(SharedPreferencesManager.isServiceEnabled(context)) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isServiceEnabled)
                Color(0xFFE8F5E9)
            else
                Color(0xFFFFEBEE)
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (isServiceEnabled) Color(0xFF4CAF50) else Color(0xFFF44336)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isServiceEnabled) "通知监听已启用" else "通知监听未启用",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Switch(
                    checked = isServiceEnabled,
                    onCheckedChange = { enabled ->
                        isServiceEnabled = enabled
                        SharedPreferencesManager.setServiceEnabled(context, enabled)
                        if (enabled) {
                            // 引导用户开启通知使用权
                            openNotificationListenerSettings(context)
                        }
                    }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isServiceEnabled)
                    "挪车提醒服务正在运行，收到挪车短信时将强提醒"
                else
                    "请开启开关并授予通知使用权",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 提醒记录条目
 */
@Composable
fun AlertRecordItem(record: AlertRecord, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "匹配关键词: ${record.keyword}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatTimestamp(record.timestamp),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "删除",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = record.content,
                fontSize = 14.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (record.sender.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "发送者: ${record.sender}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary
                )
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
