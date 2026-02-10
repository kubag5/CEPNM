package pl.kubag5.cepnm.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.kubag5.cepnm.data.AppDatabase
import pl.kubag5.cepnm.data.Point
import pl.kubag5.cepnm.repository.PointRepository
import pl.kubag5.cepnm.repository.SortOrder

class PointViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = PointRepository(AppDatabase.getInstance(application).pointDao())

    private val sortOrder = MutableStateFlow(SortOrder.NEWEST)
    private val searchQuery = MutableStateFlow("")
    private val categoryFilter = MutableStateFlow<String?>(null)

    private val sortedPointsFlow = sortOrder.flatMapLatest { repo.getAll(it) }

    val points: LiveData<List<Point>> = combine(
        sortedPointsFlow,
        searchQuery,
        categoryFilter
    ) { list, query, category ->
        var filtered = list
        val q = query.trim()
        if (category != null && category.isNotBlank()) {
            filtered = filtered.filter { it.category == category }
        }
        if (q.isNotBlank()) {
            val qLower = q.lowercase()
            filtered = filtered.filter {
                it.title.lowercase().contains(qLower) ||
                    it.description.lowercase().contains(qLower) ||
                    (it.address?.lowercase()?.contains(qLower) == true)
            }
        }
        filtered
    }.asLiveData()

    val categories: LiveData<List<String>> = repo.getAll(SortOrder.NEWEST)
        .map { list -> list.map { it.category }.distinct().sorted() }
        .asLiveData()

    fun setSortOrder(order: SortOrder) {
        sortOrder.value = order
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setCategoryFilter(category: String?) {
        categoryFilter.value = category
    }

    fun insert(point: Point, onComplete: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            val id = withContext(Dispatchers.IO) { repo.insert(point) }
            onComplete?.invoke(id)
        }
    }

    fun insertAll(points: List<Point>, onComplete: (() -> Unit)? = null) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.insertAll(points) }
            onComplete?.invoke()
        }
    }

    fun update(point: Point) {
        viewModelScope.launch(Dispatchers.IO) { repo.update(point) }
    }

    fun delete(point: Point, onComplete: (() -> Unit)? = null) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.delete(point) }
            onComplete?.invoke()
        }
    }

    suspend fun getById(id: Long): Point? {
        return withContext(Dispatchers.IO) { repo.getById(id) }
    }

    suspend fun getAllOnce(): List<Point> {
        return withContext(Dispatchers.IO) { repo.getAllOnce() }
    }
}
