package com.thikeiw.lolinfo.ui.champions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thikeiw.lolinfo.data.CatalogRepository
import com.thikeiw.lolinfo.data.local.CatalogLocales
import com.thikeiw.lolinfo.domain.model.Champion
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChampionsUiState(
  val champions: List<Champion> = emptyList(),
  val totalChampions: Int = 0,
  val query: String = "",
  val version: String? = null,
  val isRefreshing: Boolean = false,
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
)

@HiltViewModel
class ChampionsViewModel @Inject constructor(private val repository: CatalogRepository) :
  ViewModel() {

  private val query = MutableStateFlow("")
  private val isRefreshing = MutableStateFlow(false)
  private val errorMessage = MutableStateFlow<String?>(null)

  private val catalogMeta =
    combine(
      repository.observeCatalogVersion(),
      repository.observeCatalogLocalePending(),
    ) { version, pending -> version to pending }

  val uiState: StateFlow<ChampionsUiState> =
    combine(
        repository.observeChampions(),
        query,
        isRefreshing,
        errorMessage,
        catalogMeta,
      ) { champions, currentQuery, refreshing, error, meta ->
        val (version, pending) = meta
        // Mientras el catálogo está en otro idioma no se muestra: evita nombres en el idioma viejo.
        val visible = if (pending) emptyList() else champions
        val filtered =
          if (currentQuery.isBlank()) visible
          else
            visible.filter {
              it.name.contains(currentQuery, ignoreCase = true) ||
                it.id.contains(currentQuery, ignoreCase = true)
            }

        ChampionsUiState(
          champions = filtered,
          totalChampions = visible.size,
          query = currentQuery,
          version = if (pending) null else version,
          isRefreshing = refreshing,
          isLoading = (pending && error == null) || (visible.isEmpty() && refreshing),
          errorMessage = error,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChampionsUiState(),
      )

  init {
    refresh(force = false)
  }

  /** Idioma actual del catálogo para el selector de la top bar. */
  val locale: StateFlow<String> =
    repository
      .observeLocale()
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CatalogLocales.ES_MX,
      )

  /**
   * Cambia el idioma del catálogo. No espera a la descarga: la pantalla se recrea de inmediato y
   * la sincronización sigue en [viewModelScope] (sobrevive a la recreación).
   */
  suspend fun tryChangeLocale(newLocale: String): Boolean {
    val current = repository.observeLocale().first()
    if (current == newLocale) return false
    repository.setLocale(newLocale)
    refresh(force = true)
    return true
  }

  fun onQueryChange(value: String) {
    query.value = value
  }

  private var refreshJob: Job? = null

  fun refresh(force: Boolean = true) {
    if (refreshJob?.isActive == true) {
      if (!force) return
      refreshJob?.cancel()
    }

    refreshJob =
      viewModelScope.launch(start = CoroutineStart.LAZY) {
        isRefreshing.value = true
        errorMessage.value = null
        try {
          repository.refresh(force).onFailure { errorMessage.value = it.toUserMessage() }
        } catch (cancellation: CancellationException) {
          throw cancellation
        } finally {
          if (refreshJob === coroutineContext[Job]) isRefreshing.value = false
        }
      }
    refreshJob?.start()
  }
}

internal fun Throwable.toUserMessage(): String =
  message?.takeIf { it.isNotBlank() } ?: "No se pudo actualizar el catálogo"
