package pl.kubag5.cepnm.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import pl.kubag5.cepnm.R
import pl.kubag5.cepnm.data.Point
import java.util.Locale

class PointListAdapter(private val onClick: (Point) -> Unit) :
    ListAdapter<Point, PointListAdapter.PointViewHolder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PointViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_point, parent, false)
        return PointViewHolder(view, onClick)
    }

    override fun onBindViewHolder(holder: PointViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class PointViewHolder(itemView: View, private val onClick: (Point) -> Unit) :
        RecyclerView.ViewHolder(itemView) {

        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvCategory: TextView = itemView.findViewById(R.id.tvCategory)
        private val tvAddress: TextView = itemView.findViewById(R.id.tvAddress)
        private var current: Point? = null

        init {
            itemView.setOnClickListener {
                current?.let(onClick)
            }
        }

        fun bind(point: Point) {
            current = point
            tvTitle.text = point.title
            tvCategory.text = point.category
            val addressText = if (!point.address.isNullOrBlank()) {
                point.address!!
            } else {
                String.format(Locale.getDefault(), "%.5f, %.5f", point.lat, point.lon)
            }
            tvAddress.text = addressText
        }
    }

    companion object {
        private val Diff = object : DiffUtil.ItemCallback<Point>() {
            override fun areItemsTheSame(oldItem: Point, newItem: Point): Boolean {
                return oldItem.id == newItem.id
            }

            override fun areContentsTheSame(oldItem: Point, newItem: Point): Boolean {
                return oldItem == newItem
            }
        }
    }
}
