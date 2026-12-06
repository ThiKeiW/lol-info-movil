package com.thikeiw.lolinfo.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thikeiw.lolinfo.data.CatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class StatsUiState(
  val stats: CollectionStats = CollectionStats(),
  val hasCatalog: Boolean = false,
)

@HiltViewModel
class StatsViewModel @Inject constructor(repository: CatalogRepository) : ViewModel() {
  val uiState: StateFlow<StatsUiState> =
    combine(repository.observeAllSkins(), repository.observeChampions()) { skins, champions ->
        StatsUiState(
          stats = computeCollectionStats(skins, champions),
          hasCatalog = skins.isNotEmpty() || champions.isNotEmpty(),
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatsUiState(),
      )
}
