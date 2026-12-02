package com.example.catatan

import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.ScaleXSpan

/**
 * Mengatur tampilan pemisah ribuan dan koma desimal pada teks hasil. Hanya tampilan.
 * Spasi ribuan (\u00A0) dilebarkan dengan ScaleXSpan sebesar spacingPct persen;
 * koma desimal diwarnai dan diperbesar dengan RelativeSizeSpan sebesar dotPct persen.
 */
object SepStyle {
    const val SPACE = '\u00A0'

    fun colorize(s: String, dotColor: Int, spacingPct: Int, dotPct: Int): CharSequence {
        if (s.indexOf(SPACE) < 0 && s.indexOf(',') < 0) return s
        val sp = SpannableString(s)
        for (i in s.indices) {
            when (s[i]) {
                SPACE -> sp.setSpan(ScaleXSpan(spacingPct / 100f), i, i + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                ',' -> {
                    sp.setSpan(ForegroundColorSpan(dotColor), i, i + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sp.setSpan(RelativeSizeSpan(dotPct / 100f), i, i + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
        }
        return sp
    }
}
