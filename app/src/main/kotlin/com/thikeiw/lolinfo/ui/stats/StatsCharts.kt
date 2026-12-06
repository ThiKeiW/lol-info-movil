package com.thikeiw.lolinfo.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLabelComponent
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.columnModel
import com.patrykandpatrick.vico.compose.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.Insets
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.patrykandpatrick.vico.compose.pie.PieChart
import com.patrykandpatrick.vico.compose.pie.PieChartHost
import com.patrykandpatrick.vico.compose.pie.PieSize
import com.patrykandpatrick.vico.compose.pie.data.PieChartModelProducer
import com.patrykandpatrick.vico.compose.pie.data.PieValueFormatter
import com.patrykandpatrick.vico.compose.pie.data.pieModel
import com.patrykandpatrick.vico.compose.pie.rememberPieChart
import com.thikeiw.lolinfo.R
import com.thikeiw.lolinfo.ui.theme.MagicTeal
import kotlin.math.roundToInt

@Composable
internal fun StatsChartCard(
  title: String,
  labels: List<String>,
  values: List<Int>,
  color: Color,
) {
  Card(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(text = title, style = MaterialTheme.typography.titleMedium)
      if (labels.isEmpty() || values.isEmpty()) {
        Text(
          text = stringResource(R.string.stats_chart_empty),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        StatsBarChart(labels = labels, values = values, color = color)
      }
    }
  }
}

@Composable
private fun StatsBarChart(labels: List<String>, values: List<Int>, color: Color) {
  val modelProducer = remember { CartesianChartModelProducer() }
  val labelKey = remember { ExtraStore.Key<List<String>>() }

  LaunchedEffect(labels, values) {
    modelProducer.runTransaction {
      columnModel { series(values) }
      extras { it[labelKey] = labels }
    }
  }

  val bottomFormatter = remember(labelKey) {
    CartesianValueFormatter { context, x, _ ->
      context.model.extraStore[labelKey].getOrNull(x.roundToInt()).orEmpty()
    }
  }
  val startFormatter = remember {
    CartesianValueFormatter { _, value, _ -> value.roundToInt().toString() }
  }
  val axisLabel = rememberAxisLabelComponent(
    style =
      MaterialTheme.typography.labelSmall.copy(
        fontSize = 9.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      ),
    lineCount = 1,
    overflow = TextOverflow.Visible,
    margins = Insets(horizontal = 1.dp),
    padding = Insets.Zero,
  )

  val vicoTheme = rememberM3VicoTheme()
  ProvideVicoTheme(vicoTheme) {
    val columnComponent = rememberLineComponent(fill = Fill(color), thickness = 18.dp)
    CartesianChartHost(
      chart =
        rememberCartesianChart(
          rememberColumnCartesianLayer(
            ColumnCartesianLayer.ColumnProvider.series(columnComponent)
          ),
          startAxis = VerticalAxis.rememberStart(valueFormatter = startFormatter),
          bottomAxis =
            HorizontalAxis.rememberBottom(
              label = axisLabel,
              itemPlacer = remember { HorizontalAxis.ItemPlacer.aligned() },
              valueFormatter = bottomFormatter,
            ),
        ),
      modelProducer = modelProducer,
      modifier = Modifier.fillMaxWidth().height(220.dp),
      scrollState = rememberVicoScrollState(scrollEnabled = false),
    )
  }
}

@Composable
internal fun ChampionDonutChart(covered: Int, missing: Int, centerText: String) {
  if (covered + missing == 0) return

  val modelProducer = remember { PieChartModelProducer() }
  LaunchedEffect(covered, missing) {
    modelProducer.runTransaction { pieModel { series(covered, missing) } }
  }

  val vicoTheme = rememberM3VicoTheme()
  val missingColor = MaterialTheme.colorScheme.surfaceVariant
  ProvideVicoTheme(vicoTheme) {
    Box(
      modifier = Modifier.fillMaxWidth().height(200.dp),
      contentAlignment = Alignment.Center,
    ) {
      PieChartHost(
        chart =
          rememberPieChart(
            sliceProvider =
              PieChart.SliceProvider.series(
                PieChart.Slice(fill = Fill(MagicTeal)),
                PieChart.Slice(fill = Fill(missingColor)),
              ),
            innerSize = PieSize.Inner.fixed(76.dp),
            spacing = 4.dp,
            valueFormatter = PieValueFormatter { _, value, _ -> value.toInt().toString() },
          ),
        modelProducer = modelProducer,
        modifier = Modifier.fillMaxSize(),
      )
      Text(
        text = centerText,
        style = MaterialTheme.typography.titleMedium,
      )
    }
  }
}
