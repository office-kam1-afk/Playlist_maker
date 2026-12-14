package com.example.playlistmaker.presentation.playlist

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.playlistmaker.domain.entity.Playlist
import com.example.playlistmaker.domain.entity.Track
import com.example.playlistmaker.domain.interactor.PlaylistInteractor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

sealed interface PlaylistEvent {
    data class Share(val text: String) : PlaylistEvent
    object ShareEmpty : PlaylistEvent
    data class Edit(val playlist: Playlist) : PlaylistEvent
    object Back : PlaylistEvent
}

class PlaylistViewModel(
    private val playlistInteractor: PlaylistInteractor
) : ViewModel() {

    private val _state = MutableLiveData<PlaylistScreenState>(PlaylistScreenState.Loading)
    val state: LiveData<PlaylistScreenState> = _state

    private val _event = MutableLiveData<PlaylistEvent?>()
    val event: LiveData<PlaylistEvent?> = _event

    private var playlist: Playlist? = null
    private var tracks: List<Track> = emptyList()
    private var playlistJob: Job? = null
    private var tracksJob: Job? = null

    fun loadPlaylist(playlistId: Long) {
        if (playlistId <= 0L) {
            _state.value = PlaylistScreenState.Error
            return
        }
        playlistJob?.cancel()
        tracksJob?.cancel()
        playlistJob = viewModelScope.launch {
            playlistInteractor.getPlaylistById(playlistId).collect { loaded ->
                if (loaded == null) {
                    _state.value = PlaylistScreenState.Error
                    return@collect
                }
                playlist = loaded
                tracksJob?.cancel()
                tracksJob = viewModelScope.launch {
                    playlistInteractor.getTracksByIds(loaded.trackIds).collect { list ->
                        tracks = list
                        _state.value = PlaylistScreenState.Content(loaded, list)
                    }
                }
            }
        }
    }

    fun onShareClicked() {
        val p = playlist ?: return
        if (tracks.isEmpty()) {
            _event.value = PlaylistEvent.ShareEmpty
            return
        }
        val fmt = SimpleDateFormat("mm:ss", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val list = tracks.mapIndexed { i, t ->
            "${i + 1}. ${t.artistName} - ${t.trackName} (${fmt.format(Date(t.trackTimeMillis ?: 0L))})"
        }.joinToString("\n")
        val text = buildString {
            appendLine(p.name)
            if (!p.description.isNullOrEmpty()) appendLine(p.description)
            appendLine("${tracks.size} треков")
            append(list)
        }
        _event.value = PlaylistEvent.Share(text)
    }

    fun onEditClicked() {
        playlist?.let { _event.value = PlaylistEvent.Edit(it) }
    }

    fun removeTrack(track: Track) {
        val p = playlist ?: return
        val id = track.trackId ?: return
        viewModelScope.launch { playlistInteractor.removeTrackFromPlaylist(id, p) }
    }

    fun deletePlaylist() {
        val p = playlist ?: return
        viewModelScope.launch {
            playlistInteractor.deletePlaylist(p)
            _event.value = PlaylistEvent.Back
        }
    }

    fun consumeEvent() {
        _event.value = null
    }

    companion object {
        /** Сумма trackTimeMillis → минуты по маске "mm" (подсказка из задания). */
        fun formatTotalMinutes(tracks: List<Track>): String {
            val durationSum = tracks.sumOf { it.trackTimeMillis ?: 0L }
            val fmt = SimpleDateFormat("mm", Locale.getDefault())
            fmt.timeZone = TimeZone.getTimeZone("UTC")
            return fmt.format(Date(durationSum))
        }
    }

    override fun onCleared() {
        super.onCleared()
        playlistJob?.cancel()
        tracksJob?.cancel()
    }
}