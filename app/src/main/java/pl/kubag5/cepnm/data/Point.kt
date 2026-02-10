package pl.kubag5.cepnm.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "points")
data class Point(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val lat: Double,
    val lon: Double,
    val category: String = DEFAULT_CATEGORY,
    val address: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val DEFAULT_CATEGORY = "Ogólne"
        const val DEFAULT_TITLE = "Bez tytułu"
    }
}
