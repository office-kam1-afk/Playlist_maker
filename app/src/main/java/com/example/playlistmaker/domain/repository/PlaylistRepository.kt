package com.example.playlistmaker.domain.repository

import com.example.playlistmaker.domain.entity.Playlist
import com.example.playlistmaker.domain.entity.Track
import kotlinx.coroutines.flow.Flow

interface PlaylistRepository {
    suspend fun savePlaylist(name: String, description: String?, coverUri: String?)
    suspend fun updatePlaylist(playlist: Playlist)
    suspend fun updatePlaylistInfo(id: Long, name: String, description: String?, coverUri: String?)
    suspend fun deletePlaylist(playlist: Playlist)
    fun getPlaylists(): Flow<List<Playlist>>
    fun getPlaylistById(id: Long): Flow<Playlist?>
    suspend fun addTrackToPlaylist(track: Track, playlist: Playlist)
    suspend fun removeTrackFromPlaylist(trackId: Long, playlist: Playlist)
    fun getTracksByIds(trackIds: List<Long>): Flow<List<Track>>
}