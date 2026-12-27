package com.womenshield.app.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.womenshield.app.data.db.ShieldDatabase;
import com.womenshield.app.data.model.EvidenceRecord;
import com.womenshield.app.data.model.GeoBreadcrumb;
import com.womenshield.app.data.model.IncidentReport;
import com.womenshield.app.data.model.SafetyPin;
import com.womenshield.app.data.model.SosSessionLog;
import com.womenshield.app.data.model.TrustedContact;
import com.womenshield.app.data.model.UserAccount;
import com.womenshield.app.data.prefs.ShieldPreferences;
import com.womenshield.app.data.sync.LocalRealtimeSyncProvider;
import com.womenshield.app.data.sync.RealtimeSyncProvider;
import com.womenshield.app.utils.HashUtils;

import java.util.List;

/**
 * Every personal record (contacts, evidence, SOS history, personal incident reports)
 * is strictly isolated to the currently signed-in userId.
 */
public class ShieldRepository {
    private final ShieldDatabase db;
    private final ShieldPreferences prefs;
    private final RealtimeSyncProvider syncProvider;

    public ShieldRepository(Context context) {
        this(context, new LocalRealtimeSyncProvider());
    }

    public ShieldRepository(Context context, RealtimeSyncProvider syncProvider) {
        this.db = ShieldDatabase.getInstance(context);
        this.prefs = new ShieldPreferences(context);
        this.syncProvider = syncProvider;
    }

    public long currentUserId() {
        return prefs.getCurrentUserId();
    }

    public LiveData<List<TrustedContact>> observeContacts() {
        return db.contactDao().observeAllForUser(currentUserId());
    }

    public LiveData<List<EvidenceRecord>> observeEvidence() {
        return db.evidenceDao().observeAllForUser(currentUserId());
    }

    /** Public community map pins (shared landmarks + anonymized hazards). */
    public LiveData<List<SafetyPin>> observeSafetyPins() {
        return db.safetyPinDao().observeAll();
    }

    public LiveData<List<SosSessionLog>> observeSessions() {
        return db.sosSessionDao().observeRecentForUser(currentUserId());
    }

    public LiveData<List<IncidentReport>> observeIncidentReports() {
        return db.incidentReportDao().observeAllForUser(currentUserId());
    }

    public List<TrustedContact> getContactsSync() {
        return db.contactDao().getAllForUser(currentUserId());
    }

    public List<SafetyPin> getAllSafetyPinsSync() {
        return db.safetyPinDao().getAll();
    }

    public void saveContactAsync(TrustedContact contact) {
        long uid = currentUserId();
        contact.userId = uid;
        ShieldDatabase.DB_EXECUTOR.execute(() -> {
            if (contact.isPrimary) {
                db.contactDao().clearPrimaryForUser(uid);
            }
            if (contact.id == 0L) {
                db.contactDao().insert(contact);
            } else {
                db.contactDao().update(contact);
            }
        });
    }

    public void deleteContactAsync(TrustedContact contact) {
        if (contact.userId != currentUserId()) return;
        ShieldDatabase.DB_EXECUTOR.execute(() -> db.contactDao().delete(contact));
    }

    public void addSafetyPinAsync(SafetyPin pin) {
        pin.createdByUserId = currentUserId();
        ShieldDatabase.DB_EXECUTOR.execute(() -> db.safetyPinDao().insert(pin));
    }

    public void saveEvidenceSync(EvidenceRecord record) {
        record.userId = currentUserId();
        long id = db.evidenceDao().insert(record);
        record.id = id;
        if (syncProvider.pushEvidenceMetadata(record)) {
            db.evidenceDao().markSynced(id);
        }
    }

    public void deleteEvidenceAsync(EvidenceRecord record) {
        if (record.userId != currentUserId()) return;
        ShieldDatabase.DB_EXECUTOR.execute(() -> db.evidenceDao().delete(record));
    }

    public void startSosSessionSync(SosSessionLog log) {
        log.userId = currentUserId();
        db.sosSessionDao().upsert(log);
        syncProvider.pushSessionStart(log);
    }

    public void recordBreadcrumbSync(String sessionId, GeoBreadcrumb crumb, int count, String alertMode) {
        db.sosSessionDao().updateTracking(sessionId, currentUserId(), crumb.latitude, crumb.longitude, count);
        syncProvider.pushLocationBreadcrumb(sessionId, crumb, alertMode);
    }

    public void escalateToDuressSync(String sessionId) {
        db.sosSessionDao().updateAlertMode(sessionId, currentUserId(), "DURESS_SILENT");
        syncProvider.pushAlertModeEscalation(sessionId, "DURESS_SILENT");
    }

    public void incrementSmsSync(String sessionId, int delta) {
        db.sosSessionDao().incrementSms(sessionId, currentUserId(), delta);
    }

    public void endSosSessionSync(String sessionId) {
        long now = System.currentTimeMillis();
        db.sosSessionDao().markEnded(sessionId, currentUserId(), now);
        syncProvider.pushSessionEnd(sessionId, now);
    }

    public UserAccount registerUserSync(String username, String email, String phone, String rawPassword) {
        String cleanEmail = email.trim().toLowerCase();
        if (db.userDao().findByEmail(cleanEmail) != null) {
            return null;
        }
        UserAccount user = new UserAccount(
                username.trim(),
                cleanEmail,
                phone.trim(),
                HashUtils.sha256("WS_AUTH_" + rawPassword),
                System.currentTimeMillis()
        );
        user.id = db.userDao().register(user);
        return user;
    }

    public UserAccount loginUserSync(String identifier, String rawPassword) {
        return db.userDao().login(identifier.trim().toLowerCase(), HashUtils.sha256("WS_AUTH_" + rawPassword));
    }

    public void submitIncidentReportAsync(IncidentReport report) {
        long uid = currentUserId();
        report.userId = uid;
        ShieldDatabase.DB_EXECUTOR.execute(() -> {
            db.incidentReportDao().insert(report);
            String desc = report.isAnonymous ? "[Anonymous] " + report.description : report.description;
            db.safetyPinDao().insert(new SafetyPin(
                    uid,
                    report.category.replace('_', ' ') + " Report (" + report.severity + ")",
                    desc,
                    "UNSAFE",
                    report.latitude,
                    report.longitude,
                    "999",
                    1,
                    System.currentTimeMillis()
            ));
        });
    }
}
