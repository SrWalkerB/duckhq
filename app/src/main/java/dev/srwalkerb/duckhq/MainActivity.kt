package dev.srwalkerb.duckhq

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.srwalkerb.duckhq.ui.DuckHQRoot
import dev.srwalkerb.duckhq.ui.Routes
import dev.srwalkerb.duckhq.ui.theme.Duck
import dev.srwalkerb.duckhq.ui.theme.DuckHQTheme
import kotlinx.coroutines.flow.first

class MainActivity : ComponentActivity() {
    private var pendingOpen by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleIntent(intent)
        val container = (application as DuckHQApp).container

        setContent {
            val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
            val start by produceState<String?>(null) {
                val s = container.settings.settings.first()
                value = if (s.folders.isEmpty() && !s.deviceScan && container.comics.count() == 0 && pendingOpen == null) Routes.ONBOARDING else Routes.MAIN
            }
            val s = settings
            val st = start
            if (s != null && st != null) {
                DuckHQTheme(s.theme) {
                    Box(Modifier.fillMaxSize().background(Duck.colors.bg)) {
                        DuckHQRoot(container, st, s.theme, pendingOpen, onPendingConsumed = { pendingOpen = null })
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) intent.data?.let { pendingOpen = it }
    }
}
