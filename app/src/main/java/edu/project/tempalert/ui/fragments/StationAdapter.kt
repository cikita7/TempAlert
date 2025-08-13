package edu.project.tempalert.ui.fragments

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import edu.project.tempalert.R
import edu.project.tempalert.viewmodel.BmkgLocation

class StationAdapter(private val listener: OnItemClickListener) : RecyclerView.Adapter<StationAdapter.StationViewHolder>() {

    interface OnItemClickListener {
        fun onItemClick(bmkgLocation: BmkgLocation)
    }

    private var stations: List<BmkgLocation> = emptyList()
    private var allBmkgLocations: List<BmkgLocation> = emptyList()

    fun setStations(newStations: List<BmkgLocation>, allLocations: List<BmkgLocation>) {
        this.stations = newStations
        this.allBmkgLocations = allLocations
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StationViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_station, parent, false)
        return StationViewHolder(view)
    }

    override fun onBindViewHolder(holder: StationViewHolder, position: Int) {
        val station = stations[position]
        holder.bind(station, listener, allBmkgLocations)
    }

    override fun getItemCount(): Int = stations.size

    class StationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val stationNameTextView: TextView = itemView.findViewById(R.id.tv_station_name)

        fun bind(station: BmkgLocation, listener: OnItemClickListener, allLocations: List<BmkgLocation>) {
            val fullLocationName = buildFullStationName(station, allLocations)
            stationNameTextView.text = fullLocationName
            itemView.setOnClickListener {
                listener.onItemClick(station)
            }
        }

        private fun buildFullStationName(location: BmkgLocation, allLocations: List<BmkgLocation>): String {
            val parts = mutableListOf<String>()
            val addedNames = mutableSetOf<String>()

            parts.add(location.namaWilayah)
            addedNames.add(location.namaWilayah)

            location.kodeKecamatan?.let { kecKode ->
                val kecamatan = allLocations.find { it.kodeWilayah == kecKode }
                if (kecamatan != null && addedNames.add(kecamatan.namaWilayah)) {
                    parts.add(kecamatan.namaWilayah)
                }
            }

            location.kodeKabupaten?.let { kabKode ->
                val kabupaten = allLocations.find { it.kodeWilayah == kabKode }
                if (kabupaten != null && addedNames.add(kabupaten.namaWilayah)) {
                    parts.add(kabupaten.namaWilayah)
                }
            }

            location.kodeProvinsi?.let { provKode ->
                val provinsi = allLocations.find { it.kodeWilayah == provKode }
                if (provinsi != null && addedNames.add(provinsi.namaWilayah)) {
                    parts.add(provinsi.namaWilayah)
                }
            }

            return parts.joinToString(", ")
        }
    }
}