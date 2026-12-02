package com.example.catatan

import android.content.Context
import android.content.SharedPreferences

/** Catatan tetap di catatan_prefs; seluruh pengaturan tampilan berada di CalcPrefs. */
object Store {
    private const val NOTE_FILE = "catatan_prefs"
    private const val PREF_FILE = "CalcPrefs"
    private fun notes(c: Context): SharedPreferences = c.applicationContext.getSharedPreferences(NOTE_FILE, Context.MODE_PRIVATE)
    private fun prefs(c: Context): SharedPreferences {
        val p = c.applicationContext.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
        migrateLegacySettings(c, p)
        return p
    }

    @Synchronized private fun migrateLegacySettings(c: Context, target: SharedPreferences) {
        if (target.getBoolean("_migrated_from_catatan_prefs", false)) return
        val old = notes(c)
        val keys = listOf("bg", "bgTransp", "textColor", "opColor", "leftBgColor", "rightBgColor", "showNumbers", "fontSize", "padLevel", "padVisible")
        val e = target.edit()
        for (key in keys) if (!target.contains(key) && old.contains(key)) {
            when (val value = old.all[key]) {
                is Int -> e.putInt(key, value)
                is Boolean -> e.putBoolean(key, value)
                is String -> e.putString(key, value)
                is Float -> e.putFloat(key, value)
                is Long -> e.putLong(key, value)
            }
        }
        e.putBoolean("_migrated_from_catatan_prefs", true).apply()
    }

    // ---------- Catatan ----------
    fun getText(c: Context): String = notes(c).getString("text", "") ?: ""
    fun getCursor(c: Context): Int { val t = getText(c); return notes(c).getInt("cursor", t.length).coerceIn(0, t.length) }
    fun setNote(c: Context, text: String, cursor: Int) { notes(c).edit().putString("text", text).putInt("cursor", cursor.coerceIn(0, text.length)).apply() }

    // ---------- Pengaturan ----------
    fun bgColor(c: Context) = prefs(c).getInt("bg", 0x000000) and 0xFFFFFF
    fun setBgColor(c: Context, v: Int) { prefs(c).edit().putInt("bg", v and 0xFFFFFF).apply() }
    fun bgTransp(c: Context) = prefs(c).getInt("bgTransp", 70).coerceIn(0, 100)
    fun setBgTransp(c: Context, v: Int) { prefs(c).edit().putInt("bgTransp", v.coerceIn(0, 100)).apply() }
    fun textColor(c: Context) = prefs(c).getInt("textColor", 0x9E9E9E) and 0xFFFFFF
    fun setTextColor(c: Context, v: Int) { prefs(c).edit().putInt("textColor", v and 0xFFFFFF).apply() }
    fun opColor(c: Context) = prefs(c).getInt("opColor", 0x7F93A0) and 0xFFFFFF
    fun setOpColor(c: Context, v: Int) { prefs(c).edit().putInt("opColor", v and 0xFFFFFF).apply() }
    fun leftBgColor(c: Context) = prefs(c).getInt("leftBgColor", 0xFFFFFF) and 0xFFFFFF
    fun setLeftBgColor(c: Context, v: Int) { prefs(c).edit().putInt("leftBgColor", v and 0xFFFFFF).apply() }
    fun rightBgColor(c: Context) = prefs(c).getInt("rightBgColor", 0xD6DBDF) and 0xFFFFFF
    fun setRightBgColor(c: Context, v: Int) { prefs(c).edit().putInt("rightBgColor", v and 0xFFFFFF).apply() }
    fun showNumbers(c: Context) = prefs(c).getBoolean("showNumbers", true)
    fun setShowNumbers(c: Context, v: Boolean) { prefs(c).edit().putBoolean("showNumbers", v).apply() }
    fun fontSize(c: Context) = prefs(c).getInt("fontSize", 14).coerceIn(8, 30)
    fun setFontSize(c: Context, v: Int) { prefs(c).edit().putInt("fontSize", v.coerceIn(8, 30)).apply() }
    fun numberKeySize(c: Context) = prefs(c).getInt("numberKeySize", 17).coerceIn(12, 200)
    fun setNumberKeySize(c: Context, v: Int) { prefs(c).edit().putInt("numberKeySize", v.coerceIn(12, 200)).apply() }
    fun operatorKeySize(c: Context) = prefs(c).getInt("operatorKeySize", 16).coerceIn(12, 200)
    fun setOperatorKeySize(c: Context, v: Int) { prefs(c).edit().putInt("operatorKeySize", v.coerceIn(12, 200)).apply() }
    /** Warna tombol angka numpad. Pertama kali dibaca: meniru warna teks catatan agar tampilan tidak berubah, lalu berdiri sendiri. */
    fun numKeyColor(c: Context): Int {
        val p = prefs(c)
        if (!p.contains("numKeyColor")) p.edit().putInt("numKeyColor", textColor(c)).apply()
        return p.getInt("numKeyColor", 0x9E9E9E) and 0xFFFFFF
    }
    fun setNumKeyColor(c: Context, v: Int) { prefs(c).edit().putInt("numKeyColor", v and 0xFFFFFF).apply() }
    /** Warna tombol fungsi/operator numpad. Pertama kali dibaca: meniru warna operator catatan, lalu berdiri sendiri. */
    fun funcKeyColor(c: Context): Int {
        val p = prefs(c)
        if (!p.contains("funcKeyColor")) p.edit().putInt("funcKeyColor", opColor(c)).apply()
        return p.getInt("funcKeyColor", 0x7F93A0) and 0xFFFFFF
    }
    fun setFuncKeyColor(c: Context, v: Int) { prefs(c).edit().putInt("funcKeyColor", v and 0xFFFFFF).apply() }
    /** Transparansi 0-100 (100 = tembus penuh). Default 0 = pekat, supaya tampilan tidak berubah. */
    fun leftBgTransp(c: Context) = prefs(c).getInt("leftBgTransp", 0).coerceIn(0, 100)
    fun setLeftBgTransp(c: Context, v: Int) { prefs(c).edit().putInt("leftBgTransp", v.coerceIn(0, 100)).apply() }
    fun rightBgTransp(c: Context) = prefs(c).getInt("rightBgTransp", 0).coerceIn(0, 100)
    fun setRightBgTransp(c: Context, v: Int) { prefs(c).edit().putInt("rightBgTransp", v.coerceIn(0, 100)).apply() }
    fun numKeyTransp(c: Context) = prefs(c).getInt("numKeyTransp", 0).coerceIn(0, 100)
    fun setNumKeyTransp(c: Context, v: Int) { prefs(c).edit().putInt("numKeyTransp", v.coerceIn(0, 100)).apply() }
    fun funcKeyTransp(c: Context) = prefs(c).getInt("funcKeyTransp", 0).coerceIn(0, 100)
    fun setFuncKeyTransp(c: Context, v: Int) { prefs(c).edit().putInt("funcKeyTransp", v.coerceIn(0, 100)).apply() }
    /** Warna koma desimal. Hanya dipakai saat pemisah ribuan menyala. */
    fun dotColor(c: Context) = prefs(c).getInt("dotColor", 0x4FC3F7) and 0xFFFFFF
    fun setDotColor(c: Context, v: Int) { prefs(c).edit().putInt("dotColor", v and 0xFFFFFF).apply() }
    /** Lebar spasi pemisah ribuan, persen dari lebar spasi normal (25-500). Hanya dipakai saat pemisah ribuan menyala. */
    fun sepSpacing(c: Context) = prefs(c).getInt("sepSpacing", 100).coerceIn(25, 500)
    fun setSepSpacing(c: Context, v: Int) { prefs(c).edit().putInt("sepSpacing", v.coerceIn(25, 500)).apply() }
    /** Ukuran koma desimal, persen dari ukuran huruf (100-300). Hanya dipakai saat pemisah ribuan menyala. */
    fun dotScale(c: Context) = prefs(c).getInt("dotScale", 100).coerceIn(100, 300)
    fun setDotScale(c: Context, v: Int) { prefs(c).edit().putInt("dotScale", v.coerceIn(100, 300)).apply() }
    /** Pemisah ribuan (spasi) dan koma desimal pada angka yang diketik, hasil, dan Total. Hanya tampilan. Default mati. */
    fun thousandSep(c: Context) = prefs(c).getBoolean("thousandSep", false)
    fun setThousandSep(c: Context, v: Boolean) { prefs(c).edit().putBoolean("thousandSep", v).apply() }
    /** Tampilkan baris Total di widget (default mati). */
    fun showTotal(c: Context) = prefs(c).getBoolean("showTotal", false)
    fun setShowTotal(c: Context, v: Boolean) { prefs(c).edit().putBoolean("showTotal", v).apply() }
    fun keyColor(c: Context, key: String, fallback: Int): Int = prefs(c).getInt("keyColor_$key", fallback) and 0xFFFFFF
    fun setKeyColor(c: Context, key: String, color: Int) { prefs(c).edit().putInt("keyColor_$key", color and 0xFFFFFF).apply() }
    fun colorSlot(c: Context, slot: Int): Int = prefs(c).getInt("colorSlot_$slot", intArrayOf(0x2196F3, 0xF44336, 0x4CAF50, 0xFFC107)[(slot - 1).coerceIn(0, 3)]) and 0xFFFFFF
    fun setColorSlot(c: Context, slot: Int, color: Int) { if (slot in 1..4) prefs(c).edit().putInt("colorSlot_$slot", color and 0xFFFFFF).apply() }
    /** Tinggi kotak tombol (dp). Nilai awal mengikuti level T lama supaya tampilan tidak berubah. */
    fun keyHeight(c: Context): Int = prefs(c).getInt("keyHeightDp", 24 + (padLevel(c) - 1) * 8).coerceIn(16, 120)
    fun setKeyHeight(c: Context, v: Int) { prefs(c).edit().putInt("keyHeightDp", v.coerceIn(16, 120)).apply() }
    fun padLevel(c: Context) = prefs(c).getInt("padLevel", 2).coerceIn(1, 5)
    fun setPadLevel(c: Context, v: Int) { prefs(c).edit().putInt("padLevel", v.coerceIn(1, 5)).apply() }
    fun padVisible(c: Context) = prefs(c).getBoolean("padVisible", true)
    fun setPadVisible(c: Context, v: Boolean) { prefs(c).edit().putBoolean("padVisible", v).apply() }

    // ---------- Kalkulator melayang (Float) ----------
    /** Tombol Float kecil di bagian atas widget (default tampil). */
    fun showFloatBtn(c: Context) = prefs(c).getBoolean("showFloatBtn", true)
    fun setShowFloatBtn(c: Context, v: Boolean) { prefs(c).edit().putBoolean("showFloatBtn", v).apply() }
    /** Ukuran dasar jendela melayang (dp, pada skala 100%). 0 = belum ditentukan: diambil dari ukuran widget saat Float pertama kali dinyalakan. */
    fun floatBaseW(c: Context) = prefs(c).getInt("floatBaseW", 0)
    fun floatBaseH(c: Context) = prefs(c).getInt("floatBaseH", 0)
    fun setFloatBase(c: Context, w: Int, h: Int) { prefs(c).edit().putInt("floatBaseW", w).putInt("floatBaseH", h).apply() }
    /** Skala jendela melayang, persen dari ukuran dasar (40-300). */
    fun floatScale(c: Context) = prefs(c).getInt("floatScale", 100).coerceIn(40, 300)
    fun setFloatScale(c: Context, v: Int) { prefs(c).edit().putInt("floatScale", v.coerceIn(40, 300)).apply() }
    /** Posisi jendela melayang (px, pojok kiri atas). Int.MIN_VALUE = belum ditentukan. */
    fun floatX(c: Context) = prefs(c).getInt("floatX", Int.MIN_VALUE)
    fun floatY(c: Context) = prefs(c).getInt("floatY", Int.MIN_VALUE)
    fun setFloatPos(c: Context, x: Int, y: Int) { prefs(c).edit().putInt("floatX", x).putInt("floatY", y).apply() }
    /** Kembalikan ukuran ke ukuran widget dan posisi ke bawaan (catatan dan pengaturan tampilan tidak disentuh). */
    fun resetFloatLayout(c: Context) { prefs(c).edit().remove("floatBaseW").remove("floatBaseH").remove("floatScale").remove("floatX").remove("floatY").apply() }

    fun resetSettings(c: Context) {
        prefs(c).edit().clear().putBoolean("_migrated_from_catatan_prefs", true).apply()
    }
}
