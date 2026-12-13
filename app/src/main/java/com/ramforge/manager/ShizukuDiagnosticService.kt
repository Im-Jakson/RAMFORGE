package com.ramforge.manager

import android.os.Process
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit

class ShizukuDiagnosticService() : IRamforgeService.Stub() {

    override fun getMemoryReport(): String {
        val outputFile = try {
            File.createTempFile("ramforge-meminfo", ".txt")
        } catch (error: Exception) {
            return "Tidak dapat menyiapkan berkas sementara: ${error.message ?: "unknown error"}"
        }
        return try {
            val process = ProcessBuilder("dumpsys", "meminfo")
                .redirectErrorStream(true)
                .redirectOutput(outputFile)
                .start()
            val completed = process.waitFor(8, TimeUnit.SECONDS)
            if (!completed) {
                process.destroyForcibly()
                "Diagnostik melewati batas waktu 8 detik. Coba lagi saat perangkat lebih ringan."
            } else {
                val output = RandomAccessFile(outputFile, "r").use { file ->
                    val length = minOf(file.length(), 64L * 1024L).toInt()
                    file.seek((file.length() - length).coerceAtLeast(0L))
                    val bytes = ByteArray(length)
                    file.readFully(bytes)
                    String(bytes, Charsets.UTF_8)
                }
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
                                Pair(kb, match.groupValues[2].trim())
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
            }
        } catch (error: Exception) {
            "Diagnostik gagal: ${error.javaClass.simpleName}: ${error.message ?: "unknown error"}"
        } finally {
            outputFile.delete()
        }
    }

    override fun destroy() {
        Process.killProcess(Process.myPid())
    }
}
