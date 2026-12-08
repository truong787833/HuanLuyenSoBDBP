package vn.bdbp.huanluyenso.server

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import vn.bdbp.huanluyenso.MainActivity
import vn.bdbp.huanluyenso.data.ServerState
import vn.bdbp.huanluyenso.network.MdnsAdvertiser
import java.io.File

class HuanLuyenServerService : Service() {

    private var httpServer: HuanLuyenHttpServer? = null
    private var mdnsAdvertiser: MdnsAdvertiser? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopServerInternal()
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_START -> {
                val rootPath = intent.getStringExtra(EXTRA_ROOT_PATH).orEmpty()
                val port = intent.getIntExtra(EXTRA_PORT, 8080)
                val displayUrl = intent.getStringExtra(EXTRA_DISPLAY_URL).orEmpty()
                startServerInternal(rootPath, port, displayUrl)
            }
        }
        return START_STICKY
    }

    private fun startServerInternal(rootPath: String, port: Int, displayUrl: String) {
        stopServerOnly()

        val rootDir = File(rootPath)
        if (!rootDir.exists() || !rootDir.isDirectory) {
            _serverState.value = ServerState(
                isRunning = false,
                port = port,
                rootPath = rootPath,
                errorMessage = "Thư mục học liệu không tồn tại hoặc không thể truy cập."
            )
            stopSelf()
            return
        }

        try {
            val server = HuanLuyenHttpServer(applicationContext, rootDir, port) { uniqueDevices, totalHits ->
                _serverState.value = _serverState.value.copy(
                    connectedDevicesCount = uniqueDevices,
                    totalAccessCount = totalHits
                )
            }
            server.start(5000, false)
            httpServer = server

            mdnsAdvertiser = MdnsAdvertiser(applicationContext).apply { start() }

            acquireLocks()

            val notification = buildNotification(displayUrl.ifBlank { "Cổng $port" })
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }

            _serverState.value = ServerState(
                isRunning = true,
                activeUrl = displayUrl,
                port = port,
                rootPath = rootPath,
                errorMessage = null,
                connectedDevicesCount = 0,
                totalAccessCount = 0L
            )
        } catch (e: Exception) {
            releaseLocks()
            _serverState.value = ServerState(
                isRunning = false,
                port = port,
                rootPath = rootPath,
                errorMessage = "Không thể khởi chạy máy chủ trên cổng $port: ${e.message}"
            )
            stopSelf()
        }
    }

    private fun stopServerOnly() {
        try {
            mdnsAdvertiser?.stop()
        } catch (_: Exception) {
        }
        mdnsAdvertiser = null
        try {
            httpServer?.stop()
        } catch (_: Exception) {
        }
        httpServer = null
    }

    private fun stopServerInternal() {
        stopServerOnly()
        releaseLocks()
        _serverState.value = _serverState.value.copy(
            isRunning = false,
            errorMessage = null
        )
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun acquireLocks() {
        if (wakeLock == null) {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "HocLieuSoBDBP::ServerWakeLock"
            ).apply {
                setReferenceCounted(false)
                acquire()
            }
        }

        if (wifiLock == null) {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            val lockMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WifiManager.WIFI_MODE_FULL_LOW_LATENCY
            } else {
                WifiManager.WIFI_MODE_FULL_HIGH_PERF
            }
            wifiLock = wm.createWifiLock(lockMode, "HocLieuSoBDBP::ServerWifiLock").apply {
                setReferenceCounted(false)
                acquire()
            }
        }
    }

    private fun releaseLocks() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {
        }
        wakeLock = null

        try {
            if (wifiLock?.isHeld == true) wifiLock?.release()
        } catch (_: Exception) {
        }
        wifiLock = null
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Máy chủ Học Liệu Số BĐBP",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Thông báo trạng thái máy chủ phát học liệu ngoại tuyến"
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(urlText: String): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, HuanLuyenServerService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            101,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Huấn Luyện Số BĐBP đang phát")
            .setContentText("Truy cập: $urlText")
            .setSmallIcon(android.R.drawable.stat_sys_upload_done)
            .setOngoing(true)
            .setContentIntent(openPendingIntent)
            .addAction(
                android.R.drawable.ic_media_pause,
                "Dừng phát",
                stopPendingIntent
            )
            .build()
    }

    override fun onDestroy() {
        stopServerOnly()
        releaseLocks()
        _serverState.value = _serverState.value.copy(isRunning = false)
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "vn.bdbp.huanluyenso.ACTION_START_SERVER"
        const val ACTION_STOP = "vn.bdbp.huanluyenso.ACTION_STOP_SERVER"
        const val EXTRA_ROOT_PATH = "extra_root_path"
        const val EXTRA_PORT = "extra_port"
        const val EXTRA_DISPLAY_URL = "extra_display_url"

        private const val CHANNEL_ID = "hoc_lieu_server_channel"
        private const val NOTIFICATION_ID = 1001

        private val _serverState = MutableStateFlow(ServerState())
        val serverState: StateFlow<ServerState> = _serverState.asStateFlow()

        fun startService(context: Context, rootPath: String, port: Int, displayUrl: String) {
            val intent = Intent(context, HuanLuyenServerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_ROOT_PATH, rootPath)
                putExtra(EXTRA_PORT, port)
                putExtra(EXTRA_DISPLAY_URL, displayUrl)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, HuanLuyenServerService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}

