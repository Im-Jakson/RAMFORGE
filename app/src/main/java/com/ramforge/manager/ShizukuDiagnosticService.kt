package com.ramforge.manager

import android.os.Process
import java.io.File
import java.io.RandomAccessFile
import java.util.Locale
import java.util.concurrent.TimeUnit

class ShizukuDiagnosticService : IRamforgeService.Stub() {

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
                    val sectionStart = lines.indexOfFirst {
                        it.contains("Total PSS by process", ignoreCase = true)
                    }
                    val rowPattern = Regex(
                        "^\\s*([0-9][0-9,]*(?:\\.[0-9]+)?)\\s*(KB|K|MB)\\s*:\\s*(.+)$",
                        RegexOption.IGNORE_CASE
                    )

                    val processRows = if (sectionStart >= 0) {
                        lines.drop(sectionStart + 1)
                            .takeWhile { !it.contains("Total PSS by ", ignoreCase = true) }
                            .mapNotNull { line ->
                                val match = rowPattern.find(line) ?: return@mapNotNull null
                                val amount = match.groupValues[1].replace(",", "").toDoubleOrNull()
                                    ?: return@mapNotNull null
                                val unit = match.groupValues[2].uppercase(Locale.ROOT)
                                val kb = (amount * if (unit == "MB") 1024.0 else 1.0).toLong()
                                val name = match.groupValues[3].trim()
                                if (name.isBlank()) null else Pair(kb, name)
                            }
                            .sortedByDescending { it.first }
                            .take(10)
                    } else {
                        emptyList()
                    }

                    if (processRows.isNotEmpty()) {
                        "TOP PROCESS MEMORY · PSS ESTIMATE\n" +
                            processRows.joinToString("\n") { (kb, name) ->
                                String.format(Locale.US, "%.1f MB · %s", kb / 1024.0, name)
                            } +
                            "\n\nPSS is an Android process-memory estimate, not a guaranteed reclaimable RAM amount."
                    } else {
                        val reason = if (sectionStart < 0) {
                            "The process PSS section was not found."
                        } else {
                            "The PSS section was found, but its row format was not recognized."
                        }
                        "DUMPSYS MEMINFO · FORMAT FALLBACK\n" +
                            reason +
                            "\nNo process ranking is shown to avoid guessing. Raw read-only excerpt:\n\n" +
                            output.take(3000)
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
