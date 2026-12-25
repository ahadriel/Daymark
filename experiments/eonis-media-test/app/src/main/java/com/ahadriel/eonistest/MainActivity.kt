package com.ahadriel.eonistest

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val padding = (24 * resources.displayMetrics.density).toInt()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(padding, padding, padding, padding)
            setBackgroundColor(0xFFF4EFE7.toInt())
        }

        val title = TextView(this).apply {
            text = getString(R.string.test_title)
            textSize = 26f
            setTextColor(0xFF30251F.toInt())
        }
        val status = TextView(this).apply {
            text = getString(R.string.test_status)
            textSize = 17f
            setTextColor(0xFF496B52.toInt())
            setPadding(0, padding / 2, 0, padding / 2)
        }
        val details = TextView(this).apply {
            text = getString(R.string.test_details)
            textSize = 16f
            setTextColor(0xFF55483F.toInt())
        }

        container.addView(title)
        container.addView(status)
        container.addView(details)
        setContentView(container)
    }
}
