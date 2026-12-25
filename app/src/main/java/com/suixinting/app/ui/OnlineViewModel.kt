package com.suixinting.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.suixinting.app.data.Source
import com.suixinting.app.data.Track
import com.suixinting.app.net.NeteaseProvider
import com.suixinting.app.net.Providers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnlineUiState(
    val query: String = "",
    val sources: Set<Source> = setOf(Source.NETEASE, Source.KUGOU, Source.QQ),
    val searching: Boolean = false,
    val results: List<Track> = emptyList(),
    val hot: List<Track> = emptyList(),
    val hotLoading: Boolean = false,
    val message: String? = null
)

class OnlineViewModel(app: Application) : AndroidViewModel(app) {
    private val _state = MutableStateFlow(OnlineUiState())
    val state = _state.asStateFlow()

    private var searchJob: Job? = null
    private var hotLoaded = false

    fun toggleSource(s: Source) {
        _state.update {
            val set = it.sources.toMutableSet()
            if (!set.remove(s)) set.add(s)
            it.copy(sources = set)
        }
    }

    fun search(keyword: String) {
        val kw = keyword.trim()
        _state.update { it.copy(query = kw) }
        searchJob?.cancel()
        if (kw.isEmpty()) {
            _state.update { it.copy(results = emptyList(), searching = false, message = null) }
            return
        }
        _state.update { it.copy(searching = true, results = emptyList(), message = null) }
        searchJob = viewModelScope.launch {
            val sources = _state.value.sources
            if (sources.isEmpty()) {
                _state.update { it.copy(searching = false, message = "至少留一个音源呀") }
                return@launch
            }
            val lists = coroutineScope {
                sources.map { src ->
                    async { runCatching { Providers.of(src)?.search(kw, 25) }.getOrNull() ?: emptyList() }
                }.awaitAll()
            }
            val merged = interleave(lists)
            _state.update {
                it.copy(
                    searching = false,
                    results = merged,
                    message = if (merged.isEmpty()) "没搜到，换个关键词试试～" else null
                )
            }
        }
    }

    private fun interleave(lists: List<List<Track>>): List<Track> {
        val out = ArrayList<Track>()
        val max = lists.maxOfOrNull { it.size } ?: 0
        for (i in 0 until max) for (l in lists) if (i < l.size) out.add(l[i])
        return out
    }

    fun loadHot(force: Boolean = false) {
        if (hotLoaded && !force) return
        hotLoaded = true
        viewModelScope.launch {
            _state.update { it.copy(hotLoading = true) }
            val hot = runCatching { NeteaseProvider.hotSongs() }.getOrDefault(emptyList())
            _state.update { it.copy(hotLoading = false, hot = hot) }
        }
    }
}