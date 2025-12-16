
package com.example.centsible.ui.analytics

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.toColorInt
import androidx.fragment.app.Fragment
import com.example.centsible.R
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import kotlin.math.absoluteValue

class PieChartFragment : Fragment() {

    private lateinit var pieChart: PieChart

    private var chartType: String = ""
    private var dataMap: Map<String, Double> = emptyMap()
    private var goalMap: Map<String, Pair<Double, Double>> = emptyMap()

    // Custom category colors
    private val categoryToColor = mapOf(
        "Groceries" to "#1F4E79".toColorInt(),
        "Rent" to "#9FE2BF".toColorInt(),
        "Transport" to "#A5BE00".toColorInt(),
        "Entertainment" to "#6FCF97".toColorInt(),
        "Utilities" to "#BB6BD9".toColorInt(),
        "Other" to "#9B51E0".toColorInt()
    )

    // Fallback colors for categories not in the map
    private val fallbackColors = listOf(
        "#F28B82", "#FF9AA2", "#FF8A65", "#FFA07A", "#FFDAB9",
        "#FFF176", "#C2EABD", "#9FE2BF", "#80DEEA", "#B3E5FC",
        "#D7BDE2", "#BB6BD9", "#DA70D6", "#F4C2C2", "#ADCBE3"
    ).map { it.toColorInt() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            chartType = it.getString("chartType") ?: "Chart"
            @Suppress("UNCHECKED_CAST")
            dataMap = it.getSerializable("dataMap") as? HashMap<String, Double> ?: hashMapOf()
            @Suppress("UNCHECKED_CAST")
            goalMap = it.getSerializable("goalMap") as? HashMap<String, Pair<Double, Double>> ?: hashMapOf()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_pie_chart, container, false)
        pieChart = view.findViewById(R.id.pieChart)
        setupPieChart()
        return view
    }

    private fun setupPieChart() {
        val entries = ArrayList<PieEntry>()
        val colors = ArrayList<Int>()

        for ((category, value) in dataMap) {
            val (min, max) = goalMap[category] ?: Pair(0.0, Double.MAX_VALUE)

            val label = when {
                value < min -> "$category (Below Min)"
                value > max -> "$category (Above Max)"
                else -> category
            }
            entries.add(PieEntry(value.toFloat(), label))

            val color = when {
                value < min -> Color.GRAY
                value > max -> Color.RED
                else -> categoryToColor[category]
                    ?: fallbackColors[category.hashCode().absoluteValue % fallbackColors.size]
            }
            colors.add(color)
        }

        val dataSet = PieDataSet(entries, "$chartType Breakdown")
        dataSet.colors = colors
        dataSet.sliceSpace = 2f
        dataSet.valueTextSize = 14f
        dataSet.valueTextColor = Color.BLACK

        val pieData = PieData(dataSet)

        pieChart.data = pieData
        pieChart.description.isEnabled = false
        pieChart.centerText = chartType
        pieChart.setEntryLabelColor(Color.BLACK)
        pieChart.setUsePercentValues(false)
        pieChart.setDrawEntryLabels(true)
        pieChart.setCenterTextSize(18f)
        pieChart.setHoleColor(Color.WHITE)

        val legend = pieChart.legend
        legend.orientation = Legend.LegendOrientation.VERTICAL
        legend.verticalAlignment = Legend.LegendVerticalAlignment.CENTER
        legend.horizontalAlignment = Legend.LegendHorizontalAlignment.RIGHT
        legend.textColor = Color.BLACK
        legend.textSize = 12f

        pieChart.invalidate()
    }

    companion object {
        fun newInstance(
            chartType: String,
            dataMap: Map<String, Double>,
            goalMap: Map<String, Pair<Double, Double>>
        ): PieChartFragment {
            val fragment = PieChartFragment()
            val args = Bundle()
            args.putString("chartType", chartType)
            args.putSerializable("dataMap", HashMap(dataMap))
            args.putSerializable("goalMap", HashMap(goalMap))
            fragment.arguments = args
            return fragment
        }
    }
}
