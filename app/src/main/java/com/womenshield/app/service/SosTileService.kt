package com.womenshield.app.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.womenshield.app.core.LiveShieldState

/**
 * 1-tap Quick Settings Tile accessible straight from the notification shade.
 */
class SosTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTileState()
    }

    override fun onClick() {
        super.onClick()
        if (!LiveShieldState.isEmergencyRunning()) {
            ShieldForegroundService.triggerSos(this, "TILE")
        }
        syncTileState()
    }

    private fun syncTileState() {
        val tile = qsTile ?: return
        val active = LiveShieldState.isEmergencyRunning()
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = if (active) "SOS ACTIVE" else "Shield SOS"
        tile.updateTile()
    }
}
