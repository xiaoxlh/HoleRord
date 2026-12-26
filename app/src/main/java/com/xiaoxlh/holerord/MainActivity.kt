package com.xiaoxlh.holerord

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.xiaoxlh.holerord.sync.MailNotifier
import com.xiaoxlh.holerord.ui.i18n.LocalStrings
import com.xiaoxlh.holerord.ui.i18n.stringsFor
import com.xiaoxlh.holerord.ui.navigation.HoleRordNavHost
import com.xiaoxlh.holerord.ui.theme.HoleRordTheme
import com.xiaoxlh.holerord.vm.HoleRordController

class MainActivity : ComponentActivity() {

    private lateinit var controller: HoleRordController

    private val requestNotifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* optional permission */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, true)

        val app = application as HoleRordApp
        controller = HoleRordController(applicationContext, app.repository)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val initialMessageId = intent?.getLongExtra(MailNotifier.EXTRA_MESSAGE_ID, -1L)
            ?.takeIf { it > 0L }

        intent?.data?.takeIf { it.scheme == BuildConfig.APPLICATION_ID }?.let {
            controller.handleOAuthRedirectUri(it)
        }

        setContent {
            val state by controller.uiState.collectAsState()
            val strings = stringsFor(state.settings.language)
            CompositionLocalProvider(LocalStrings provides strings) {
                HoleRordTheme(
                    fontScaleFactor = state.settings.fontScale,
                    accentMode = state.settings.accentMode,
                    customAccentHex = state.settings.customAccentHex
                ) {
                    HoleRordNavHost(
                        controller = controller,
                        initialMessageId = initialMessageId
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.data?.takeIf { it.scheme == BuildConfig.APPLICATION_ID }?.let {
            controller.handleOAuthRedirectUri(it)
        }
    }
}
