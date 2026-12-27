package com.womenshield.app.data.db;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.womenshield.app.data.model.EvidenceRecord;

import java.util.List;

@Dao
public interface EvidenceDao {
    @Query("SELECT * FROM evidence_records WHERE userId = :userId ORDER BY timestamp DESC")
    LiveData<List<EvidenceRecord>> observeAllForUser(long userId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(EvidenceRecord record);

    @Delete
    void delete(EvidenceRecord record);

    @Query("UPDATE evidence_records SET synced = 1 WHERE id = :id")
    void markSynced(long id);
}
