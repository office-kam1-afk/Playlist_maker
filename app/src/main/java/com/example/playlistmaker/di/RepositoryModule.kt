package com.example.playlistmaker.di

import com.example.playlistmaker.data.repository_impl.FavoritesRepositoryImpl
import com.example.playlistmaker.data.repository_impl.HistoryRepositoryImpl
import com.example.playlistmaker.data.repository_impl.SearchRepositoryImpl
import com.example.playlistmaker.data.repository_impl.SettingsRepositoryImpl
import com.example.playlistmaker.domain.repository.FavoritesRepository
import com.example.playlistmaker.domain.repository.HistoryRepository
import com.example.playlistmaker.domain.repository.SearchRepository
import com.example.playlistmaker.domain.repository.SettingsRepository
import org.koin.dsl.module

import com.example.playlistmaker.data.repository_impl.PlaylistRepositoryImpl
import com.example.playlistmaker.domain.repository.PlaylistRepository
val repositoryModule = module {
    single<SearchRepository> { SearchRepositoryImpl(get()) }
    single<HistoryRepository> { HistoryRepositoryImpl(get()) }
    single<SettingsRepository> { SettingsRepositoryImpl(get()) }
    single<FavoritesRepository> { FavoritesRepositoryImpl(get()) }
    single<PlaylistRepository> { PlaylistRepositoryImpl(get(), get(), get(), get()) }
}