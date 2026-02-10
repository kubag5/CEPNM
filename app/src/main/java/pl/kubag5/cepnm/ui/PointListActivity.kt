package pl.kubag5.cepnm.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.kubag5.cepnm.MainActivity
import pl.kubag5.cepnm.R
import pl.kubag5.cepnm.io.PointCsv
import pl.kubag5.cepnm.io.PointGpx
import pl.kubag5.cepnm.repository.SortOrder
import pl.kubag5.cepnm.viewmodel.PointViewModel

class PointListActivity : AppCompatActivity() {

    private val viewModel: PointViewModel by viewModels()
    private lateinit var adapter: PointListAdapter
    private lateinit var categorySpinner: Spinner
    private lateinit var sortSpinner: Spinner

    private val createCsv = registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) exportCsv(uri)
    }

    private val createGpx = registerForActivityResult(ActivityResultContracts.CreateDocument("application/gpx+xml")) { uri ->
        if (uri != null) exportGpx(uri)
    }

    private val openCsv = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importCsv(uri)
    }

    private val openGpx = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importGpx(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_point_list)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val etSearch = findViewById<EditText>(R.id.etSearch)
        sortSpinner = findViewById(R.id.spinnerSort)
        categorySpinner = findViewById(R.id.spinnerCategory)
        val recyclerView = findViewById<RecyclerView>(R.id.rvPoints)

        adapter = PointListAdapter { point ->
            val intent = Intent(this, PointDetailActivity::class.java)
            intent.putExtra(MainActivity.EXTRA_POINT_ID, point.id)
            startActivity(intent)
        }

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        etSearch.doAfterTextChanged { text ->
            viewModel.setSearchQuery(text?.toString() ?: "")
        }

        setupSortSpinner()
        setupCategorySpinner()

        viewModel.points.observe(this) { list ->
            adapter.submitList(list)
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.point_list_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            R.id.action_export_csv -> {
                createCsv.launch("points.csv")
                true
            }
            R.id.action_import_csv -> {
                openCsv.launch(arrayOf("text/*", "text/csv", "application/csv"))
                true
            }
            R.id.action_export_gpx -> {
                createGpx.launch("points.gpx")
                true
            }
            R.id.action_import_gpx -> {
                openGpx.launch(arrayOf("application/gpx+xml", "application/xml", "text/xml"))
                true
            }
            R.id.action_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun setupSortSpinner() {
        val sortOptions = listOf(getString(R.string.sort_newest), getString(R.string.sort_title))
        val sortAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, sortOptions)
        sortSpinner.adapter = sortAdapter
        sortSpinner.setSelection(0, false)
        sortSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val order = if (position == 0) SortOrder.NEWEST else SortOrder.TITLE
                viewModel.setSortOrder(order)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                viewModel.setSortOrder(SortOrder.NEWEST)
            }
        }
    }

    private fun setupCategorySpinner() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, mutableListOf<String>())
        categorySpinner.adapter = adapter
        categorySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position == 0) {
                    viewModel.setCategoryFilter(null)
                } else {
                    val value = adapter.getItem(position)
                    viewModel.setCategoryFilter(value)
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                viewModel.setCategoryFilter(null)
            }
        }

        viewModel.categories.observe(this) { list ->
            val items = mutableListOf(getString(R.string.all_categories))
            items.addAll(list)
            val current = categorySpinner.selectedItem as? String
            adapter.clear()
            adapter.addAll(items)
            adapter.notifyDataSetChanged()
            val idx = current?.let { items.indexOf(it) }?.takeIf { it >= 0 } ?: 0
            categorySpinner.setSelection(idx, false)
        }
    }

    private fun exportCsv(uri: Uri) {
        lifecycleScope.launch {
            try {
                val points = viewModel.getAllOnce()
                val data = PointCsv.encode(points)
                val ok = withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(data.toByteArray(Charsets.UTF_8))
                        true
                    } ?: false
                }
                if (ok) {
                    Toast.makeText(this@PointListActivity, getString(R.string.export_success), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@PointListActivity, getString(R.string.io_error), Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@PointListActivity, getString(R.string.io_error), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun exportGpx(uri: Uri) {
        lifecycleScope.launch {
            try {
                val points = viewModel.getAllOnce()
                val data = PointGpx.encode(points)
                val ok = withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(data.toByteArray(Charsets.UTF_8))
                        true
                    } ?: false
                }
                if (ok) {
                    Toast.makeText(this@PointListActivity, getString(R.string.export_success), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@PointListActivity, getString(R.string.io_error), Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@PointListActivity, getString(R.string.io_error), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun importCsv(uri: Uri) {
        lifecycleScope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.readText().orEmpty()
                }
                val points = PointCsv.decode(text)
                viewModel.insertAll(points) {
                    Toast.makeText(this@PointListActivity, getString(R.string.import_success), Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@PointListActivity, getString(R.string.parse_error), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun importGpx(uri: Uri) {
        lifecycleScope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.readText().orEmpty()
                }
                val points = PointGpx.decode(text)
                viewModel.insertAll(points) {
                    Toast.makeText(this@PointListActivity, getString(R.string.import_success), Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@PointListActivity, getString(R.string.parse_error), Toast.LENGTH_SHORT).show()
            }
        }
    }
}
