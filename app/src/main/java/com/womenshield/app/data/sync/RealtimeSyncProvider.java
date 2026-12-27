package com.womenshield.app.data.sync;

import com.womenshield.app.data.model.EvidenceRecord;
import com.womenshield.app.data.model.GeoBreadcrumb;
import com.womenshield.app.data.model.SosSessionLog;

public interface RealtimeSyncProvider {
    boolean pushSessionStart(SosSessionLog session);
    boolean pushLocationBreadcrumb(String sessionId, GeoBreadcrumb crumb, String alertMode);
    boolean pushAlertModeEscalation(String sessionId, String alertMode);
    boolean pushEvidenceMetadata(EvidenceRecord record);
    boolean pushSessionEnd(String sessionId, long endedAt);
}
