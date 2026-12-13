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
  val isLoading: Boolean = false,
)

@HiltViewModel
class StatsViewModel @Inject constructor(repository: CatalogRepository) : ViewModel() {
  val uiState: StateFlow<StatsUiState> =
    combine(
        repository.observeAllSkins(),
        repository.observeChampions(),
        repository.observeCatalogLocalePending(),
      ) { skins, champions, pending ->
        StatsUiState(
          stats = if (pending) CollectionStats() else computeCollectionStats(skins, champions),
          hasCatalog = !pending && (skins.isNotEmpty() || champions.isNotEmpty()),
          isLoading = pending,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatsUiState(),
      )
}
