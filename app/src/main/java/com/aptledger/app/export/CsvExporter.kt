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
                                is ExportCell.SpreadsheetText -> formatSpreadsheetTextCell(cell.value)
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

    fun formatSpreadsheetTextCell(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        // Only wrap strictly validated long ID-number tokens (digits + optional trailing X)
        // as an RFC-4180 quoted Excel/WPS string literal (="...") so spreadsheet software
        // never converts 18-digit numeric IDs to scientific notation or truncates the last 3 digits.
        // Any other string falls back to formula-injection neutralization.
        return if (SAFE_LONG_ID_REGEX.matches(trimmed)) {
            quoteRfc4180IfNeeded("=\"$trimmed\"")
        } else {
            sanitizeTextCell(raw)
        }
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
        private val SAFE_LONG_ID_REGEX = Regex("^[0-9]{12,}[0-9Xx]?$")
    }
}
