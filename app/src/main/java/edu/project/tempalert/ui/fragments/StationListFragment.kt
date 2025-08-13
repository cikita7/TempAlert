package edu.project.tempalert.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import edu.project.tempalert.R
import edu.project.tempalert.viewmodel.BmkgLocation
import edu.project.tempalert.viewmodel.WeatherViewModel

class StationListFragment : Fragment(), StationAdapter.OnItemClickListener {

    private val weatherViewModel: WeatherViewModel by activityViewModels()
    private lateinit var stationAdapter: StationAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var searchView: SearchView

    private lateinit var tvSelectedLocation: TextView
    private lateinit var tvSelectedTemperature: TextView
    private lateinit var tvSelectedWeatherDesc: TextView
    private lateinit var tvSelectedHumidity: TextView
    private lateinit var selectedWeatherContainer: View
    private lateinit var selectedWeatherProgressBar: ProgressBar
    private lateinit var tvErrorMessage: TextView
    private lateinit var ivDismissPreview: ImageView

    private var specificLocationsList: List<BmkgLocation> = emptyList()
    private var allLocationsList: List<BmkgLocation> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_station_list, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.rv_stations)
        searchView = view.findViewById(R.id.search_view_station)
        tvSelectedLocation = view.findViewById(R.id.tv_selected_location)
        tvSelectedTemperature = view.findViewById(R.id.tv_selected_temperature)
        tvSelectedWeatherDesc = view.findViewById(R.id.tv_selected_weather_desc)
        tvSelectedHumidity = view.findViewById(R.id.tv_selected_humidity)
        selectedWeatherContainer = view.findViewById(R.id.selected_weather_container)
        selectedWeatherProgressBar = view.findViewById(R.id.selected_weather_progress_bar)
        tvErrorMessage = view.findViewById(R.id.tv_station_error_message)
        ivDismissPreview = view.findViewById(R.id.iv_dismiss_preview)

        selectedWeatherContainer.visibility = View.GONE

        stationAdapter = StationAdapter(this)
        recyclerView.adapter = stationAdapter
        // Perbaikan: Mengubah GridLayoutManager menjadi LinearLayoutManager
        recyclerView.layoutManager = LinearLayoutManager(context)

        weatherViewModel.specificLocations.observe(viewLifecycleOwner) { specificLocations ->
            specificLocationsList = specificLocations
            allLocationsList = weatherViewModel.allBmkgLocations.value ?: emptyList()
            stationAdapter.setStations(specificLocationsList, allLocationsList)
        }

        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                filterStations(query)
                searchView.clearFocus()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                filterStations(newText)
                return true
            }
        })

        ivDismissPreview.setOnClickListener {
            selectedWeatherContainer.visibility = View.GONE
        }

        weatherViewModel.lokasiStation.observe(viewLifecycleOwner) { lokasi ->
            tvSelectedLocation.text = lokasi ?: "Lokasi Tidak Dikenal"
        }

        weatherViewModel.cuacaStation.observe(viewLifecycleOwner) { cuaca ->
            if (cuaca != null) {
                selectedWeatherContainer.visibility = View.VISIBLE
                selectedWeatherProgressBar.visibility = View.GONE
                val suhuTeks = cuaca.suhu?.toInt()?.toString() ?: "--"
                tvSelectedTemperature.text = getString(R.string.temperature_format, suhuTeks)
                tvSelectedWeatherDesc.text = cuaca.deskripsiCuaca ?: "Tidak diketahui"
                tvSelectedHumidity.text = getString(R.string.humidity_format, cuaca.kelembaban?.toString() ?: "--")
                tvErrorMessage.visibility = View.GONE
            } else {
                selectedWeatherContainer.visibility = View.GONE
            }
        }

        weatherViewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            selectedWeatherProgressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
            if (isLoading) {
                selectedWeatherContainer.visibility = View.VISIBLE
            }
        }

        weatherViewModel.errorMessage.observe(viewLifecycleOwner) { message ->
            tvErrorMessage.text = message ?: ""
            tvErrorMessage.visibility = if (message.isNullOrEmpty()) View.GONE else View.VISIBLE
        }
    }

    private fun filterStations(query: String?) {
        val filteredList = if (query.isNullOrEmpty()) {
            specificLocationsList
        } else {
            specificLocationsList.filter {
                it.namaWilayah.contains(query, true)
            }
        }
        stationAdapter.setStations(filteredList, allLocationsList)
    }

    override fun onItemClick(bmkgLocation: BmkgLocation) {
        selectedWeatherContainer.visibility = View.VISIBLE
        selectedWeatherProgressBar.visibility = View.VISIBLE
        tvErrorMessage.visibility = View.GONE
        weatherViewModel.fetchWeatherByStation(bmkgLocation.kodeWilayah, bmkgLocation.namaWilayah)
    }
}
