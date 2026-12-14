package com.example.playlistmaker.data.repository_impl

import android.content.Context
import android.net.Uri
import com.example.playlistmaker.data.db.PlaylistDao
import com.example.playlistmaker.data.db.PlaylistEntity
import com.example.playlistmaker.data.db.PlaylistTrackDao
import com.example.playlistmaker.data.db.toDomain
import com.example.playlistmaker.data.db.toEntity
import com.example.playlistmaker.data.db.toPlaylistEntity
import com.example.playlistmaker.data.db.toTrack
import com.example.playlistmaker.domain.entity.Playlist
import com.example.playlistmaker.domain.entity.Track
import com.example.playlistmaker.domain.repository.PlaylistRepository
import com.google.gson.Gson
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class PlaylistRepositoryImpl(
    private val context: Context,
    private val playlistDao: PlaylistDao,
    private val playlistTrackDao: PlaylistTrackDao,
    private val gson: Gson
) : PlaylistRepository {

    override suspend fun savePlaylist(name: String, description: String?, coverUri: String?) {
        val entity = PlaylistEntity(
            name = name,
            description = description,
            coverPath = resolveCoverPath(coverUri),
            trackIds = "[]",
            trackCount = 0
        )
        playlistDao.insert(entity)
    }

    override suspend fun updatePlaylist(playlist: Playlist) {
        playlistDao.update(playlist.toEntity(gson))
    }

    override suspend fun updatePlaylistInfo(id: Long, name: String, description: String?, coverUri: String?) {
        val fresh = playlistDao.getById(id) ?: return
        playlistDao.update(
            fresh.copy(
                name = name,
                description = description,
                coverPath = resolveCoverPath(coverUri)
            )
        )
    }

    override suspend fun deletePlaylist(playlist: Playlist) {
        playlistDao.delete(playlist.toEntity(gson))
        cleanupOrphanedTracks()
    }

    override fun getPlaylists(): Flow<List<Playlist>> =
        playlistDao.getAll().map { entities -> entities.map { it.toDomain(gson) } }

    override fun getPlaylistById(id: Long): Flow<Playlist?> =
        playlistDao.getByIdFlow(id).map { it?.toDomain(gson) }

    override suspend fun addTrackToPlaylist(track: Track, playlist: Playlist) {
        playlistTrackDao.insert(track.toPlaylistEntity())
        val fresh = playlistDao.getById(playlist.id) ?: return
        val ids = fresh.toDomain(gson).trackIds.toMutableList()
        track.trackId?.let { ids.add(it) }
        playlistDao.update(
            fresh.copy(
                trackIds = gson.toJson(ids),
                trackCount = fresh.trackCount + 1
            )
        )
    }

    override suspend fun removeTrackFromPlaylist(trackId: Long, playlist: Playlist) {
        val fresh = playlistDao.getById(playlist.id) ?: return
        val ids = fresh.toDomain(gson).trackIds.toMutableList()
        ids.remove(trackId)
        playlistDao.update(
            fresh.copy(
                trackIds = gson.toJson(ids),
                trackCount = (fresh.trackCount - 1).coerceAtLeast(0)
            )
        )
        cleanupOrphanedTracks()
    }

    override fun getTracksByIds(trackIds: List<Long>): Flow<List<Track>> =
        playlistTrackDao.getAllTracks().map { entities ->
            entities.filter { it.trackId in trackIds }.map { it.toTrack() }
        }

    /** Удаляет треки, которые больше не входят ни в один плейлист. */
    private suspend fun cleanupOrphanedTracks() {
        val usedIds = playlistDao.getAll().first()
            .flatMap { it.toDomain(gson).trackIds }
            .toSet()
        playlistTrackDao.getAllTracks().first().forEach { track ->
            if (track.trackId !in usedIds) {
                playlistTrackDao.deleteTrack(track.trackId)
            }
        }
    }

    private fun resolveCoverPath(uriOrPath: String?): String? {
        if (uriOrPath == null) return null
        return if (uriOrPath.startsWith("content://")) copyCoverToInternalStorage(uriOrPath) else uriOrPath
    }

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