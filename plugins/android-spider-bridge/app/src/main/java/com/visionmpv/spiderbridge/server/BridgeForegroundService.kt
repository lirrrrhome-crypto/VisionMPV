package com.visionmpv.spiderbridge.server

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.visionmpv.spiderbridge.BuildConfig
import com.visionmpv.spiderbridge.R
import com.visionmpv.spiderbridge.core.BridgeStore
import com.visionmpv.spiderbridge.core.SecurityGuard
import com.visionmpv.spiderbridge.runtime.DexJarRuntime
import com.visionmpv.spiderbridge.runtime.PythonEngineLoader
import com.visionmpv.spiderbridge.runtime.QuickJsRuntime
import com.visionmpv.spiderbridge.runtime.SpiderManager
import com.visionmpv.spiderbridge.ui.MainActivity
import fi.iki.elonen.NanoHTTPD
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Shared runtime singleton coordinating BridgeStore, SpiderManager, and T4BridgeServer
 * across BridgeForegroundService and MainActivity.
 */
object BridgeRuntimeHolder {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val listeners = CopyOnWriteArrayList<() -> Unit>()

    @Volatile
    private var initialized = false

    lateinit var store: BridgeStore
        private set

    lateinit var manager: SpiderManager
        private set

    @Volatile
    var server: T4BridgeServer? = null
        private set

    @Volatile
    var lastError: String = ""
        private set

    private var cachedUiHtml: String? = null

    @Synchronized
    fun ensureInitialized(context: Context) {
        if (initialized) return
        val appCtx = context.applicationContext
        store = BridgeStore(File(appCtx.filesDir, "bridge_data"))
        val dex = DexJarRuntime(appCtx)
        val js = QuickJsRuntime()
        val py = PythonEngineLoader.create(appCtx)
        manager = SpiderManager(store, File(appCtx.cacheDir, "bridge_cache"), dex, js, py)
        cachedUiHtml = runCatching {
            appCtx.assets.open("ui/index.html").bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull()
        initialized = true
    }

    @Synchronized
    fun startServer(context: Context): Boolean {
        ensureInitialized(context)
        stopServerInternal()
        val bindHost = if (store.state.lanShareEnabled) null else "127.0.0.1"
        val port = store.state.port
        return try {
            val srv = T4BridgeServer(
                bindHost = bindHost,
                port = port,
                store = store,
                manager = manager,
                appVersion = BuildConfig.VERSION_NAME,
                uiHtmlProvider = { cachedUiHtml ?: "" },
                onLanShareToggled = {
                    mainHandler.post {
                        startServer(context.applicationContext)
                        notifyChanged()
                    }
                }
            )
            srv.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
            server = srv
            lastError = ""
            notifyChanged()
            true
        } catch (e: Throwable) {
            lastError = e.message ?: e.javaClass.simpleName
            notifyChanged()
            false
        }
    }

    @Synchronized
    fun stopServer() {
        stopServerInternal()
        notifyChanged()
    }

    private fun stopServerInternal() {
        runCatching { server?.stop() }
        server = null
    }

    fun isRunning(): Boolean = server?.isAlive == true

    fun activePort(): Int = server?.activePort() ?: if (initialized) store.state.port else BridgeStore.DEFAULT_PORT

    fun primaryLanOrigin(): String {
        val port = activePort()
        val lan = SecurityGuard.detectLanIPv4Addresses().firstOrNull()
        return if (initialized && store.state.lanShareEnabled && lan != null) {
            "http://$lan:$port"
        } else {
            "http://127.0.0.1:$port"
        }
    }

    fun addListener(listener: () -> Unit) {
        listeners.addIfAbsent(listener)
    }

    fun removeListener(listener: () -> Unit) {
        listeners.remove(listener)
    }

    fun notifyChanged() {
        mainHandler.post {
            for (l in listeners) l()
        }
    }
}

/**
 * Keeps the local T4 HTTP bridge alive in the background so VisionMPV (on this device
 * or on LAN devices such as iOS / Apple TV / Xbox) can reach spiders smoothly.
 */
class BridgeForegroundService : Service() {

    override fun onCreate() {
        super.onCreate()
        BridgeRuntimeHolder.ensureInitialized(this)
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                BridgeRuntimeHolder.stopServer()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_RESTART -> {
                BridgeRuntimeHolder.startServer(this)
            }
            else -> {
                if (!BridgeRuntimeHolder.isRunning()) {
                    BridgeRuntimeHolder.startServer(this)
                }
            }
        }
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        BridgeRuntimeHolder.stopServer()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val existing = nm.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return
        val ch = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_desc)
            setShowBadge(false)
        }
        nm.createNotificationChannel(ch)
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, BridgeForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val lan = BridgeRuntimeHolder.store.state.lanShareEnabled
        val origin = BridgeRuntimeHolder.primaryLanOrigin()
        val text = if (lan) {
            getString(R.string.notification_running_lan, origin)
        } else {
            getString(R.string.notification_running_local, origin)
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_upload_done)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, getString(R.string.action_stop_service), stopIntent)
            .build()
    }

    companion object {
        const val ACTION_START = "com.visionmpv.spiderbridge.action.START"
        const val ACTION_STOP = "com.visionmpv.spiderbridge.action.STOP"
        const val ACTION_RESTART = "com.visionmpv.spiderbridge.action.RESTART"
        private const val CHANNEL_ID = "vision_spider_bridge_service"
        private const val NOTIFICATION_ID = 17900

        fun start(context: Context) {
            val intent = Intent(context, BridgeForegroundService::class.java).apply { action = ACTION_START }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun restart(context: Context) {
            val intent = Intent(context, BridgeForegroundService::class.java).apply { action = ACTION_RESTART }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.startService(Intent(context, BridgeForegroundService::class.java).apply { action = ACTION_STOP })
        }
    }
}
