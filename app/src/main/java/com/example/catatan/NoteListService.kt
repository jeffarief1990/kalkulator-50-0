package com.example.catatan

import android.content.Context
import android.content.Intent
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.ScaleXSpan
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService

/** Penyedia baris untuk daftar catatan di widget (ListView). */
class NoteListService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        NoteFactory(applicationContext)
}

private const val OPS_CHARS = "+−×÷"

/** Apakah di posisi i ada kelompok operator " + " (spasi, operator, spasi). */
private fun opAt(line: String, i: Int): Boolean =
    i + 3 <= line.length && line[i] == ' ' && line[i + 2] == ' ' && OPS_CHARS.indexOf(line[i + 1]) >= 0

private class NoteFactory(private val ctx: Context) : RemoteViewsService.RemoteViewsFactory {
    /** Seluruh data satu pemuatan, diganti sekaligus supaya getViewAt tidak pernah membaca data setengah lama setengah baru. */
    private class Snap(
        val lines: List<String>,
        val results: List<String>,
        val starts: IntArray,
        val cursorLine: Int,
        val cursorCol: Int,
        val textColor: Int,
        val opColor: Int,
        val dimColor: Int,
        val size: Int,
        val showNum: Boolean,
        val group: Boolean = false,
        val dotColor: Int = 0,
        val sepSpacing: Int = 100,
        val dotScale: Int = 100
    )

    @Volatile
    private var snap = Snap(listOf(""), listOf(""), intArrayOf(0), 0, 0, 0, 0, 0, 14, true)

    override fun onCreate() {}

    override fun onDataSetChanged() {
        val text = Store.getText(ctx)
        val cursor = Store.getCursor(ctx)
        val ls = text.split("\n")
        val st = IntArray(ls.size)
        val res = ArrayList<String>(ls.size)
        val group = Store.thousandSep(ctx)

        var cl = ls.lastIndex
        var cc = ls[cl].length
        var off = 0
        var found = false
        for (i in ls.indices) {
            st[i] = off
            if (!found && cursor <= off + ls[i].length) {
                cl = i
                cc = cursor - off
                found = true
            }
            off += ls[i].length + 1
            res.add(LineCache.display(ls[i], group))
        }
        val opaque = 0xFF000000.toInt()
        val rgbText = Store.textColor(ctx)
        snap = Snap(
            lines = ls,
            results = res,
            starts = st,
            cursorLine = cl,
            cursorCol = cc,
            textColor = opaque or rgbText,
            opColor = opaque or Store.opColor(ctx),
            dimColor = (0x99 shl 24) or rgbText,
            size = Store.fontSize(ctx),
            showNum = Store.showNumbers(ctx),
            group = group,
            dotColor = opaque or Store.dotColor(ctx),
            sepSpacing = Store.sepSpacing(ctx),
            dotScale = Store.dotScale(ctx)
        )
    }

    override fun onDestroy() {}

    override fun getCount(): Int = snap.lines.size

    override fun getViewAt(position: Int): RemoteViews {
        val row = RemoteViews(ctx.packageName, R.layout.note_row)
        val s = snap // satu kali baca: semua data di bawah berasal dari pemuatan yang sama
        if (position < 0 || position >= s.lines.size || position >= s.results.size || position >= s.starts.size) return row

        val line = s.lines[position]

        // Semua isi diatur ulang setiap kali, supaya tidak ada sisa dari baris lain.
        row.setTextViewText(R.id.r_num, (position + 1).toString())
        row.setTextViewTextSize(R.id.r_num, TypedValue.COMPLEX_UNIT_SP, s.size * 0.8f)
        row.setTextColor(R.id.r_num, s.dimColor)
        row.setViewVisibility(R.id.r_num, if (s.showNum) View.VISIBLE else View.GONE)

        row.setTextViewText(
            R.id.r_res,
            if (s.group) SepStyle.colorize(s.results[position], s.dotColor, s.sepSpacing, s.dotScale) else s.results[position]
        )
        row.setTextViewTextSize(R.id.r_res, TypedValue.COMPLEX_UNIT_SP, s.size.toFloat())
        row.setTextColor(R.id.r_res, s.textColor)

        // ekspresi: satu teks, operator diberi warna sendiri; spasi ribuan dan koma desimal hanya di tampilan
        val g = Calc.groupLine(line, s.group)
        val sb = SpannableStringBuilder(g.text)
        var i = 0
        while (i < line.length) {
            if (opAt(line, i)) {
                sb.setSpan(
                    ForegroundColorSpan(s.opColor), g.idx[i], g.idx[i + 2] + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                i += 3
            } else {
                i++
            }
        }
        if (s.group) {
            for (p in g.seps) {
                sb.setSpan(ScaleXSpan(s.sepSpacing / 100f), p, p + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            for (k in line.indices) {
                if (line[k] == '.') {
                    sb.setSpan(ForegroundColorSpan(s.dotColor), g.idx[k], g.idx[k] + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb.setSpan(RelativeSizeSpan(s.dotScale / 100f), g.idx[k], g.idx[k] + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
        }
        if (position == s.cursorLine) {
            sb.insert(g.cursorPos(s.cursorCol).coerceIn(0, sb.length), "|")
        }
        if (sb.isEmpty()) sb.append(" ")

        row.setTextViewText(R.id.r_expr, sb)
        row.setTextViewTextSize(R.id.r_expr, TypedValue.COMPLEX_UNIT_SP, s.size.toFloat())
        row.setTextColor(R.id.r_expr, s.textColor)

        // sentuh di mana saja pada baris = kursor ke ujung baris itu
        row.setOnClickFillInIntent(R.id.row_root, gotoIntent(s.starts[position] + line.length))

        return row
    }

    private fun gotoIntent(pos: Int): Intent =
        Intent().putExtra(CatatanWidget.EXTRA_KEY, "GOTO:" + pos)

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = false
}
