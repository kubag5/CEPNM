package pl.kubag5.cepnm.ui

import android.location.Geocoder
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.kubag5.cepnm.MainActivity
import pl.kubag5.cepnm.R
import pl.kubag5.cepnm.data.Point
import pl.kubag5.cepnm.viewmodel.PointViewModel
import java.io.IOException
import java.util.Locale

class AddEditPointActivity : AppCompatActivity() {

    private val viewModel: PointViewModel by viewModels()
    private var editingId: Long? = null
    private var currentPoint: Point? = null
    private var currentLat: Double = MainActivity.WARSAW.latitude
    private var currentLon: Double = MainActivity.WARSAW.longitude
    private var resolvedAddress: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_edit_point)

        val tvLocation = findViewById<TextView>(R.id.tvLocation)
        val tvResolvedAddress = findViewById<TextView>(R.id.tvResolvedAddress)
        val etTitle = findViewById<EditText>(R.id.etTitle)
        val etDesc = findViewById<EditText>(R.id.etDescription)
        val etCategory = findViewById<EditText>(R.id.etCategory)
        val etAddress = findViewById<EditText>(R.id.etAddress)
        val btnSave = findViewById<Button>(R.id.btnSave)

        currentLat = intent.getDoubleExtra(MainActivity.EXTRA_LAT, MainActivity.WARSAW.latitude)
        currentLon = intent.getDoubleExtra(MainActivity.EXTRA_LON, MainActivity.WARSAW.longitude)

        updateLocation(tvLocation, currentLat, currentLon)
        etCategory.setText(getString(R.string.default_category))

        editingId = intent.getLongExtra("edit_id", -1L).takeIf { it != -1L }

        if (editingId != null) {
            lifecycleScope.launch {
                val p = viewModel.getById(editingId!!)
                if (p != null) {
                    currentPoint = p
                    currentLat = p.lat
                    currentLon = p.lon
                    updateLocation(tvLocation, currentLat, currentLon)
                    etTitle.setText(p.title)
                    etDesc.setText(p.description)
                    etCategory.setText(p.category)
                    if (!p.address.isNullOrBlank()) {
                        etAddress.setText(p.address)
                        tvResolvedAddress.text = p.address
                        resolvedAddress = p.address
                    }
                }
            }
        }

        resolveAddress(tvResolvedAddress, etAddress)

        btnSave.setOnClickListener {
            val titleRaw = etTitle.text.toString().trim()
            val desc = etDesc.text.toString().trim()
            val categoryRaw = etCategory.text.toString().trim()
            val addressRaw = etAddress.text.toString().trim()

            val title = if (titleRaw.isBlank()) getString(R.string.no_title) else titleRaw
            val category = if (categoryRaw.isBlank()) getString(R.string.default_category) else categoryRaw
            val address = when {
                addressRaw.isNotBlank() -> addressRaw
                !resolvedAddress.isNullOrBlank() -> resolvedAddress
                else -> null
            }

            val base = currentPoint
            if (base != null) {
                val updated = base.copy(
                    title = title,
                    description = desc,
                    category = category,
                    address = address,
                    lat = currentLat,
                    lon = currentLon
                )
                viewModel.update(updated)
                finish()
            } else {
                val newPoint = Point(
                    title = title,
                    description = desc,
                    lat = currentLat,
                    lon = currentLon,
                    category = category,
                    address = address
                )
                viewModel.insert(newPoint) {
                    finish()
                }
            }
        }
    }

    private fun updateLocation(tvLocation: TextView, lat: Double, lon: Double) {
        tvLocation.text = String.format(Locale.getDefault(), "%.5f, %.5f", lat, lon)
    }

    private fun resolveAddress(tvResolvedAddress: TextView, etAddress: EditText) {
        if (!Geocoder.isPresent()) {
            tvResolvedAddress.text = getString(R.string.address_not_found)
            return
        }
        tvResolvedAddress.text = getString(R.string.address_loading)
        lifecycleScope.launch {
            val addressText = withContext(Dispatchers.IO) {
                try {
                    val geocoder = Geocoder(this@AddEditPointActivity, Locale.getDefault())
                    val results = geocoder.getFromLocation(currentLat, currentLon, 1)
                    results?.firstOrNull()?.getAddressLine(0)
                } catch (e: IOException) {
                    null
                }
            }
            resolvedAddress = addressText
            if (!addressText.isNullOrBlank()) {
                tvResolvedAddress.text = addressText
                if (etAddress.text.isNullOrBlank()) {
                    etAddress.setText(addressText)
                }
            } else {
                if (currentPoint?.address.isNullOrBlank()) {
                    tvResolvedAddress.text = getString(R.string.address_not_found)
                }
            }
        }
    }
}
