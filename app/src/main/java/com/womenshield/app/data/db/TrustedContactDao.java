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
    @Query("SELECT * FROM trusted_contacts ORDER BY isPrimary DESC, name ASC")
    LiveData<List<TrustedContact>> observeAll();

    @Query("SELECT * FROM trusted_contacts ORDER BY isPrimary DESC, name ASC")
    List<TrustedContact> getAll();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(TrustedContact contact);

    @Update
    void update(TrustedContact contact);

    @Delete
    void delete(TrustedContact contact);

    @Query("UPDATE trusted_contacts SET isPrimary = 0")
    void clearPrimary();

    @Query("SELECT COUNT(*) FROM trusted_contacts")
    int count();
}
