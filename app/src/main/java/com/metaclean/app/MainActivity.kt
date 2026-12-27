package com.metaclean.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.metaclean.app.domain.SelectionFilter
import com.metaclean.app.navigation.MetaCleanNavGraph
import com.metaclean.app.ui.MetaCleanViewModel
import com.metaclean.app.ui.theme.MetaCleanTheme

class MainActivity : FragmentActivity() {

    private val viewModel: MetaCleanViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Optional permission: batch processing continues regardless of notification grant.
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        handleIncomingIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsState()
            MetaCleanTheme(themePreference = settings.themePreference) {
                MetaCleanNavGraph(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            ACTION_CLEAN_PHOTOS -> {
                viewModel.requestShortcutFilter(SelectionFilter.PHOTOS)
                return
            }
            ACTION_CLEAN_VIDEOS -> {
                viewModel.requestShortcutFilter(SelectionFilter.VIDEOS)
                return
            }
            ACTION_OPEN_BULK_VAULT -> {
                viewModel.requestShortcutFilter(SelectionFilter.ALL)
                return
            }
        }

        val uris = when (intent.action) {
            Intent.ACTION_SEND -> {
                val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                listOfNotNull(uri)
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                }
                list.orEmpty()
            }
            else -> emptyList()
        }
        if (uris.isNotEmpty()) {
            // Trigger lightweight One-Tap Clean & Share sheet (with option to open full Browser)
            viewModel.handleSharedUrisForQuickShare(uris)
        }
    }

    companion object {
        const val ACTION_CLEAN_PHOTOS = "com.metaclean.app.ACTION_CLEAN_PHOTOS"
        const val ACTION_CLEAN_VIDEOS = "com.metaclean.app.ACTION_CLEAN_VIDEOS"
        const val ACTION_OPEN_BULK_VAULT = "com.metaclean.app.ACTION_OPEN_BULK_VAULT"
    }
}
