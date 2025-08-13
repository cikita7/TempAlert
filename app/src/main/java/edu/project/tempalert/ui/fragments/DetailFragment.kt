package edu.project.tempalert.ui.fragments

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import edu.project.tempalert.R
import edu.project.tempalert.databinding.FragmentDetailBinding
import edu.project.tempalert.viewmodel.CuacaDetailAnomali
import edu.project.tempalert.viewmodel.WeatherViewModel
import java.text.SimpleDateFormat
import java.util.*

class DetailFragment : Fragment() {

    private var _binding: FragmentDetailBinding? = null
    private val binding get() = _binding!!

    private val weatherViewModel: WeatherViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        weatherViewModel.cuacaHarian.observe(viewLifecycleOwner) { cuacaAnomaliList ->
            if (cuacaAnomaliList.isNullOrEmpty()) {
                binding.lineChartSuhu.visibility = View.GONE
                binding.tvNoDataSuhu.visibility = View.VISIBLE
                binding.lineChartAnomali.visibility = View.GONE
                binding.tvNoDataAnomali.visibility = View.VISIBLE
            } else {
                binding.lineChartSuhu.visibility = View.VISIBLE
                binding.tvNoDataSuhu.visibility = View.GONE
                binding.lineChartAnomali.visibility = View.VISIBLE
                binding.tvNoDataAnomali.visibility = View.GONE

                val labels = cuacaAnomaliList.map {
                    it.cuacaDetail.jamCuaca?.let { jamStr ->
                        try {
                            val possibleFormats = listOf(
                                "yyyy-MM-dd HH:mm:ss",
                                "yyyy-MM-dd'T'HH:mm:ssXXX",
                                "yyyy-MM-dd'T'HH:mm:ss"
                            )
                            var date: Date? = null
                            for (fmt in possibleFormats) {
                                try {
                                    date = SimpleDateFormat(fmt, Locale.getDefault()).parse(jamStr)
                                    if (date != null) break
                                } catch (_: Exception) { }
                            }
                            if (date != null) {
                                val hari = SimpleDateFormat("EEE", Locale("id")).format(date)
                                val jam = SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
                                "$hari\n$jam"
                            } else {
                                jamStr
                            }
                        } catch (e: Exception) {
                            jamStr
                        }
                    } ?: ""
                }
                setupSuhuChart(cuacaAnomaliList, labels)
                setupAnomaliChart(cuacaAnomaliList, labels)
            }
        }

        weatherViewModel.errorMessage.observe(viewLifecycleOwner) { errorMsg ->
            if (!errorMsg.isNullOrBlank()) {
            }
        }
    }

    private fun getChartTextColor(context: Context): Int {
        val nightModeFlags = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return if (nightModeFlags == Configuration.UI_MODE_NIGHT_YES) {

            ContextCompat.getColor(context, R.color.white)
        } else {

            ContextCompat.getColor(context, R.color.gray_600)
        }
    }

    private fun addDaySeparators(labels: List<String>, xAxis: XAxis) {
        val chartTextColor = getChartTextColor(requireContext())
        val uniqueDays = labels.map { it.split("\n").firstOrNull()?.substring(0, 3) ?: "" }
        var lastDay = uniqueDays.firstOrNull()
        uniqueDays.forEachIndexed { index, day ->
            if (day != lastDay) {
                val limitLine = LimitLine(index.toFloat() - 0.5f, "")
                limitLine.lineWidth = 1f
                limitLine.lineColor = chartTextColor
                xAxis.addLimitLine(limitLine)
                lastDay = day
            }
        }
    }

    private fun setupSuhuChart(cuacaAnomaliList: List<CuacaDetailAnomali>, labels: List<String>) {
        val entries = cuacaAnomaliList.mapIndexed { index, data ->
            Entry(index.toFloat(), data.cuacaDetail.suhu?.toFloat() ?: 0f)
        }

        val dataSet = LineDataSet(entries, "Suhu (°C)").apply {
            color = ContextCompat.getColor(requireContext(), R.color.teal_700)
            lineWidth = 2f
            setDrawValues(false)
            setDrawCircles(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        binding.lineChartSuhu.data = LineData(dataSet)
        binding.lineChartSuhu.apply {
            val chartTextColor = getChartTextColor(requireContext())

            description.isEnabled = true
            description.text = "Suhu per jam berdasarkan prakiraan BMKG"
            description.textColor = chartTextColor
            description.textSize = 10f

            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.granularity = 1f
            xAxis.setDrawGridLines(false)
            xAxis.labelRotationAngle = -45f
            xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            xAxis.textColor = chartTextColor
            addDaySeparators(labels, xAxis)

            axisLeft.textColor = chartTextColor
            axisLeft.setDrawGridLines(true)
            axisLeft.gridColor = chartTextColor
            axisLeft.axisMinimum = 0f
            axisRight.isEnabled = false

            legend.textColor = chartTextColor
            legend.isEnabled = true

            setTouchEnabled(true)
            isDragEnabled = true
            setScaleEnabled(true)
            invalidate()
        }
    }

    private fun setupAnomaliChart(cuacaAnomaliList: List<CuacaDetailAnomali>, labels: List<String>) {
        val entries = cuacaAnomaliList.mapIndexed { index, data ->
            Entry(index.toFloat(), data.anomaliSuhu.toFloat())
        }

        val dataSet = LineDataSet(entries, "Anomali Suhu (°C)").apply {
            color = ContextCompat.getColor(requireContext(), R.color.red)
            lineWidth = 2f
            setDrawValues(false)
            setDrawCircles(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        val chartTextColor = getChartTextColor(requireContext())

        val limitLine = LimitLine(0f, "Suhu Rata-rata Harian").apply {
            lineWidth = 2f
            textColor = chartTextColor
            lineColor = chartTextColor
            labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
            enableDashedLine(10f, 5f, 0f)
        }

        binding.lineChartAnomali.data = LineData(dataSet)
        binding.lineChartAnomali.apply {
            description.isEnabled = true
            description.text = "Penyimpangan suhu dari rata-rata harian"
            description.textColor = chartTextColor
            description.textSize = 10f

            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.granularity = 1f
            xAxis.setDrawGridLines(false)
            xAxis.labelRotationAngle = -45f
            xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            xAxis.textColor = chartTextColor
            addDaySeparators(labels, xAxis)

            axisLeft.textColor = chartTextColor
            axisLeft.setDrawGridLines(true)
            axisLeft.gridColor = chartTextColor
            axisLeft.addLimitLine(limitLine)
            axisRight.isEnabled = false

            legend.textColor = chartTextColor
            legend.isEnabled = true

            setTouchEnabled(true)
            isDragEnabled = true
            setScaleEnabled(true)
            invalidate()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}