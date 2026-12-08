package com.aptledger.app.export

import java.io.OutputStream

class CsvExporter {

    fun exportToString(snapshot: ExportSnapshot): String {
        val sections = ExportSectionBuilder.buildSections(snapshot)
        return buildString {
            append(UTF8_BOM)
            sections.forEachIndexed { index, section ->
                if (index > 0) {
                    append("\r\n")
                }
                append(sanitizeTextCell("【${section.title}】"))
                append("\r\n")
                append(section.headers.joinToString(",") { sanitizeTextCell(it) })
                append("\r\n")
                for (row in section.rows) {
                    append(
                        row.joinToString(",") { cell ->
                            when (cell) {
                                is ExportCell.Text -> sanitizeTextCell(cell.value)
                                is ExportCell.Number -> formatNumericCell(cell.value)
                            }
                        }
                    )
                    append("\r\n")
                }
            }
        }
    }

    fun exportToBytes(snapshot: ExportSnapshot): ByteArray =
        exportToString(snapshot).toByteArray(Charsets.UTF_8)

    fun write(snapshot: ExportSnapshot, outputStream: OutputStream) {
        val bytes = exportToBytes(snapshot)
        outputStream.write(bytes)
        outputStream.flush()
    }

    fun sanitizeTextCell(raw: String): String {
        if (raw.isEmpty()) return ""
        val trimmed = raw.trimStart()
        val startsWithFormulaTrigger = raw[0] in FORMULA_TRIGGER_CHARS ||
            (trimmed.isNotEmpty() && trimmed[0] in FORMULA_TRIGGER_CHARS)
        val neutralized = if (startsWithFormulaTrigger) "'$raw" else raw
        return quoteRfc4180IfNeeded(neutralized)
    }

    fun formatNumericCell(rawNumber: String): String {
        val trimmed = rawNumber.trim()
        require(PLAIN_NUMBER_REGEX.matches(trimmed)) {
            "Invalid numeric export cell: $rawNumber"
        }
        return trimmed
    }

    private fun quoteRfc4180IfNeeded(value: String): String {
        val needsQuoting = value.any { ch ->
            ch == ',' || ch == '"' || ch == '\n' || ch == '\r'
        }
        if (!needsQuoting) return value
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    companion object {
        const val UTF8_BOM: Char = '\uFEFF'
        private val FORMULA_TRIGGER_CHARS = charArrayOf('=', '+', '-', '@', '\t', '\r')
        private val PLAIN_NUMBER_REGEX = Regex("^-?\\d+(\\.\\d+)?$")
    }
}
