package com.womenshield.app.data.db;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.womenshield.app.data.model.TrustedContact;

import java.util.List;

@Dao
public interface TrustedContactDao {
    @Query("SELECT * FROM trusted_contacts WHERE userId = :userId ORDER BY isPrimary DESC, name ASC")
    LiveData<List<TrustedContact>> observeAllForUser(long userId);

    @Query("SELECT * FROM trusted_contacts WHERE userId = :userId ORDER BY isPrimary DESC, name ASC")
    List<TrustedContact> getAllForUser(long userId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(TrustedContact contact);

    @Update
    void update(TrustedContact contact);

    @Delete
    void delete(TrustedContact contact);

    @Query("UPDATE trusted_contacts SET isPrimary = 0 WHERE userId = :userId")
    void clearPrimaryForUser(long userId);
}
