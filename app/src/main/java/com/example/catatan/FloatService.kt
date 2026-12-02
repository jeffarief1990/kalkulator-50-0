package com.example.catatan

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.Toast
import kotlin.math.max

/**
 * Kalkulator melayang di atas semua aplikasi. Jendela overlay hanya seukuran kalkulator,
 * jadi sentuhan di luar kotaknya langsung diteruskan ke aplikasi di bawahnya.
 * Widget homescreen tidak disentuh sama sekali.
 */
class FloatService : Service() {
    private var wm: WindowManager? = null
    private var view: FloatView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            shutdown()
            return START_NOT_STICKY
        }
        goForeground()
        if (!Settings.canDrawOverlays(this)) {
            shutdown()
            return START_NOT_STICKY
        }
        showOverlay()
        return START_NOT_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        view?.keepOnScreen()
    }

    override fun onDestroy() {
        removeOverlay()
        if (instance === this) instance = null
        super.onDestroy()
    }

    @Suppress("DEPRECATION")
    private fun goForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Kalkulator melayang", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val stopPi = PendingIntent.getService(
            this, 1, Intent(this, FloatService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL) else Notification.Builder(this)
        b.setSmallIcon(R.drawable.ic_book)
            .setContentTitle("Kalkulator melayang aktif")
            .setContentText("Ketuk Tutup untuk mematikan")
            .setOngoing(true)
            .addAction(Notification.Action.Builder(Icon.createWithResource(this, R.drawable.ic_book), "Tutup", stopPi).build())
        val n = b.build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    @Suppress("DEPRECATION")
    private fun showOverlay() {
        if (view != null) return
        val m = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        wm = m
        val dm = resources.displayMetrics
        val (bw, bh) = baseSizeDp(this)
        val density = dm.density
        val maxScale = minOf(dm.widthPixels / (bw * density), dm.heightPixels / (bh * density))
        val scale = (Store.floatScale(this) / 100f).coerceIn(FloatView.MIN_SCALE, max(FloatView.MIN_SCALE, maxScale))
        val w = (bw * density * scale).toInt()
        val h = (bh * density * scale).toInt()

        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE
        val lp = WindowManager.LayoutParams(
            w, h, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.TOP or Gravity.START
        val sx = Store.floatX(this)
        val sy = Store.floatY(this)
        lp.x = (if (sx == Int.MIN_VALUE) (dm.widthPixels - w) / 2 else sx).coerceIn(0, max(0, dm.widthPixels - w))
        lp.y = (if (sy == Int.MIN_VALUE) dm.heightPixels / 4 else sy).coerceIn(0, max(0, dm.heightPixels - h))
        lp.title = "Kalkulator"

        val v = FloatView(this, m, lp) { shutdown() }
        try {
            m.addView(v, lp)
            view = v
        } catch (e: Exception) {
            Toast.makeText(this, "Tidak bisa menampilkan kalkulator melayang", Toast.LENGTH_LONG).show()
            shutdown()
        }
    }

    private fun removeOverlay() {
        val v = view ?: return
        try { wm?.removeView(v) } catch (_: Exception) {}
        v.release()
        view = null
    }

    private fun shutdown() {
        removeOverlay()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        const val ACTION_START = "com.example.catatan.FLOAT_START"
        const val ACTION_STOP = "com.example.catatan.FLOAT_STOP"
        private const val CHANNEL = "float"
        private const val NOTIF_ID = 77

        @Volatile private var instance: FloatService? = null
        private val main = Handler(Looper.getMainLooper())

        val isRunning: Boolean get() = instance?.view != null

        /** Segarkan tampilan kalkulator melayang (dipanggil saat catatan atau pengaturan berubah). */
        fun refreshIfRunning() {
            val s = instance ?: return
            main.post { s.view?.refresh() }
        }

        /** Hitung ulang ukuran dan posisi jendela dari pengaturan yang tersimpan. */
        fun relayoutIfRunning() {
            val s = instance ?: return
            main.post { s.removeOverlay(); s.showOverlay() }
        }

        /** Nyalakan kalkulator melayang. Kalau izin overlay belum ada, buka layar izinnya. */
        fun start(ctx: Context): Boolean {
            if (!Settings.canDrawOverlays(ctx)) {
                Toast.makeText(
                    ctx, "Izinkan \"Tampil di atas aplikasi lain\" untuk aplikasi ini, lalu tekan Float lagi",
                    Toast.LENGTH_LONG
                ).show()
                ctx.startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + ctx.packageName))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                return false
            }
            val i = Intent(ctx, FloatService::class.java).setAction(ACTION_START)
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i) else ctx.startService(i)
            return true
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, FloatService::class.java))
        }

        /**
         * Ukuran dasar (dp, skala 100%) jendela melayang. Pertama kali diambil dari ukuran widget di homescreen,
         * lalu disimpan; cadangan 250 x 250 dp kalau widget tidak ditemukan.
         */
        fun baseSizeDp(ctx: Context): Pair<Int, Int> {
            val w0 = Store.floatBaseW(ctx)
            val h0 = Store.floatBaseH(ctx)
            if (w0 > 0 && h0 > 0) return w0 to h0
            var bw = 0
            var bh = 0
            try {
                val mgr = AppWidgetManager.getInstance(ctx)
                val ids = mgr.getAppWidgetIds(ComponentName(ctx, CatatanWidget::class.java))
                if (ids.isNotEmpty()) {
                    val o = mgr.getAppWidgetOptions(ids[0])
                    val land = ctx.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                    bw = o.getInt(if (land) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
                    bh = o.getInt(if (land) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
                }
            } catch (_: Exception) {}
            if (bw <= 0 || bh <= 0) { bw = 250; bh = 250 }
            Store.setFloatBase(ctx, bw, bh)
            return bw to bh
        }
    }
}
