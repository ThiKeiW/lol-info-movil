package com.thikeiw.lolinfo.ui.stats

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thikeiw.lolinfo.R
import com.thikeiw.lolinfo.ui.theme.Gold
import com.thikeiw.lolinfo.ui.theme.LoLSkinScopeTheme
import com.thikeiw.lolinfo.ui.theme.MagicTeal
import java.text.NumberFormat

@Composable
fun StatsScreen(viewModel: StatsViewModel = hiltViewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  StatsContent(uiState = uiState)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StatsContent(uiState: StatsUiState) {
  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(stringResource(R.string.stats_title))
            Text(
              text = stringResource(R.string.stats_subtitle),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
      )
    }
  ) { innerPadding ->
    if (uiState.isLoading) {
      Box(modifier = Modifier.padding(innerPadding).fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
      return@Scaffold
    }

    if (!uiState.hasCatalog) {
      StatsEmptyState(modifier = Modifier.padding(innerPadding).fillMaxSize())
      return@Scaffold
    }

    val stats = uiState.stats
    LazyColumn(
      modifier = Modifier.padding(innerPadding).fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item { CompletionCard(stats) }
      item { SummaryRow(stats) }
      item {
        RarityChartCard(
          title = stringResource(R.string.stats_rarity_title),
          buckets = stats.rarity,
          color = Gold,
        )
      }
      item { ChampionCoverageCard(stats.roleCoverage) }
      item {
        ChampionChartCard(
          title = stringResource(R.string.stats_champions_title),
          buckets = stats.champions,
          color = MagicTeal,
        )
      }
    }
  }
}

@Composable
private fun StatsEmptyState(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier.padding(32.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(
      imageVector = Icons.Default.BarChart,
      contentDescription = null,
      modifier = Modifier.size(48.dp),
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = stringResource(R.string.stats_empty_title),
      style = MaterialTheme.typography.titleMedium,
    )
    Text(
      text = stringResource(R.string.stats_empty_body),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun CompletionCard(stats: CollectionStats) {
  Card(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = stringResource(R.string.stats_completion),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = stringResource(R.string.stats_owned_skins, stats.ownedSkins, stats.totalSkins),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = stringResource(R.string.stats_completion_value, stats.completionPercent),
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      LinearProgressIndicator(
        progress = { stats.completionFraction },
        modifier = Modifier.fillMaxWidth().clip(CircleShape),
      )
    }
  }
}

@Composable
private fun SummaryRow(stats: CollectionStats) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    SummaryCard(
      label = stringResource(R.string.stats_owned),
      value = stats.ownedSkins.toString(),
      modifier = Modifier.weight(1f),
    )
    ValueCard(stats = stats, modifier = Modifier.weight(2f))
  }
}

@Composable
private fun SummaryCard(label: String, value: String, modifier: Modifier = Modifier) {
  Card(modifier = modifier) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Text(text = value, style = MaterialTheme.typography.titleLarge)
    }
  }
}

@Composable
private fun ValueCard(stats: CollectionStats, modifier: Modifier = Modifier) {
  val numberFormat = NumberFormat.getIntegerInstance()
  Card(modifier = modifier) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = stringResource(R.string.stats_estimated_value),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = stringResource(R.string.stats_value_rp, numberFormat.format(stats.ownedRp)),
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.weight(1f),
          maxLines = 1,
        )
        Text(
          text = stringResource(R.string.stats_value_me, numberFormat.format(stats.ownedMe)),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f),
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun ChampionCoverageCard(coverage: List<RoleCoverage>) {
  var selectedRole by rememberSaveable { mutableStateOf<String?>(null) }
  val current = coverage.firstOrNull { it.role == selectedRole } ?: coverage.firstOrNull()
  Card(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = stringResource(R.string.stats_coverage_title),
        style = MaterialTheme.typography.titleMedium,
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item(key = "all") {
          FilterChip(
            selected = selectedRole == null,
            onClick = { selectedRole = null },
            label = { Text(stringResource(R.string.stats_role_all)) },
          )
        }
        items(
          items = coverage.filter { it.role != null },
          key = { it.role.orEmpty() },
        ) { item ->
          FilterChip(
            selected = selectedRole == item.role,
            onClick = { selectedRole = item.role },
            label = { Text(stringResource(roleTagRes(item.role))) },
          )
        }
      }
      if (current == null || current.total == 0) {
        Text(
          text = stringResource(R.string.stats_chart_empty),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        ChampionDonutChart(
          covered = current.owned,
          missing = current.missing,
          centerText =
            stringResource(R.string.stats_champions_value, current.owned, current.total),
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          CoverageLegend(
            color = MagicTeal,
            text = stringResource(R.string.stats_coverage_with_skins, current.owned),
          )
          CoverageLegend(
            color = MaterialTheme.colorScheme.surfaceVariant,
            text = stringResource(R.string.stats_coverage_without_skins, current.missing),
          )
        }
      }
    }
  }
}

@Composable
private fun CoverageLegend(color: Color, text: String) {
  Row(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        Modifier.size(10.dp).clip(CircleShape).background(color)
    )
    Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@StringRes
private fun roleTagRes(role: String?): Int =
  when (role) {
    "fighter" -> R.string.tag_fighter
    "tank" -> R.string.tag_tank
    "mage" -> R.string.tag_mage
    "marksman" -> R.string.tag_marksman
    "assassin" -> R.string.tag_assassin
    "support" -> R.string.tag_support
    else -> R.string.stats_role_all
  }

@StringRes
internal fun rarityRes(key: String): Int =
  when (key) {
    "legendary" -> R.string.skin_rarity_legendary
    "mythic" -> R.string.skin_rarity_mythic
    "epic" -> R.string.skin_rarity_epic
    "rare" -> R.string.skin_rarity_rare
    "transcendent" -> R.string.skin_rarity_transcendent
    "ultimate" -> R.string.skin_rarity_ultimate
    "exalted" -> R.string.skin_rarity_exalted
    RARITY_NONE -> R.string.stats_rarity_none
    else -> R.string.skin_rarity_other
  }

@Preview(showBackground = true)
@Composable
private fun StatsContentPreview() {
  LoLSkinScopeTheme {
    StatsContent(
      uiState =
        StatsUiState(
          hasCatalog = true,
          stats =
            CollectionStats(
              totalSkins = 120,
              ownedSkins = 37,
              totalChampions = 168,
              ownedChampions = 21,
              ownedRp = 48_600,
              ownedMe = 1_250,
              rarity =
                listOf(
                  StatBucket("epic", 18),
                  StatBucket("legendary", 9),
                  StatBucket("mythic", 5),
                  StatBucket("transcendent", 3),
                  StatBucket("ultimate", 2),
                  StatBucket("exalted", 1),
                  StatBucket("other", 1),
                ),
              champions =
                listOf(
                  ChampionBucket("Ahri", "Ahri", 7, ""),
                  ChampionBucket("Lux", "Lux", 5, ""),
                  ChampionBucket("Aatrox", "Aatrox", 3, ""),
                  ChampionBucket("Mordekaiser", "Mordekaiser", 2, ""),
                  ChampionBucket("Renata Glasc", "Renata Glasc", 1, ""),
                ),
              roleCoverage =
                listOf(
                  RoleCoverage(null, 21, 168),
                  RoleCoverage("fighter", 8, 42),
                  RoleCoverage("tank", 4, 28),
                  RoleCoverage("mage", 7, 34),
                  RoleCoverage("marksman", 3, 25),
                  RoleCoverage("assassin", 4, 22),
                  RoleCoverage("support", 3, 17),
                ),
            ),
        )
    )
  }
}
