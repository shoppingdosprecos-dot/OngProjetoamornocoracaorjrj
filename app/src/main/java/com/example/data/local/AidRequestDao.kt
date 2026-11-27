package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AidRequestDao {
    @Query("SELECT * FROM aid_requests ORDER BY createdAtMillis DESC")
    fun observeAllRequests(): Flow<List<AidRequestEntity>>

    @Query("SELECT * FROM aid_requests WHERE id = :id LIMIT 1")
    fun observeRequestById(id: Long): Flow<AidRequestEntity?>

    @Query("SELECT * FROM aid_requests WHERE id = :id LIMIT 1")
    suspend fun getRequestById(id: Long): AidRequestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRequest(entity: AidRequestEntity): Long

    @Query("UPDATE aid_requests SET statusName = :statusName WHERE id = :id")
    suspend fun updateStatus(id: Long, statusName: String)

    @Query("DELETE FROM aid_requests WHERE id = :id")
    suspend fun deleteRequestById(id: Long)
}
