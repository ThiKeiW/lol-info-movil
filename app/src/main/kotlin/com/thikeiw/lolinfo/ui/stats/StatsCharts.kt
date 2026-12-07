package com.thikeiw.lolinfo.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.patrykandpatrick.vico.compose.pie.PieChart
import com.patrykandpatrick.vico.compose.pie.PieChartHost
import com.patrykandpatrick.vico.compose.pie.PieSize
import com.patrykandpatrick.vico.compose.pie.data.PieChartModelProducer
import com.patrykandpatrick.vico.compose.pie.data.PieValueFormatter
import com.patrykandpatrick.vico.compose.pie.data.pieModel
import com.patrykandpatrick.vico.compose.pie.rememberPieChart
import com.thikeiw.lolinfo.R
import com.thikeiw.lolinfo.ui.skins.GemIcon
import com.thikeiw.lolinfo.ui.skins.rarityGem
import com.thikeiw.lolinfo.ui.theme.MagicTeal

private sealed interface StatsBarIcon {
  data class Gem(val file: String) : StatsBarIcon

  data class Champion(val imageUrl: String) : StatsBarIcon
}

private data class StatsBar(
  val count: Int,
  val contentDescription: String,
  val icon: StatsBarIcon,
)

@Composable
internal fun RarityChartCard(
  title: String,
  buckets: List<StatBucket>,
  color: Color,
) {
  val bars = mutableListOf<StatsBar>()
  for (bucket in buckets) {
    val gemFile = rarityGemFile(bucket.label) ?: continue
    bars +=
      StatsBar(
        count = bucket.count,
        contentDescription = stringResource(rarityRes(bucket.label)),
        icon = StatsBarIcon.Gem(gemFile),
      )
  }
  StatsIconChartCard(title = title, bars = bars, color = color)
}

@Composable
internal fun ChampionChartCard(
  title: String,
  buckets: List<ChampionBucket>,
  color: Color,
) {
  val bars =
    buckets.map { bucket ->
      StatsBar(
        count = bucket.count,
        contentDescription = bucket.name,
        icon = StatsBarIcon.Champion(bucket.imageUrl),
      )
    }
  StatsIconChartCard(title = title, bars = bars, color = color)
}

@Composable
private fun StatsIconChartCard(title: String, bars: List<StatsBar>, color: Color) {
  Card(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(text = title, style = MaterialTheme.typography.titleMedium)
      if (bars.isEmpty()) {
        Text(
          text = stringResource(R.string.stats_chart_empty),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        StatsIconBarChart(bars = bars, color = color)
      }
    }
  }
}

@Composable
private fun StatsIconBarChart(bars: List<StatsBar>, color: Color) {
  BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
    val slotWidth = maxWidth / bars.size.toFloat()
    val iconSize = (slotWidth * 0.55f).coerceIn(22.dp, 36.dp)
    val barWidth = (slotWidth * 0.32f).coerceIn(12.dp, 22.dp)
    val maxCount = bars.maxOf { it.count }.coerceAtLeast(1)

    Row(
      modifier = Modifier.fillMaxWidth().height(200.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.Bottom,
    ) {
      bars.forEach { bar ->
        Column(
          modifier = Modifier.weight(1f),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Bottom,
        ) {
          Text(
            text = bar.count.toString(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Box(
            modifier =
              Modifier.width(barWidth)
                .height((120.dp * (bar.count.toFloat() / maxCount)).coerceAtLeast(4.dp))
                .clip(RoundedCornerShape(6.dp))
                .background(color)
          )
          Spacer(modifier = Modifier.height(8.dp))
          StatsBarIconContent(bar = bar, size = iconSize, color = color)
        }
      }
    }
  }
}

@Composable
private fun StatsBarIconContent(bar: StatsBar, size: Dp, color: Color) {
  when (val icon = bar.icon) {
    is StatsBarIcon.Gem ->
      GemIcon(file = icon.file, contentDescription = bar.contentDescription, size = size)
    is StatsBarIcon.Champion ->
      ChampionIcon(
        imageUrl = icon.imageUrl,
        description = bar.contentDescription,
        size = size,
        color = color,
      )
  }
}

@Composable
private fun ChampionIcon(imageUrl: String, description: String, size: Dp, color: Color) {
  Box(
    modifier =
      Modifier.size(size)
        .clip(CircleShape)
        .background(color.copy(alpha = 0.16f))
        .border(1.dp, color.copy(alpha = 0.6f), CircleShape)
        .semantics { contentDescription = description },
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = description.take(1).uppercase(),
      style = MaterialTheme.typography.labelMedium,
      color = color,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.clearAndSetSemantics {},
    )
    if (imageUrl.isNotBlank()) {
      AsyncImage(
        model = imageUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

private fun rarityGemFile(label: String): String? =
  rarityGem("k" + label.replaceFirstChar { it.uppercaseChar() })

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
