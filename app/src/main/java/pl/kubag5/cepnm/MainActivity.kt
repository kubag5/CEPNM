package pl.kubag5.cepnm

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.preference.PreferenceManager
import com.google.android.material.floatingactionbutton.FloatingActionButton
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.MapEventsOverlay
import pl.kubag5.cepnm.data.Point
import pl.kubag5.cepnm.ui.AddEditPointActivity
import pl.kubag5.cepnm.ui.PointDetailActivity
import pl.kubag5.cepnm.ui.PointListActivity
import pl.kubag5.cepnm.viewmodel.PointViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var map: MapView
    private val viewModel: PointViewModel by viewModels()

    companion object {
        val WARSAW = GeoPoint(52.2297, 21.0122)
        const val EXTRA_POINT_ID = "point_id"
        const val EXTRA_LAT = "lat"
        const val EXTRA_LON = "lon"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().userAgentValue = packageName
        setContentView(R.layout.activity_main)
        map = findViewById(R.id.map)

        map.setMultiTouchControls(true)
        val controller = map.controller
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val keepLast = prefs.getBoolean("pref_keep_last_position", true)
        val defaultZoom = prefs.getInt("pref_default_zoom", 12).toDouble()
        val lastLat = prefs.getString("pref_last_lat", null)?.toDoubleOrNull()
        val lastLon = prefs.getString("pref_last_lon", null)?.toDoubleOrNull()
        val lastZoom = prefs.getString("pref_last_zoom", null)?.toDoubleOrNull()

        val center = if (keepLast && lastLat != null && lastLon != null) {
            GeoPoint(lastLat, lastLon)
        } else {
            WARSAW
        }
        controller.setZoom(if (keepLast && lastZoom != null) lastZoom else defaultZoom)
        controller.setCenter(center)

        val receiver = object : MapEventsReceiver {
            override fun longPressHelper(p: GeoPoint): Boolean {
                val intent = Intent(this@MainActivity, AddEditPointActivity::class.java)
                intent.putExtra(EXTRA_LAT, p.latitude)
                intent.putExtra(EXTRA_LON, p.longitude)
                startActivity(intent)
                return true
            }

            override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                return false
            }
        }

        map.overlays.add(MapEventsOverlay(receiver))

        findViewById<FloatingActionButton>(R.id.fab_add).setOnClickListener {
            val centerPoint = map.mapCenter
            val intent = Intent(this, AddEditPointActivity::class.java)
            intent.putExtra(EXTRA_LAT, centerPoint.latitude)
            intent.putExtra(EXTRA_LON, centerPoint.longitude)
            startActivity(intent)
        }

        findViewById<FloatingActionButton>(R.id.fab_list).setOnClickListener {
            startActivity(Intent(this, PointListActivity::class.java))
        }

        viewModel.points.observe(this) { list ->
            refreshMarkers(list)
        }
    }

    private fun refreshMarkers(points: List<Point>) {
        val overlaysToRemove = map.overlays.filterIsInstance<Marker>()
        overlaysToRemove.forEach { map.overlays.remove(it) }

        points.forEach { p ->
            val marker = Marker(map)
            marker.position = GeoPoint(p.lat, p.lon)
            marker.title = p.title
            val sub = buildString {
                append(p.category)
                if (!p.address.isNullOrBlank()) {
                    append("\n")
                    append(p.address)
                }
            }
            marker.subDescription = sub
            marker.setOnMarkerClickListener { _, _ ->
                val intent = Intent(this, PointDetailActivity::class.java)
                intent.putExtra(EXTRA_POINT_ID, p.id)
                startActivity(intent)
                true
            }
            map.overlays.add(marker)
        }

        map.invalidate()
    }

    override fun onResume() {
        super.onResume()
        map.onResume()
    }

    override fun onPause() {
        super.onPause()
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        if (prefs.getBoolean("pref_keep_last_position", true)) {
            val center = map.mapCenter
            prefs.edit()
                .putString("pref_last_lat", center.latitude.toString())
                .putString("pref_last_lon", center.longitude.toString())
                .putString("pref_last_zoom", map.zoomLevelDouble.toString())
                .apply()
        }
        map.onPause()
    }
}
