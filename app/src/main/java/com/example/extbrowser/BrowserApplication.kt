package com.example.extbrowser

import android.app.Application
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings

class BrowserApplication : Application() {

    // Lazy init so GeckoRuntime is only created in the main UI process,
    // never inside GeckoView child content/GPU processes.
    val geckoRuntime: GeckoRuntime by lazy {
        val settings = GeckoRuntimeSettings.Builder()
            .javaScriptEnabled(true)
            .aboutConfigEnabled(true)
            .build()
        GeckoRuntime.create(this, settings)
    }
}
