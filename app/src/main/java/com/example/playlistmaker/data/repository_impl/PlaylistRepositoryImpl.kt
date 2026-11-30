package com.example.playlistmaker.data.repository_impl

import android.content.Context
import android.net.Uri
import com.example.playlistmaker.data.db.PlaylistDao
import com.example.playlistmaker.data.db.PlaylistTrackDao
import com.example.playlistmaker.data.db.toDomain
import com.example.playlistmaker.data.db.toEntity
import com.example.playlistmaker.data.db.toPlaylistEntity
import com.example.playlistmaker.domain.entity.Playlist
import com.example.playlistmaker.domain.entity.Track
import com.example.playlistmaker.domain.repository.PlaylistRepository
import com.google.gson.Gson
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PlaylistRepositoryImpl(
    private val context: Context,
    private val playlistDao: PlaylistDao,
    private val playlistTrackDao: PlaylistTrackDao,
    private val gson: Gson
) : PlaylistRepository {

    override suspend fun savePlaylist(name: String, description: String?, coverUri: String?) {
        val coverPath = coverUri?.let { copyCoverToInternalStorage(it) }
        val entity = com.example.playlistmaker.data.db.PlaylistEntity(
            name = name,
            description = description,
            coverPath = coverPath,
            trackIds = "[]",
            trackCount = 0
        )
        playlistDao.insert(entity)
    }

    override suspend fun updatePlaylist(playlist: Playlist) {
        playlistDao.update(playlist.toEntity(gson))
    }

    override fun getPlaylists(): Flow<List<Playlist>> {
        return playlistDao.getAll().map { entities -> entities.map { it.toDomain(gson) } }
    }

    override suspend fun addTrackToPlaylist(track: Track, playlist: Playlist) {

        playlistTrackDao.insert(track.toPlaylistEntity())


        val freshEntity = playlistDao.getById(playlist.id) ?: return
        val ids = freshEntity.toDomain(gson).trackIds.toMutableList()
        track.trackId?.let { ids.add(it) }

        val updated = freshEntity.copy(
            trackIds = gson.toJson(ids),
            trackCount = freshEntity.trackCount + 1
        )
        playlistDao.update(updated)
    }

    /**
     * Копирует выбранный файл в хранилище, доступное только приложению.
     * После этого оригинал можно удалить — обложка останется.
     */
    private fun copyCoverToInternalStorage(uriString: String): String? {
        return try {
            val folder = File(context.filesDir, "playlist_covers").apply { mkdirs() }
            val dest = File(folder, "cover_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(Uri.parse(uriString))?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            dest.absolutePath
        } catch (e: Exception) {
            null
        }
    }
}