package com.aptledger.app

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aptledger.app.data.db.AppDatabase
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.LeaseStatus
import com.aptledger.app.domain.model.PaymentChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class AptLedgerE2EComposeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun clearDatabaseBeforeTest() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as AptLedgerApp
        runBlocking(Dispatchers.IO) {
            app.container.database.clearAllTables()
        }
        composeRule.waitForIdle()
    }

    private fun hasTestTagPrefix(prefix: String): SemanticsMatcher =
        SemanticsMatcher("TestTag starts with '$prefix'") { node ->
            val tag = node.config.getOrElseNullable(SemanticsProperties.TestTag) { null }
            tag != null && tag.startsWith(prefix)
        }

    private fun waitUntilTagAppears(tag: String, timeoutMillis: Long = 5_000L) {
        composeRule.waitUntil(timeoutMillis) {
            composeRule.onAllNodesWithTag(tag, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitUntilTagPrefixAppears(prefix: String, timeoutMillis: Long = 5_000L) {
        composeRule.waitUntil(timeoutMillis) {
            composeRule.onAllNodes(hasTestTagPrefix(prefix), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitUntilTagDisappears(tag: String, timeoutMillis: Long = 5_000L) {
        composeRule.waitUntil(timeoutMillis) {
            composeRule.onAllNodesWithTag(tag, useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty()
        }
    }

    private fun waitUntilTextAppears(substring: String, timeoutMillis: Long = 5_000L) {
        composeRule.waitUntil(timeoutMillis) {
            composeRule.onAllNodesWithText(substring, substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun fullBusinessLifecycle_andPersistence_succeedsEndToEnd() {
        // 1. Navigate all top-level tabs and Settings & Backup without crash
        composeRule.onNodeWithTag("screen_dashboard").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_properties").performClick()
        composeRule.onNodeWithTag("screen_properties").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_billing").performClick()
        composeRule.onNodeWithTag("screen_billing").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_expenses").performClick()
        composeRule.onNodeWithTag("screen_expenses_reports").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNodeWithTag("screen_settings_backup").assertIsDisplayed()
        composeRule.onNodeWithTag("screen_settings_backup")
            .performScrollToNode(hasTestTag("card_privacy_security"))
        composeRule.onNodeWithTag("card_privacy_security").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_back").performClick()
        composeRule.onNodeWithTag("nav_tab_dashboard").performClick()
        composeRule.onNodeWithTag("screen_dashboard").assertIsDisplayed()

        // 2. Navigate to 房源 -> create Building & Room
        composeRule.onNodeWithTag("nav_tab_properties").performClick()
        composeRule.onNodeWithTag("btn_add_room").performClick() // opens BuildingDialog when no buildings exist

        waitUntilTagAppears("input_building_name")
        composeRule.onNodeWithTag("input_building_name").performScrollTo().performTextReplacement("阳光公寓A栋")
        composeRule.onNodeWithTag("input_building_address").performScrollTo().performTextReplacement("建设路88号")
        composeRule.onNodeWithTag("input_building_floors").performScrollTo().performTextReplacement("6")
        composeRule.onNodeWithTag("btn_confirm_building").performClick()
        waitUntilTagDisappears("btn_confirm_building")

        // Now buildings exist -> btn_add_room opens RoomDialog
        composeRule.onNodeWithTag("btn_add_room").performClick()
        waitUntilTagAppears("input_room_number")
        composeRule.onNodeWithTag("input_room_number").performScrollTo().performTextReplacement("301")
        composeRule.onNodeWithTag("input_room_floor").performScrollTo().performTextReplacement("3")
        composeRule.onNodeWithTag("input_room_rent").performScrollTo().performTextReplacement("2000.00")
        composeRule.onNodeWithTag("input_room_deposit").performScrollTo().performTextReplacement("2000.00")
        composeRule.onNodeWithTag("input_room_water_price").performScrollTo().performTextReplacement("5.00")
        composeRule.onNodeWithTag("input_room_elec_price").performScrollTo().performTextReplacement("1.00")
        composeRule.onNodeWithTag("btn_confirm_room").performClick()
        waitUntilTagDisappears("btn_confirm_room")

        waitUntilTagPrefixAppears("room_card_")
        composeRule.onNodeWithText("阳光公寓A栋 · 301", substring = true).assertIsDisplayed()

        // 3. Open RoomDetailScreen -> Check-in
        composeRule.onAllNodes(hasTestTagPrefix("room_card_")).onFirst().performClick()
        waitUntilTagAppears("screen_room_detail")
        composeRule.onNodeWithTag("screen_room_detail")
            .performScrollToNode(hasTestTag("btn_open_checkin"))
        composeRule.onNodeWithTag("btn_open_checkin").performClick()

        waitUntilTagAppears("input_checkin_name")
        composeRule.onNodeWithTag("input_checkin_name").performScrollTo().performTextReplacement("张三")
        composeRule.onNodeWithTag("input_checkin_phone").performScrollTo().performTextReplacement("13800138000")
        composeRule.onNodeWithTag("input_checkin_water").performScrollTo().performTextReplacement("10.00")
        composeRule.onNodeWithTag("input_checkin_elec").performScrollTo().performTextReplacement("100.00")
        composeRule.onNodeWithTag("btn_confirm_checkin").performClick()
        waitUntilTagDisappears("btn_confirm_checkin")

        waitUntilTagAppears("btn_open_checkout")
        composeRule.onNodeWithText("张三").assertIsDisplayed()

        // 4. Navigate to 账单 -> 批量抄表, enter water & electricity readings, save all meters
        composeRule.onNodeWithTag("nav_back").performClick()
        composeRule.onNodeWithTag("nav_tab_billing").performClick()
        composeRule.onNodeWithTag("tab_billing_BATCH_METER").performClick()

        waitUntilTagPrefixAppears("input_meter_water_")
        composeRule.onAllNodes(hasTestTagPrefix("input_meter_water_")).onFirst().performTextReplacement("22.00")
        composeRule.onAllNodes(hasTestTagPrefix("input_meter_elec_")).onFirst().performTextReplacement("220.00")
        composeRule.onNodeWithTag("btn_save_all_meters").performClick()
        waitUntilTextAppears("已抄表")

        // 5. Switch to 月度账单, click "一键生成本月账单", verify bill card appears
        composeRule.onNodeWithTag("tab_billing_BILLS").performClick()
        waitUntilTagAppears("btn_generate_monthly_bills")
        composeRule.onNodeWithTag("btn_generate_monthly_bills").performClick()

        waitUntilTagPrefixAppears("bill_card_")
        // 2000 rent + (22-10)*5 water (60) + (220-100)*1 elec (120) = 2180.00
        composeRule.onNodeWithText("合计 ¥2,180.00").assertIsDisplayed()

        // 6. Open "分享" sheet & verify formatted text + long-image preview renders
        composeRule.onAllNodes(hasTestTagPrefix("btn_bill_share_")).onFirst().performClick()
        waitUntilTagAppears("btn_copy_bill_text")
        composeRule.onNodeWithText("分享账单到微信", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("合计应收：¥2,180.00", substring = true).assertIsDisplayed()
        waitUntilTagAppears("img_bill_preview", timeoutMillis = 8_000L)
        composeRule.onNodeWithTag("img_bill_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_copy_bill_text").performClick()
        Espresso.pressBack()
        waitUntilTagDisappears("btn_copy_bill_text")

        // 7. Open "收款销账" dialog & record partial payment -> verify status updates
        composeRule.onAllNodes(hasTestTagPrefix("btn_bill_pay_")).onFirst().performClick()
        waitUntilTagAppears("input_payment_amount")
        composeRule.onNodeWithTag("input_payment_amount").performScrollTo().performTextReplacement("1000.00")
        composeRule.onNodeWithTag("chip_channel_ALIPAY").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_confirm_payment").performClick()
        waitUntilTagDisappears("btn_confirm_payment")

        waitUntilTextAppears("待付 ¥1,180.00")
        composeRule.onNode(
            hasTestTagPrefix("bill_card_") and hasAnyDescendant(hasText("部分付款", substring = true))
        ).assertIsDisplayed()

        // 8. Navigate to 收支 -> add expense -> switch to 收支报表 (按月 / 按年) & verify totals
        composeRule.onNodeWithTag("nav_tab_expenses").performClick()
        composeRule.onNodeWithTag("btn_add_expense").performClick()

        waitUntilTagAppears("input_expense_amount")
        composeRule.onNodeWithTag("chip_expense_cat_REPAIR").performScrollTo().performClick()
        composeRule.onNodeWithTag("input_expense_amount").performScrollTo().performTextReplacement("300.00")
        composeRule.onNodeWithTag("input_expense_desc").performScrollTo().performTextReplacement("更换门锁")
        composeRule.onNodeWithTag("btn_confirm_expense").performClick()
        waitUntilTagDisappears("btn_confirm_expense")

        waitUntilTextAppears("更换门锁")
        composeRule.onNodeWithText("-¥300.00").assertIsDisplayed()

        composeRule.onNodeWithTag("tab_expenses_REPORTS").performClick()
        waitUntilTagAppears("card_report_summary")
        // Verify Monthly report totals inside summary card: receivable 2180.00, collected 1000.00, expense 300.00, net profit 700.00
        composeRule.onNode(
            hasTestTag("card_report_summary") and hasAnyDescendant(hasText("¥2,180.00"))
        ).assertIsDisplayed()
        composeRule.onNode(
            hasTestTag("card_report_summary") and hasAnyDescendant(hasText("¥1,000.00"))
        ).assertIsDisplayed()
        composeRule.onNode(
            hasTestTag("card_report_summary") and hasAnyDescendant(hasText("¥300.00"))
        ).assertIsDisplayed()
        composeRule.onNode(
            hasTestTag("card_report_summary") and hasAnyDescendant(hasText("¥700.00"))
        ).assertIsDisplayed()

        composeRule.onNodeWithTag("tab_report_YEARLY").performClick()
        waitUntilTextAppears("年度对比汇总")
        composeRule.onNode(
            hasTestTag("card_report_summary") and hasAnyDescendant(hasText("¥700.00"))
        ).assertIsDisplayed()

        // 9. Navigate back to 房源 -> RoomDetailScreen -> 退房结算 -> confirm checkout -> verify room returns to 空置
        composeRule.onNodeWithTag("nav_tab_properties").performClick()
        waitUntilTagPrefixAppears("room_card_")
        composeRule.onAllNodes(hasTestTagPrefix("room_card_")).onFirst().performClick()

        waitUntilTagAppears("screen_room_detail")
        composeRule.onNodeWithTag("screen_room_detail")
            .performScrollToNode(hasTestTag("btn_open_checkout"))
        composeRule.onNodeWithTag("btn_open_checkout").performClick()

        waitUntilTagAppears("input_checkout_water")
        composeRule.onNodeWithTag("input_checkout_water").performScrollTo().performTextReplacement("25.00")
        composeRule.onNodeWithTag("input_checkout_elec").performScrollTo().performTextReplacement("240.00")
        composeRule.onNodeWithTag("btn_add_deduction").performScrollTo().performClick()
        waitUntilTagAppears("input_deduction_title_0")
        composeRule.onNodeWithTag("input_deduction_title_0").performScrollTo().performTextReplacement("保洁费")
        composeRule.onNodeWithTag("input_deduction_amount_0").performScrollTo().performTextReplacement("100.00")

        // Preview: deposit 2000 - (unpaid 1180 + water 15 + elec 20 + deduction 100) = 685.00
        waitUntilTagAppears("card_checkout_preview")
        waitUntilTextAppears("¥685.00")
        composeRule.onNodeWithTag("btn_confirm_checkout").performScrollTo().performClick()
        waitUntilTagDisappears("btn_confirm_checkout")

        // Room returns to 空置 & historical checkout record is visible
        waitUntilTagAppears("btn_open_checkin")
        composeRule.onAllNodesWithText("空置").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("nav_back").performClick()
        waitUntilTextAppears("当前空置")

        // 10. Verify local SQLite persistence across ActivityScenario.recreate() & reopening AppDatabase
        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()

        // Verify Dashboard KPIs after activity recreate:
        // Checkout offset the remaining 1180.00 via DEPOSIT_OFFSET, so collected = 2180.00, unpaid = 0.00, profit = 1880.00, vacancy = 100.0%
        // recreate() restores the previously selected tab (房源) via saved state, so navigate back to 首页 explicitly.
        waitUntilTagAppears("nav_tab_dashboard")
        composeRule.onNodeWithTag("nav_tab_dashboard").performClick()
        waitUntilTagAppears("screen_dashboard")
        composeRule.onNode(
            hasTestTag("kpi_month_receivable") and hasAnyDescendant(hasText("¥2,180.00"))
        ).assertIsDisplayed()
        composeRule.onNode(
            hasTestTag("kpi_month_collected") and hasAnyDescendant(hasText("¥2,180.00"))
        ).assertIsDisplayed()
        composeRule.onNode(
            hasTestTag("kpi_month_profit") and hasAnyDescendant(hasText("¥1,880.00"))
        ).assertIsDisplayed()
        composeRule.onNode(
            hasTestTag("kpi_vacancy_rate") and hasAnyDescendant(hasText("100.0%"))
        ).assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_properties").performClick()
        waitUntilTextAppears("阳光公寓A栋 · 301")
        composeRule.onAllNodesWithText("空置").onFirst().assertIsDisplayed()

        // Verify raw persisted SQLite rows by opening a fresh AppDatabase handle
        val targetContext = InstrumentationRegistry.getInstrumentation().targetContext
        val reopenedDb = AppDatabase.build(targetContext)
        try {
            runBlocking(Dispatchers.IO) {
                val buildings = reopenedDb.buildingDao().getAll()
                val rooms = reopenedDb.roomDao().getAll()
                val leases = reopenedDb.leaseDao().getAll()
                val readings = reopenedDb.meterReadingDao().getAll()
                val bills = reopenedDb.billDao().getAll()
                val payments = reopenedDb.paymentRecordDao().getAll()
                val expenses = reopenedDb.expenseRecordDao().getAll()

                assertEquals(1, buildings.size)
                assertEquals("阳光公寓A栋", buildings.single().name)
                assertEquals(1, rooms.size)
                assertEquals("301", rooms.single().roomNumber)
                assertEquals(1, leases.size)
                assertEquals(LeaseStatus.CHECKED_OUT, leases.single().status)
                assertEquals(685_00L, leases.single().depositRefundCents)
                assertEquals(1, readings.size)
                assertEquals(1, bills.size)
                assertEquals(BillStatus.PAID, bills.single().status)
                assertEquals(2180_00L, bills.single().paidAmountCents)
                assertEquals(2, payments.size)
                assertTrue(payments.any { it.channel == PaymentChannel.ALIPAY && it.amountCents == 1000_00L })
                assertTrue(payments.any { it.channel == PaymentChannel.DEPOSIT_OFFSET && it.amountCents == 1180_00L })
                assertEquals(1, expenses.size)
                assertEquals(300_00L, expenses.single().amountCents)
            }
        } finally {
            reopenedDb.close()
        }
    }

    @Test
    fun bug12_deleteRoomA_thenOpenRoomB_staysOnRoomBDetailScreen() {
        // Create Building + Room 101 and Room 102
        composeRule.onNodeWithTag("nav_tab_properties").performClick()
        composeRule.onNodeWithTag("btn_add_room").performClick()
        waitUntilTagAppears("input_building_name")
        composeRule.onNodeWithTag("input_building_name").performScrollTo().performTextReplacement("导航测试栋")
        composeRule.onNodeWithTag("btn_confirm_building").performClick()
        waitUntilTagDisappears("btn_confirm_building")

        // Add Room 101
        composeRule.onNodeWithTag("btn_add_room").performClick()
        waitUntilTagAppears("input_room_number")
        composeRule.onNodeWithTag("input_room_number").performScrollTo().performTextReplacement("101")
        composeRule.onNodeWithTag("btn_confirm_room").performClick()
        waitUntilTagDisappears("btn_confirm_room")

        // Add Room 102
        composeRule.onNodeWithTag("btn_add_room").performClick()
        waitUntilTagAppears("input_room_number")
        composeRule.onNodeWithTag("input_room_number").performScrollTo().performTextReplacement("102")
        composeRule.onNodeWithTag("btn_confirm_room").performClick()
        waitUntilTagDisappears("btn_confirm_room")

        waitUntilTextAppears("导航测试栋 · 101")
        waitUntilTextAppears("导航测试栋 · 102")

        // Open Room 101 -> delete Room 101 -> automatically navigates back to properties list
        composeRule.onNodeWithText("导航测试栋 · 101", substring = true).performClick()
        waitUntilTagAppears("screen_room_detail")
        composeRule.onNodeWithTag("btn_delete_room").performClick()
        waitUntilTextAppears("确认删除")
        composeRule.onNodeWithText("确认删除").performClick()
        waitUntilTagAppears("screen_properties")

        // Now open Room 102 -> MUST remain on Room 102 detail screen (not bounced back)
        composeRule.onNodeWithText("导航测试栋 · 102", substring = true).performClick()
        waitUntilTagAppears("screen_room_detail")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("screen_room_detail").assertIsDisplayed()
        composeRule.onNodeWithText("102", substring = true).assertIsDisplayed()
    }
}
