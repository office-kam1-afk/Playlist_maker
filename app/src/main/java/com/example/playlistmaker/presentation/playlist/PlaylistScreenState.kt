package com.example.playlistmaker.presentation.playlist

import com.example.playlistmaker.domain.entity.Playlist
import com.example.playlistmaker.domain.entity.Track

sealed interface PlaylistScreenState {
    object Loading : PlaylistScreenState
    data class Content(val playlist: Playlist, val tracks: List<Track>) : PlaylistScreenState
    object Error : PlaylistScreenState
}