package pl.kubag5.cepnm.ui

import android.content.Intent
import android.location.Location
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import kotlinx.coroutines.launch
import pl.kubag5.cepnm.MainActivity
import pl.kubag5.cepnm.R
import pl.kubag5.cepnm.data.Point
import pl.kubag5.cepnm.viewmodel.PointViewModel
import java.util.Locale

class PointDetailActivity : AppCompatActivity() {

    private val viewModel: PointViewModel by viewModels()
    private var currentPoint: Point? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_point_detail)

        val tvTitle = findViewById<TextView>(R.id.tvTitle)
        val tvCategory = findViewById<TextView>(R.id.tvCategory)
        val tvAddress = findViewById<TextView>(R.id.tvAddress)
        val tvCoordinates = findViewById<TextView>(R.id.tvCoordinates)
        val tvDistance = findViewById<TextView>(R.id.tvDistance)
        val tvDescription = findViewById<TextView>(R.id.tvDescription)
        val btnEdit = findViewById<Button>(R.id.btnEdit)
        val btnDelete = findViewById<Button>(R.id.btnDelete)
        val btnNavigate = findViewById<Button>(R.id.btnNavigate)

        val id = intent.getLongExtra(MainActivity.EXTRA_POINT_ID, -1L)
        if (id == -1L) {
            finish()
            return
        }

        lifecycleScope.launch {
            val p = viewModel.getById(id)
            currentPoint = p
            if (p != null) {
                tvTitle.text = p.title
                tvCategory.text = p.category
                tvAddress.text = p.address ?: getString(R.string.address_not_found)
                tvCoordinates.text = String.format(Locale.getDefault(), "%.5f, %.5f", p.lat, p.lon)
                tvDistance.text = formatDistance(p)
                tvDescription.text = p.description
            }
        }

        btnEdit.setOnClickListener {
            currentPoint?.let {
                val intent = Intent(this, AddEditPointActivity::class.java)
                intent.putExtra("edit_id", it.id)
                intent.putExtra(MainActivity.EXTRA_LAT, it.lat)
                intent.putExtra(MainActivity.EXTRA_LON, it.lon)
                startActivity(intent)
                finish()
            }
        }

        btnDelete.setOnClickListener {
            val prefs = PreferenceManager.getDefaultSharedPreferences(this)
            val confirm = prefs.getBoolean("pref_confirm_delete", true)
            if (confirm) {
                AlertDialog.Builder(this)
                    .setTitle(getString(R.string.delete_point_title))
                    .setMessage(getString(R.string.delete_point_message))
                    .setPositiveButton(getString(R.string.delete)) { _, _ ->
                        performDelete()
                    }
                    .setNegativeButton(getString(R.string.cancel), null)
                    .show()
            } else {
                performDelete()
            }
        }

        btnNavigate.setOnClickListener {
            currentPoint?.let { p ->
                val uri = Uri.parse("geo:${p.lat},${p.lon}?q=${p.lat},${p.lon}(${Uri.encode(p.title)})")
                startActivity(Intent(Intent.ACTION_VIEW, uri))
            }
        }
    }

    private fun performDelete() {
        currentPoint?.let { p ->
            viewModel.delete(p) {
                finish()
            }
        }
    }

    private fun formatDistance(point: Point): String {
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val lastLat = prefs.getString("pref_last_lat", null)?.toDoubleOrNull()
        val lastLon = prefs.getString("pref_last_lon", null)?.toDoubleOrNull()
        if (lastLat == null || lastLon == null) {
            return getString(R.string.unknown_distance)
        }
        val result = FloatArray(1)
        Location.distanceBetween(lastLat, lastLon, point.lat, point.lon, result)
        val meters = result[0].toDouble()
        return if (prefs.getString("pref_units", "km") == "mi") {
            getString(R.string.format_mi, meters / 1609.344)
        } else {
            getString(R.string.format_km, meters / 1000.0)
        }
    }
}
