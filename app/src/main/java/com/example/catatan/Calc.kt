package com.example.catatan

import java.math.BigDecimal
import java.math.MathContext

/** Mesin hitung satu baris. Prioritas × ÷ sebelum + −. Persen dihitung gaya kalkulator. */
object Calc {
    private const val OPS = "+−×÷"

    /** Menyeragamkan simbol dan membuang spasi. */
    fun normalize(raw: String): String {
        val sb = StringBuilder()
        for (ch in raw) {
            when (ch) {
                ' ', '\t', '\u00A0' -> {}
                '*', 'x', 'X' -> sb.append('×')
                '/' -> sb.append('÷')
                '-', '–', '—' -> sb.append('−')
                ',' -> sb.append('.')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /** true jika baris (yang sudah dinormalkan) berakhir dengan operator, artinya belum selesai diketik. */
    fun lastIsOperator(n: String): Boolean = n.isNotEmpty() && OPS.indexOf(n.last()) >= 0

    /** Hasil baris, atau null jika kosong/salah/bagi nol. */
    fun eval(raw: String): Double? {
        val s = normalize(raw)
        if (s.isEmpty()) return null
        return try {
            val p = Parser(s)
            val r = p.parseExpr()
            if (p.pos != s.length) null
            else if (r.isNaN() || r.isInfinite()) null
            else r
        } catch (e: Exception) {
            null
        }
    }

    /** Maksimal 12 digit signifikan, tanpa nol di belakang koma. */
    fun format(v: Double): String {
        if (v == 0.0) return "0"
        val bd = BigDecimal(v).round(MathContext(12)).stripTrailingZeros()
        val s = bd.toPlainString()
        return if (s == "-0") "0" else s
    }

    /** Seperti format, tetapi bagian bilangan bulat diberi spasi tak-putus per tiga digit (10 000) dan desimal berupa koma (1,5). Hanya untuk tampilan. */
    fun formatGrouped(v: Double): String {
        val s = format(v)
        val neg = s.startsWith("-")
        val body = if (neg) s.substring(1) else s
        val dot = body.indexOf('.')
        val intPart = if (dot >= 0) body.substring(0, dot) else body
        val frac = if (dot >= 0) "," + body.substring(dot + 1) else ""
        val sb = StringBuilder()
        for (i in intPart.indices) {
            if (i > 0 && (intPart.length - i) % 3 == 0) sb.append('\u00A0')
            sb.append(intPart[i])
        }
        return (if (neg) "-" else "") + sb.toString() + frac
    }

    /**
     * Hasil tampilan satu baris yang diketik: text = teks dengan spasi tak-putus (\u00A0) di antara ribuan dan koma sebagai ganti titik desimal,
     * idx[r] = posisi karakter ke-r teks asli di dalam text (idx[panjang asli] = panjang text),
     * seps = posisi setiap spasi ribuan di dalam text. Teks asli tidak berubah.
     */
    class Grouped(val text: String, val idx: IntArray, val seps: IntArray) {
        /** Posisi kursor di text untuk kursor di kolom c pada teks asli (menempel setelah karakter sebelum kursor). */
        fun cursorPos(c: Int): Int {
            val n = idx.size - 1
            val cc = c.coerceIn(0, n)
            return if (cc == 0) 0 else idx[cc - 1] + 1
        }
    }

    /** Memberi spasi ribuan pada bagian bilangan bulat yang 4 digit ke atas dan menampilkan titik desimal sebagai koma. Bagian setelah titik desimal tidak diberi spasi. enable=false: teks apa adanya. */
    fun groupLine(raw: String, enable: Boolean): Grouped {
        if (!enable) return Grouped(raw, IntArray(raw.length + 1) { it }, IntArray(0))
        val sb = StringBuilder()
        val idx = IntArray(raw.length + 1)
        val seps = ArrayList<Int>()
        var i = 0
        while (i < raw.length) {
            if (raw[i].isDigit()) {
                var j = i
                while (j < raw.length && raw[j].isDigit()) j++
                val fractional = i > 0 && raw[i - 1] == '.'
                val n = j - i
                for (k in i until j) {
                    if (!fractional && n >= 4 && k > i && (j - k) % 3 == 0) {
                        seps.add(sb.length)
                        sb.append('\u00A0')
                    }
                    idx[k] = sb.length
                    sb.append(raw[k])
                }
                i = j
            } else {
                idx[i] = sb.length
                sb.append(if (raw[i] == '.') ',' else raw[i])
                i++
            }
        }
        idx[raw.length] = sb.length
        return Grouped(sb.toString(), idx, seps.toIntArray())
    }

    private class Tv(val v: Double, val pct: Boolean)

    private class Parser(private val s: String) {
        var pos = 0

        fun parseExpr(): Double {
            var left = parseTerm().v
            while (pos < s.length && (s[pos] == '+' || s[pos] == '−')) {
                val op = s[pos++]
                val right = parseTerm()
                // "110 + 10%" berarti 110 + (10% dari 110)
                val rv = if (right.pct) left * right.v else right.v
                left = if (op == '+') left + rv else left - rv
            }
            return left
        }

        private fun parseTerm(): Tv {
            val first = parseFactor()
            var v = first.v
            var pct = first.pct
            while (pos < s.length && (s[pos] == '×' || s[pos] == '÷')) {
                val op = s[pos++]
                val r = parseFactor()
                if (op == '×') {
                    v *= r.v
                } else {
                    if (r.v == 0.0) throw ArithmeticException("bagi nol")
                    v /= r.v
                }
                pct = false
            }
            return Tv(v, pct)
        }

        private fun parseFactor(): Tv {
            var neg = false
            while (pos < s.length && (s[pos] == '+' || s[pos] == '−')) {
                if (s[pos] == '−') neg = !neg
                pos++
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            if (start == pos) throw IllegalArgumentException("angka hilang")
            val n = s.substring(start, pos).toDouble()
            var v = if (neg) -n else n
            var pct = false
            if (pos < s.length && s[pos] == '%') {
                pos++
                v /= 100.0
                pct = true
            }
            return Tv(v, pct)
        }
    }
}
