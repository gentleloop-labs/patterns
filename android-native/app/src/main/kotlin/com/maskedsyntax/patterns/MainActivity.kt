package com.maskedsyntax.patterns

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import com.maskedsyntax.patterns.ui.PatternsRoot
import kotlinx.coroutines.launch
import java.util.Locale

/** A FragmentActivity because the app lock's BiometricPrompt needs one. */
class MainActivity : FragmentActivity() {
    private val container get() = (application as PatternsApplication).container

    /**
     * Per-app language: the activity runs in the effective locale (`appLanguage`, else the
     * device's), so text, dates and Material's own labels agree, as Flutter's locale override
     * did. Changing the language recreates the activity.
     */
    override fun attachBaseContext(newBase: Context) {
        val container = (newBase.applicationContext as PatternsApplication).container
        val locale = Locale.forLanguageTag(container.effectiveLocale(newBase.resources.configuration))
        val configuration = Configuration(newBase.resources.configuration).apply { setLocale(locale) }
        super.attachBaseContext(newBase.createConfigurationContext(configuration))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Flutter's privacy cover is meant to hide entries in the app switcher, but Android
        // snapshots the window before the cover can draw. From Android 13 the snapshot can be
        // turned off; earlier versions rely on the cover alone. Screenshots stay allowed.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) setRecentsScreenshotEnabled(false)
        container.startSession()
        setContent { PatternsRoot(container) }
    }

    /** A redeemed code or a pending purchase completes in the Play Store app; check on return. */
    override fun onResume() {
        super.onResume()
        container.scope.launch { container.purchases.reconcile() }
    }

    override fun onStop() {
        super.onStop()
        container.flushAnalytics()
    }
}
