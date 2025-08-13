package edu.project.tempalert.ui.fragments

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import edu.project.tempalert.R
import edu.project.tempalert.model.HealthTip

class HealthTipsAdapter : RecyclerView.Adapter<HealthTipsAdapter.HealthTipViewHolder>() {

    private var tips: List<HealthTip> = emptyList()

    fun setTips(newTips: List<HealthTip>) {
        this.tips = newTips
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HealthTipViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_health_tip, parent, false)
        return HealthTipViewHolder(view)
    }

    override fun onBindViewHolder(holder: HealthTipViewHolder, position: Int) {
        val tip = tips[position]
        holder.bind(tip)
    }

    override fun getItemCount(): Int = tips.size

    class HealthTipViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val titleTextView: TextView = itemView.findViewById(R.id.tv_tip_title)
        private val descriptionTextView: TextView = itemView.findViewById(R.id.tv_tip_description)

        fun bind(tip: HealthTip) {
            titleTextView.text = tip.title
            descriptionTextView.text = tip.description
        }
    }
}