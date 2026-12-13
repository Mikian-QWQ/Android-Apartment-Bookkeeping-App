package com.aptledger.app.export

import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class XlsxExporter {

    fun exportToBytes(snapshot: ExportSnapshot): ByteArray {
        val out = ByteArrayOutputStream()
        write(snapshot, out)
        return out.toByteArray()
    }

    fun write(snapshot: ExportSnapshot, outputStream: OutputStream) {
        val sections = ExportSectionBuilder.buildSections(snapshot)
        ZipOutputStream(outputStream).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", buildContentTypesXml(sections.size))
            writeZipEntry(zip, "_rels/.rels", buildRootRelsXml())
            writeZipEntry(zip, "xl/workbook.xml", buildWorkbookXml(sections))
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(sections.size))
            writeZipEntry(zip, "xl/styles.xml", buildStylesXml())
            sections.forEachIndexed { index, section ->
                val sheetNumber = index + 1
                writeZipEntry(
                    zip,
                    "xl/worksheets/sheet$sheetNumber.xml",
                    buildWorksheetXml(section)
                )
            }
        }
        outputStream.flush()
    }

    private fun writeZipEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildContentTypesXml(sheetCount: Int): String = buildString {
        append(XML_DECLARATION)
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        append("</Types>")
    }

    private fun buildRootRelsXml(): String = buildString {
        append(XML_DECLARATION)
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        append("""<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""")
        append("</Relationships>")
    }

    private fun buildWorkbookXml(sections: List<ExportSection>): String = buildString {
        append(XML_DECLARATION)
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("<sheets>")
        sections.forEachIndexed { index, section ->
            val sheetId = index + 1
            val safeName = escapeXmlAttr(sanitizeSheetName(section.title))
            append("""<sheet name="$safeName" sheetId="$sheetId" r:id="rId$sheetId"/>""")
        }
        append("</sheets>")
        append("</workbook>")
    }

    private fun buildWorkbookRelsXml(sheetCount: Int): String = buildString {
        append(XML_DECLARATION)
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        val stylesRelId = sheetCount + 1
        append("""<Relationship Id="rId$stylesRelId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("</Relationships>")
    }

    private fun buildStylesXml(): String = buildString {
        append(XML_DECLARATION)
        append("""<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        append("""<fonts count="2">""")
        append("""<font><sz val="11"/><name val="Calibri"/></font>""")
        append("""<font><b/><sz val="11"/><name val="Calibri"/></font>""")
        append("</fonts>")
        append("""<fills count="2">""")
        append("""<fill><patternFill patternType="none"/></fill>""")
        append("""<fill><patternFill patternType="gray125"/></fill>""")
        append("</fills>")
        append("""<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>""")
        append("""<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>""")
        append("""<cellXfs count="2">""")
        append("""<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>""")
        append("""<xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>""")
        append("</cellXfs>")
        append("""<cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>""")
        append("</styleSheet>")
    }

    private fun buildWorksheetXml(section: ExportSection): String = buildString {
        append(XML_DECLARATION)
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        append("<sheetData>")

        // Row 1: Header row (style s="1" bold)
        append("""<row r="1">""")
        section.headers.forEachIndexed { colIndex, header ->
            val ref = "${columnLetters(colIndex)}1"
            appendInlineStrCell(this, ref, header, styleIndex = 1)
        }
        append("</row>")

        // Data rows
        section.rows.forEachIndexed { rowIdx, row ->
            val excelRowNum = rowIdx + 2
            append("""<row r="$excelRowNum">""")
            row.forEachIndexed { colIndex, cell ->
                val ref = "${columnLetters(colIndex)}$excelRowNum"
                when (cell) {
                    is ExportCell.Text -> appendInlineStrCell(this, ref, cell.value, styleIndex = 0)
                    is ExportCell.SpreadsheetText -> appendInlineStrCell(this, ref, cell.value, styleIndex = 0)
                    is ExportCell.Number -> appendNumericCell(this, ref, cell.value)
                }
            }
            append("</row>")
        }

        append("</sheetData>")
        append("</worksheet>")
    }

    private fun appendInlineStrCell(
        sb: StringBuilder,
        ref: String,
        rawText: String,
        styleIndex: Int
    ) {
        val clean = stripInvalidXmlChars(rawText)
        val escaped = escapeXmlText(clean)
        val styleAttr = if (styleIndex > 0) """ s="$styleIndex"""" else ""
        sb.append("""<c r="$ref" t="inlineStr"$styleAttr><is><t xml:space="preserve">$escaped</t></is></c>""")
    }

    private fun appendNumericCell(
        sb: StringBuilder,
        ref: String,
        rawNumber: String
    ) {
        val trimmed = rawNumber.trim()
        require(PLAIN_NUMBER_REGEX.matches(trimmed)) {
            "Invalid numeric XLSX cell: $rawNumber"
        }
        sb.append("""<c r="$ref" t="n"><v>$trimmed</v></c>""")
    }

    private fun sanitizeSheetName(name: String): String {
        val cleaned = name.replace(INVALID_SHEET_CHARS_REGEX, "_").trim()
        return cleaned.take(31).ifEmpty { "Sheet" }
    }

    private fun columnLetters(zeroBasedIndex: Int): String {
        var idx = zeroBasedIndex
        val sb = StringBuilder()
        while (idx >= 0) {
            val rem = idx % 26
            sb.append(('A'.code + rem).toChar())
            idx = (idx / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun stripInvalidXmlChars(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (Character.isHighSurrogate(ch)) {
                if (i + 1 < input.length && Character.isLowSurrogate(input[i + 1])) {
                    sb.append(ch)
                    sb.append(input[i + 1])
                    i += 2
                    continue
                }
                i++
                continue
            }
            if (Character.isLowSurrogate(ch)) {
                i++
                continue
            }
            val code = ch.code
            val validXml10 = code == 0x09 ||
                code == 0x0A ||
                code == 0x0D ||
                (code in 0x20..0xD7FF) ||
                (code in 0xE000..0xFFFD)
            if (validXml10) {
                sb.append(ch)
            }
            i++
        }
        return sb.toString()
    }

    private fun escapeXmlText(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun escapeXmlAttr(input: String): String = escapeXmlText(stripInvalidXmlChars(input))

    companion object {
        private const val XML_DECLARATION = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>"""
        private val INVALID_SHEET_CHARS_REGEX = Regex("[\\\\/?*\\[\\]:]")
        private val PLAIN_NUMBER_REGEX = Regex("^-?\\d+(\\.\\d+)?$")
    }
}
