package edu.project.tempalert.ui.fragments

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.facebook.shimmer.ShimmerFrameLayout
import edu.project.tempalert.R
import edu.project.tempalert.ui.adapters.WeeklyForecastAdapter
import edu.project.tempalert.viewmodel.WeatherViewModel

class DashboardFragment : Fragment() {

    private val weatherViewModel: WeatherViewModel by activityViewModels()
    private lateinit var shimmerLayout: ShimmerFrameLayout
    private lateinit var mainContentScrollView: ScrollView
    private lateinit var rvWeeklyForecast: RecyclerView
    private lateinit var weeklyForecastAdapter: WeeklyForecastAdapter

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                Log.d("DashboardFragment", "Izin lokasi diberikan.")
                weatherViewModel.fetchWeatherWithLocation(forceRefresh = true)
            } else {
                Log.d("DashboardFragment", "Izin lokasi ditolak.")
                Toast.makeText(
                    requireContext(),
                    "Izin lokasi diperlukan untuk mendapatkan data cuaca.",
                    Toast.LENGTH_LONG
                ).show()
                shimmerLayout.stopShimmer()
                shimmerLayout.visibility = View.GONE
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_dashboard, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        shimmerLayout = view.findViewById(R.id.shimmer_layout)
        mainContentScrollView = view.findViewById(R.id.main_content_scroll_view)

        val tvLocation: TextView = view.findViewById(R.id.tv_location_name)
        val tvTemperature: TextView = view.findViewById(R.id.tv_temperature)
        val tvWeatherDesc: TextView = view.findViewById(R.id.tv_weather_desc)
        val tvHumidity: TextView = view.findViewById(R.id.tv_humidity)
        val tvSuhuStatus: TextView = view.findViewById(R.id.tv_suhu_status)
        val progressBar: ProgressBar = view.findViewById(R.id.progress_bar)
        val tvError: TextView = view.findViewById(R.id.tv_error_message)

        rvWeeklyForecast = view.findViewById(R.id.rv_weekly_forecast)
        rvWeeklyForecast.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        weeklyForecastAdapter = WeeklyForecastAdapter()
        rvWeeklyForecast.adapter = weeklyForecastAdapter

        if (ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {

            weatherViewModel.fetchWeatherWithLocation(forceRefresh = false)
        } else {

            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }

        weatherViewModel.cuacaDetail.observe(viewLifecycleOwner) { cuacaDetail ->
            if (cuacaDetail != null) {
                Log.d("DashboardFragment", "Data cuaca diperbarui dari database: ${cuacaDetail.suhu}")
                val suhuTeks = cuacaDetail.suhu?.toInt()?.toString() ?: "--"
                tvTemperature.text = "$suhuTeks°C"
                tvWeatherDesc.text = cuacaDetail.deskripsiCuaca ?: "Tidak diketahui"
                tvHumidity.text = "${cuacaDetail.kelembaban ?: "--"}%"
                tvError.visibility = View.GONE
            } else {
                Log.d("DashboardFragment", "cuacaDetail dari database adalah null.")
                tvTemperature.text = "--°C"
                tvWeatherDesc.text = "N/A"
                tvHumidity.text = "--%"
            }
        }

        weatherViewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            Log.d("DashboardFragment", "Status isLoading berubah menjadi: $isLoading")
            if (isLoading) {
                shimmerLayout.startShimmer()
                shimmerLayout.visibility = View.VISIBLE
                mainContentScrollView.visibility = View.GONE
                progressBar.visibility = View.GONE
            } else {
                shimmerLayout.stopShimmer()
                shimmerLayout.visibility = View.GONE
                mainContentScrollView.visibility = View.VISIBLE
            }
        }

        weatherViewModel.weeklyForecast.observe(viewLifecycleOwner) { forecastList ->
            Log.d("DashboardFragment", "Data prakiraan mingguan diperbarui. Jumlah item: ${forecastList.size}")
            weeklyForecastAdapter.submitList(forecastList)
        }

        weatherViewModel.lokasi.observe(viewLifecycleOwner) { lokasi ->
            tvLocation.text = lokasi ?: "N/A"
        }

        weatherViewModel.suhuStatus.observe(viewLifecycleOwner) { status ->
            tvSuhuStatus.text = status
            when (status) {
                "Waspada Panas" -> tvSuhuStatus.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.color_panas)
                )
                "Siaga Dingin" -> tvSuhuStatus.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.color_dingin)
                )
                else -> tvSuhuStatus.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.color_normal)
                )
            }
        }

        weatherViewModel.errorMessage.observe(viewLifecycleOwner) { errorMessage ->
            tvError.text = errorMessage ?: ""
            tvError.visibility =
                if (errorMessage.isNullOrEmpty()) View.GONE else View.VISIBLE
        }
    }
}