package com.thikeiw.lolinfo.ui.skinvideo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thikeiw.lolinfo.data.CatalogRepository
import com.thikeiw.lolinfo.data.EnglishSkinInfo
import com.thikeiw.lolinfo.util.SpotlightUrls
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

sealed interface SkinVideoUiState {
  data object Loading : SkinVideoUiState

  data class Ready(val videoId: String) : SkinVideoUiState

  /** La vía HTTP falló: el WebView oculto busca y el ViewModel valida el título. */
  data class WebFallback(val searchUrl: String) : SkinVideoUiState

  data object NotFound : SkinVideoUiState
}

@HiltViewModel
class SkinVideoViewModel
@Inject
constructor(
  private val repository: CatalogRepository,
  private val resolver: SkinVideoResolver,
) : ViewModel() {

  private val _state = MutableStateFlow<SkinVideoUiState>(SkinVideoUiState.Loading)
  val state: StateFlow<SkinVideoUiState> = _state.asStateFlow()

  private var job: Job? = null
  private var info: EnglishSkinInfo? = null

  fun load(championId: String, skinNum: Int) {
    job?.cancel()
    _state.value = SkinVideoUiState.Loading
    info = null
    job =
      viewModelScope.launch {
        val resolvedInfo =
          try {
            repository.englishSkinInfo(championId, skinNum)
          } catch (cancellation: CancellationException) {
            throw cancellation
          } catch (error: Exception) {
            null
          }
        if (resolvedInfo == null) {
          _state.value = SkinVideoUiState.NotFound
          return@launch
        }
        info = resolvedInfo
        val resolution =
          withTimeoutOrNull(RESOLUTION_TIMEOUT_MS) {
            try {
              resolver.resolve(resolvedInfo)
            } catch (cancellation: CancellationException) {
              throw cancellation
            } catch (error: Exception) {
              null
            }
          }
        _state.value =
          when (resolution) {
            is SkinVideoResolution.Found -> SkinVideoUiState.Ready(resolution.videoId)
            is SkinVideoResolution.WebFallback -> SkinVideoUiState.WebFallback(resolution.searchUrl)
            SkinVideoResolution.NotFound -> SkinVideoUiState.NotFound
            null -> SkinVideoUiState.WebFallback(SpotlightUrls.searchUrl(resolvedInfo.targetSkinName))
          }
      }
  }

  fun onWebCandidates(candidates: List<VideoCandidate>) {
    val current = info
    if (current == null) {
      _state.value = SkinVideoUiState.NotFound
      return
    }
    val best = SpotlightMatching.best(candidates, current.targetSkinName, current.allSkinNames)
    _state.value =
      if (best == null) SkinVideoUiState.NotFound else SkinVideoUiState.Ready(best.videoId)
  }

  fun onWebFailed() {
    _state.value = SkinVideoUiState.NotFound
  }

  private companion object {
    const val RESOLUTION_TIMEOUT_MS = 45_000L
  }
}
