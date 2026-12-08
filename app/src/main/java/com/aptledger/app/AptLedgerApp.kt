package com.aptledger.app

import android.app.Application
import com.aptledger.app.di.AppContainer

class AptLedgerApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
