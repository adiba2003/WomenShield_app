package com.womenshield.app.data.db;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.womenshield.app.data.model.SosSessionLog;

import java.util.List;

@Dao
public interface SosSessionDao {
    @Query("SELECT * FROM sos_session_logs ORDER BY startedAt DESC LIMIT 30")
    LiveData<List<SosSessionLog>> observeRecent();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(SosSessionLog log);

    @Query("UPDATE sos_session_logs SET lastLat = :lat, lastLng = :lng, breadcrumbCount = :count WHERE sessionId = :sessionId")
    void updateTracking(String sessionId, double lat, double lng, int count);

    @Query("UPDATE sos_session_logs SET alertMode = :mode WHERE sessionId = :sessionId")
    void updateAlertMode(String sessionId, String mode);

    @Query("UPDATE sos_session_logs SET endedAt = :endedAt WHERE sessionId = :sessionId")
    void markEnded(String sessionId, long endedAt);

    @Query("UPDATE sos_session_logs SET smsDispatchedCount = smsDispatchedCount + :delta WHERE sessionId = :sessionId")
    void incrementSms(String sessionId, int delta);
}
