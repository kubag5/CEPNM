package pl.kubag5.cepnm.repository

import kotlinx.coroutines.flow.Flow
import pl.kubag5.cepnm.data.Point
import pl.kubag5.cepnm.data.PointDao

class PointRepository(private val dao: PointDao) {
    fun getAll(sortOrder: SortOrder): Flow<List<Point>> = when (sortOrder) {
        SortOrder.NEWEST -> dao.getAllByNewest()
        SortOrder.TITLE -> dao.getAllByTitle()
    }

    suspend fun getAllOnce(): List<Point> = dao.getAllOnce()
    suspend fun insert(point: Point): Long = dao.insert(point)
    suspend fun insertAll(points: List<Point>) = dao.insertAll(points)
    suspend fun update(point: Point) = dao.update(point)
    suspend fun delete(point: Point) = dao.delete(point)
    suspend fun getById(id: Long): Point? = dao.getById(id)
}
