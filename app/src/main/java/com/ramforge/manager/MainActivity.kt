package com.ramforge.manager

import android.app.Activity
import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.app.usage.UsageStats
import android.content.Intent
import android.content.ComponentName
import android.content.ServiceConnection
import android.os.IBinder
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Path
import android.graphics.LinearGradient
import android.graphics.Shader
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.os.Handler
import android.os.Looper
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.documentfile.provider.DocumentFile
import rikka.shizuku.Shizuku
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : Activity() {
    private lateinit var content: LinearLayout
    private lateinit var ramValue: TextView
    private lateinit var ramDetail: TextView
    private lateinit var ramProgress: ProgressBar
    private val handler = Handler(Looper.getMainLooper())
    private val bg = Color.rgb(9, 13, 22)
    private val glass = Color.argb(126, 28, 36, 51)
    private val glassSoft = Color.argb(108, 36, 47, 64)
    private val accent = Color.rgb(133, 213, 224)
    private val white = Color.rgb(245, 247, 250)
    private var currentPage = "Home"
    private lateinit var navBar: LinearLayout
    private var appQuery = ""
    private var appFilter = "ALL"
    private var appSort = "NAME"
    private var language = "id"
    private var cachedApps: List<ApplicationInfo>? = null
    private var cachedUsage: Map<String, UsageStats> = emptyMap()
    private var usageCacheLoaded = false
    private var returningFromUsageSettings = false
    private var usageSettingsReturnPage = ""
    private var selectedTreeUri: Uri? = null
    private var fileScanRunning = false
    private val fileScanCancelled = AtomicBoolean(false)
    private var homeRamGauge: RamRing? = null
    private var homeRamUsed: TextView? = null
    private var homeRamAvailable: TextView? = null
    private var shizukuReport = ""
    private var shizukuBindingRequested = false
    private val shizukuServiceArgs: Shizuku.UserServiceArgs by lazy {
        Shizuku.UserServiceArgs(ComponentName(this, ShizukuDiagnosticService::class.java))
            .daemon(false)
            .processNameSuffix("ramdiag")
            .version(BuildConfig.VERSION_CODE)
    }
    private val shizukuServiceConnection: ServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, service: IBinder) {
            val remote = IRamforgeService.Stub.asInterface(service)
            Thread {
                val report = try {
                    remote.getMemoryReport()
                } catch (error: Exception) {
                    "Diagnostik gagal: ${error.message ?: "unknown error"}"
                }
                handler.post {
                    shizukuReport = report
                    if (shizukuBindingRequested) {
                        try { Shizuku.unbindUserService(shizukuServiceArgs, this, true) } catch (_: Exception) {}
                        shizukuBindingRequested = false
                    }
                    if (currentPage == "More") renderShizuku()
                }
            }.start()
        }

        override fun onServiceDisconnected(name: ComponentName) {
            shizukuBindingRequested = false
            if (currentPage == "More") toast(tr("Layanan diagnostik terputus.", "Diagnostic service disconnected."))
        }
    }
    private data class ScannedFile(val name: String, val size: Long, val modified: Long, val location: String)
    private val refreshRam = object : Runnable {
        override fun run() {
            if (currentPage == "Home" || currentPage == "RAM") updateRamCards()
            handler.postDelayed(this, 2500L)
        }
    }
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, result ->
        toast(if (result == PackageManager.PERMISSION_GRANTED) "Shizuku access granted" else "Shizuku access denied")
        renderShizuku()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        language = getSharedPreferences("ramforge", MODE_PRIVATE).getString("language", "id") ?: "id"
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0
        Shizuku.addRequestPermissionResultListener(permissionListener)

        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(22), dp(16), dp(10))
            background = Color.TRANSPARENT
        }
        shell.addView(TextView(this).apply {
            text = "RAMFORGE"
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = .08f
            setTextColor(white)
        })
        shell.addView(TextView(this).apply {
            text = "ANDROID SYSTEM MANAGER  •  v" + BuildConfig.VERSION_NAME
            textSize = 9f
            letterSpacing = .16f
            setTextColor(accent)
            setPadding(0, dp(2), 0, dp(14))
        })
        val scroll = ScrollView(this).apply {
            clipToPadding = false
            setPadding(0, 0, dp(74), 0)
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(14))
        }
        scroll.addView(content)
        shell.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        shell.addView(buildFloatingNav())
        val root = FrameLayout(this)
        root.addView(ScenicBackgroundView(this), FrameLayout.LayoutParams(-1, -1))
        root.addView(shell, FrameLayout.LayoutParams(-1, -1))
        root.addView(buildActionRail(), FrameLayout.LayoutParams(dp(68), -2, Gravity.END or Gravity.CENTER_VERTICAL).apply {
            marginEnd = dp(6)
            bottomMargin = dp(76)
        })
        setContentView(root)
        ViewCompat.setOnApplyWindowInsetsListener(shell) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(dp(16), dp(22) + bars.top, dp(16), dp(10) + bars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(shell)
        renderHome()
        handler.post(refreshRam)
    }

    @Deprecated("Deprecated in Android API; retained for the system document picker callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 7001 && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                selectedTreeUri = uri
                renderStorage()
                scanSelectedFolder(uri)
            } catch (_: Exception) {
                toast(tr("Izin folder tidak dapat disimpan.", "Could not retain folder access."))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (returningFromUsageSettings) {
            returningFromUsageSettings = false
            usageCacheLoaded = false
            cachedUsage = emptyMap()
            if (currentPage == "Apps") {
                when (usageSettingsReturnPage) {
                    "UNUSED_APPS" -> { appFilter = "UNUSED"; renderApps() }
                    "SMART_REVIEW" -> renderSmartReview()
                    else -> renderApps()
                }
            }
            usageSettingsReturnPage = ""
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(refreshRam)
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        if (shizukuBindingRequested) {
            try { Shizuku.unbindUserService(shizukuServiceArgs, shizukuServiceConnection, true) } catch (_: Exception) {}
            shizukuBindingRequested = false
        }
        super.onDestroy()
    }

    private fun buildFloatingNav(): View {
        navBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(5), dp(5), dp(5), dp(5))
            background = rounded(glass, 34)
            elevation = dp(10).toFloat()
        }
        listOf("Home", "RAM", "Apps", "Storage", "More").forEach { label ->
            val button = TextView(this).apply {
                text = when (label) {
                    "Home" -> "⌂\n" + tr("Beranda", "Home")
                    "RAM" -> "◉\nRAM"
                    "Apps" -> "▦\n" + tr("Aplikasi", "Apps")
                    "Storage" -> "▤\n" + tr("Penyimpanan", "Storage")
                    else -> "⋯\n" + tr("Lainnya", "More")
                }
                gravity = Gravity.CENTER
                textSize = 10f
                setTextColor(if (currentPage == label) accent else Color.LTGRAY)
                setPadding(dp(5), dp(7), dp(5), dp(7))
                setOnClickListener {
                    when (label) {
                        "Home" -> renderHome()
                        "RAM" -> renderRam()
                        "Apps" -> renderApps()
                        "Storage" -> renderStorage()
                        else -> renderMore()
                    }
                }
            }
            navBar.addView(button, LinearLayout.LayoutParams(0, dp(52), 1f))
        }
        return navBar
    }

    private fun buildActionRail(): View {
        val rail = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(7), dp(4), dp(7))
            background = rounded(Color.argb(115, 12, 18, 30), 30)
            elevation = dp(12).toFloat()
        }
        val actions = listOf(
            Triple("▦", tr("Menu", "Menu"), { renderHome() }),
            Triple("↗", tr("Optimasi", "Review"), { renderSmartReview() }),
            Triple("✦", tr("Bersihkan", "Storage"), { renderStorage() }),
            Triple("▥", tr("Analisis", "Analyze"), { renderApps() }),
            Triple("⬡", "Shizuku", { renderShizuku() }),
            Triple("•••", tr("Lainnya", "More"), { renderMore() })
        )
        actions.forEach { item ->
            val button = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                setOnClickListener { item.third() }
            }
            button.addView(TextView(this).apply {
                text = item.first
                textSize = 20f
                gravity = Gravity.CENTER
                setTextColor(accent)
                background = rounded(Color.argb(145, 35, 47, 67), 28)
                elevation = dp(2).toFloat()
            }, LinearLayout.LayoutParams(dp(42), dp(42)))
            button.addView(TextView(this).apply {
                text = item.second
                textSize = 9f
                gravity = Gravity.CENTER
                setTextColor(white)
                maxLines = 1
            }, LinearLayout.LayoutParams(-1, dp(17)))
            rail.addView(button, LinearLayout.LayoutParams(-1, dp(61)))
        }
        return rail
    }

    private fun refreshNav() {
        if (!::navBar.isInitialized) return
        navBar.removeAllViews()
        listOf("Home", "RAM", "Apps", "Storage", "More").forEach { label ->
            val item = TextView(this).apply {
                text = when (label) { "Home" -> "⌂\n" + tr("Beranda", "Home"); "RAM" -> "◉\nRAM"; "Apps" -> "▦\n" + tr("Aplikasi", "Apps"); "Storage" -> "▤\n" + tr("Penyimpanan", "Storage"); else -> "⋯\n" + tr("Lainnya", "More") }
                gravity = Gravity.CENTER
                textSize = 10f
                setTextColor(if (currentPage == label) accent else Color.LTGRAY)
                setPadding(dp(5), dp(7), dp(5), dp(7))
                setOnClickListener {
                    when (label) {
                        "Home" -> renderHome()
                        "RAM" -> renderRam()
                        "Apps" -> renderApps()
                        "Storage" -> renderStorage()
                        else -> renderMore()
                    }
                }
            }
            navBar.addView(item, LinearLayout.LayoutParams(0, dp(52), 1f))
        }
    }

    private fun renderHome() {
        currentPage = "Home"
        content.removeAllViews()
        refreshNav()
        val memory = readMemory()
        val availablePct = percent(memory.availMem, memory.totalMem)
        homeRamGauge = null
        homeRamUsed = null
        homeRamAvailable = null

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(15))
        }
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        brand.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_ramforge)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }, LinearLayout.LayoutParams(dp(58), dp(58)).apply { marginEnd = dp(9) })
        val brandText = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brandText.addView(TextView(this).apply {
            text = "RAMFORGE"
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = .045f
            setTextColor(white)
        })
        brandText.addView(TextView(this).apply {
            text = tr("Android System Manager", "Android System Manager")
            textSize = 11f
            setTextColor(Color.LTGRAY)
        })
        brand.addView(brandText)
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        val settings = TextView(this).apply {
            text = "⚙"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(white)
            background = rounded(glassSoft, 30)
            setOnClickListener { renderMore() }
        }
        header.addView(settings, LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginEnd = dp(8) })
        val info = TextView(this).apply {
            text = "ⓘ"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(white)
            background = rounded(glassSoft, 30)
            setOnClickListener { renderGuide() }
        }
        header.addView(info, LinearLayout.LayoutParams(dp(48), dp(48)))
        content.addView(header)

        val welcome = glassCard()
        welcome.orientation = LinearLayout.HORIZONTAL
        welcome.gravity = Gravity.CENTER_VERTICAL
        welcome.addView(TextView(this).apply {
            text = "✦"
            textSize = 29f
            setTextColor(accent)
            setPadding(0, 0, dp(12), 0)
        })
        val welcomeText = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        welcomeText.addView(TextView(this).apply {
            text = tr("Selamat datang di RAMFORGE!", "Welcome to RAMFORGE!")
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
        })
        welcomeText.addView(detailText(tr("Pantau memori, aplikasi, dan penyimpanan perangkat dengan informasi yang jelas.", "Monitor memory, apps, and storage with clear device information.")))
        welcome.addView(welcomeText, LinearLayout.LayoutParams(0, -2, 1f))
        content.addView(welcome, bottomMargin(14))

        val ramCard = glassCard()
        ramCard.addView(label(tr("STATUS RAM", "RAM STATUS")))
        val ramRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, dp(6))
        }
        val gauge = RamRing(this, availablePct)
        homeRamGauge = gauge
        ramRow.addView(gauge, LinearLayout.LayoutParams(dp(142), dp(142)).apply { marginEnd = dp(16) })
        val ramStats = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        ramStats.addView(TextView(this).apply {
            text = tr("Terpakai", "Used")
            textSize = 11f
            setTextColor(Color.LTGRAY)
        })
        homeRamUsed = TextView(this).apply {
            text = formatBytes((memory.totalMem - memory.availMem).coerceAtLeast(0L))
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            setPadding(0, dp(2), 0, dp(9))
        }
        ramStats.addView(homeRamUsed)
        ramStats.addView(TextView(this).apply {
            text = tr("Tersedia", "Available")
            textSize = 11f
            setTextColor(Color.LTGRAY)
        })
        homeRamAvailable = TextView(this).apply {
            text = formatBytes(memory.availMem)
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            setPadding(0, dp(2), 0, dp(9))
        }
        ramStats.addView(homeRamAvailable)
        ramStats.addView(TextView(this).apply {
            text = tr("Total terdeteksi", "Detected total")
            textSize = 11f
            setTextColor(Color.LTGRAY)
        })
        ramStats.addView(TextView(this).apply {
            text = formatBytes(memory.totalMem)
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            setPadding(0, dp(2), 0, 0)
        })
        ramRow.addView(ramStats, LinearLayout.LayoutParams(0, -2, 1f))
        ramCard.addView(ramRow)
        val status = ramStatus(availablePct)
        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(Color.argb(95, status.third shr 16 and 255, status.third shr 8 and 255, status.third and 255), 18)
        }
        statusRow.addView(TextView(this).apply {
            text = "●"
            textSize = 18f
            setTextColor(status.third)
            setPadding(0, 0, dp(9), 0)
        })
        val statusText = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        statusText.addView(TextView(this).apply {
            text = when {
                availablePct >= 40 -> tr("Sangat lega", "Very comfortable")
                availablePct >= 20 -> tr("Cukup", "Moderate")
                else -> tr("Memori rendah", "Low memory")
            }
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(status.third)
        })
        statusText.addView(detailText(tr("Diperbarui otomatis setiap 2,5 detik", "Automatically refreshed every 2.5 seconds")))
        statusRow.addView(statusText)
        ramCard.addView(statusRow)
        content.addView(ramCard, bottomMargin(14))

        val statRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val stat = StatFs(Environment.getDataDirectory().path)
        val storageTotal = stat.totalBytes
        val storageFree = stat.availableBytes
        val storageUsed = (storageTotal - storageFree).coerceAtLeast(0L)
        val storageCard = miniCard(tr("PENYIMPANAN", "STORAGE"), formatBytes(storageUsed), tr("Terpakai · ", "Used · ") + formatBytes(storageTotal), "▤")
        statRow.addView(storageCard, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(7) })
        val batteryIntent = registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val batteryLevel = batteryIntent?.let { intent ->
            val level = intent.getIntExtra("level", -1)
            val scale = intent.getIntExtra("scale", -1)
            if (level >= 0 && scale > 0) (level * 100 / scale) else -1
        } ?: -1
        val batteryTemp = batteryIntent?.getIntExtra("temperature", -1) ?: -1
        val tempText = if (batteryTemp > 0) String.format(Locale.US, "%.1f°C", batteryTemp / 10f) else tr("Tidak tersedia", "Unavailable")
        val batteryText = if (batteryLevel >= 0) "$batteryLevel%" else tr("Tidak tersedia", "Unavailable")
        val deviceCard = miniCard(tr("SUHU BATERAI", "BATTERY TEMP"), tempText, tr("Pembacaan sensor baterai", "Battery sensor reading"), "♨")
        statRow.addView(deviceCard, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(4); marginEnd = dp(4) })
        val batteryCard = miniCard(tr("BATERAI", "BATTERY"), batteryText, tr("Kapasitas tersisa", "Remaining capacity"), "▰")
        statRow.addView(batteryCard, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(4) })
        content.addView(statRow, bottomMargin(14))

        heading(tr("Rekomendasi", "Recommendations"), tr("Informasi berdasarkan kondisi perangkat saat ini", "Information based on current device status"))
        panel(
            if (availablePct < 20) tr("Periksa aplikasi aktif", "Review active apps") else tr("Tidak ada tindakan mendesak", "No urgent action"),
            if (availablePct < 20) tr("Memori tersedia rendah", "Available memory is low") else tr("Pemantauan berjalan normal", "Monitoring is operating normally"),
            if (availablePct < 20) tr("Tinjau aplikasi yang sedang digunakan. Jangan hentikan layanan sistem yang tidak dikenal.", "Review apps you recognize. Do not stop unfamiliar system services.")
            else tr("Android mengelola memori secara otomatis. RAMFORGE tidak perlu menjalankan pembersihan paksa.", "Android manages memory automatically. RAMFORGE does not need to force-clean processes."),
            status.third
        )

        heading(tr("Fitur utama", "Main features"), tr("Pilih alat yang ingin digunakan", "Choose a tool"))
        val featureRow1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        featureRow1.addView(miniAction(tr("Aplikasi", "Apps"), tr("Kelola daftar", "App inventory"), "▦") { renderApps() }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(6) })
        featureRow1.addView(miniAction(tr("Penyimpanan", "Storage"), tr("Pindai folder", "Scan folders"), "▤") { renderStorage() }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(6) })
        content.addView(featureRow1, bottomMargin(8))
        val featureRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        featureRow2.addView(miniAction(tr("Tinjauan aplikasi", "App review"), tr("Jarang digunakan", "Rarely used"), "◷") { renderSmartReview() }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(6) })
        featureRow2.addView(miniAction("Shizuku", tr("Diagnostik sistem", "System diagnostics"), "⌘") { renderShizuku() }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(6) })
        content.addView(featureRow2, bottomMargin(8))
        note(tr("Data RAM bersifat real-time dari Android. Analisis RAM per aplikasi memerlukan akses tambahan dan dapat dibatasi oleh versi Android.", "RAM data is read live from Android. Per-app memory analysis requires additional access and may be restricted by Android version."))
    }

    private fun miniCard(title: String, value: String, detail: String, symbol: String): View {
        val card = glassCard()
        card.addView(TextView(this).apply { text = symbol; textSize = 22f; setTextColor(accent) })
        card.addView(label(title))
        card.addView(TextView(this).apply { text = value; textSize = 16f; typeface = Typeface.DEFAULT_BOLD; setTextColor(white); setPadding(0, dp(4), 0, dp(2)) })
        card.addView(detailText(detail))
        return card
    }

    private fun miniAction(title: String, subtitle: String, symbol: String, callback: () -> Unit): View {
        val card = glassCard()
        card.isClickable = true
        card.isFocusable = true
        card.setOnClickListener { callback() }
        card.addView(TextView(this).apply { text = symbol; textSize = 22f; setTextColor(accent) })
        card.addView(TextView(this).apply { text = title; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(white); setPadding(0, dp(4), 0, dp(2)) })
        card.addView(detailText(subtitle))
        return card
    }

    private inner class RamRing(context: Context, initialPercent: Int) : View(context) {
        private var value = initialPercent.coerceIn(0, 100)
        private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = dp(11).toFloat()
            strokeCap = Paint.Cap.ROUND
            color = Color.argb(90, 255, 255, 255)
        }
        private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = dp(11).toFloat()
            strokeCap = Paint.Cap.ROUND
        }
        private val percentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = dp(27).toFloat()
            typeface = Typeface.DEFAULT_BOLD
            color = white
        }
        private val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = dp(10).toFloat()
            color = Color.LTGRAY
        }

        fun setPercent(next: Int) {
            value = next.coerceIn(0, 100)
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val radius = minOf(width, height) / 2f - dp(13)
            val oval = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
            canvas.drawArc(oval, 0f, 360f, false, trackPaint)
            progressPaint.color = statusColor(value)
            canvas.drawArc(oval, -90f, value * 3.6f, false, progressPaint)
            val baseline = cy - (percentPaint.ascent() + percentPaint.descent()) / 2f
            canvas.drawText("$value%", cx, baseline, percentPaint)
            canvas.drawText(tr("Tersedia", "Available"), cx, cy + dp(27), captionPaint)
        }
    }

    private fun renderRam() {
        currentPage = "RAM"
        content.removeAllViews()
        refreshNav()
        heading(tr("Monitor RAM", "RAM monitor"), tr("Status memori perangkat secara langsung", "Live device-wide memory status"))
        val m = readMemory()
        val pct = percent(m.availMem, m.totalMem)
        val card = glassCard()
        card.addView(label(tr("MEMORI TERSEDIA", "AVAILABLE MEMORY")))
        ramValue = valueText("$pct%")
        card.addView(ramValue)
        ramProgress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = pct
            progressTintList = android.content.res.ColorStateList.valueOf(statusColor(pct))
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Color.argb(100,255,255,255))
        }
        card.addView(ramProgress, LinearLayout.LayoutParams(-1, dp(8)).apply { topMargin = dp(10) })
        ramDetail = detailText(tr("${formatBytes(m.availMem)} tersedia", "${formatBytes(m.availMem)} available"))
        card.addView(ramDetail)
        content.addView(card, bottomMargin())
        panel(tr("MEMORI TERPAKAI (EST.)", "USED MEMORY (EST.)"), formatBytes((m.totalMem - m.availMem).coerceAtLeast(0)), tr("Dihitung dari informasi memori perangkat Android.", "Calculated from Android's device-wide memory information."))
        val s = ramStatus(pct)
        panel(tr(s.first, when (s.first) { "VERY COMFORTABLE" -> "SANGAT LEGA"; "MODERATE" -> "CUKUP"; else -> "KRITIS" }), tr(s.second, when (s.first) { "VERY COMFORTABLE" -> "Ketersediaan memori tinggi."; "MODERATE" -> "Memori mulai berkurang. Periksa aplikasi aktif jika HP terasa lambat."; else -> "Memori tersedia rendah. Periksa aplikasi yang kamu kenali." }), tr("Hijau ≥40% · Kuning 20–39% · Merah di bawah 20%", "Green ≥40% · Yellow 20–39% · Red below 20%"), s.third)
        action(tr("Perbarui sekarang", "Refresh now"), tr("Perbarui pembacaan RAM saat ini", "Update the RAM reading immediately")) { updateRamCards() }
        note(tr("Kapasitas RAM yang dipasarkan dapat berbeda dari memori yang dilaporkan Android karena sebagian memori digunakan perangkat keras dan sistem.", "The phone's marketed RAM and Android's reported usable memory may differ because hardware and system memory are reserved."))
    }

    private fun updateRamCards() {
        val m = readMemory()
        val pct = percent(m.availMem, m.totalMem)
        homeRamGauge?.setPercent(pct)
        homeRamUsed?.text = formatBytes((m.totalMem - m.availMem).coerceAtLeast(0L))
        homeRamAvailable?.text = formatBytes(m.availMem)
        if (!::ramValue.isInitialized || !::ramDetail.isInitialized || !::ramProgress.isInitialized) return
        ramValue.text = "$pct%"
        ramDetail.text = tr("${formatBytes(m.availMem)} tersedia dari ${formatBytes(m.totalMem)} total", "${formatBytes(m.availMem)} available of ${formatBytes(m.totalMem)} total")
        ramProgress.progress = pct
        ramProgress.progressTintList = android.content.res.ColorStateList.valueOf(statusColor(pct))
    }

    private fun renderApps() {
        currentPage = "Apps"
        content.removeAllViews()
        refreshNav()
        heading(tr("Analisis aplikasi", "Application analyzer"), tr("Cari aplikasi dan periksa sebelum mengubahnya", "Find apps and inspect before changing them"))
        action(tr("Tinjauan aplikasi jarang digunakan", "Unused app review"), tr("Temukan aplikasi yang hampir tidak pernah dibuka", "Find apps that are rarely opened")) { appFilter = "UNUSED"; renderApps() }
        action(tr("Aplikasi inti perangkat", "Essential device components"), tr("Kenali komponen Android penting yang terpasang", "Identify important installed Android components")) { renderCoreApps() }
        action(tr("Lihat penggunaan RAM proses", "View process RAM usage"), tr("Perkiraan PSS melalui Shizuku (opsional)", "PSS estimates through optional Shizuku access")) { renderShizuku() }
        val search = EditText(this).apply {
            hint = tr("Cari nama aplikasi atau package...", "Search app name or package...")
            setSingleLine(true)
            textSize = 14f
            setTextColor(white)
            setHintTextColor(Color.LTGRAY)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = rounded(glassSoft, 18)
        }
        content.addView(search, bottomMargin())
        val filters = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("ALL", "USER", "SYSTEM", "UNUSED").forEach { filter ->
            val b = TextView(this).apply {
                text = when (filter) { "ALL" -> tr("SEMUA", "ALL"); "USER" -> tr("PENGGUNA", "USER"); "SYSTEM" -> tr("SISTEM", "SYSTEM"); else -> tr("JARANG DIPAKAI", "UNUSED") }
                gravity = Gravity.CENTER
                textSize = 11f
                setTextColor(if (appFilter == filter) accent else white)
                setPadding(dp(14), dp(10), dp(14), dp(10))
                background = rounded(glass, 18)
                setOnClickListener { appFilter = filter; renderApps() }
            }
            filters.addView(b, LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginEnd = dp(5) })
        }
        content.addView(filters, bottomMargin())
        val sortRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        listOf("NAME" to "A–Z", "MOST" to tr("Sering dipakai", "Most used"), "LEAST" to tr("Jarang dipakai", "Least used")).forEach { (key, title) ->
            val sortButton = TextView(this).apply {
                text = title
                gravity = Gravity.CENTER
                textSize = 10f
                setTextColor(if (appSort == key) accent else white)
                setPadding(dp(10), dp(9), dp(10), dp(9))
                background = rounded(glass, 15)
                setOnClickListener { appSort = key; renderApps() }
            }
            sortRow.addView(sortButton, LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginEnd = dp(5) })
        }
        val refreshButton = TextView(this).apply {
            text = "↻ " + tr("Muat ulang", "Refresh")
            gravity = Gravity.CENTER
            textSize = 10f
            setTextColor(accent)
            setPadding(dp(9), dp(9), dp(9), dp(9))
            background = rounded(glassSoft, 15)
            setOnClickListener { cachedApps = null; usageCacheLoaded = false; renderApps() }
        }
        sortRow.addView(refreshButton)
        content.addView(sortRow, bottomMargin())
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(list)
        val pm = packageManager
        if (cachedApps == null) cachedApps = pm.getInstalledApplications(0)
        val installed = cachedApps ?: emptyList()
        if (!usageCacheLoaded) {
            cachedUsage = if (hasUsageAccess()) {
                try {
                    val now = System.currentTimeMillis()
                    (getSystemService(USAGE_STATS_SERVICE) as UsageStatsManager).queryAndAggregateUsageStats(now - 7L * 24L * 60L * 60L * 1000L, now)
                } catch (_: Exception) { emptyMap() }
            } else emptyMap()
            usageCacheLoaded = true
        }
        val userCount = installed.count { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
        val systemCount = installed.size - userCount
        val usageEnabled = hasUsageAccess()
        val usage = cachedUsage
        if (appFilter == "UNUSED" && !usageEnabled) {
            panel(
                tr("AKSES PENGGUNAAN DIPERLUKAN", "USAGE ACCESS REQUIRED"),
                tr("Izin belum diaktifkan", "Permission is not enabled"),
                tr("Aktifkan Akses Penggunaan agar Android dapat menyediakan catatan waktu aplikasi berada di layar selama 7 hari terakhir. Tanpa izin ini, filter jarang dipakai tidak dapat memberikan hasil.", "Enable Usage Access so Android can provide app foreground-time records for the last 7 days. Without this permission, the rarely used filter cannot produce results."),
                Color.rgb(235, 190, 60)
            )
            action(tr("Buka pengaturan Akses Penggunaan", "Open Usage Access settings"), tr("Izin ini opsional dan dapat dicabut kapan saja", "This permission is optional and can be revoked anytime")) {
                returningFromUsageSettings = true
                usageSettingsReturnPage = "UNUSED_APPS"
                launchSafely(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS), tr("Pengaturan Akses Penggunaan tidak tersedia.", "Usage Access settings are unavailable."))
            }
            action(tr("Kembali ke semua aplikasi", "Return to all apps"), tr("Lihat daftar aplikasi tanpa filter penggunaan", "View the app list without usage filtering")) {
                appFilter = "ALL"
                renderApps()
            }
            return
        }
        fun populate(query: String) {
            list.removeAllViews()
            val apps = installed
                .filter { app ->
                    val system = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                    (appFilter == "ALL" || (appFilter == "SYSTEM" && system) || (appFilter == "USER" && !system) ||
                        (appFilter == "UNUSED" && !system && pm.getLaunchIntentForPackage(app.packageName) != null && usageEnabled && (usage[app.packageName]?.totalTimeInForeground ?: 0L) < 60_000L)) &&
                    (pm.getApplicationLabel(app).toString().contains(query, true) || app.packageName.contains(query, true))
                }
                .sortedWith(when (appSort) {
                    "MOST" -> compareByDescending<ApplicationInfo> { usage[it.packageName]?.totalTimeInForeground ?: 0L }
                        .thenBy { pm.getApplicationLabel(it).toString().lowercase(Locale.ROOT) }
                    "LEAST" -> compareBy<ApplicationInfo> { usage[it.packageName]?.totalTimeInForeground ?: 0L }
                        .thenBy { pm.getApplicationLabel(it).toString().lowercase(Locale.ROOT) }
                    else -> compareBy { pm.getApplicationLabel(it).toString().lowercase(Locale.ROOT) }
                })
            val countLine = if (usageEnabled) {
                tr("${apps.size} ditampilkan · ${userCount} pengguna · ${systemCount} sistem · penggunaan 7 hari", "${apps.size} shown · ${userCount} user · ${systemCount} system · usage: last 7 days")
            } else {
                tr("${apps.size} ditampilkan · ${userCount} pengguna · ${systemCount} sistem · aktifkan Akses Penggunaan untuk pengurutan berdasarkan durasi", "${apps.size} shown · ${userCount} user · ${systemCount} system · enable Usage Access for usage sorting")
            }
            list.addView(detailText(countLine), bottomMargin())
            apps.forEach { app ->
                val system = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val time = usage[app.packageName]?.totalTimeInForeground ?: 0L
                val usageEntry = usage[app.packageName]
                val usageLabel = if (!usageEnabled) "" else if (usageEntry == null) {
                    tr(" · tidak ada catatan penggunaan", " · no usage record")
                } else {
                    val mins = time / 60_000L
                    val hours = mins / 60L
                    if (hours > 0) tr(" · tercatat: ${hours}j ${mins % 60}m / 7h", " · recorded use: ${hours}h ${mins % 60}m / 7d")
                    else tr(" · tercatat: ${mins}m / 7h", " · recorded use: ${mins}m / 7d")
                }
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(13), dp(12), dp(13), dp(12))
                    background = rounded(glass, 17)
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        launchSafely(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.packageName}")), tr("Info Aplikasi Android tidak dapat dibuka.", "Android App Info could not be opened."))
                    }
                }
                val appIcon = ImageView(this).apply {
                    try { setImageDrawable(pm.getApplicationIcon(app)) } catch (_: Exception) { setImageResource(android.R.drawable.sym_def_app_icon) }
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }
                row.addView(appIcon, LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginEnd = dp(12) })
                val appInfo = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
                appInfo.addView(TextView(this).apply {
                    text = pm.getApplicationLabel(app).toString()
                    textSize = 14f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(white)
                })
                appInfo.addView(TextView(this).apply {
                    text = app.packageName
                    textSize = 9f
                    setTextColor(Color.rgb(195,204,216))
                    setPadding(0, dp(3), 0, 0)
                })
                appInfo.addView(TextView(this).apply {
                    text = tr(if (system) "APLIKASI SISTEM" else "APLIKASI PENGGUNA", if (system) "SYSTEM APP" else "USER APP") + usageLabel
                    textSize = 9f
                    setTextColor(if (system) Color.rgb(235,190,90) else accent)
                    setPadding(0, dp(3), 0, 0)
                })
                row.addView(appInfo, LinearLayout.LayoutParams(0, -2, 1f))
                list.addView(row, bottomMargin(7))
            }
        }
        populate(appQuery)
        search.setText(appQuery)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { appQuery = s?.toString().orEmpty(); populate(appQuery) }
            override fun afterTextChanged(s: Editable?) {}
        })
        note(tr("Ketuk aplikasi untuk membuka Info Aplikasi Android. Kategori SISTEM bukan rekomendasi untuk menonaktifkannya. Hindari mengubah paket yang tidak dikenal dan layanan inti perangkat.", "Tap an app to open Android App Info. SYSTEM is a package category, not a recommendation to disable it. Apps with no usage entry are counted as zero minutes in the rarely-used filter; Android records may be incomplete. Avoid unfamiliar packages and core phone services."))
    }


    private fun renderCoreApps() {
        currentPage = "Apps"
        content.removeAllViews()
        refreshNav()
        heading(tr("Komponen inti perangkat", "Essential device components"), tr("Paket Android penting yang dikenali pada perangkat", "Recognized important Android packages installed on this device"))
        note(tr("Daftar ini membantu mengenali komponen umum Android. Daftar tidak mencakup seluruh layanan khusus produsen. Jangan nonaktifkan atau hapus komponen sistem jika tidak memahami fungsinya.", "This list helps identify common Android components. It does not include every manufacturer-specific service. Do not disable or remove system components unless you understand their role."))
        val core = linkedMapOf(
            "com.android.systemui" to tr("Antarmuka sistem", "System UI"),
            "com.android.settings" to tr("Pengaturan perangkat", "Device Settings"),
            "com.android.permissioncontroller" to tr("Pengelola izin", "Permission Controller"),
            "com.google.android.permissioncontroller" to tr("Pengelola izin Google", "Google Permission Controller"),
            "com.android.packageinstaller" to tr("Pemasang paket", "Package Installer"),
            "com.google.android.packageinstaller" to tr("Pemasang paket Google", "Google Package Installer"),
            "com.android.phone" to tr("Layanan telepon", "Phone services"),
            "com.android.server.telecom" to tr("Pengelola panggilan", "Telecom services"),
            "com.android.providers.settings" to tr("Penyedia pengaturan", "Settings Provider"),
            "com.android.providers.media" to tr("Penyedia media", "Media Provider"),
            "com.android.providers.downloads" to tr("Pengelola unduhan", "Download Provider"),
            "com.android.providers.contacts" to tr("Penyedia kontak", "Contacts Provider"),
            "com.android.providers.telephony" to tr("Penyedia telepon dan SMS", "Telephony Provider")
        )
        val installed = packageManager.getInstalledApplications(0).associateBy { it.packageName }
        val matches = core.filterKeys { installed.containsKey(it) }
        panel(tr("KOMPONEN DIKENALI", "RECOGNIZED COMPONENTS"), matches.size.toString(), tr("Ditemukan pada daftar paket perangkat ini.", "Found in this device's installed package inventory."))
        matches.forEach { (pkg, description) ->
            val app = installed[pkg] ?: return@forEach
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(11), dp(12), dp(11))
                background = rounded(glass, 16)
                setOnClickListener { launchSafely(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")), tr("Info aplikasi tidak dapat dibuka.", "App Info could not be opened.")) }
            }
            val icon = ImageView(this).apply {
                try { setImageDrawable(packageManager.getApplicationIcon(app)) } catch (_: Exception) { setImageResource(android.R.drawable.sym_def_app_icon) }
            }
            row.addView(icon, LinearLayout.LayoutParams(dp(38), dp(38)).apply { marginEnd = dp(10) })
            val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            labels.addView(TextView(this).apply { text = description; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(white) })
            labels.addView(detailText(pkg))
            labels.addView(detailText(tr("Komponen sistem · periksa saja", "System component · review only")))
            row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
            content.addView(row, bottomMargin(7))
        }
        if (matches.isEmpty()) panel(tr("TIDAK DITEMUKAN", "NOT FOUND"), tr("Tidak ada paket umum yang cocok", "No common package matched"), tr("Produsen dapat memakai nama paket berbeda untuk komponen perangkat.", "Manufacturers may use different package names for device components."))
        action(tr("Kembali ke analisis aplikasi", "Back to application analyzer"), tr("Buka daftar aplikasi lengkap", "Open the full app inventory")) { renderApps() }
    }

    @Suppress("DEPRECATION")
    private fun hasUsageAccess(): Boolean {
        return try {
            val ops = getSystemService(APP_OPS_SERVICE) as AppOpsManager
            val mode = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    private fun renderSmartReview() {
        currentPage = "Apps"
        content.removeAllViews()
        refreshNav()
        heading(tr("Tinjauan aplikasi", "Smart App Review"), tr("Saran berdasarkan penggunaan · 7 hari terakhir", "Usage-based suggestions · last 7 days"))
        note(tr("Fitur ini membantu meninjau aplikasi, bukan membersihkan RAM. Penggunaan tercatat rendah tidak berarti aplikasi tidak diperlukan. Jangan hapus aplikasi yang tidak kamu kenali.", "This is a review assistant, not a RAM cleaner. Low recorded use does not mean an app is unnecessary. Do not remove apps you do not recognize."))
        if (!hasUsageAccess()) {
            panel(tr("AKSES PENGGUNAAN", "USAGE ACCESS"), tr("BELUM DIAKTIFKAN", "NOT ENABLED"), tr("Android memerlukan izin terpisah agar RAMFORGE dapat membaca perkiraan durasi aplikasi berada di layar. Data tetap di perangkatmu.", "Android requires a separate permission so RAMFORGE can read approximate app foreground-time totals. This data stays on your device."), Color.rgb(235,190,60))
            action(tr("Buka pengaturan Akses Penggunaan", "Open Usage Access settings"), tr("Izinkan RAMFORGE hanya jika kamu menginginkan saran berdasarkan penggunaan", "Enable RAMFORGE only if you want usage-based suggestions")) {
                try {
                    returningFromUsageSettings = true
                    usageSettingsReturnPage = "SMART_REVIEW"
                    startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                } catch (_: Exception) {
                    toast(tr("Pengaturan Akses Penggunaan tidak tersedia di perangkat ini.", "Usage Access settings are unavailable on this device."))
                }
            }
            action(tr("Periksa izin kembali", "Check permission again"), tr("Perbarui setelah kembali dari Pengaturan Android", "Refresh after returning from Android Settings")) { usageCacheLoaded = false; cachedUsage = emptyMap(); renderSmartReview() }
            return
        }

        val now = System.currentTimeMillis()
        val start = now - 7L * 24L * 60L * 60L * 1000L
        val usage = try {
            (getSystemService(USAGE_STATS_SERVICE) as UsageStatsManager)
                .queryAndAggregateUsageStats(start, now)
        } catch (_: Exception) {
            emptyMap()
        }
        val pm = packageManager
        val candidates = try {
            pm.getInstalledApplications(0)
                .filter { app ->
                    val isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                    !isSystem && app.packageName != packageName &&
                        pm.getLaunchIntentForPackage(app.packageName) != null
                }
                .map { app -> Pair(app, usage[app.packageName]) }
                .filter { (it.second?.totalTimeInForeground ?: 0L) < 60_000L }
                .sortedBy { it.second?.totalTimeInForeground ?: 0L }
        } catch (_: Exception) {
            emptyList()
        }

        panel(tr("APLIKASI UNTUK DITINJAU", "REVIEW CANDIDATES"), candidates.size.toString(), tr("Aplikasi pengguna yang dapat dibuka dengan penggunaan layar tercatat kurang dari 1 menit dalam 7 hari terakhir.", "User-installed launchable apps with under 1 minute of recorded foreground use in the last 7 days."))
        if (candidates.isEmpty()) {
            panel(tr("TIDAK ADA TEMUAN", "NO MATCHES"), tr("Tidak ada aplikasi yang perlu ditandai", "Nothing to flag"), tr("Tidak ditemukan catatan penggunaan yang cocok. Ini tidak membuktikan semua aplikasi sering dipakai atau diperlukan.", "No app with under one minute of recorded foreground use was found. Apps without a usage entry are treated as zero minutes; records may still be incomplete."))
        }
        candidates.forEach { (app, usageEntry) ->
            val name = pm.getApplicationLabel(app).toString()
            val minutes = (usageEntry?.totalTimeInForeground ?: 0L) / 60_000L
            val usageDescription = if (usageEntry == null) {
                tr("tidak ada catatan penggunaan dalam 7 hari", "no usage record in the last 7 days")
            } else {
                tr("penggunaan tercatat: ${minutes} menit / 7 hari", "recorded use: ${minutes} min / 7 days")
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(13), dp(12), dp(13), dp(12))
                background = rounded(glass, 17)
            }
            val appIcon = ImageView(this).apply {
                try { setImageDrawable(pm.getApplicationIcon(app)) } catch (_: Exception) { setImageResource(android.R.drawable.sym_def_app_icon) }
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            row.addView(appIcon, LinearLayout.LayoutParams(dp(40), dp(40)).apply { marginEnd = dp(12) })
            val appInfo = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            appInfo.addView(TextView(this).apply {
                text = name
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(white)
            })
            appInfo.addView(detailText("${app.packageName} · $usageDescription"))
            row.addView(appInfo, LinearLayout.LayoutParams(0, -2, 1f))
            val inspect = TextView(this).apply {
                text = tr("Periksa di Info Aplikasi Android  ›", "Review in Android App Info  ›")
                textSize = 11f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(accent)
                setPadding(0, dp(10), 0, 0)
                setOnClickListener {
                    launchSafely(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.packageName}")), "Android App Info could not be opened.")
                }
            }
            row.addView(inspect)
            content.addView(row, bottomMargin(7))
        }
        action(tr("Perbarui laporan penggunaan", "Refresh usage report"), tr("Baca ulang data penggunaan Android selama 7 hari terakhir", "Re-read the last 7 days of Android usage data")) { renderSmartReview() }
        note(tr("Batasan: durasi penggunaan hanya perkiraan, bergantung pada catatan Android, dan dapat direset atau tidak mencakup aplikasi tertentu. Versi ini tidak menonaktifkan, menghentikan paksa, atau menghapus aplikasi.", "Limits: usage totals are approximate and may be incomplete or reset. Apps with no seven-day usage entry are counted as zero minutes; review suggestions manually. This build never disables, force-stops, or uninstalls apps."))
    }

    private fun renderStorage() {
        currentPage = "Storage"
        content.removeAllViews()
        refreshNav()
        heading(tr("Pengelola penyimpanan", "Storage manager"), tr("Periksa penyimpanan tanpa membahayakan file pribadi", "Review storage without risking personal files"))
        action(tr("Perbarui statistik", "Refresh statistics"), tr("Baca ulang kapasitas dan ruang kosong saat ini", "Read current capacity and available space again")) { renderStorage() }
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes
        val free = stat.availableBytes
        val used = (total - free).coerceAtLeast(0L)
        val usedPct = if (total > 0L) ((used * 100L) / total).toInt() else 0
        val storageCard = glassCard()
        storageCard.addView(label(tr("PARTISI DATA INTERNAL", "INTERNAL DATA PARTITION")))
        storageCard.addView(valueText(tr("$usedPct% terpakai", "$usedPct% used")))
        val storageProgress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = usedPct
            progressTintList = android.content.res.ColorStateList.valueOf(
                when {
                    usedPct >= 90 -> Color.rgb(235, 85, 85)
                    usedPct >= 80 -> Color.rgb(235, 190, 60)
                    else -> Color.rgb(55, 195, 130)
                }
            )
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Color.argb(100, 255, 255, 255))
        }
        storageCard.addView(storageProgress, LinearLayout.LayoutParams(-1, dp(8)).apply { topMargin = dp(10) })
        storageCard.addView(detailText(tr("${formatBytes(used)} terpakai dari ${formatBytes(total)} total", "${formatBytes(used)} used of ${formatBytes(total)} total")))
        storageCard.addView(detailText(if (usedPct >= 90) tr("Penyimpanan hampir penuh. Periksa file besar dan unduhan aplikasi dengan teliti.", "Storage is nearly full. Review large files and app downloads carefully.") else if (usedPct >= 80) tr("Penyimpanan mulai penuh. Periksa item yang kamu kenali sebelum menghapus apa pun.", "Storage is getting full. Review items you recognize before removing anything.") else tr("Penggunaan penyimpanan masih dalam batas yang cukup.", "Storage usage is within a comfortable range.")))
        content.addView(storageCard, bottomMargin())
        panel(tr("PENYIMPANAN TERSEDIA", "AVAILABLE STORAGE"), formatBytes(free), tr("Ruang kosong yang dilaporkan untuk partisi data bersama.", "Free space reported for the shared data partition."))
        action(tr("Pilih folder untuk diperiksa", "Choose a folder to scan"), tr("Cari file besar dan file lama di folder yang kamu pilih", "Find large and old files inside a folder you choose")) {
            openFolderPicker()
        }
        action(tr("Buka pengaturan penyimpanan", "Open device storage"), tr("Lihat penggunaan penyimpanan Android", "View Android storage usage")) {
            launchSafely(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS), tr("Pengaturan penyimpanan tidak tersedia.", "Storage settings are unavailable."))
        }
        action(tr("Kelola aplikasi", "Manage installed apps"), tr("Periksa penyimpanan aplikasi satu per satu", "Inspect app storage individually")) {
            launchSafely(Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS), tr("Pengaturan aplikasi tidak tersedia.", "App management settings are unavailable."))
        }
        panel(tr("Cache", "Cache"), tr("File sementara aplikasi", "Temporary app files"), tr("Periksa melalui Info Aplikasi Android sebelum menghapus.", "Review through Android App Info before clearing."))
        panel(tr("Data aplikasi", "App data"), tr("Data pribadi aplikasi", "Personal app information"), tr("Menghapus data dapat menghilangkan akun, pengaturan, unduhan, dan progres game.", "Clearing data may remove accounts, settings, downloads, and game progress."))
        note(tr("RAMFORGE hanya memindai folder yang kamu pilih. Tidak ada file yang dihapus otomatis.", "RAMFORGE scans only the folder you choose. No files are deleted automatically."))
        selectedTreeUri?.let { uri ->
            action(tr("Pindai ulang folder terpilih", "Rescan selected folder"), tr("Baca ulang daftar file", "Read the file list again")) { scanSelectedFolder(uri) }
        }
    }

    private fun openFolderPicker() {
        try {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            )
            startActivityForResult(intent, 7001)
        } catch (_: Exception) {
            toast(tr("Pemilih folder tidak tersedia di perangkat ini.", "Folder picker is unavailable on this device."))
        }
    }

    private fun scanSelectedFolder(uri: Uri) {
        if (fileScanRunning) {
            toast(tr("Pemindaian sedang berlangsung.", "A scan is already running."))
            return
        }
        fileScanRunning = true
        fileScanCancelled.set(false)
        val scanCard = glassCard()
        scanCard.addView(label(tr("PROGRES PEMINDAIAN", "SCAN PROGRESS")))
        val scanCount = valueText("0")
        scanCard.addView(scanCount)
        val scanProgress = ProgressBar(this).apply { isIndeterminate = true }
        scanCard.addView(scanProgress, LinearLayout.LayoutParams(-1, dp(5)).apply { topMargin = dp(8); bottomMargin = dp(8) })
        val scanDetail = detailText(tr("Item diperiksa · file dan folder", "Items checked · files and folders"))
        scanCard.addView(scanDetail)
        content.addView(scanCard, bottomMargin())
        note(tr("Pemindaian dibatasi hingga 4.000 item. Penghitung diperbarui selama proses; persentase tidak ditampilkan karena jumlah seluruh file belum diketahui.", "The scan is limited to 4,000 items. The counter updates while scanning; no percentage is shown because the total number of files is not known in advance."))
        action(tr("Batalkan pemindaian", "Cancel scan"), tr("Hentikan pemeriksaan folder yang sedang berjalan", "Stop the current folder scan")) {
            fileScanCancelled.set(true)
            toast(tr("Permintaan pembatalan dikirim.", "Cancellation requested."))
        }
        Thread {
            var fileCount = 0
            var folderCount = 0
            var visited = 0
            val largest = mutableListOf<ScannedFile>()
            val oldFiles = mutableListOf<ScannedFile>()
            val cutoff = System.currentTimeMillis() - 180L * 24L * 60L * 60L * 1000L
            try {
                val root = DocumentFile.fromTreeUri(this, uri)
                    ?: throw IllegalStateException("Folder unavailable")
                val queue = java.util.ArrayDeque<Pair<DocumentFile, Int>>()
                queue.add(root to 0)
                while (queue.isNotEmpty() && visited < 4000 && !fileScanCancelled.get()) {
                    val (dir, depth) = queue.removeFirst()
                    if (depth > 10) continue
                    val children = try { dir.listFiles() } catch (_: Exception) { emptyArray() }
                    for (item in children) {
                        if (fileScanCancelled.get() || visited >= 4000) break
                        visited++
                        if (visited % 40 == 0) {
                            handler.post {
                                if (fileScanRunning) {
                                    scanCount.text = visited.toString()
                                    scanDetail.text = "$fileCount " + tr("file ·", "files ·") + " $folderCount " + tr("folder diperiksa", "folders checked")
                                }
                            }
                        }
                        if (item.isDirectory) {
                            folderCount++
                            if (depth < 10) queue.add(item to depth + 1)
                        } else if (item.isFile) {
                            fileCount++
                            val entry = ScannedFile(
                                item.name ?: tr("Tanpa nama", "Unnamed file"),
                                item.length().coerceAtLeast(0L),
                                item.lastModified(),
                                item.uri.toString()
                            )
                            if (entry.size > 0L) {
                                largest.add(entry)
                                if (largest.size > 25) {
                                    largest.sortByDescending { it.size }
                                    while (largest.size > 15) largest.removeAt(largest.lastIndex)
                                }
                            }
                            if (entry.modified > 0L && entry.modified < cutoff && oldFiles.size < 30) oldFiles.add(entry)
                        }
                    }
                }
            } catch (_: Exception) {
                handler.post {
                    fileScanRunning = false
                    toast(tr("Folder tidak dapat dibaca. Coba pilih folder lain.", "Could not read this folder. Try another folder."))
                    renderStorage()
                }
                return@Thread
            }
            largest.sortByDescending { it.size }
            oldFiles.sortBy { it.modified }
            handler.post {
                fileScanRunning = false
                renderStorage()
                panel(tr("HASIL PEMINDAIAN", "SCAN RESULTS"), "$fileCount " + tr("file ·", "files ·") + " $folderCount " + tr("folder", "folders"), when {
                    fileScanCancelled.get() -> tr("Pemindaian dibatalkan. Hasil yang sudah ditemukan tetap ditampilkan.", "Scan cancelled. Results found so far are shown.")
                    visited >= 4000 -> tr("Batas 4.000 item tercapai. Pindai subfolder secara terpisah untuk hasil lebih lengkap.", "The 4,000-item limit was reached. Scan subfolders separately for more complete results.")
                    else -> tr("Selesai memeriksa folder yang dipilih.", "Finished scanning the selected folder.")
                })
                heading(tr("File berukuran terbesar", "Largest files"), tr("Hanya daftar informasi; tidak ada file yang diubah.", "Information only; no files were changed."))
                if (largest.isEmpty()) panel(tr("TIDAK ADA DATA", "NO DATA"), tr("Tidak ditemukan file berukuran", "No measurable files found"), tr("Folder mungkin kosong atau penyedia file tidak melaporkan ukuran.", "The folder may be empty or its provider may not report file sizes."))
                largest.take(10).forEach { file ->
                    panel(file.name, formatBytes(file.size), tr("Lokasi dipilih pengguna · ", "User-selected location · ") + file.location.takeLast(48))
                }
                heading(tr("File lama (lebih dari 180 hari)", "Older files (over 180 days)"), tr("Periksa manual sebelum memindahkan atau menghapus.", "Review manually before moving or deleting."))
                if (oldFiles.isEmpty()) panel(tr("BELUM ADA TEMUAN", "NO MATCHES"), tr("Tidak ada file lama terdeteksi", "No older files detected"), tr("Tanggal modifikasi tidak tersedia atau semua file masih baru.", "Modification dates may be unavailable or all files are recent."))
                oldFiles.take(10).forEach { file ->
                    panel(file.name, formatBytes(file.size), tr("Terakhir diubah: ", "Last modified: ") + java.text.DateFormat.getDateInstance().format(java.util.Date(file.modified)))
                }
                note(tr("Batas Android: folder root penyimpanan, Download, Android/data, dan Android/obb mungkin tidak dapat dipilih atau dibaca melalui pemilih folder. Pemindaian hanya mencakup folder yang kamu izinkan.", "Android restrictions may prevent selecting or reading storage roots, Downloads, Android/data, and Android/obb. The scan covers only folders you authorize."))
            }
        }.start()
    }

    private fun renderShizuku() {
        currentPage = "More"
        content.removeAllViews()
        refreshNav()
        heading(tr("Diagnostik Shizuku", "Shizuku diagnostics"), tr("Pemeriksaan sistem hanya-baca", "Read-only system inspection"))
        val running = try { Shizuku.pingBinder() } catch (_: Exception) { false }
        val granted = try { running && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED } catch (_: Exception) { false }
        val uid = try { if (running) Shizuku.getUid() else -1 } catch (_: Exception) { -1 }
        panel(tr("STATUS LAYANAN", "SERVICE STATUS"), if (running) tr("TERHUBUNG", "CONNECTED") else tr("BELUM AKTIF", "NOT RUNNING"), tr("Jalankan Shizuku dari aplikasinya terlebih dahulu.", "Start Shizuku from its own app first."), if (running) Color.rgb(55,195,130) else Color.rgb(235,190,60))
        panel(tr("IZIN RAMFORGE", "RAMFORGE PERMISSION"), if (granted) tr("DIIZINKAN", "GRANTED") else tr("BELUM DIIZINKAN", "NOT GRANTED"), tr("Izin hanya diminta setelah kamu memilih tombol otorisasi.", "Permission is requested only after you choose to authorize."), if (granted) Color.rgb(55,195,130) else Color.rgb(235,190,60))
        if (running) panel(tr("JENIS AKSES", "ACCESS IDENTITY"), when (uid) { 0 -> "Root (UID 0)"; 2000 -> "ADB / Shell (UID 2000)"; else -> if (uid >= 0) "UID $uid" else tr("Tidak diketahui", "Unknown") }, tr("Akses bergantung pada cara Shizuku dijalankan.", "Access depends on how Shizuku was started."))
        if (running && !granted) action(tr("Izinkan RAMFORGE", "Authorize RAMFORGE"), tr("Minta izin diagnostik Shizuku", "Request Shizuku diagnostic permission")) { Shizuku.requestPermission(4201) }
        if (running && granted) action(tr("Jalankan diagnostik memori", "Run memory diagnostics"), tr("Baca ringkasan memori proses melalui dumpsys", "Read process memory summary through dumpsys")) { startShizukuDiagnostics() }
        action(tr("Buka aplikasi Shizuku", "Open Shizuku app"), tr("Kelola status layanan Shizuku", "Manage Shizuku service status")) {
            val launch = packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
            if (launch != null) launchSafely(launch, tr("Tidak dapat membuka Shizuku.", "Could not open Shizuku.")) else toast(tr("Shizuku belum terpasang.", "Shizuku is not installed."))
        }
        if (shizukuReport.isNotBlank()) {
            panel(tr("LAPORAN DIAGNOSTIK", "DIAGNOSTIC REPORT"), tr("Keluaran sistem (hanya-baca)", "System output (read-only)"), tr("Data dari dumpsys meminfo. Tidak ada pengaturan yang diubah.", "Data from dumpsys meminfo. No settings were changed."))
            note(shizukuReport)
        }
        panel(tr("BATASAN", "LIMITATIONS"), tr("Tidak mengubah aplikasi", "No app modifications"), tr("Fitur ini hanya membaca ringkasan memori. RAMFORGE tidak menonaktifkan, menghentikan, atau menghapus aplikasi.", "This feature only reads memory summaries. RAMFORGE does not disable, stop, or remove apps."))
    }

    private fun startShizukuDiagnostics() {
        val running = try { Shizuku.pingBinder() } catch (_: Exception) { false }
        val granted = try { running && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED } catch (_: Exception) { false }
        if (!running || !granted) {
            toast(tr("Aktifkan Shizuku dan izinkan RAMFORGE terlebih dahulu.", "Start Shizuku and authorize RAMFORGE first."))
            return
        }
        if (shizukuBindingRequested) {
            toast(tr("Diagnostik sedang berjalan.", "Diagnostics are already running."))
            return
        }
        try {
            shizukuBindingRequested = true
            Shizuku.bindUserService(shizukuServiceArgs, shizukuServiceConnection)
            toast(tr("Menghubungkan layanan diagnostik...", "Connecting diagnostic service..."))
        } catch (error: Exception) {
            shizukuBindingRequested = false
            toast(tr("Gagal menjalankan diagnostik: ", "Could not start diagnostics: ") + (error.message ?: "unknown error"))
        }
    }

    private fun renderMore() {
        currentPage = "More"
        content.removeAllViews()
        refreshNav()
        heading(tr("Lainnya", "More"), tr("Informasi perangkat dan bantuan", "Device information and help"))
        panel("DEVICE", android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL, "Android " + android.os.Build.VERSION.RELEASE + " · API " + android.os.Build.VERSION.SDK_INT)
        action(tr("Diagnostik Shizuku", "Shizuku diagnostics"), tr("Status koneksi, izin, dan laporan memori", "Connection, permission, and memory report")) { renderShizuku() }
        action(tr("Panduan penggunaan", "README & quick guide"), tr("Pelajari fitur dan cara penggunaan yang aman", "Learn the features and safe usage")) { renderGuide() }
        panel("RAMFORGE", "Android System Manager", "Version " + BuildConfig.VERSION_NAME + " · Built for lightweight device monitoring.")
        action(tr("Bahasa / Language", "Language / Bahasa"), tr("Pilih bahasa tampilan aplikasi", "Choose the app display language")) { toggleLanguage() }
    }
    private fun renderGuide() {
        currentPage = "More"
        content.removeAllViews()
        refreshNav()
        heading(tr("README · Panduan singkat", "README · Quick guide"), tr("Ringkasan fitur dan penggunaan yang aman", "Feature overview and safe usage"))
        panel("01 · " + tr("Monitor RAM", "RAM monitor"), tr("Ketersediaan langsung", "Live availability"), tr("Hijau: tersedia 40% atau lebih. Kuning: 20–39%. Merah: di bawah 20%.", "Green: 40% or more available. Yellow: 20–39%. Red: below 20%."))
        panel("02 · " + tr("Analisis aplikasi", "App analyzer"), tr("Pencarian dan filter", "Search and filter"), tr("Cari aplikasi terpasang berdasarkan nama atau paket, lalu buka Info Aplikasi Android.", "Find installed apps by name or package and open Android App Info."))
        panel("03 · " + tr("Penyimpanan", "Storage manager"), tr("Periksa cache dan data", "Review cache and data"), tr("Cache bersifat sementara. Menghapus data aplikasi dapat menghilangkan informasi pribadi.", "Cache is temporary. Clearing app data may erase personal information."))
        panel("04 · " + tr("Tinjauan aplikasi", "Smart App Review"), tr("Akses Penggunaan opsional", "Optional Usage Access"), tr("Menampilkan aplikasi pengguna yang dapat dibuka dengan penggunaan layar tercatat kurang dari 1 menit selama 7 hari. Periksa secara manual.", "Shows user-installed launchable apps with under one minute of recorded foreground use over seven days. Review manually."))
        panel("05 · Shizuku", tr("Akses lanjutan opsional", "Optional advanced access"), tr("Jalankan Shizuku secara terpisah, lalu beri izin kepada RAMFORGE jika kamu memilihnya.", "Start Shizuku separately, then authorize RAMFORGE if you choose."))
        panel(tr("Pemberitahuan keamanan", "Safety notice"), tr("Tanpa booster RAM agresif", "No aggressive RAM booster"), tr("Android mengelola penggunaan memori. Menonaktifkan paket penting dapat mengganggu fungsi perangkat.", "Android controls memory reclamation. Disabling essential packages can break device functions."))
    }

    private fun toggleLanguage() {
        language = if (language == "id") "en" else "id"
        getSharedPreferences("ramforge", MODE_PRIVATE).edit().putString("language", language).apply()
        renderMore()
        toast(if (language == "id") "Bahasa diubah ke Indonesia" else "Language changed to English")
    }

    private fun tr(indonesian: String, english: String): String = if (language == "id") indonesian else english

    private fun launchSafely(intent: Intent, message: String) {
        try {
            startActivity(intent)
        } catch (_: Exception) {
            toast(message)
        }
    }

    private fun readMemory(): ActivityManager.MemoryInfo =
        ActivityManager.MemoryInfo().also { (getSystemService(ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(it) }

    private fun percent(value: Long, total: Long): Int =
        if (total <= 0L) 0 else ((value.coerceAtLeast(0L) * 100L) / total).toInt().coerceIn(0, 100)

    private fun ramStatus(pct: Int): Triple<String, String, Int> = when {
        pct >= 40 -> Triple("VERY COMFORTABLE", "Memory availability is high.", Color.rgb(55,195,130))
        pct >= 20 -> Triple("MODERATE", "Memory is getting lower. Review active apps if the phone feels slow.", Color.rgb(235,190,60))
        else -> Triple("CRITICAL", "Available memory is low. Close only apps you recognize and no longer need.", Color.rgb(235,85,85))
    }

    private fun statusColor(pct: Int) = ramStatus(pct).third

    private fun heading(title: String, subtitle: String) {
        content.addView(TextView(this).apply { text = title; textSize = 23f; typeface = Typeface.DEFAULT_BOLD; setTextColor(white) })
        content.addView(TextView(this).apply { text = subtitle; textSize = 11f; setTextColor(Color.LTGRAY); setPadding(0, dp(3), 0, dp(16)) })
    }

    private fun glassCard() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(17), dp(17), dp(17), dp(17))
        background = rounded(glass, 22)
        elevation = dp(5).toFloat()
    }

    private fun panel(title: String, value: String, detail: String, tint: Int = accent) {
        val box = glassCard()
        box.addView(label(title, tint))
        box.addView(valueText(value))
        box.addView(detailText(detail))
        content.addView(box, bottomMargin())
    }

    private fun label(text: String, tint: Int = accent) = TextView(this).apply {
        this.text = text
        textSize = 9f
        letterSpacing = .13f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(tint)
    }

    private fun valueText(text: String) = TextView(this).apply {
        this.text = text
        textSize = 27f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(white)
        setPadding(0, dp(4), 0, dp(3))
    }

    private fun detailText(text: String) = TextView(this).apply {
        this.text = text
        textSize = 11f
        setTextColor(Color.rgb(195,204,216))
    }

    private fun action(title: String, subtitle: String, callback: () -> Unit) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(13), dp(14), dp(13))
            background = rounded(glassSoft, 17)
            isClickable = true
            isFocusable = true
            setOnClickListener { callback() }
        }
        box.addView(TextView(this).apply { text = title; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(white) })
        box.addView(TextView(this).apply { text = subtitle; textSize = 10f; setTextColor(Color.LTGRAY); setPadding(0, dp(3), 0, 0) })
        content.addView(box, bottomMargin())
    }

    private fun note(text: String) {
        content.addView(TextView(this).apply {
            this.text = text
            textSize = 10f
            setTextColor(Color.LTGRAY)
            setPadding(dp(3), dp(8), dp(3), dp(16))
        })
    }

    private inner class ScenicBackgroundView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val hill = Path()
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            paint.shader = LinearGradient(0f, 0f, 0f, height.toFloat(), Color.rgb(38, 43, 52), Color.rgb(9, 13, 19), Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            paint.shader = null
            paint.color = Color.argb(72, 165, 174, 180)
            hill.reset(); hill.moveTo(0f, height * .56f); hill.cubicTo(width * .24f, height * .48f, width * .34f, height * .62f, width * .55f, height * .54f); hill.cubicTo(width * .76f, height * .45f, width * .86f, height * .58f, width.toFloat(), height * .50f); hill.lineTo(width.toFloat(), height.toFloat()); hill.lineTo(0f, height.toFloat()); hill.close()
            canvas.drawPath(hill, paint)
            paint.color = Color.argb(105, 3, 7, 10)
            hill.reset(); hill.moveTo(0f, height * .68f); hill.cubicTo(width * .22f, height * .57f, width * .40f, height * .72f, width * .60f, height * .64f); hill.cubicTo(width * .80f, height * .57f, width * .91f, height * .70f, width.toFloat(), height * .61f); hill.lineTo(width.toFloat(), height.toFloat()); hill.lineTo(0f, height.toFloat()); hill.close(); canvas.drawPath(hill, paint)
            paint.color = Color.argb(150, 2, 5, 7)
            val base = height * .78f
            for (i in 0..12) {
                val x = width * i / 12f
                val h = height * (.08f + ((i * 37) % 9) / 100f)
                canvas.drawRect(x - width * .008f, base - h * .35f, x + width * .008f, height.toFloat(), paint)
                val crown = Path().apply { moveTo(x, base - h); lineTo(x - h * .34f, base - h * .32f); lineTo(x - h * .17f, base - h * .36f); lineTo(x - h * .42f, base - h * .05f); lineTo(x + h * .42f, base - h * .05f); lineTo(x + h * .17f, base - h * .36f); lineTo(x + h * .34f, base - h * .32f); close() }
                canvas.drawPath(crown, paint)
            }
            paint.color = Color.argb(35, 230, 238, 245)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        }
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), Color.argb(55, 190, 220, 235))
    }

    private fun bottomMargin(extra: Int = 10) = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(extra) }
    private fun formatBytes(bytes: Long) = String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
