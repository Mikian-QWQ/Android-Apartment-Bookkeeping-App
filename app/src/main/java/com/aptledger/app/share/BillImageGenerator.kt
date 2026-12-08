package com.aptledger.app.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import com.aptledger.app.domain.model.AppResult
import com.aptledger.app.domain.model.BillDetailItem
import com.aptledger.app.domain.model.FixedMiscBreakdown
import com.aptledger.app.domain.util.ClockProvider
import com.aptledger.app.domain.util.DateUtils
import com.aptledger.app.domain.util.MoneyUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream

class BillImageGenerator(
    private val context: Context,
    private val clockProvider: ClockProvider
) {
    private val json = Json {
        ignoreUnknownKeys = true
    }

    private data class ChargeLine(
        val label: String,
        val detail: String?,
        val amountText: String
    )

    fun renderBillBitmap(item: BillDetailItem): Bitmap {
        val bill = item.bill
        val unpaidCents = (bill.totalAmountCents - bill.paidAmountCents).coerceAtLeast(0L)
        val breakdown = parseBreakdown(bill.fixedMiscBreakdownJson)

        val chargeLines = buildChargeLines(item, breakdown)

        val paddingH = 60f
        val contentWidth = (IMAGE_WIDTH - paddingH * 2).toInt()

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 48f
            typeface = Typeface.DEFAULT_BOLD
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E0E7FF")
            textSize = 30f
            typeface = Typeface.DEFAULT
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 30f
            typeface = Typeface.DEFAULT
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 32f
            typeface = Typeface.DEFAULT_BOLD
        }
        val itemLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 34f
            typeface = Typeface.DEFAULT
        }
        val itemSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 26f
            typeface = Typeface.DEFAULT
        }
        val itemAmountPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 34f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.RIGHT
        }
        val summaryLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 34f
            typeface = Typeface.DEFAULT
        }
        val highlightAmountPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (unpaidCents > 0L) Color.parseColor("#DC2626") else Color.parseColor("#16A34A")
            textSize = 48f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.RIGHT
        }
        val notesPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 28f
            typeface = Typeface.DEFAULT
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 24f
            typeface = Typeface.DEFAULT
        }

        // Pre-measure detail StaticLayouts and notes StaticLayout
        val detailLayouts = chargeLines.map { line ->
            line.detail?.let { detailText ->
                StaticLayout.Builder.obtain(detailText, 0, detailText.length, itemSubPaint, contentWidth - 40)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(4f, 1f)
                    .setMaxLines(3)
                    .setEllipsize(TextUtils.TruncateAt.END)
                    .build()
            }
        }

        val cappedNotes = capNotes(bill.notes)
        val notesLayout = if (cappedNotes.isNotEmpty()) {
            val noteText = "备注：$cappedNotes"
            StaticLayout.Builder.obtain(noteText, 0, noteText.length, notesPaint, contentWidth - 48)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(6f, 1f)
                .setMaxLines(MAX_NOTES_LINES)
                .setEllipsize(TextUtils.TruncateAt.END)
                .build()
        } else {
            null
        }

        // Compute deterministic total height
        val headerHeight = 220f
        val infoCardHeight = 250f
        var chargesHeight = 100f
        chargeLines.forEachIndexed { idx, _ ->
            chargesHeight += 64f
            val dl = detailLayouts[idx]
            if (dl != null) {
                chargesHeight += dl.height + 12f
            }
            chargesHeight += 24f
        }
        val summaryCardHeight = 260f
        val notesBlockHeight = if (notesLayout != null) notesLayout.height + 64f else 0f
        val footerHeight = 110f

        val computedHeight = (
            headerHeight +
                36f +
                infoCardHeight +
                32f +
                chargesHeight +
                32f +
                summaryCardHeight +
                (if (notesLayout != null) 32f + notesBlockHeight else 0f) +
                footerHeight
            ).toInt().coerceIn(800, MAX_IMAGE_HEIGHT)

        val bitmap = Bitmap.createBitmap(IMAGE_WIDTH, computedHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Background
        canvas.drawColor(Color.parseColor("#F1F5F9"))

        // Header banner
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D4ED8")
        }
        canvas.drawRect(0f, 0f, IMAGE_WIDTH.toFloat(), headerHeight, headerPaint)
        canvas.drawText("公寓租金账单", paddingH, 98f, titlePaint)
        val roomSubtitle = "${item.buildingName} ${item.roomNumber} · ${bill.billingMonth}".trim()
        canvas.drawText(roomSubtitle, paddingH, 160f, subtitlePaint)

        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 2f
        }

        var cursorY = headerHeight + 36f

        // Info card
        val infoRect = RectF(paddingH, cursorY, IMAGE_WIDTH - paddingH, cursorY + infoCardHeight)
        canvas.drawRoundRect(infoRect, 24f, 24f, cardBgPaint)
        canvas.drawRoundRect(infoRect, 24f, 24f, borderPaint)

        val col2X = IMAGE_WIDTH / 2f + 20f
        canvas.drawText("租客姓名", paddingH + 32f, cursorY + 56f, labelPaint)
        canvas.drawText(item.tenantName.ifBlank { "-" }, paddingH + 32f, cursorY + 102f, valuePaint)

        canvas.drawText("账单月份", col2X, cursorY + 56f, labelPaint)
        canvas.drawText(bill.billingMonth, col2X, cursorY + 102f, valuePaint)

        canvas.drawText("交租截止日", paddingH + 32f, cursorY + 168f, labelPaint)
        canvas.drawText(bill.dueDate, paddingH + 32f, cursorY + 214f, valuePaint)

        canvas.drawText("账单状态", col2X, cursorY + 168f, labelPaint)
        canvas.drawText(bill.status.displayName, col2X, cursorY + 214f, valuePaint)

        cursorY += infoCardHeight + 32f

        // Charges card
        val chargesRect = RectF(paddingH, cursorY, IMAGE_WIDTH - paddingH, cursorY + chargesHeight)
        canvas.drawRoundRect(chargesRect, 24f, 24f, cardBgPaint)
        canvas.drawRoundRect(chargesRect, 24f, 24f, borderPaint)

        var innerY = cursorY + 56f
        canvas.drawText("费用明细", paddingH + 32f, innerY, valuePaint)
        innerY += 26f
        canvas.drawLine(paddingH + 32f, innerY, IMAGE_WIDTH - paddingH - 32f, innerY, dividerPaint)
        innerY += 44f

        chargeLines.forEachIndexed { idx, line ->
            canvas.drawText(line.label, paddingH + 32f, innerY, itemLabelPaint)
            canvas.drawText(line.amountText, IMAGE_WIDTH - paddingH - 32f, innerY, itemAmountPaint)
            val dl = detailLayouts[idx]
            if (dl != null) {
                innerY += 14f
                canvas.save()
                canvas.translate(paddingH + 32f, innerY)
                dl.draw(canvas)
                canvas.restore()
                innerY += dl.height + 34f
            } else {
                innerY += 56f
            }
            if (idx < chargeLines.lastIndex) {
                canvas.drawLine(
                    paddingH + 32f,
                    innerY - 18f,
                    IMAGE_WIDTH - paddingH - 32f,
                    innerY - 18f,
                    dividerPaint
                )
            }
        }

        cursorY += chargesHeight + 32f

        // Summary card
        val summaryRect = RectF(paddingH, cursorY, IMAGE_WIDTH - paddingH, cursorY + summaryCardHeight)
        canvas.drawRoundRect(summaryRect, 24f, 24f, cardBgPaint)
        canvas.drawRoundRect(summaryRect, 24f, 24f, borderPaint)

        var sumY = cursorY + 58f
        canvas.drawText("合计应收", paddingH + 32f, sumY, summaryLabelPaint)
        canvas.drawText(MoneyUtils.formatYuan(bill.totalAmountCents), IMAGE_WIDTH - paddingH - 32f, sumY, itemAmountPaint)

        sumY += 54f
        canvas.drawText("已收金额", paddingH + 32f, sumY, summaryLabelPaint)
        canvas.drawText(MoneyUtils.formatYuan(bill.paidAmountCents), IMAGE_WIDTH - paddingH - 32f, sumY, itemAmountPaint)

        sumY += 32f
        canvas.drawLine(paddingH + 32f, sumY, IMAGE_WIDTH - paddingH - 32f, sumY, dividerPaint)

        sumY += 68f
        canvas.drawText("待付金额", paddingH + 32f, sumY, valuePaint)
        canvas.drawText(MoneyUtils.formatYuan(unpaidCents), IMAGE_WIDTH - paddingH - 32f, sumY, highlightAmountPaint)

        cursorY += summaryCardHeight

        // Notes card
        if (notesLayout != null) {
            cursorY += 32f
            val notesRect = RectF(paddingH, cursorY, IMAGE_WIDTH - paddingH, cursorY + notesBlockHeight)
            canvas.drawRoundRect(notesRect, 24f, 24f, cardBgPaint)
            canvas.drawRoundRect(notesRect, 24f, 24f, borderPaint)
            canvas.save()
            canvas.translate(paddingH + 24f, cursorY + 32f)
            notesLayout.draw(canvas)
            canvas.restore()
            cursorY += notesBlockHeight
        }

        // Footer timestamp
        val generatedAt = DateUtils.formatDateTimeDisplay(
            clockProvider.nowMillis(),
            clockProvider.zoneId()
        )
        canvas.drawText("公寓记账 · 生成时间 $generatedAt", paddingH, cursorY + 64f, footerPaint)

        return bitmap
    }

    suspend fun saveBillImage(item: BillDetailItem): AppResult<File> =
        withContext(Dispatchers.IO) {
            var bitmap: Bitmap? = null
            try {
                val shareDir = File(context.cacheDir, SHARED_BILLS_DIR_NAME).apply {
                    if (!exists()) mkdirs()
                }
                cleanupExpiredImages(shareDir)

                bitmap = renderBillBitmap(item)
                val file = File(
                    shareDir,
                    "bill_${item.bill.id}_${clockProvider.nowMillis()}.png"
                )
                FileOutputStream(file).use { fos ->
                    val ok = bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                    if (!ok) {
                        return@withContext AppResult.Error("生成账单图片失败")
                    }
                    fos.flush()
                }
                AppResult.Success(file)
            } catch (e: Exception) {
                AppResult.Error("保存账单图片失败：${e.message ?: "IO异常"}")
            } finally {
                bitmap?.recycle()
            }
        }

    private fun cleanupExpiredImages(shareDir: File) {
        val nowSystemMillis = System.currentTimeMillis()
        shareDir.listFiles()?.forEach { file ->
            if (file.isFile && nowSystemMillis - file.lastModified() > CLEANUP_MAX_AGE_MILLIS) {
                file.delete()
            }
        }
    }

    private fun buildChargeLines(
        item: BillDetailItem,
        breakdown: FixedMiscBreakdown?
    ): List<ChargeLine> {
        val bill = item.bill
        val mr = item.meterReading
        val lines = mutableListOf<ChargeLine>()

        lines += ChargeLine(
            label = "房租",
            detail = null,
            amountText = MoneyUtils.formatYuan(bill.rentCents)
        )

        val waterDetail = mr?.let {
            val resetText = if (it.isWaterMeterReset) "，换表重置" else ""
            "读数 ${MoneyUtils.formatReading(it.prevWaterHundredths)} → " +
                "${MoneyUtils.formatReading(it.currWaterHundredths)} | " +
                "用量 ${MoneyUtils.formatReading(it.waterUsageHundredths)}吨 × " +
                "${MoneyUtils.formatYuan(it.waterUnitPriceCents)}/吨$resetText"
        }
        lines += ChargeLine(
            label = "水费",
            detail = waterDetail,
            amountText = MoneyUtils.formatYuan(bill.waterCents)
        )

        val elecDetail = mr?.let {
            val resetText = if (it.isElectricityMeterReset) "，换表重置" else ""
            "读数 ${MoneyUtils.formatReading(it.prevElectricityHundredths)} → " +
                "${MoneyUtils.formatReading(it.currElectricityHundredths)} | " +
                "用量 ${MoneyUtils.formatReading(it.electricityUsageHundredths)}度 × " +
                "${MoneyUtils.formatYuan(it.electricityUnitPriceCents)}/度$resetText"
        }
        lines += ChargeLine(
            label = "电费",
            detail = elecDetail,
            amountText = MoneyUtils.formatYuan(bill.electricityCents)
        )

        val miscDetail = if (breakdown != null && breakdown.totalCents > 0L) {
            buildList {
                if (breakdown.internet > 0L) add("网费 ${MoneyUtils.formatYuan(breakdown.internet)}")
                if (breakdown.trash > 0L) add("垃圾费 ${MoneyUtils.formatYuan(breakdown.trash)}")
                if (breakdown.property > 0L) add("物业费 ${MoneyUtils.formatYuan(breakdown.property)}")
                if (breakdown.shared > 0L) add("公摊 ${MoneyUtils.formatYuan(breakdown.shared)}")
                if (breakdown.other > 0L) add("其他 ${MoneyUtils.formatYuan(breakdown.other)}")
            }.joinToString(" · ").ifEmpty { null }
        } else {
            null
        }
        lines += ChargeLine(
            label = "固定杂费",
            detail = miscDetail,
            amountText = MoneyUtils.formatYuan(bill.fixedMiscCents)
        )

        if (bill.otherAdjustmentCents != 0L) {
            lines += ChargeLine(
                label = "其他调整",
                detail = null,
                amountText = MoneyUtils.formatYuan(bill.otherAdjustmentCents)
            )
        }
        return lines
    }

    private fun capNotes(rawNotes: String): String {
        val trimmed = rawNotes.trim()
        if (trimmed.length <= MAX_NOTES_CHARS) return trimmed
        return trimmed.take(MAX_NOTES_CHARS - 1) + "…"
    }

    private fun parseBreakdown(rawJson: String): FixedMiscBreakdown? = try {
        json.decodeFromString<FixedMiscBreakdown>(rawJson)
    } catch (_: Exception) {
        null
    }

    companion object {
        const val IMAGE_WIDTH = 1080
        const val MAX_IMAGE_HEIGHT = 4096
        const val MAX_NOTES_CHARS = 300
        const val MAX_NOTES_LINES = 6
        const val SHARED_BILLS_DIR_NAME = "shared_bills"
        const val CLEANUP_MAX_AGE_MILLIS = 24L * 60L * 60L * 1000L
    }
}
