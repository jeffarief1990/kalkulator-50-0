package com.example.catatan

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews

/** type: 0 = angka (kolom kiri), 1 = operator/aksi (kolom kanan), 3 = kontrol widget */
private class KeyDef(val id: Int, val code: String, val type: Int)

private val KEYS = listOf(
    // Baris 1: 7 | 8 | 9 | BS | ENTER
    KeyDef(R.id.k_7, "7", 0), KeyDef(R.id.k_8, "8", 0), KeyDef(R.id.k_9, "9", 0),
    KeyDef(R.id.k_bs, "BS", 1), KeyDef(R.id.k_enter, "ENTER", 1),

    // Baris 2: 4 | 5 | 6 | * | /
    KeyDef(R.id.k_4, "4", 0), KeyDef(R.id.k_5, "5", 0), KeyDef(R.id.k_6, "6", 0),
    KeyDef(R.id.k_mul, "*", 1), KeyDef(R.id.k_div, "/", 1),

    // Baris 3: 1 | 2 | 3 | + | -
    KeyDef(R.id.k_1, "1", 0), KeyDef(R.id.k_2, "2", 0), KeyDef(R.id.k_3, "3", 0),
    KeyDef(R.id.k_add, "+", 1), KeyDef(R.id.k_sub, "-", 1),

    // Baris 4: 0 | % | . (label tampil ',' saat pemisah ribuan menyala) | Left | Right
    KeyDef(R.id.k_0, "0", 0), KeyDef(R.id.k_pct, "%", 1), KeyDef(R.id.k_dot, ".", 0),
    KeyDef(R.id.k_left, "L", 1), KeyDef(R.id.k_right, "R", 1)
)

class CatatanWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            appWidgetManager.updateAppWidget(id, buildWidget(context, appWidgetManager, id))
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        appWidgetManager.updateAppWidget(appWidgetId, buildWidget(context, appWidgetManager, appWidgetId))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_KEY) {
            val key = intent.getStringExtra(EXTRA_KEY) ?: return
            handleKey(context, key)
            val scroll = !key.startsWith("GOTO:")
            quickUpdate(context, scroll = scroll)
            if (scroll) {
                // Kirim ulang perintah gulir sesaat kemudian, setelah daftar selesai memuat baris baru.
                val pending: android.content.BroadcastReceiver.PendingResult? = goAsync()
                Handler(Looper.getMainLooper()).postDelayed({
                    try { scrollOnly(context) } finally { pending?.finish() }
                }, SCROLL_RETRY_MS)
            }
        }
    }

    companion object {
        const val ACTION_KEY = "com.example.catatan.KEY"
        const val EXTRA_KEY = "key"
        /** Jeda (ms) sebelum perintah gulir dikirim ulang setelah tombol ditekan. */
        const val SCROLL_RETRY_MS = 200L

        fun scrollOnly(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, CatatanWidget::class.java))
            if (ids.isEmpty()) return
            val rv = RemoteViews(ctx.packageName, R.layout.widget_main)
            rv.setScrollPosition(R.id.notes_list, LineCache.cursorLine(Store.getText(ctx), Store.getCursor(ctx)))
            for (id in ids) mgr.partiallyUpdateAppWidget(id, rv)
        }

        fun quickUpdate(ctx: Context, scroll: Boolean) {
            FloatService.refreshIfRunning()
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, CatatanWidget::class.java))
            if (ids.isEmpty()) return
            val text = Store.getText(ctx)
            val cursor = Store.getCursor(ctx)
            val rv = RemoteViews(ctx.packageName, R.layout.widget_main)
            rv.setTextViewText(R.id.total_value, fmtTotal(ctx, LineCache.total(text)))
            if (scroll) rv.setScrollPosition(R.id.notes_list, LineCache.cursorLine(text, cursor))
            for (id in ids) {
                mgr.notifyAppWidgetViewDataChanged(id, R.id.notes_list)
                mgr.partiallyUpdateAppWidget(id, rv)
            }
        }

        fun updateAll(ctx: Context) {
            FloatService.refreshIfRunning()
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, CatatanWidget::class.java))
            for (id in ids) {
                mgr.updateAppWidget(id, buildWidget(ctx, mgr, id))
            }
        }
    }
}

/** Angka Total sesuai pengaturan pemisah ribuan. */
private fun fmtTotal(ctx: Context, v: Double): CharSequence =
    if (Store.thousandSep(ctx)) {
        val opaque = 0xFF000000.toInt()
        SepStyle.colorize(Calc.formatGrouped(v), opaque or Store.dotColor(ctx), Store.sepSpacing(ctx), Store.dotScale(ctx))
    } else Calc.format(v)

/** Alpha 0-255 dari persen transparansi (100 = tembus penuh). */
private fun alphaOf(transp: Int): Int = (100 - transp.coerceIn(0, 100)) * 255 / 100

private fun handleKey(ctx: Context, key: String) {
    when (key) {
        else -> Editor.apply(ctx, key)
    }
}

/** Tinggi satu baris teks (px) untuk ukuran sp tertentu. */
private fun lineHeightPx(dm: android.util.DisplayMetrics, sp: Float): Float {
    val p = Paint()
    p.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, dm)
    val fm = p.fontMetrics
    return fm.bottom - fm.top
}

/** Ukuran huruf terbesar (<= diminta) yang masih muat di kotak setinggi targetPx. */
private fun fitSp(dm: android.util.DisplayMetrics, wantSp: Float, targetPx: Float): Float {
    var sp = wantSp
    while (sp > 8f && lineHeightPx(dm, sp) * 1.15f > targetPx) sp -= 1f
    return sp
}

private fun keyIntent(ctx: Context, requestCode: Int, code: String): PendingIntent {
    val i = Intent(ctx, CatatanWidget::class.java)
        .setAction(CatatanWidget.ACTION_KEY)
        .putExtra(CatatanWidget.EXTRA_KEY, code)
    return PendingIntent.getBroadcast(
        ctx, requestCode, i,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
}

private fun buildWidget(ctx: Context, mgr: AppWidgetManager, widgetId: Int): RemoteViews {
    val rv = RemoteViews(ctx.packageName, R.layout.widget_main)
    val res = ctx.resources
    val density = res.displayMetrics.density
    val opaque = 0xFF000000.toInt()

    val rgbText = Store.textColor(ctx)
    val textColor = opaque or rgbText
    val dimColor = (0x99 shl 24) or rgbText
    val alpha = (100 - Store.bgTransp(ctx)) * 255 / 100
    rv.setInt(R.id.root, "setBackgroundColor", (alpha shl 24) or Store.bgColor(ctx))

    val leftBg = (alphaOf(Store.leftBgTransp(ctx)) shl 24) or Store.leftBgColor(ctx)
    val rightBg = (alphaOf(Store.rightBgTransp(ctx)) shl 24) or Store.rightBgColor(ctx)

    val noteSize = Store.fontSize(ctx)
    val padVisible = Store.padVisible(ctx)
    // Tinggi kotak tombol tetap, diatur dari Pengaturan (slider). Ukuran huruf tidak mengubah kotak.
    val targetPx = Store.keyHeight(ctx) * density
    val dm = res.displayMetrics

    // ---- tombol ----
    // Warna tombol: satu warna untuk semua angka, satu warna untuk semua fungsi/operator.
    val numKeyArgb = (alphaOf(Store.numKeyTransp(ctx)) shl 24) or Store.numKeyColor(ctx)
    val funcKeyArgb = (alphaOf(Store.funcKeyTransp(ctx)) shl 24) or Store.funcKeyColor(ctx)
    KEYS.forEachIndexed { i, k ->
        val bgc = if (k.type == 0) leftBg else rightBg

        rv.setTextColor(k.id, if (k.type == 0) numKeyArgb else funcKeyArgb)
        val wantSp = if (k.type == 0) Store.numberKeySize(ctx).toFloat() else Store.operatorKeySize(ctx).toFloat()
        val sp = fitSp(dm, wantSp, targetPx)
        val vPad = ((targetPx - lineHeightPx(dm, sp)) / 2f).toInt().coerceAtLeast(0)
        rv.setTextViewTextSize(k.id, TypedValue.COMPLEX_UNIT_SP, sp)
        rv.setInt(k.id, "setBackgroundColor", bgc)
        rv.setViewPadding(k.id, 0, vPad, 0, vPad)
        rv.setOnClickPendingIntent(k.id, keyIntent(ctx, i, k.code))
    }
    // Label tombol desimal mengikuti tampilan: koma saat pemisah ribuan menyala (yang diketik tetap titik).
    rv.setTextViewText(R.id.k_dot, if (Store.thousandSep(ctx)) "," else ".")
    rv.setViewVisibility(R.id.pad_container, if (padVisible) View.VISIBLE else View.GONE)

    // ---- tombol Float (membuka kalkulator melayang) ----
    rv.setViewVisibility(R.id.float_row, if (Store.showFloatBtn(ctx)) View.VISIBLE else View.GONE)
    rv.setTextColor(R.id.float_btn, dimColor)
    rv.setOnClickPendingIntent(
        R.id.float_btn,
        PendingIntent.getActivity(
            ctx, 300, Intent(ctx, FloatLauncherActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    )

    // ---- isi catatan ----
    val text = Store.getText(ctx)
    val cursor = Store.getCursor(ctx)
    val cl = LineCache.cursorLine(text, cursor)
    val total = LineCache.total(text)

    mgr.notifyAppWidgetViewDataChanged(widgetId, R.id.notes_list)
    val svc = Intent(ctx, NoteListService::class.java)
        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
    svc.data = Uri.parse(svc.toUri(Intent.URI_INTENT_SCHEME))
    rv.setRemoteAdapter(R.id.notes_list, svc)

    val tplIntent = Intent(ctx, CatatanWidget::class.java).setAction(CatatanWidget.ACTION_KEY)
    val tplFlags = if (Build.VERSION.SDK_INT >= 31) {
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
    } else {
        PendingIntent.FLAG_UPDATE_CURRENT
    }
    rv.setPendingIntentTemplate(
        R.id.notes_list,
        PendingIntent.getBroadcast(ctx, 200, tplIntent, tplFlags)
    )

    rv.setScrollPosition(R.id.notes_list, cl)

    // ---- total ----
    rv.setTextViewText(R.id.total_value, fmtTotal(ctx, total))
    rv.setTextViewTextSize(R.id.total_label, TypedValue.COMPLEX_UNIT_SP, noteSize.toFloat())
    rv.setTextViewTextSize(R.id.total_value, TypedValue.COMPLEX_UNIT_SP, noteSize.toFloat())
    rv.setTextColor(R.id.total_label, dimColor)
    rv.setTextColor(R.id.total_value, textColor)
    rv.setViewVisibility(R.id.total_row, if (Store.showTotal(ctx)) View.VISIBLE else View.GONE)

    return rv
}
