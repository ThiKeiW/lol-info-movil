package com.thikeiw.lolinfo.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.thikeiw.lolinfo.R
import com.thikeiw.lolinfo.ui.account.ProfileScreen
import com.thikeiw.lolinfo.ui.champions.ChampionsScreen
import com.thikeiw.lolinfo.ui.stats.StatsScreen

private const val TAB_STATS = 0
private const val TAB_HOME = 1
private const val TAB_PROFILE = 2

@Composable
fun MainScreen(
  onChampionClick: (String) -> Unit,
  onFavoritesClick: () -> Unit,
  onOwnedClick: () -> Unit,
) {
  var selectedTab by rememberSaveable { mutableIntStateOf(TAB_HOME) }
  val stateHolder = rememberSaveableStateHolder()

  BackHandler(enabled = selectedTab != TAB_HOME) { selectedTab = TAB_HOME }

  Scaffold(
    bottomBar = {
      NavigationBar {
        NavigationBarItem(
          selected = selectedTab == TAB_STATS,
          onClick = { selectedTab = TAB_STATS },
          icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
          label = { Text(stringResource(R.string.nav_stats)) },
        )
        NavigationBarItem(
          selected = selectedTab == TAB_HOME,
          onClick = { selectedTab = TAB_HOME },
          icon = { Icon(Icons.Default.Home, contentDescription = null) },
          label = { Text(stringResource(R.string.nav_home)) },
        )
        NavigationBarItem(
          selected = selectedTab == TAB_PROFILE,
          onClick = { selectedTab = TAB_PROFILE },
          icon = { Icon(Icons.Default.Person, contentDescription = null) },
          label = { Text(stringResource(R.string.nav_profile)) },
        )
      }
    }
  ) { innerPadding ->
    Box(
      modifier =
        Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)
    ) {
      stateHolder.SaveableStateProvider(selectedTab) {
        when (selectedTab) {
          TAB_STATS -> StatsScreen()
          TAB_PROFILE -> ProfileScreen()
          else ->
            ChampionsScreen(
              onChampionClick = onChampionClick,
              onFavoritesClick = onFavoritesClick,
              onOwnedClick = onOwnedClick,
            )
        }
      }
    }
  }
}
