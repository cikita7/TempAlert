package edu.project.tempalert.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import edu.project.tempalert.data.model.WeeklyForecastItem
import edu.project.tempalert.databinding.ItemWeeklyForecastBinding

class WeeklyForecastAdapter : ListAdapter<WeeklyForecastItem, WeeklyForecastAdapter.ForecastViewHolder>(DiffCallback) {

    class ForecastViewHolder(private val binding: ItemWeeklyForecastBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: WeeklyForecastItem) {
            binding.tvDay.text = item.day
            binding.ivWeatherIcon.setImageResource(item.iconResId)
            binding.tvTempHigh.text = item.tempHigh
            binding.tvTempLow.text = item.tempLow
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ForecastViewHolder {
        val binding = ItemWeeklyForecastBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ForecastViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ForecastViewHolder, position: Int) {
        val currentItem = getItem(position)
        holder.bind(currentItem)
    }

    companion object DiffCallback : DiffUtil.ItemCallback<WeeklyForecastItem>() {
        override fun areItemsTheSame(oldItem: WeeklyForecastItem, newItem: WeeklyForecastItem): Boolean {
            return oldItem.day == newItem.day
        }

        override fun areContentsTheSame(oldItem: WeeklyForecastItem, newItem: WeeklyForecastItem): Boolean {
            return oldItem == newItem
        }
    }
}
