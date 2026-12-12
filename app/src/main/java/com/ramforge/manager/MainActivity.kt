package com.ramforge.manager

import android.app.Activity
import android.app.ActivityManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import rikka.shizuku.Shizuku

class MainActivity : Activity() {
    private lateinit var content: LinearLayout
    private val background = Color.rgb(12, 15, 22)
    private val glass = Color.rgb(31, 37, 49)
    private val accent = Color.rgb(125, 205, 218)
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, result ->
        toast(if (result == PackageManager.PERMISSION_GRANTED) "Shizuku permission granted" else "Shizuku permission denied")
        renderShizuku()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = background
        window.navigationBarColor = background
        Shizuku.addRequestPermissionResultListener(permissionListener)
        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(24), dp(18), dp(12))
            setBackgroundColor(this@MainActivity.background)
        }
        shell.addView(TextView(this).apply {
            text = "RAMFORGE  /  ANDROID SYSTEM MANAGER"
            textSize = 12f
            letterSpacing = .10f
            setTextColor(accent)
            setPadding(0, 0, 0, dp(18))
        })
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        shell.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val nav = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        listOf("Home", "RAM", "Apps", "Storage", "Guide").forEach { label ->
            val button = Button(this).apply {
                text = label
                textSize = 10f
                isAllCaps = false
                setTextColor(Color.WHITE)
                setBackgroundTintList(android.content.res.ColorStateList.valueOf(glass))
                setOnClickListener {
                    when (label) {
                        "Home" -> renderHome()
                        "RAM" -> renderRam()
                        "Apps" -> renderApps()
                        "Storage" -> renderStorage()
                        else -> renderGuide()
                    }
                }
            }
            nav.addView(button, LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginEnd = dp(3) })
        }
        shell.addView(nav)
        setContentView(shell)
        renderHome()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        super.onDestroy()
    }

    private fun renderHome() {
        content.removeAllViews()
        heading("Device overview")
        val memory = readMemory()
        val availablePct = percent(memory.availMem, memory.totalMem)
        val used = (memory.totalMem - memory.availMem).coerceAtLeast(0)
        panel("RAM availability", "$availablePct% available", "Estimated used: ${formatBytes(used)} / ${formatBytes(memory.totalMem)}")
        val status = ramStatus(availablePct)
        panel(status.first, status.second, "Green: 40%+ available · Yellow: 20–39% · Red: below 20%", status.third)
        panel("App analyzer", "Review installed apps", "Inspect package names and open Android App Info before making changes.")
        action("Open App Manager") { renderApps() }
        action("Open Storage Manager") { renderStorage() }
        action("Check Shizuku") { renderShizuku() }
        note("RAMFORGE does not indiscriminately kill background apps. Android manages memory automatically; aggressive cleanup can make apps reload and use more battery.")
    }

    private fun renderRam() {
        content.removeAllViews()
        heading("RAM monitor")
        val memory = readMemory()
        val availablePct = percent(memory.availMem, memory.totalMem)
        panel("Available RAM", "$availablePct%", formatBytes(memory.availMem))
        panel("Used RAM (estimate)", formatBytes((memory.totalMem - memory.availMem).coerceAtLeast(0)), "Total visible to Android: ${formatBytes(memory.totalMem)}")
        val status = ramStatus(availablePct)
        panel(status.first, status.second, "Device-wide estimate. Android does not expose reliable per-app RAM attribution to every ordinary app.", status.third)
        action("Refresh readings") { renderRam() }
    }

    private fun renderApps() {
        content.removeAllViews()
        heading("Installed applications")
        note("Tap an app to open its Android App Info page. SYSTEM labels are informational, not a recommendation to disable it. Never disable unfamiliar packages or core phone services.")
        val pm = packageManager
        val apps = pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
            .sortedBy { pm.getApplicationLabel(it).toString().lowercase() }
        apps.forEach { app ->
            val isSystem = (app.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                setBackgroundColor(glass)
            }
            row.addView(TextView(this).apply {
                text = pm.getApplicationLabel(app).toString() + if (isSystem) "  ·  SYSTEM" else "  ·  USER"
                textSize = 14f
                setTextColor(Color.WHITE)
            })
            row.addView(TextView(this).apply {
                text = app.packageName
                textSize = 10f
                setTextColor(Color.LTGRAY)
            })
            row.setOnClickListener {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.packageName}")))
            }
            content.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(7) })
        }
    }

    private fun renderStorage() {
        content.removeAllViews()
        heading("Storage manager")
        action("Open device storage settings") {
            startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
        }
        action("Open installed apps settings") {
            startActivity(Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS))
        }
        note("Cache and app data are different. Clearing data can remove logins, settings, downloads, and game saves. Android requires you to review and confirm each app. RAMFORGE will not bulk-delete personal data.")
    }

    private fun renderShizuku() {
        content.removeAllViews()
        heading("Shizuku manager")
        val running = try { Shizuku.pingBinder() } catch (_: Exception) { false }
        val granted = try { running && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED } catch (_: Exception) { false }
        panel("Shizuku service", if (running) "Running" else "Not running", "Start the Shizuku service in the Shizuku app.")
        panel("RAMFORGE authorization", if (granted) "Granted" else "Not granted", "Access is requested only after you press the authorization button.")
        if (running && !granted) action("Request Shizuku permission") { Shizuku.requestPermission(4201) }
        action("Open Shizuku app") {
            val launch = packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
            if (launch != null) startActivity(launch) else toast("Shizuku is not installed.")
        }
        note("In this initial release, Shizuku is used for service and permission detection only. Direct package disable/enable is intentionally not exposed until recovery safeguards and device testing are complete.")
    }

    private fun renderGuide() {
        content.removeAllViews()
        heading("README · Quick guide")
        panel("1 · Monitor", "Check available RAM", "Green: 40% or more. Yellow: 20–39%. Red: below 20%.")
        panel("2 · App Manager", "Review before changing", "Open App Info to inspect an app. Avoid disabling Android system components.")
        panel("3 · Storage", "Review cache and data", "Clear cache only when appropriate. Clearing data can erase personal app information.")
        panel("4 · Shizuku", "Start and authorize", "Install Shizuku from its official source, start its service, then grant RAMFORGE permission.")
        panel("Safety", "No one-tap RAM booster", "Android controls memory reclamation. Closing everything repeatedly is not a reliable optimization.")
    }

    private fun readMemory(): ActivityManager.MemoryInfo {
        val manager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        return ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
    }

    private fun percent(part: Long, total: Long): Int =
        if (total <= 0L) 0 else ((part.coerceAtLeast(0L) * 100L) / total).toInt().coerceIn(0, 100)

    private fun ramStatus(pct: Int): Triple<String, String, Int> = when {
        pct >= 40 -> Triple("VERY COMFORTABLE", "Available memory is high.", Color.rgb(55, 195, 130))
        pct >= 20 -> Triple("MODERATE", "Available memory is lower; review active apps if the phone feels slow.", Color.rgb(235, 190, 60))
        else -> Triple("CRITICAL", "Available memory is low. Close only apps you recognize and no longer need.", Color.rgb(235, 85, 85))
    }

    private fun heading(value: String) {
        content.addView(TextView(this).apply {
            text = value
            textSize = 23f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, dp(14))
        })
    }

    private fun panel(label: String, value: String, detail: String, tint: Int = accent) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(15))
            setBackgroundColor(glass)
        }
        box.addView(TextView(this).apply { text = label.uppercase(); textSize = 10f; setTextColor(tint) })
        box.addView(TextView(this).apply { text = value; textSize = 22f; setTextColor(Color.WHITE); setPadding(0, dp(5), 0, dp(4)) })
        box.addView(TextView(this).apply { text = detail; textSize = 11f; setTextColor(Color.LTGRAY) })
        content.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
    }

    private fun action(label: String, callback: () -> Unit) {
        val button = Button(this).apply {
            text = label
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(48, 86, 100)))
            setOnClickListener { callback() }
        }
        content.addView(button, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
    }

    private fun note(value: String) {
        content.addView(TextView(this).apply {
            text = value
            textSize = 11f
            setTextColor(Color.LTGRAY)
            setPadding(dp(2), dp(8), dp(2), dp(14))
        })
    }

    private fun formatBytes(bytes: Long): String =
        String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun toast(value: String) = Toast.makeText(this, value, Toast.LENGTH_SHORT).show()
}
