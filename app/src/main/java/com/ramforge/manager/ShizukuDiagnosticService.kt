package com.ramforge.manager

import android.os.Process
import androidx.annotation.Keep
import java.util.concurrent.TimeUnit

class ShizukuDiagnosticService : IRamforgeService.Stub() {

    @Keep
    constructor()

    override fun getMemoryReport(): String {
        return try {
            val process = ProcessBuilder("sh", "-c", "dumpsys meminfo | head -n 50")
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            process.waitFor(8, TimeUnit.SECONDS)
            process.destroy()
            if (output.isBlank()) {
                "Tidak ada keluaran dari dumpsys meminfo."
            } else {
                "Identitas layanan: UID shell/ADB bila Shizuku berjalan melalui Wireless Debugging.\n\n" +
                    output.take(6000)
            }
        } catch (error: Exception) {
            "Diagnostik gagal: ${error.javaClass.simpleName}: ${error.message ?: "unknown error"}"
        }
    }

    override fun destroy() {
        Process.killProcess(Process.myPid())
    }
}
