package com.example.playlistmaker.domain.entity

import com.example.playlistmaker.presentation.player.PlayerScreenState

sealed interface PlayerState {


    object Idle : PlayerState
    object Playing : PlayerState

      object Paused : PlayerState

     object Completed : PlayerState
}