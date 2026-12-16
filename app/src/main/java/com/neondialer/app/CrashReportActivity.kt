package com.neondialer.app

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * Safe screen shown once after a crash (plain platform views, no Compose / theme / data access), so
 * a crash at launch never locks the user out: they can copy the crash log or try the app again.
 */
class CrashReportActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val log = CrashLog.read(this).orEmpty()
        fun dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(48), dp(24), dp(24))
            setBackgroundColor(Color.WHITE)
        }
        root.addView(TextView(this).apply {
            text = getString(R.string.safe_mode_title)
            setTextColor(Color.BLACK)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            typeface = Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(this).apply {
            text = getString(R.string.safe_mode_body)
            setTextColor(Color.DKGRAY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setPadding(0, dp(12), 0, dp(16))
        })
        root.addView(Button(this).apply {
            text = getString(R.string.copy_crash_log)
            setOnClickListener {
                runCatching {
                    getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText("Neon Dialer crash log", log))
                }
                Toast.makeText(this@CrashReportActivity, R.string.crash_log_copied, Toast.LENGTH_SHORT).show()
            }
        })
        root.addView(Button(this).apply {
            text = getString(R.string.safe_mode_continue)
            setOnClickListener {
                startActivity(Intent(this@CrashReportActivity, HomeActivity::class.java))
                finish()
            }
        })
        root.addView(ScrollView(this).apply {
            addView(TextView(this@CrashReportActivity).apply {
                text = log
                setTextColor(Color.GRAY)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                typeface = Typeface.MONOSPACE
                textDirection = TextView.TEXT_DIRECTION_LTR
                gravity = Gravity.START
                setPadding(0, dp(16), 0, 0)
                setTextIsSelectable(true)
            })
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }
}
