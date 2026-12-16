package com.example.playlistmaker.di

import com.example.playlistmaker.presentation.createplaylist.CreatePlaylistViewModel
import com.example.playlistmaker.presentation.library.favorites.FavoritesViewModel
import com.example.playlistmaker.presentation.library.playlists.PlaylistsViewModel
import com.example.playlistmaker.presentation.player.PlayerViewModel
import com.example.playlistmaker.presentation.playlist.PlaylistViewModel
import com.example.playlistmaker.presentation.search.SearchViewModel
import com.example.playlistmaker.presentation.settings.SettingsViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val viewModelModule = module {
    viewModel { SearchViewModel(get(), get()) }
    viewModel { PlayerViewModel(get(), get()) }
    viewModel { SettingsViewModel(get()) }
    viewModel { PlaylistsViewModel(get()) }
    viewModel { FavoritesViewModel(get()) }
    viewModel { CreatePlaylistViewModel(get()) }
    viewModel { PlaylistViewModel(get()) }
}