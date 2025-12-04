package com.example.ludex.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.ludex.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {

    // Sign up: insert new user. Fails on duplicate email/username (unique indices).
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    // Check if email already exists (for sign-up validation).
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    // Sign in: validate credentials.
    @Query(
        "SELECT * FROM users " +
        "WHERE email = :email AND password = :password " +
        "LIMIT 1"
    )
    suspend fun getUserByEmailAndPassword(
        email: String,
        password: String
    ): UserEntity?

    // Search other users by username (partial match, case-sensitive by default).
    @Query(
        "SELECT * FROM users " +
        "WHERE username LIKE '%' || :query || '%' " +
        "ORDER BY username ASC"
    )
    fun searchUsersByUsername(query: String): Flow<List<UserEntity>>

    // Required: query that returns all users.
    @Query("SELECT * FROM users ORDER BY username ASC")
    fun getAllUsers(): Flow<List<UserEntity>>
}
