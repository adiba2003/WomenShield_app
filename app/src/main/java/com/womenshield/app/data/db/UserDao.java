package com.womenshield.app.data.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.womenshield.app.data.model.UserAccount;

@Dao
public interface UserDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    long register(UserAccount user);

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    UserAccount findByEmail(String email);

    @Query("SELECT * FROM users WHERE (email = :identifier OR username = :identifier) AND passwordHash = :passwordHash LIMIT 1")
    UserAccount login(String identifier, String passwordHash);
}
