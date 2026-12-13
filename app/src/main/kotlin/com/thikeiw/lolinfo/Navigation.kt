package com.thikeiw.lolinfo

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.thikeiw.lolinfo.ui.championdetail.ChampionDetailScreen
import com.thikeiw.lolinfo.ui.main.MainScreen
import com.thikeiw.lolinfo.ui.skins.FavoriteSkinsScreen
import com.thikeiw.lolinfo.ui.skins.OwnedSkinsScreen

@Composable
fun MainNavigation() {
  val backStack = rememberNavBackStack(Champions)
  // Evita que un doble toque rápido en las flechas de la UI vacíe la pila y cierre la app.
  val popBackStack = { if (backStack.size > 1) backStack.removeLastOrNull() }

  NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    entryProvider =
      entryProvider {
        entry<Champions> {
          MainScreen(
            onChampionClick = { championId -> backStack.add(ChampionDetail(championId)) },
            onFavoritesClick = { backStack.add(FavoriteSkins) },
            onOwnedClick = { backStack.add(OwnedSkins) },
          )
        }
        entry<ChampionDetail> { key ->
          ChampionDetailScreen(
            championId = key.championId,
            onBack = popBackStack,
          )
        }
        entry<FavoriteSkins> {
          FavoriteSkinsScreen(onBack = popBackStack)
        }
        entry<OwnedSkins> {
          OwnedSkinsScreen(onBack = popBackStack)
        }
      },
  )
}
