package com.example.playlistmaker.data.db

import com.example.playlistmaker.domain.entity.Playlist
import com.example.playlistmaker.domain.entity.Track
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

private val trackIdsType = object : TypeToken<List<Long>>() {}.type

fun PlaylistEntity.toDomain(gson: Gson): Playlist {
    val ids: List<Long> = try {
        gson.fromJson(trackIds, trackIdsType) ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }
    return Playlist(
        id = id,
        name = name,
        description = description,
        coverPath = coverPath,
        trackIds = ids,
        trackCount = trackCount
    )
}

fun Playlist.toEntity(gson: Gson): PlaylistEntity {
    return PlaylistEntity(
        id = id,
        name = name,
        description = description,
        coverPath = coverPath,
        trackIds = gson.toJson(trackIds),
        trackCount = trackCount
    )
}

fun Track.toPlaylistEntity(): PlaylistTrackEntity {
    return PlaylistTrackEntity(
        trackId = trackId ?: 0L,
        artworkUrl100 = artworkUrl100,
        trackName = trackName,
        artistName = artistName,
        collectionName = collectionName,
        releaseDate = releaseDate,
        primaryGenreName = primaryGenreName,
        country = country,
        trackTimeMillis = trackTimeMillis,
        previewUrl = previewUrl
    )
}

fun PlaylistTrackEntity.toTrack(): Track {
    return Track(
        trackId = trackId,
        trackName = trackName,
        artistName = artistName,
        trackTimeMillis = trackTimeMillis,
        artworkUrl100 = artworkUrl100,
        collectionName = collectionName,
        releaseDate = releaseDate,
        primaryGenreName = primaryGenreName,
        country = country,
        previewUrl = previewUrl
    )
}