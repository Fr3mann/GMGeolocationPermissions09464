package ru.gr09462.geolocationpermissions09_46x.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface WalkDao {
    @Transaction
    @Query("SELECT * FROM walks ORDER BY startedAt DESC, id DESC")
    fun observeWalksWithPoints(): Flow<List<WalkWithPoints>>

    @Transaction
    @Query("SELECT * FROM walks WHERE id = :walkId")
    fun observeWalkWithPoints(walkId: Long): Flow<WalkWithPoints?>

    @Insert
    suspend fun insertWalk(walk: Walk): Long

    @Insert
    suspend fun insertPoint(point: TrackPoint): Long

    @Query("SELECT COUNT(*) FROM points WHERE walkId = :walkId")
    suspend fun pointCount(walkId: Long): Int

    @Delete
    suspend fun deleteWalk(walk: Walk)
}
