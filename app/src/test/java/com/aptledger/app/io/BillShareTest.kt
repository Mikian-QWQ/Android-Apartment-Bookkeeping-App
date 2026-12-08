package com.aptledger.app.io

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.MeterReadingEntity
import com.aptledger.app.domain.model.AppResult
import com.aptledger.app.domain.model.BillDetailItem
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.util.ClockProvider
import com.aptledger.app.share.BillImageGenerator
import com.aptledger.app.share.BillTextFormatter
import com.aptledger.app.share.ShareHelper
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BillShareTest {

    private class FixedClockProvider(
        private val instant: Instant = Instant.parse("2026-03-10T04:00:00Z"),
        private val zone: ZoneId = ZoneId.of("Asia/Shanghai")
    ) : ClockProvider {
        override fun today(): LocalDate = instant.atZone(zone).toLocalDate()
        override fun currentMonth(): YearMonth = YearMonth.from(today())
        override fun nowMillis(): Long = instant.toEpochMilli()
        override fun zoneId(): ZoneId = zone
    }

    private lateinit var context: Context
    private lateinit var textFormatter: BillTextFormatter
    private lateinit var imageGenerator: BillImageGenerator
    private lateinit var shareHelper: ShareHelper

    @Before
    fun setUp() {
        FileProviderTestHelper.clearCache()
        context = ApplicationProvider.getApplicationContext()
        textFormatter = BillTextFormatter()
        imageGenerator = BillImageGenerator(context, FixedClockProvider())
        shareHelper = ShareHelper(context)
    }

    @After
    fun tearDown() {
        FileProviderTestHelper.clearCache()
    }

    @Test
    fun billTextFormatter_containsAllRequiredReceiptDetails() {
        val item = createSampleBillDetail(notes = "请于每月5日前核对转账")
        val text = textFormatter.format(item)

        assertTrue(text.contains("阳光公寓A栋 302"))
        assertTrue(text.contains("王五"))
        assertTrue(text.contains("2026-03"))
        assertTrue(text.contains("2026-03-05"))
        assertTrue(text.contains("房租：¥1,500.00"))
        assertTrue(text.contains("10.00 -> 22.50"))
        assertTrue(text.contains("12.50吨"))
        assertTrue(text.contains("¥5.00/吨"))
        assertTrue(text.contains("100.00 -> 225.00"))
        assertTrue(text.contains("125.00度"))
        assertTrue(text.contains("¥0.85/度"))
        assertTrue(text.contains("网费 ¥50.00"))
        assertTrue(text.contains("垃圾费 ¥10.00"))
        assertTrue(text.contains("合计应收：¥1,728.75"))
        assertTrue(text.contains("已收金额：¥500.00"))
        assertTrue(text.contains("待付金额：¥1,228.75"))
        assertTrue(text.contains("备注：请于每月5日前核对转账"))
    }

    @Test
    fun billImageGenerator_renders1080pxWidthAndBoundedHeightWithLongNotes_andSavesPng() = runTest {
        val longNotes = "请仔细核对水电底数与公摊明细，".repeat(30) // > 300 chars
        val item = createSampleBillDetail(notes = longNotes)

        val bitmap = imageGenerator.renderBillBitmap(item)
        assertEquals(BillImageGenerator.IMAGE_WIDTH, bitmap.width)
        assertTrue(bitmap.height in 800..BillImageGenerator.MAX_IMAGE_HEIGHT)
        bitmap.recycle()

        // Create an expired dummy file (> 24h old) to verify cleanup
        val shareDir = File(context.cacheDir, BillImageGenerator.SHARED_BILLS_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
        val expiredFile = File(shareDir, "bill_old.png").apply {
            writeBytes(byteArrayOf(1, 2, 3))
            setLastModified(System.currentTimeMillis() - BillImageGenerator.CLEANUP_MAX_AGE_MILLIS - 60_000L)
        }

        val saveResult = imageGenerator.saveBillImage(item)
        assertTrue(saveResult is AppResult.Success)
        val savedFile = (saveResult as AppResult.Success).data
        assertTrue(savedFile.exists())
        assertTrue(savedFile.name.startsWith("bill_7_"))
        assertTrue(savedFile.name.endsWith(".png"))
        assertFalse("Expired file should be cleaned up", expiredFile.exists())

        val decoded = BitmapFactory.decodeFile(savedFile.absolutePath)
        assertNotNull(decoded)
        assertEquals(1080, decoded.width)
        assertTrue(decoded.height <= BillImageGenerator.MAX_IMAGE_HEIGHT)
        decoded.recycle()
        savedFile.delete()
    }

    @Test
    fun shareHelper_copiesToClipboard_andBuildsFileProviderIntent() = runTest {
        val copied = shareHelper.copyToClipboard(text = "测试账单文本")
        assertTrue(copied)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("测试账单文本", clipboard.primaryClip?.getItemAt(0)?.text?.toString())

        val item = createSampleBillDetail(notes = "测试分享")
        val file = (imageGenerator.saveBillImage(item) as AppResult.Success).data

        val uri = shareHelper.getShareUri(file)
        assertEquals("${context.packageName}.fileprovider", uri.authority)

        val intent = shareHelper.buildFileShareIntent(
            file = file,
            mimeType = ShareHelper.MIME_PNG,
            targetWeChat = true
        )
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals(ShareHelper.MIME_PNG, intent.type)
        assertTrue((intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)
        assertNotNull(intent.clipData)
        assertEquals(uri, intent.clipData?.getItemAt(0)?.uri)
        file.delete()
    }

    private fun createSampleBillDetail(notes: String): BillDetailItem {
        val now = 1773115200000L
        val meterReading = MeterReadingEntity(
            id = 3L,
            roomId = 2L,
            leaseId = 5L,
            billingMonth = "2026-03",
            prevWaterHundredths = 1000L,
            currWaterHundredths = 2250L,
            waterUsageHundredths = 1250L,
            waterUnitPriceCents = 5_00L,
            waterFeeCents = 62_50L,
            prevElectricityHundredths = 10000L,
            currElectricityHundredths = 22500L,
            electricityUsageHundredths = 12500L,
            electricityUnitPriceCents = 85L,
            electricityFeeCents = 106_25L,
            recordedAt = now
        )
        val bill = BillEntity(
            id = 7L,
            leaseId = 5L,
            roomId = 2L,
            buildingId = 1L,
            billingMonth = "2026-03",
            dueDate = "2026-03-05",
            rentCents = 1500_00L,
            waterCents = 62_50L,
            electricityCents = 106_25L,
            fixedMiscCents = 60_00L,
            fixedMiscBreakdownJson = """{"internet":5000,"trash":1000,"property":0,"shared":0,"other":0}""",
            otherAdjustmentCents = 0L,
            totalAmountCents = 1728_75L,
            paidAmountCents = 500_00L,
            status = BillStatus.PARTIAL,
            notes = notes,
            createdAt = now,
            updatedAt = now
        )
        return BillDetailItem(
            bill = bill,
            buildingName = "阳光公寓A栋",
            roomNumber = "302",
            tenantName = "王五",
            tenantPhone = "13800138000",
            meterReading = meterReading,
            payments = emptyList(),
            isOverdue = false,
            overdueDays = 0L
        )
    }
}
