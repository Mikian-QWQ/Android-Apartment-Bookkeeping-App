package com.aptledger.app.io

import androidx.core.content.FileProvider

internal object FileProviderTestHelper {
    fun clearCache() {
        val field = FileProvider::class.java.getDeclaredField("sCache").apply {
            isAccessible = true
        }
        @Suppress("UNCHECKED_CAST")
        val cache = field.get(null) as? MutableMap<*, *> ?: return
        synchronized(cache) {
            cache.clear()
        }
    }
}
