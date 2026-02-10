package pl.kubag5.cepnm.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PointDao {
    @Query("SELECT * FROM points ORDER BY createdAt DESC")
    fun getAllByNewest(): Flow<List<Point>>

    @Query("SELECT * FROM points ORDER BY title COLLATE NOCASE ASC")
    fun getAllByTitle(): Flow<List<Point>>

    @Query("SELECT * FROM points ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<Point>

    @Query("SELECT * FROM points WHERE id = :id")
    suspend fun getById(id: Long): Point?

    @Insert
    suspend fun insert(point: Point): Long

    @Insert
    suspend fun insertAll(points: List<Point>)

    @Update
    suspend fun update(point: Point)

    @Delete
    suspend fun delete(point: Point)
}
