package com.example.catatan

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.ScaleXSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private class FKey(val label: String, val code: String, val type: Int)

private val FLOAT_KEYS = listOf(
    listOf(FKey("7", "7", 0), FKey("8", "8", 0), FKey("9", "9", 0), FKey("⌫", "BS", 1), FKey("✔\uFE0E", "ENTER", 1)),
    listOf(FKey("4", "4", 0), FKey("5", "5", 0), FKey("6", "6", 0), FKey("×", "*", 1), FKey("÷", "/", 1)),
    listOf(FKey("1", "1", 0), FKey("2", "2", 0), FKey("3", "3", 0), FKey("+", "+", 1), FKey("−", "-", 1)),
    listOf(FKey("0", "0", 0), FKey("%", "%", 1), FKey(".", ".", 0), FKey("‹", "L", 1), FKey("›", "R", 1))
)

private const val FLOAT_OPS = "+−×÷"

private fun floatOpAt(line: String, i: Int): Boolean =
    i + 3 <= line.length && line[i] == ' ' && line[i + 2] == ' ' && FLOAT_OPS.indexOf(line[i + 1]) >= 0

/**
 * Tampilan kalkulator melayang: catatan, Total, dan keypad, memakai Editor, Calc, LineCache, SepStyle,
 * dan Store yang sama dengan widget (jadi catatan dan semua pengaturan tampilan ikut sama).
 * Pegangan di tepi atas: geser = pindah, tekan lama = mode atur (bingkai dan pegangan sudut untuk ubah ukuran).
 */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class FloatView(
    private val ctx: Context,
    private val wm: WindowManager,
    private val lp: WindowManager.LayoutParams,
    private val onClose: () -> Unit
) : FrameLayout(ctx) {

    private val dm = resources.displayMetrics
    private val density = dm.density
    private val baseW: Int
    private val baseH: Int
    /** Skala saat isi terakhir dibangun (1.0 = ukuran dasar). */
    private var scale: Float
    private var editMode = false
    private var busy = false
    private val handler = Handler(Looper.getMainLooper())
    private val slop = ViewConfiguration.get(ctx).scaledTouchSlop

    private var content: View? = null
    private var scrollView: ScrollView? = null
    private var closeBtn: TextView? = null
    private var savedScrollY = 0
    private val corner: TextView

    init {
        val b = FloatService.baseSizeDp(ctx)
        baseW = b.first
        baseH = b.second
        scale = lp.width / (baseW * density)
        corner = TextView(ctx).apply {
            text = "◢"
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            background = GradientDrawable().apply { setColor(0xCC4FC3F7.toInt()); cornerRadius = dpFix(6f).toFloat() }
            visibility = View.GONE
        }
        corner.setOnTouchListener { _, e -> onCornerTouch(e) }
        rebuild()
    }

    // ---------- ukuran ----------
    private fun px(dp: Float): Int = (dp * density * scale).roundToInt()
    private fun dpFix(dp: Float): Int = (dp * density).roundToInt()
    private fun spPx(sp: Float): Float = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, dm) * scale
    private fun alphaOf(transp: Int): Int = (100 - transp.coerceIn(0, 100)) * 255 / 100

    private fun lineHeightPx(sp: Float): Float {
        val p = Paint()
        p.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, dm)
        val fm = p.fontMetrics
        return fm.bottom - fm.top
    }

    private fun fitSp(wantSp: Float, targetPx: Float): Float {
        var sp = wantSp
        while (sp > 8f && lineHeightPx(sp) * 1.15f > targetPx) sp -= 1f
        return sp
    }

    private fun maxScale(): Float = min(dm.widthPixels / (baseW * density), dm.heightPixels / (baseH * density))

    // ---------- membangun isi ----------
    fun refresh() {
        if (busy) return
        rebuild()
    }

    private fun rebuild() {
        savedScrollY = scrollView?.scrollY ?: savedScrollY
        removeAllViews()
        val c = buildContent()
        content = c
        addView(c, FrameLayout.LayoutParams(lp.width, lp.height))
        addView(corner, FrameLayout.LayoutParams(dpFix(36f), dpFix(36f), Gravity.BOTTOM or Gravity.END))
        applyEditVisuals()
    }

    private fun applyEditVisuals() {
        corner.visibility = if (editMode) View.VISIBLE else View.GONE
        foreground = if (editMode) GradientDrawable().apply {
            setColor(Color.TRANSPARENT)
            setStroke(dpFix(2f), 0xFF4FC3F7.toInt())
        } else null
        closeBtn?.text = if (editMode) "✓" else "✕"
    }

    private fun setEdit(on: Boolean) {
        editMode = on
        applyEditVisuals()
    }

    private fun fmtTotal(v: Double, group: Boolean, dotColor: Int, spacing: Int, dotScale: Int): CharSequence =
        if (group) SepStyle.colorize(Calc.formatGrouped(v), dotColor, spacing, dotScale) else Calc.format(v)

    private fun exprText(
        line: String, cursorCol: Int, group: Boolean,
        opColor: Int, dotColor: Int, spacing: Int, dotScale: Int
    ): CharSequence {
        val g = Calc.groupLine(line, group)
        val sb = SpannableStringBuilder(g.text)
        var i = 0
        while (i < line.length) {
            if (floatOpAt(line, i)) {
                sb.setSpan(ForegroundColorSpan(opColor), g.idx[i], g.idx[i + 2] + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                i += 3
            } else {
                i++
            }
        }
        if (group) {
            for (p in g.seps) {
                sb.setSpan(ScaleXSpan(spacing / 100f), p, p + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            for (k in line.indices) {
                if (line[k] == '.') {
                    sb.setSpan(ForegroundColorSpan(dotColor), g.idx[k], g.idx[k] + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb.setSpan(RelativeSizeSpan(dotScale / 100f), g.idx[k], g.idx[k] + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
        }
        if (cursorCol >= 0) sb.insert(g.cursorPos(cursorCol).coerceIn(0, sb.length), "|")
        if (sb.isEmpty()) sb.append(" ")
        return sb
    }

    private fun buildContent(): View {
        val c = ctx
        val opaque = 0xFF000000.toInt()
        val rgbText = Store.textColor(c)
        val textColor = opaque or rgbText
        val dimColor = (0x99 shl 24) or rgbText
        val opColor = opaque or Store.opColor(c)
        val dotColor = opaque or Store.dotColor(c)
        val group = Store.thousandSep(c)
        val spacing = Store.sepSpacing(c)
        val dotScale = Store.dotScale(c)
        val noteSp = Store.fontSize(c).toFloat()

        val root = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor((alphaOf(Store.bgTransp(c)) shl 24) or Store.bgColor(c))
            setPadding(px(6f), 0, px(6f), px(6f))
        }

        // ---- pegangan atas ----
        val handleH = max(px(18f), dpFix(16f))
        root.addView(buildHandle(dimColor, handleH), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, handleH))

        // ---- catatan ----
        val text = Store.getText(c)
        val cursor = Store.getCursor(c)
        val lines = text.split("\n")
        var cl = lines.lastIndex
        var cc = lines[cl].length
        var off = 0
        var found = false
        val list = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val rows = ArrayList<View>()
        val showNum = Store.showNumbers(c)
        for (i in lines.indices) {
            val line = lines[i]
            if (!found && cursor <= off + line.length) { cl = i; cc = cursor - off; found = true }
            off += line.length + 1
        }
        off = 0
        for (i in lines.indices) {
            val line = lines[i]
            val start = off
            off += line.length + 1
            val row = LinearLayout(c).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, px(5f), 0, px(5f))
            }
            val num = TextView(c).apply {
                text = (i + 1).toString()
                setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(noteSp * 0.8f))
                setTextColor(dimColor)
                gravity = Gravity.END
                maxLines = 1
                setPadding(0, 0, px(6f), 0)
                visibility = if (showNum) View.VISIBLE else View.GONE
            }
            row.addView(num, LinearLayout.LayoutParams(px(28f), ViewGroup.LayoutParams.WRAP_CONTENT))
            val expr = TextView(c).apply {
                text = exprText(line, if (i == cl) cc else -1, group, opColor, dotColor, spacing, dotScale)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(noteSp))
                setTextColor(textColor)
            }
            row.addView(expr, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            val resStr = LineCache.display(line, group)
            val res = TextView(c).apply {
                text = if (group) SepStyle.colorize(resStr, dotColor, spacing, dotScale) else resStr
                setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(noteSp))
                setTextColor(textColor)
                gravity = Gravity.END
                maxLines = 1
                setPadding(px(8f), 0, 0, 0)
            }
            row.addView(res, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            val gotoPos = start + line.length
            row.setOnClickListener {
                Editor.apply(ctx, "GOTO:$gotoPos")
                CatatanWidget.quickUpdate(ctx, false)
            }
            list.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            rows.add(row)
        }
        val sv = ScrollView(c).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(list, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        scrollView = sv
        root.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        val cursorRow = rows.getOrNull(cl)
        val restoreY = savedScrollY
        sv.viewTreeObserver.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
            override fun onGlobalLayout() {
                if (sv.viewTreeObserver.isAlive) sv.viewTreeObserver.removeOnGlobalLayoutListener(this)
                sv.scrollTo(0, restoreY)
                if (cursorRow != null) {
                    if (cursorRow.bottom > sv.scrollY + sv.height) sv.scrollTo(0, cursorRow.bottom - sv.height)
                    else if (cursorRow.top < sv.scrollY) sv.scrollTo(0, cursorRow.top)
                }
            }
        })

        // ---- Total ----
        if (Store.showTotal(c)) {
            val tr = LinearLayout(c).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, px(2f), 0, px(2f))
            }
            val lbl = TextView(c).apply {
                text = "Total"
                setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(noteSp))
                setTextColor(dimColor)
                maxLines = 1
                setPadding(px(28f), 0, 0, 0)
            }
            tr.addView(lbl, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            val value = TextView(c).apply {
                text = fmtTotal(LineCache.total(text), group, dotColor, spacing, dotScale)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(noteSp))
                setTextColor(textColor)
                gravity = Gravity.END
                maxLines = 1
            }
            tr.addView(value, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            root.addView(tr, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }

        // ---- keypad ----
        if (Store.padVisible(c)) root.addView(buildPad(group), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        return root
    }

    private fun buildPad(group: Boolean): View {
        val c = ctx
        val leftBg = (alphaOf(Store.leftBgTransp(c)) shl 24) or Store.leftBgColor(c)
        val rightBg = (alphaOf(Store.rightBgTransp(c)) shl 24) or Store.rightBgColor(c)
        val numArgb = (alphaOf(Store.numKeyTransp(c)) shl 24) or Store.numKeyColor(c)
        val funcArgb = (alphaOf(Store.funcKeyTransp(c)) shl 24) or Store.funcKeyColor(c)
        val targetUnscaled = Store.keyHeight(c) * density
        val keyH = (targetUnscaled * scale).roundToInt()
        val m = px(1f)

        val pad = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        for (r in FLOAT_KEYS) {
            val rowL = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
            for (k in r) {
                val wantSp = if (k.type == 0) Store.numberKeySize(c).toFloat() else Store.operatorKeySize(c).toFloat()
                val sp = fitSp(wantSp, targetUnscaled)
                val tv = TextView(c).apply {
                    text = if (k.code == ".") (if (group) "," else ".") else k.label
                    gravity = Gravity.CENTER
                    maxLines = 1
                    setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(sp))
                    setTextColor(if (k.type == 0) numArgb else funcArgb)
                    setBackgroundColor(if (k.type == 0) leftBg else rightBg)
                    if (k.code == "ENTER") setTypeface(null, Typeface.BOLD)
                    setOnClickListener {
                        Editor.apply(ctx, k.code)
                        CatatanWidget.quickUpdate(ctx, true)
                    }
                }
                rowL.addView(tv, LinearLayout.LayoutParams(0, keyH, 1f).apply { setMargins(m, m, m, m) })
            }
            pad.addView(rowL, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        return pad
    }

    // ---------- pegangan: pindah dan mode atur ----------
    private fun buildHandle(dimColor: Int, handleH: Int): View {
        val c = ctx
        val h = FrameLayout(c)
        h.setBackgroundColor(0x33808080)
        val grip = View(c).apply {
            background = GradientDrawable().apply { setColor(dimColor); cornerRadius = dpFix(2f).toFloat() }
        }
        h.addView(grip, FrameLayout.LayoutParams(max(px(32f), dpFix(24f)), max(px(3f), dpFix(2f)), Gravity.CENTER))
        val btn = TextView(c).apply {
            text = if (editMode) "✓" else "✕"
            setTextColor(dimColor)
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_PX, max(spPx(11f), dpFix(10f).toFloat()))
            setOnClickListener { if (editMode) setEdit(false) else onClose() }
        }
        closeBtn = btn
        h.addView(btn, FrameLayout.LayoutParams(max(px(32f), dpFix(32f)), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.END))

        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var moved = false
        val longRun = Runnable { setEdit(true) }
        h.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY
                    startX = lp.x; startY = lp.y
                    moved = false
                    busy = true
                    handler.postDelayed(longRun, ViewConfiguration.getLongPressTimeout().toLong())
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (!moved && hypot(dx, dy) > slop) {
                        moved = true
                        handler.removeCallbacks(longRun)
                    }
                    if (moved) {
                        lp.x = (startX + dx).roundToInt().coerceIn(0, max(0, dm.widthPixels - lp.width))
                        lp.y = (startY + dy).roundToInt().coerceIn(0, max(0, dm.heightPixels - lp.height))
                        updateLayoutSafe()
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(longRun)
                    busy = false
                    if (moved) Store.setFloatPos(ctx, lp.x, lp.y)
                    true
                }
                else -> true
            }
        }
        return h
    }

    // ---------- pegangan sudut: ubah ukuran proporsional ----------
    private var cDownX = 0f
    private var cDownY = 0f
    private var s0W = 1
    private var s0H = 1
    private var ratio = 1f

    private fun onCornerTouch(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                cDownX = e.rawX; cDownY = e.rawY
                s0W = lp.width; s0H = lp.height
                ratio = 1f
                busy = true
            }
            MotionEvent.ACTION_MOVE -> {
                val rx = (s0W + (e.rawX - cDownX)) / s0W
                val ry = (s0H + (e.rawY - cDownY)) / s0H
                val sNew = (scale * (rx + ry) / 2f).coerceIn(MIN_SCALE, max(MIN_SCALE, maxScale()))
                ratio = sNew / scale
                lp.width = (s0W * ratio).toInt()
                lp.height = (s0H * ratio).toInt()
                content?.let { it.pivotX = 0f; it.pivotY = 0f; it.scaleX = ratio; it.scaleY = ratio }
                updateLayoutSafe()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                busy = false
                commitScale()
            }
        }
        return true
    }

    /** Simpan skala baru, sesuaikan ukuran jendela, lalu bangun ulang isi pada skala itu. */
    private fun commitScale() {
        val pct = (scale * ratio * 100f).roundToInt().coerceIn(40, 300)
        Store.setFloatScale(ctx, pct)
        scale = pct / 100f
        ratio = 1f
        lp.width = (baseW * density * scale).toInt()
        lp.height = (baseH * density * scale).toInt()
        keepOnScreen()
        rebuild()
    }

    /** Jaga jendela tetap di dalam layar (setelah ubah ukuran atau layar diputar). */
    fun keepOnScreen() {
        val d = resources.displayMetrics
        lp.x = lp.x.coerceIn(0, max(0, d.widthPixels - lp.width))
        lp.y = lp.y.coerceIn(0, max(0, d.heightPixels - lp.height))
        Store.setFloatPos(ctx, lp.x, lp.y)
        updateLayoutSafe()
    }

    private fun updateLayoutSafe() {
        try { if (isAttachedToWindow) wm.updateViewLayout(this, lp) } catch (_: Exception) {}
    }

    override fun dispatchTouchEvent(e: MotionEvent): Boolean {
        // Ketukan di luar kotak (diteruskan sistem sebagai ACTION_OUTSIDE) mengakhiri mode atur.
        if (e.actionMasked == MotionEvent.ACTION_OUTSIDE) {
            if (editMode) setEdit(false)
            return false
        }
        return super.dispatchTouchEvent(e)
    }

    fun release() {
        handler.removeCallbacksAndMessages(null)
        editMode = false
    }

    companion object {
        const val MIN_SCALE = 0.4f
    }
}
