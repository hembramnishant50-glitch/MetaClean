package com.metaclean.app.services

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.service.quicksettings.PendingIntentActivityWrapper
import androidx.core.service.quicksettings.TileServiceCompat
import com.metaclean.app.MainActivity

/**
 * Android Quick Settings tile for one-tap launching of MetaClean's Privacy Vault.
 */
class MetaCleanTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = "MetaClean"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = "Offline Scrub"
            }
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            action = ACTION_OPEN_BULK_VAULT
        }
        val wrapper = PendingIntentActivityWrapper(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT,
            false
        )
        TileServiceCompat.startActivityAndCollapse(this, wrapper)
    }

    companion object {
        const val ACTION_OPEN_BULK_VAULT = "com.metaclean.app.ACTION_OPEN_BULK_VAULT"
    }
}
