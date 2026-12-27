package com.womenshield.app.service;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

import com.womenshield.app.core.LiveShieldState;

public class SosTileService extends TileService {
    @Override
    public void onStartListening() {
        super.onStartListening();
        syncTileState();
    }

    @Override
    public void onClick() {
        super.onClick();
        if (!LiveShieldState.isEmergencyRunning()) {
            ShieldForegroundService.triggerSos(this, "TILE");
        }
        syncTileState();
    }

    private void syncTileState() {
        Tile tile = getQsTile();
        if (tile == null) return;
        boolean active = LiveShieldState.isEmergencyRunning();
        tile.setState(active ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.setLabel(active ? "SOS ACTIVE" : "Shield SOS");
        tile.updateTile();
    }
}
