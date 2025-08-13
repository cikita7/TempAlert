package edu.project.tempalert.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import edu.project.tempalert.R
import edu.project.tempalert.viewmodel.WeatherViewModel

class TipsFragment : Fragment() {

    private val weatherViewModel: WeatherViewModel by activityViewModels()
    private lateinit var tipsAdapter: HealthTipsAdapter
    private lateinit var rvHealthTips: RecyclerView
    private lateinit var tvTipsTitle: TextView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_tips, container, false)
        rvHealthTips = view.findViewById(R.id.rv_health_tips)
        tvTipsTitle = view.findViewById(R.id.tv_tips_title)
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tipsAdapter = HealthTipsAdapter()
        rvHealthTips.layoutManager = LinearLayoutManager(context)
        rvHealthTips.adapter = tipsAdapter

        weatherViewModel.healthTips.observe(viewLifecycleOwner) { tips ->
            tipsAdapter.setTips(tips)
        }

        weatherViewModel.suhuStatus.observe(viewLifecycleOwner) { status ->
            tvTipsTitle.text = when (status) {
                "Waspada Panas" -> "Tips Kesehatan Saat Cuaca Panas"
                "Siaga Dingin" -> "Tips Kesehatan Saat Cuaca Dingin"
                else -> "Tips Kesehatan Umum"
            }
        }
    }
}