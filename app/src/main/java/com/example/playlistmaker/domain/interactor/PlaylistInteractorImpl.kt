package com.example.playlistmaker.domain.interactor

import com.example.playlistmaker.domain.entity.Playlist
import com.example.playlistmaker.domain.entity.Track
import com.example.playlistmaker.domain.repository.PlaylistRepository
import kotlinx.coroutines.flow.Flow

class PlaylistInteractorImpl(
    private val repository: PlaylistRepository
) : PlaylistInteractor {

    override suspend fun createPlaylist(name: String, description: String?, coverUri: String?) {
        repository.savePlaylist(name, description, coverUri)
    }

    override suspend fun updatePlaylistInfo(id: Long, name: String, description: String?, coverUri: String?) {
        repository.updatePlaylistInfo(id, name, description, coverUri)
    }

    override fun getPlaylists(): Flow<List<Playlist>> = repository.getPlaylists()

    override fun getPlaylistById(id: Long): Flow<Playlist?> = repository.getPlaylistById(id)

    override suspend fun addTrackToPlaylist(track: Track, playlist: Playlist) {
        repository.addTrackToPlaylist(track, playlist)
    }

    override suspend fun removeTrackFromPlaylist(trackId: Long, playlist: Playlist) {
        repository.removeTrackFromPlaylist(trackId, playlist)
    }

    override suspend fun deletePlaylist(playlist: Playlist) {
        repository.deletePlaylist(playlist)
    }

    override fun getTracksByIds(trackIds: List<Long>): Flow<List<Track>> =
        repository.getTracksByIds(trackIds)
}