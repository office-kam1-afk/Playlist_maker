package com.example.playlistmaker.presentation.library.playlists

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.playlistmaker.domain.interactor.PlaylistInteractor
import kotlinx.coroutines.launch
class PlaylistsViewModel(
    private val playlistInteractor: PlaylistInteractor
) : ViewModel() {

    private val _screenState = MutableLiveData<PlaylistsScreenState>(PlaylistsScreenState.Empty)
    val screenState: LiveData<PlaylistsScreenState> = _screenState

    init {
        loadPlaylists()
    }

    private fun loadPlaylists() {
        viewModelScope.launch {
            playlistInteractor.getPlaylists().collect { playlists ->
                _screenState.value = if (playlists.isEmpty()) {
                    PlaylistsScreenState.Empty
                } else {
                    PlaylistsScreenState.Content(playlists)
                }
            }
        }
    }
}