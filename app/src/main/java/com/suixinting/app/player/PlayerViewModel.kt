package com.suixinting.app.player

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.suixinting.app.data.LrcLine
import com.suixinting.app.data.LrcParser
import com.suixinting.app.data.LyricsRepository
import com.suixinting.app.data.LocalLibrary
import com.suixinting.app.data.Source
import com.suixinting.app.data.Track
import com.suixinting.app.net.Providers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class PlayerUiState(
    val current: Track? = null,
    val queue: List<Track> = emptyList(),
    val index: Int = -1,
    val isPlaying: Boolean = false,
    val loading: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val shuffle: Boolean = false,
    val lyrics: List<LrcLine> = emptyList(),
    val lyricText: String = "",
    val ended: Boolean = false
)

class PlayerViewModel(app: Application) : AndroidViewModel(app) {
    private val _state = MutableStateFlow(PlayerUiState())
    val state = _state.asStateFlow()

    private val _local = MutableStateFlow<List<Track>>(emptyList())
    val local = _local.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning = _scanning.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private var controller: MediaController? = null
    private var localLoaded = false
    private var playJob: Job? = null

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val ended = playbackState == Player.STATE_ENDED
            _state.update { it.copy(ended = ended) }
            if (ended) handleEnded()
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update { it.copy(loading = false) }
            _events.tryEmit("播放出错：${error.errorCodeName}")
        }
    }

    init {
        val ctx = app.applicationContext
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            runCatching { future.get() }
                .onSuccess { c ->
                    controller = c
                    c.addListener(listener)
                    _state.update { it.copy(isPlaying = c.isPlaying) }
                }
                .onFailure { e -> _events.tryEmit("播放服务连接失败：${e.message}") }
        }, ContextCompat.getMainExecutor(ctx))

        // 进度轮询
        viewModelScope.launch {
            while (true) {
                delay(500)
                val c = controller ?: continue
                if (c.playbackState == Player.STATE_IDLE) continue
                val pos = c.currentPosition.coerceAtLeast(0L)
                val dur = c.duration.takeIf { it > 0L } ?: _state.value.current?.durationMs ?: 0L
                _state.update { it.copy(positionMs = pos, durationMs = dur) }
            }
        }
    }

    /* ───────── 本地音乐 ───────── */

    fun refreshLocal() {
        viewModelScope.launch {
            _scanning.value = true
            val list = withContext(Dispatchers.IO) { LocalLibrary.scan(getApplication()) }
            _local.value = list
            localLoaded = true
            _scanning.value = false
        }
    }

    fun ensureLocalLoaded() {
        if (!localLoaded && !_scanning.value) refreshLocal()
    }

    /* ───────── 播放 ───────── */

    fun playFrom(list: List<Track>, index: Int) {
        if (index !in list.indices) return
        val track = list[index]
        _state.update {
            it.copy(
                queue = list, index = index, current = track, loading = true, ended = false,
                positionMs = 0L, durationMs = track.durationMs, lyrics = emptyList(), lyricText = ""
            )
        }
        playJob?.cancel()
        playJob = viewModelScope.launch {
            val uri = resolve(track)
            if (uri == null) {
                _state.update { it.copy(loading = false, isPlaying = false) }
                _events.tryEmit(
                    if (track.vip) "「${track.title}」可能要会员，换个音源试试～"
                    else "「${track.title}」拿不到播放地址"
                )
                return@launch
            }
            val c = controller
            if (c == null) {
                _state.update { it.copy(loading = false) }
                _events.tryEmit("播放器还没准备好，稍等一下再点")
                return@launch
            }
            c.setMediaItem(buildItem(track, uri))
            c.prepare()
            c.play()
            _state.update { it.copy(loading = false) }
            loadLyrics(track)
        }
    }

    private suspend fun resolve(t: Track): String? {
        if (t.source == Source.LOCAL) {
            val u = t.localUri ?: return null
            if (u.startsWith("file:")) {
                val f = File(Uri.parse(u).path ?: return null)
                if (!f.exists()) return null
            }
            return u
        }
        return withContext(Dispatchers.IO) {
            runCatching { Providers.of(t.source)?.playUrl(t) }.getOrNull()
        }
    }

    private fun buildItem(t: Track, uri: String): MediaItem =
        MediaItem.Builder()
            .setMediaId(t.key)
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(t.title)
                    .setArtist(t.artist)
                    .setAlbumTitle(t.album)
                    .setArtworkUri(t.cover?.let { Uri.parse(it) })
                    .build()
            )
            .build()

    private fun loadLyrics(t: Track) {
        viewModelScope.launch {
            val raw = LyricsRepository.get(getApplication(), t)
            if (_state.value.current?.key == t.key) {
                _state.update { it.copy(lyricText = raw, lyrics = LrcParser.parse(raw)) }
            }
        }
    }

    fun toggle() {
        val c = controller ?: return
        if (c.isPlaying) {
            c.pause()
            return
        }
        if (c.mediaItemCount == 0 && _state.value.current != null) {
            playFrom(_state.value.queue, _state.value.index)
            return
        }
        if (c.playbackState == Player.STATE_ENDED) c.seekTo(0)
        c.play()
    }

    fun next() {
        val s = _state.value
        if (s.queue.isEmpty()) return
        val n = s.queue.size
        val idx = when {
            s.shuffle && n > 1 -> randomOther(s.index, n)
            s.index + 1 < n -> s.index + 1
            s.repeatMode == Player.REPEAT_MODE_ALL -> 0
            else -> -1
        }
        if (idx < 0) {
            controller?.pause()
            _state.update { it.copy(isPlaying = false, positionMs = 0L, ended = true) }
            return
        }
        playFrom(s.queue, idx)
    }

    fun prev() {
        val s = _state.value
        if (s.queue.isEmpty()) return
        if (s.positionMs > 5000L) {
            controller?.seekTo(0)
            return
        }
        val n = s.queue.size
        val idx = when {
            s.shuffle && n > 1 -> randomOther(s.index, n)
            s.index - 1 >= 0 -> s.index - 1
            s.repeatMode == Player.REPEAT_MODE_ALL -> n - 1
            else -> 0
        }
        playFrom(s.queue, idx)
    }

    private fun randomOther(cur: Int, n: Int): Int {
        var r = cur
        while (r == cur) r = (0 until n).random()
        return r
    }

    private fun handleEnded() {
        when (_state.value.repeatMode) {
            Player.REPEAT_MODE_ONE -> {
                controller?.seekTo(0)
                controller?.play()
            }
            else -> next()
        }
    }

    fun toggleRepeat() {
        _state.update {
            val m = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            it.copy(repeatMode = m)
        }
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffle = !it.shuffle) }
    }

    fun seekTo(ms: Long) {
        controller?.seekTo(ms.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = ms) }
    }

    override fun onCleared() {
        controller?.release()
        controller = null
        super.onCleared()
    }
}