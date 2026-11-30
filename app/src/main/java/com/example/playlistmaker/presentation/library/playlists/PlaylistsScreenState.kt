package com.example.playlistmaker.presentation.library.playlists

import com.example.playlistmaker.domain.entity.Playlist

sealed interface PlaylistsScreenState {
    object Empty : PlaylistsScreenState
    data class Content(val playlists: List<Playlist>) : PlaylistsScreenState
}