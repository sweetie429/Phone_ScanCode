package com.smartscan.ime.history

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: HistoryEntity)

    @Query(
        """
        SELECT * FROM scan_history
        WHERE content LIKE '%' || :query || '%'
           OR format LIKE '%' || :query || '%'
        ORDER BY timestamp DESC
        LIMIT :limit
        """
    )
    fun search(query: String, limit: Int): Flow<List<HistoryEntity>>

    @Query("DELETE FROM scan_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM scan_history")
    suspend fun clear()

    @Query(
        """
        DELETE FROM scan_history
        WHERE id NOT IN (
            SELECT id FROM scan_history
            ORDER BY timestamp DESC
            LIMIT :limit
        )
        """
    )
    suspend fun trimToLimit(limit: Int)
}
