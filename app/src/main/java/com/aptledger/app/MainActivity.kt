package com.aptledger.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.aptledger.app.ui.navigation.AptLedgerAppShell
import com.aptledger.app.ui.theme.AptLedgerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AptLedgerApp).container
        setContent {
            AptLedgerTheme {
                AptLedgerAppShell(container = container)
            }
        }
    }
}
