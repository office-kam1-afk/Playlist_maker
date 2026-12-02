package com.example.playlistmaker.presentation.player

sealed interface PlaylistAddResult {
    data class Added(val playlistName: String) : PlaylistAddResult
    data class AlreadyAdded(val playlistName: String) : PlaylistAddResult
}