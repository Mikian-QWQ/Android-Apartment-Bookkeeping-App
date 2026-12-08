package com.aptledger.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class RoomStatus(val displayName: String) {
    VACANT("空置"),
    RENTED("已租"),
    PENDING_RENT("待收租"),
    EXPIRING_SOON("即将到期")
}

@Serializable
enum class LeaseStatus(val displayName: String) {
    ACTIVE("在租"),
    CHECKED_OUT("已退房")
}

@Serializable
enum class BillStatus(val displayName: String) {
    UNPAID("未付"),
    PARTIAL("部分付款"),
    PAID("已付")
}

@Serializable
enum class PaymentChannel(val displayName: String) {
    WECHAT("微信"),
    ALIPAY("支付宝"),
    BANK_CARD("银行卡"),
    CASH("现金"),
    OTHER("其他"),
    DEPOSIT_OFFSET("押金抵扣")
}

@Serializable
enum class ExpenseCategory(val displayName: String) {
    REPAIR("维修费"),
    CLEANING("保洁费"),
    FURNITURE_APPLIANCE("家具家电采购"),
    MASTER_LANDLORD_RENT("大房东租金成本"),
    SHARED_UTILITIES("公摊水电"),
    AGENCY_FEE("中介费"),
    OTHER("其他")
}
