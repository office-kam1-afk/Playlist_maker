package com.example.playlistmaker.presentation.player

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.playlistmaker.domain.entity.Playlist
import com.example.playlistmaker.domain.entity.PlayerState
import com.example.playlistmaker.domain.entity.Track
import com.example.playlistmaker.domain.interactor.FavoritesInteractor
import com.example.playlistmaker.domain.interactor.IAudioPlayer
import com.example.playlistmaker.domain.interactor.PlaylistInteractor
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class PlayerViewModel(
    private val favoritesInteractor: FavoritesInteractor,
    private val playlistInteractor: PlaylistInteractor
) : ViewModel() {


    private val _screenState = MutableLiveData(PlayerScreenState())
    val screenState: LiveData<PlayerScreenState> = _screenState

       private val _playlists = MutableLiveData<List<Playlist>>(emptyList())
    val playlists: LiveData<List<Playlist>> = _playlists


    private val _playlistAddResult = MutableLiveData<PlaylistAddResult?>()
    val playlistAddResult: LiveData<PlaylistAddResult?> = _playlistAddResult


    private var audioPlayer: IAudioPlayer? = null

    private var currentTrack: Track? = null
    private var currentTrackId: Long? = null

    private var favoritesJob: Job? = null
    private var playlistsJob: Job? = null
    private var playerStateJob: Job? = null

       private var isAppInForeground = true

        fun setAudioPlayer(player: IAudioPlayer) {
        audioPlayer = player
        observePlayerState()
        updateProgressText()
    }

        fun onAppForeground() {
        isAppInForeground = true
        audioPlayer?.hideNotification()
    }

        fun onAppBackground() {
        isAppInForeground = false
        if (audioPlayer?.getState()?.value == PlayerState.Playing) {
            audioPlayer?.showNotification()
        }
    }


    fun initTrack(track: Track) {
        currentTrack = track
        currentTrackId = track.trackId

        _screenState.value = PlayerScreenState(
            track = track,
            isPlaying = false,
            progressText = "00:00",
            errorMessage = null,
            isTrackLoaded = true,
            isFavorite = false
        )

        observeFavorites()
        observePlaylists()
    }


    fun onPlayPauseClicked() {
        val player = audioPlayer ?: return
        val currentState = player.getState().value
        when (currentState) {
            PlayerState.Playing -> player.pause()
            PlayerState.Paused, PlayerState.Idle, PlayerState.Completed -> player.play()
        }
    }

    fun onFavoriteClicked() {
        val track = currentTrack ?: return
        viewModelScope.launch {
            val isCurrentlyFavorite = _screenState.value?.isFavorite ?: false
            if (isCurrentlyFavorite) {
                favoritesInteractor.removeFromFavorites(track)
            } else {
                favoritesInteractor.addToFavorites(track)
            }
        }
    }

    fun addTrackToPlaylist(playlist: Playlist) {
        val track = currentTrack ?: return
        viewModelScope.launch {
            val trackId = track.trackId
            if (trackId != null && playlist.trackIds.contains(trackId)) {
                _playlistAddResult.value = PlaylistAddResult.AlreadyAdded(playlist.name)
            } else {
                playlistInteractor.addTrackToPlaylist(track, playlist)
                _playlistAddResult.value = PlaylistAddResult.Added(playlist.name)
            }
        }
    }

    fun consumePlaylistAddResult() {
        if (_playlistAddResult.value != null) {
            _playlistAddResult.value = null
        }
    }

        private fun observePlayerState() {
        playerStateJob?.cancel()
        val player = audioPlayer ?: return

        playerStateJob = viewModelScope.launch {
            player.getState()
                .catch { /* логирование */ }
                .collect { state ->
                    val isPlaying = state == PlayerState.Playing
                    _screenState.value = _screenState.value?.copy(
                        isPlaying = isPlaying,
                        progressText = if (state == PlayerState.Idle || state == PlayerState.Completed) "00:00"
                        else _screenState.value?.progressText ?: "00:00"
                    )

                     if (!isAppInForeground) {
                        if (state == PlayerState.Playing) {
                            player.showNotification()
                        } else {
                            player.hideNotification()
                        }
                    }
                }
        }
    }


    private fun updateProgressText() {
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(300L)
                val player = audioPlayer ?: continue
                val state = player.getState().value
                if (state == PlayerState.Playing) {
                    val pos = player.getCurrentPosition()
                    val progress = String.format(
                        java.util.Locale.getDefault(),
                        "%02d:%02d",
                        pos / 60000,
                        (pos % 60000) / 1000
                    )
                    _screenState.value = _screenState.value?.copy(progressText = progress)
                }
            }
        }
    }



    private fun observeFavorites() {
        favoritesJob?.cancel()
        favoritesJob = viewModelScope.launch {
            favoritesInteractor.getFavorites()
                .catch { /* логирование */ }
                .collect { favoriteTracks ->
                    val isFavorite = favoriteTracks.any { it.trackId == currentTrackId }
                    val currentState = _screenState.value
                    if (currentState != null && currentState.isFavorite != isFavorite) {
                        _screenState.value = currentState.copy(isFavorite = isFavorite)
                    }
                }
        }
    }

    private fun observePlaylists() {
        playlistsJob?.cancel()
        playlistsJob = viewModelScope.launch {
            playlistInteractor.getPlaylists()
                .catch { _playlists.value = emptyList() }
                .collect { list ->
                    _playlists.value = list
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        favoritesJob?.cancel()
        playlistsJob?.cancel()
        playerStateJob?.cancel()
    }
}