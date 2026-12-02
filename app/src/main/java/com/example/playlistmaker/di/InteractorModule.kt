package com.example.playlistmaker.di

import com.example.playlistmaker.domain.interactor.FavoritesInteractor
import com.example.playlistmaker.domain.interactor.FavoritesInteractorImpl
import com.example.playlistmaker.domain.interactor.HistoryInteractor
import com.example.playlistmaker.domain.interactor.HistoryInteractorImpl
import com.example.playlistmaker.domain.interactor.SearchInteractor
import com.example.playlistmaker.domain.interactor.SearchInteractorImpl
import com.example.playlistmaker.domain.interactor.SettingsInteractor
import com.example.playlistmaker.domain.interactor.SettingsInteractorImpl
import org.koin.dsl.module
import com.example.playlistmaker.domain.interactor.PlaylistInteractor
import com.example.playlistmaker.domain.interactor.PlaylistInteractorImpl

val interactorModule = module {
 single<SearchInteractor> { SearchInteractorImpl(get()) }
 single<HistoryInteractor> { HistoryInteractorImpl(get()) }
 single<SettingsInteractor> { SettingsInteractorImpl(get()) }
 single<FavoritesInteractor> { FavoritesInteractorImpl(get()) }
 single<PlaylistInteractor> { PlaylistInteractorImpl(get()) }
}