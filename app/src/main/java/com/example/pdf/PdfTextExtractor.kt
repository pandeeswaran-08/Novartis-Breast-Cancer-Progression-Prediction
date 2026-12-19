package com.example.pdf

import java.io.ByteArrayOutputStream
import java.util.zip.InflaterInputStream

sealed class PdfTextExtractionResult {
    data class Success(val text: String, val estimatedPages: Int) : PdfTextExtractionResult()
    data class ScannedPdfDetected(val reason: String) : PdfTextExtractionResult()
    data class Error(val message: String) : PdfTextExtractionResult()
}

/**
 * Lightweight pure-Kotlin PDF text extractor for standard text-based PDFs.
 * Supports uncompressed and FlateDecode content streams with `Tj` / `TJ` operators.
 * Explicitly flags scanned/image-only PDFs as requiring OCR instead of faking text.
 */
object PdfTextExtractor {

    fun extractText(pdfBytes: ByteArray): PdfTextExtractionResult {
        if (pdfBytes.size < 8) {
            return PdfTextExtractionResult.Error("The PDF file is empty or corrupted.")
        }
        val header = String(pdfBytes.copyOfRange(0, minOf(16, pdfBytes.size)), Charsets.ISO_8859_1)
        if (!header.contains("%PDF-")) {
            return PdfTextExtractionResult.Error("Selected file does not have a valid PDF header.")
        }

        val latinText = String(pdfBytes, Charsets.ISO_8859_1)
        if (latinText.contains("/Encrypt")) {
            return PdfTextExtractionResult.Error("This PDF is password-protected and cannot be read without unlocking it first.")
        }

        val pageCount = Regex("/Type\\s*/Page\\b").findAll(latinText).count().coerceAtLeast(1)
        val extractedParagraphs = mutableListOf<String>()

        var searchPos = 0
        while (searchPos < pdfBytes.size) {
            val streamStartIdx = indexOfBytes(pdfBytes, "stream".toByteArray(Charsets.ISO_8859_1), searchPos)
            if (streamStartIdx == -1) break
            val dataStart = when {
                streamStartIdx + 7 < pdfBytes.size && pdfBytes[streamStartIdx + 6] == '\r'.code.toByte() && pdfBytes[streamStartIdx + 7] == '\n'.code.toByte() -> streamStartIdx + 8
                streamStartIdx + 6 < pdfBytes.size && (pdfBytes[streamStartIdx + 6] == '\n'.code.toByte() || pdfBytes[streamStartIdx + 6] == '\r'.code.toByte()) -> streamStartIdx + 7
                else -> {
                    searchPos = streamStartIdx + 6
                    continue
                }
            }
            val endStreamIdx = indexOfBytes(pdfBytes, "endstream".toByteArray(Charsets.ISO_8859_1), dataStart)
            if (endStreamIdx == -1) break

            val rawSlice = pdfBytes.copyOfRange(dataStart, endStreamIdx)
            val dictHeaderStart = (streamStartIdx - 256).coerceAtLeast(0)
            val dictHeader = String(pdfBytes.copyOfRange(dictHeaderStart, streamStartIdx), Charsets.ISO_8859_1)
            val streamText = if (dictHeader.contains("FlateDecode")) {
                inflateSafely(rawSlice)
            } else {
                String(rawSlice, Charsets.ISO_8859_1)
            }

            if (streamText != null && streamText.contains("BT") && streamText.contains("ET")) {
                val parsed = parseTextObjects(streamText)
                if (parsed.isNotBlank()) {
                    extractedParagraphs.add(parsed)
                }
            }

            searchPos = endStreamIdx + 9
            // Cap extraction memory for very large PDFs
            if (extractedParagraphs.sumOf { it.length } > 120_000) break
        }

        val combined = extractedParagraphs.joinToString("\n\n").trim()
        return if (combined.length >= 12) {
            PdfTextExtractionResult.Success(
                text = combined,
                estimatedPages = pageCount,
            )
        } else {
            PdfTextExtractionResult.ScannedPdfDetected(
                reason = "No selectable text was found in this PDF. It appears to be a scanned or image-based document — OCR is required to extract text.",
            )
        }
    }

    private fun inflateSafely(data: ByteArray): String? {
        return runCatching {
            val trimmedEnd = trimTrailingNewlines(data)
            InflaterInputStream(trimmedEnd.inputStream()).use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(4096)
                var total = 0
                while (total < 2_000_000) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    out.write(buf, 0, read)
                    total += read
                }
                out.toString(Charsets.ISO_8859_1.name())
            }
        }.getOrNull()
    }

    private fun trimTrailingNewlines(data: ByteArray): ByteArray {
        var end = data.size
        while (end > 0 && (data[end - 1] == '\n'.code.toByte() || data[end - 1] == '\r'.code.toByte())) {
            end--
        }
        return if (end == data.size) data else data.copyOfRange(0, end)
    }

    private fun parseTextObjects(content: String): String {
        val sb = StringBuilder()
        val tjRegex = Regex("\\(([^()\\\\]*(?:\\\\.[^()\\\\]*)*)\\)\\s*Tj")
        val tjArrayRegex = Regex("\\[(.*?)]\\s*TJ", RegexOption.DOT_MATCHES_ALL)
        val innerStrRegex = Regex("\\(([^()\\\\]*(?:\\\\.[^()\\\\]*)*)\\)")

        val tokens = content.split("ET")
        for (block in tokens) {
            val btIdx = block.indexOf("BT")
            if (btIdx == -1) continue
            val section = block.substring(btIdx)
            val blockLines = mutableListOf<String>()

            tjRegex.findAll(section).forEach { match ->
                val cleaned = unescapePdfLiteral(match.groupValues[1]).trim()
                if (cleaned.isNotEmpty()) blockLines.add(cleaned)
            }
            tjArrayRegex.findAll(section).forEach { match ->
                val line = buildString {
                    innerStrRegex.findAll(match.groupValues[1]).forEach { strMatch ->
                        append(unescapePdfLiteral(strMatch.groupValues[1]))
                    }
                }.trim()
                if (line.isNotEmpty()) blockLines.add(line)
            }
            if (blockLines.isNotEmpty()) {
                sb.append(blockLines.joinToString(" ")).append("\n")
            }
        }
        return sb.toString().replace(Regex("[ ]{2,}"), " ").trim()
    }

    private fun unescapePdfLiteral(raw: String): String {
        return raw
            .replace("\\n", "\n")
            .replace("\\r", " ")
            .replace("\\t", " ")
            .replace("\\(", "(")
            .replace("\\)", ")")
            .replace("\\\\", "\\")
            .filter { it.code in 32..126 || it == '\n' }
    }

    private fun indexOfBytes(haystack: ByteArray, needle: ByteArray, start: Int): Int {
        if (needle.isEmpty() || start >= haystack.size) return -1
        val limit = haystack.size - needle.size
        outer@ for (i in start..limit) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }
}
