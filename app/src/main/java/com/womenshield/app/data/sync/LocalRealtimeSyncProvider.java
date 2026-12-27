package com.womenshield.app.data.sync;

import com.womenshield.app.data.model.EvidenceRecord;
import com.womenshield.app.data.model.GeoBreadcrumb;
import com.womenshield.app.data.model.SosSessionLog;

public class LocalRealtimeSyncProvider implements RealtimeSyncProvider {
    @Override
    public boolean pushSessionStart(SosSessionLog session) { return true; }

    @Override
    public boolean pushLocationBreadcrumb(String sessionId, GeoBreadcrumb crumb, String alertMode) { return true; }

    @Override
    public boolean pushAlertModeEscalation(String sessionId, String alertMode) { return true; }

    @Override
    public boolean pushEvidenceMetadata(EvidenceRecord record) { return true; }

    @Override
    public boolean pushSessionEnd(String sessionId, long endedAt) { return true; }
}
