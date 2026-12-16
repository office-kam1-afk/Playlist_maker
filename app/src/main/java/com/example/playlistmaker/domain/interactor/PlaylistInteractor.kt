package com.example.playlistmaker.domain.interactor

import com.example.playlistmaker.domain.entity.Playlist
import com.example.playlistmaker.domain.entity.Track
import kotlinx.coroutines.flow.Flow

interface PlaylistInteractor {
    suspend fun createPlaylist(name: String, description: String?, coverUri: String?)
    suspend fun updatePlaylistInfo(id: Long, name: String, description: String?, coverUri: String?)
    fun getPlaylists(): Flow<List<Playlist>>
    fun getPlaylistById(id: Long): Flow<Playlist?>
    suspend fun addTrackToPlaylist(track: Track, playlist: Playlist)
    suspend fun removeTrackFromPlaylist(trackId: Long, playlist: Playlist)
    suspend fun deletePlaylist(playlist: Playlist)
    fun getTracksByIds(trackIds: List<Long>): Flow<List<Track>>
}