package com.example.clusterrelay

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var raw: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            status.text = "Car: ${NavState.carStatus}\nMaps navigating: ${NavState.active}"
            raw.text = "Last Google Maps notification:\n${NavState.lastRaw}"
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 48, 32, 32) }
        val btn = Button(this).apply {
            text = "1. Grant notification access"
            setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        }
        status = TextView(this)
        raw = TextView(this)
        col.addView(btn)
        col.addView(TextView(this).apply {
            text = "2. Start navigation in Google Maps on the phone.\n3. In Android Auto, open ClusterRelay from the navigation apps."
        })
        col.addView(status)
        col.addView(raw)
        setContentView(ScrollView(this).apply { addView(col) })
    }

    override fun onResume() { super.onResume(); handler.post(tick) }
    override fun onPause() { super.onPause(); handler.removeCallbacks(tick) }
}
