package com.example.catatan

import android.app.Activity
import android.os.Bundle

/** Pembuka tanpa tampilan untuk tombol Float di widget: menyalakan kalkulator melayang lalu langsung menutup diri. */
class FloatLauncherActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FloatService.start(this)
        finish()
    }
}
