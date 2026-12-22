package com.example.playlistmaker.domain.interactor

import com.example.playlistmaker.domain.entity.PlayerState
import kotlinx.coroutines.flow.StateFlow


interface IAudioPlayer {


    fun play()


    fun pause()


    fun stop()

    fun getState(): StateFlow<PlayerState>


    fun getCurrentPosition(): Long


    fun showNotification()


    fun hideNotification()
}