package com.aptledger.app.ui.navigation

object NavRoutes {
    const val DASHBOARD = "dashboard"
    const val PROPERTIES = "properties"
    const val BILLING_PATTERN = "billing?tab={tab}"
    const val EXPENSES_PATTERN = "expenses?tab={tab}&openAdd={openAdd}"
    const val ROOM_DETAIL_PATTERN = "room_detail/{roomId}"
    const val SETTINGS_BACKUP = "settings_backup"

    fun billing(tab: String = "bills"): String = "billing?tab=$tab"
    fun expenses(tab: String = "expenses", openAdd: Boolean = false): String =
        "expenses?tab=$tab&openAdd=$openAdd"
    fun roomDetail(roomId: Long): String = "room_detail/$roomId"
}
