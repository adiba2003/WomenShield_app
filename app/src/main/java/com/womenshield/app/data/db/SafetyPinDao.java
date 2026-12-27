package com.womenshield.app.data.db;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.womenshield.app.data.model.SafetyPin;

import java.util.List;

@Dao
public interface SafetyPinDao {
    @Query("SELECT * FROM safety_pins ORDER BY timestamp DESC")
    LiveData<List<SafetyPin>> observeAll();

    @Query("SELECT * FROM safety_pins ORDER BY timestamp DESC")
    List<SafetyPin> getAll();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(SafetyPin pin);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<SafetyPin> pins);

    @Query("SELECT COUNT(*) FROM safety_pins")
    int count();
}
