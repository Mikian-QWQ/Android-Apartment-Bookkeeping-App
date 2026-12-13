package com.aptledger.app.domain.util

import com.aptledger.app.domain.model.ValidationResult

object InputValidator {
    const val MAX_NAME_LENGTH = 64
    const val MAX_NOTES_LENGTH = 300
    private val PHONE_ALLOWED_REGEX = Regex("^[+\\d][\\d\\-\\s]{5,18}\\d$")
    private val ID_CARD_18_REGEX = Regex("^[1-9]\\d{5}(19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[\\dX]$")
    private val ID_CARD_WEIGHTS = intArrayOf(7, 9, 10, 5, 8, 4, 2, 1, 6, 3, 7, 9, 10, 5, 8, 4, 2)
    private val ID_CARD_CHECK_CHARS = charArrayOf('1', '0', 'X', '9', '8', '7', '6', '5', '4', '3', '2')
    private val UNSAFE_FILENAME_REGEX = Regex("[^a-zA-Z0-9._\\-\\u4e00-\\u9fa5]")

    fun validateRequiredName(
        raw: String,
        fieldLabel: String,
        maxLength: Int = MAX_NAME_LENGTH
    ): ValidationResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult.Error("${fieldLabel}不能为空")
        }
        if (trimmed.length > maxLength) {
            return ValidationResult.Error("${fieldLabel}长度不能超过${maxLength}个字符")
        }
        if (trimmed.any { it.isISOControl() }) {
            return ValidationResult.Error("${fieldLabel}包含非法控制字符")
        }
        return ValidationResult.Valid
    }

    fun validateOptionalText(
        raw: String,
        fieldLabel: String,
        maxLength: Int = MAX_NOTES_LENGTH
    ): ValidationResult {
        val trimmed = raw.trim()
        if (trimmed.length > maxLength) {
            return ValidationResult.Error("${fieldLabel}长度不能超过${maxLength}个字符")
        }
        if (trimmed.any { it.isISOControl() && it != '\n' && it != '\r' }) {
            return ValidationResult.Error("${fieldLabel}包含非法控制字符")
        }
        return ValidationResult.Valid
    }

    fun validatePhone(raw: String): ValidationResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult.Error("手机号不能为空")
        }
        if (trimmed.length !in 7..20 || !PHONE_ALLOWED_REGEX.matches(trimmed)) {
            return ValidationResult.Error("手机号格式无效，请输入7-20位有效数字")
        }
        val digitCount = trimmed.count { it.isDigit() }
        if (digitCount !in 7..20) {
            return ValidationResult.Error("手机号有效数字位数需在7-20位之间")
        }
        return ValidationResult.Valid
    }

    fun normalizeIdCard(raw: String): String = raw.trim().uppercase()

    fun validateOptionalIdCard(raw: String): ValidationResult {
        val normalized = normalizeIdCard(raw)
        if (normalized.isEmpty()) {
            return ValidationResult.Valid
        }
        if (normalized.length != 18 || !ID_CARD_18_REGEX.matches(normalized)) {
            return ValidationResult.Error("身份证号格式无效，请输入18位二代身份证号")
        }
        val birthDateStr = "${normalized.substring(6, 10)}-${normalized.substring(10, 12)}-${normalized.substring(12, 14)}"
        if (DateUtils.parseLocalDateOrNull(birthDateStr) == null) {
            return ValidationResult.Error("身份证号中的出生日期无效")
        }
        var sum = 0
        for (i in 0 until 17) {
            sum += (normalized[i] - '0') * ID_CARD_WEIGHTS[i]
        }
        val expectedCheck = ID_CARD_CHECK_CHARS[sum % 11]
        if (normalized[17] != expectedCheck) {
            return ValidationResult.Error("身份证号校验位无效，请核对输入")
        }
        return ValidationResult.Valid
    }

    fun maskIdCard(raw: String): String {
        val normalized = normalizeIdCard(raw)
        if (normalized.isEmpty()) return "未填写"
        return if (normalized.length >= 10) {
            "${normalized.take(6)}********${normalized.takeLast(4)}"
        } else {
            "*".repeat(normalized.length)
        }
    }

    fun validateNonNegativeMoney(raw: String, fieldLabel: String): ValidationResult {
        val cents = MoneyUtils.parseYuanToCents(raw, allowNegative = false)
            ?: return ValidationResult.Error("${fieldLabel}格式无效（需为非负数字，最多两位小数且不超过1亿元）")
        return if (cents < 0L) {
            ValidationResult.Error("${fieldLabel}不能为负数")
        } else {
            ValidationResult.Valid
        }
    }

    fun validatePositiveMoney(raw: String, fieldLabel: String): ValidationResult {
        val cents = MoneyUtils.parseYuanToCents(raw, allowNegative = false)
            ?: return ValidationResult.Error("${fieldLabel}格式无效（需为大于0的数字，最多两位小数且不超过1亿元）")
        return if (cents <= 0L) {
            ValidationResult.Error("${fieldLabel}必须大于0")
        } else {
            ValidationResult.Valid
        }
    }

    fun validateNonNegativeReading(raw: String, fieldLabel: String): ValidationResult {
        val reading = MoneyUtils.parseReadingToHundredths(raw)
            ?: return ValidationResult.Error("${fieldLabel}格式无效（需为非负数字，最多两位小数）")
        return if (reading < 0L) {
            ValidationResult.Error("${fieldLabel}不能为负数")
        } else {
            ValidationResult.Valid
        }
    }

    fun validateMeterReadingPair(
        prevHundredths: Long,
        currHundredths: Long,
        isReset: Boolean,
        meterLabel: String
    ): ValidationResult {
        if (currHundredths < 0L) {
            return ValidationResult.Error("本期${meterLabel}读数不能为负数")
        }
        if (currHundredths > MoneyUtils.MAX_READING_HUNDREDTHS) {
            return ValidationResult.Error("本期${meterLabel}读数超出允许范围")
        }
        if (!isReset && currHundredths < prevHundredths) {
            return ValidationResult.Error("本期${meterLabel}读数不能小于上期读数")
        }
        return ValidationResult.Valid
    }

    fun validateDateOrder(
        startDateStr: String,
        endDateStr: String,
        startLabel: String = "开始日期",
        endLabel: String = "结束日期"
    ): ValidationResult {
        val start = DateUtils.parseLocalDateOrNull(startDateStr)
            ?: return ValidationResult.Error("${startLabel}格式无效（需为 YYYY-MM-DD）")
        val end = DateUtils.parseLocalDateOrNull(endDateStr)
            ?: return ValidationResult.Error("${endLabel}格式无效（需为 YYYY-MM-DD）")
        if (end.isBefore(start)) {
            return ValidationResult.Error("${endLabel}不能早于${startLabel}")
        }
        return ValidationResult.Valid
    }

    fun validateLeaseInput(
        tenantName: String,
        tenantPhone: String,
        startDate: String,
        endDate: String,
        paymentCycleMonths: Int,
        monthlyRentDay: Int,
        monthlyRentCents: Long,
        depositCents: Long,
        initialWaterHundredths: Long,
        initialElectricityHundredths: Long,
        tenantIdCard: String = ""
    ): ValidationResult {
        validateRequiredName(tenantName, "租客姓名").let { if (!it.isValid) return it }
        validatePhone(tenantPhone).let { if (!it.isValid) return it }
        validateOptionalIdCard(tenantIdCard).let { if (!it.isValid) return it }
        validateDateOrder(startDate, endDate, "起租日期", "到期日期").let { if (!it.isValid) return it }
        if (paymentCycleMonths < 1 || paymentCycleMonths > 120) {
            return ValidationResult.Error("付款周期必须在1到120个月之间")
        }
        if (monthlyRentDay !in 1..31) {
            return ValidationResult.Error("每月收租日必须在1到31之间")
        }
        if (monthlyRentCents < 0L || monthlyRentCents > MoneyUtils.MAX_MONEY_CENTS) {
            return ValidationResult.Error("月租金金额无效")
        }
        if (depositCents < 0L || depositCents > MoneyUtils.MAX_MONEY_CENTS) {
            return ValidationResult.Error("押金金额无效")
        }
        if (initialWaterHundredths < 0L || initialWaterHundredths > MoneyUtils.MAX_READING_HUNDREDTHS) {
            return ValidationResult.Error("初始水表底数无效")
        }
        if (initialElectricityHundredths < 0L || initialElectricityHundredths > MoneyUtils.MAX_READING_HUNDREDTHS) {
            return ValidationResult.Error("初始电表底数无效")
        }
        return ValidationResult.Valid
    }

    fun sanitizeFileName(raw: String): String {
        val cleaned = raw.trim().replace(UNSAFE_FILENAME_REGEX, "_")
        return cleaned.ifEmpty { "export" }
    }
}
