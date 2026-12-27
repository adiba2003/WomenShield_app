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
    @Query("SELECT * FROM sos_session_logs WHERE userId = :userId ORDER BY startedAt DESC LIMIT 30")
    LiveData<List<SosSessionLog>> observeRecentForUser(long userId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(SosSessionLog log);

    @Query("UPDATE sos_session_logs SET lastLat = :lat, lastLng = :lng, breadcrumbCount = :count WHERE sessionId = :sessionId AND userId = :userId")
    void updateTracking(String sessionId, long userId, double lat, double lng, int count);

    @Query("UPDATE sos_session_logs SET alertMode = :mode WHERE sessionId = :sessionId AND userId = :userId")
    void updateAlertMode(String sessionId, long userId, String mode);

    @Query("UPDATE sos_session_logs SET endedAt = :endedAt WHERE sessionId = :sessionId AND userId = :userId")
    void markEnded(String sessionId, long userId, long endedAt);

    @Query("UPDATE sos_session_logs SET smsDispatchedCount = smsDispatchedCount + :delta WHERE sessionId = :sessionId AND userId = :userId")
    void incrementSms(String sessionId, long userId, int delta);
}
