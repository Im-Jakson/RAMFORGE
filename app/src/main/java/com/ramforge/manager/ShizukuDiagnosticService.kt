package com.ramforge.manager

import android.os.Process
import java.util.concurrent.TimeUnit

class ShizukuDiagnosticService() : IRamforgeService.Stub() {

    override fun getMemoryReport(): String {
        return try {
            val process = ProcessBuilder("sh", "-c", "dumpsys meminfo")
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.use { stream ->
                val buffer = ByteArray(64 * 1024)
                val count = stream.read(buffer)
                if (count > 0) String(buffer, 0, count, Charsets.UTF_8) else ""
            }
            val completed = process.waitFor(8, TimeUnit.SECONDS)
            if (!completed) process.destroyForcibly() else process.destroy()
            if (output.isBlank()) {
                "Tidak ada keluaran dari dumpsys meminfo."
            } else {
                val lines = output.lines()
                val sectionStart = lines.indexOfFirst { it.contains("Total PSS by process", ignoreCase = true) }
                val processRows = if (sectionStart >= 0) {
                    lines.drop(sectionStart + 1)
                        .takeWhile { it.isNotBlank() && !it.contains("Total PSS by OOM", ignoreCase = true) }
                        .mapNotNull { line ->
                            val match = Regex("^\\s*([0-9,]+)K:\\s*(.+)$").find(line) ?: return@mapNotNull null
                            val kb = match.groupValues[1].replace(",", "").toLongOrNull() ?: return@mapNotNull null
                            val name = match.groupValues[2].trim()
                            Pair(kb, name)
                        }
                        .sortedByDescending { it.first }
                        .take(10)
                } else emptyList()
                if (processRows.isNotEmpty()) {
                    "TOP PROCESS MEMORY · PSS ESTIMATE\n" +
                        processRows.joinToString("\n") { (kb, name) ->
                            String.format(java.util.Locale.US, "%.1f MB · %s", kb / 1024.0, name)
                        } +
                        "\n\nPSS is an Android process-memory estimate, not a guaranteed reclaimable RAM amount."
                } else {
                    "DUMPSYS MEMINFO · READ-ONLY SUMMARY\n\n" + output.take(6000)
                }
            }
        } catch (error: Exception) {
            "Diagnostik gagal: ${error.javaClass.simpleName}: ${error.message ?: "unknown error"}"
        }
    }

    override fun destroy() {
        Process.killProcess(Process.myPid())
    }
}
