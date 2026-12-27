package com.womenshield.app.data.db;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.womenshield.app.data.model.IncidentReport;

import java.util.List;

@Dao
public interface IncidentReportDao {
    @Query("SELECT * FROM incident_reports WHERE userId = :userId ORDER BY timestamp DESC")
    LiveData<List<IncidentReport>> observeAllForUser(long userId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(IncidentReport report);
}
