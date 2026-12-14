package com.example.playlistmaker.presentation.createplaylist

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.playlistmaker.domain.interactor.PlaylistInteractor
import kotlinx.coroutines.launch

data class CreatePlaylistState(
    val name: String = "",
    val description: String = "",
    val coverUri: String? = null
)

class CreatePlaylistViewModel(
    private val playlistInteractor: PlaylistInteractor
) : ViewModel() {
    private val _state = MutableLiveData(CreatePlaylistState())
    val state: LiveData<CreatePlaylistState> = _state

    private val _isCreated = MutableLiveData(false)
    val isCreated: LiveData<Boolean> = _isCreated

    var isEditMode = false
        private set
    var editingPlaylistId: Long? = null
        private set

    fun onNameChanged(name: String) = update { copy(name = name) }
    fun onDescriptionChanged(description: String) = update { copy(description = description) }
    fun onCoverPicked(uri: String) = update { copy(coverUri = uri) }

    private fun update(transform: CreatePlaylistState.() -> CreatePlaylistState) {
        _state.value = (_state.value ?: CreatePlaylistState()).transform()
    }

    val isDirty: Boolean
        get() = with(_state.value) {
            this != null && (name.isNotBlank() || description.isNotBlank() || coverUri != null)
        }

    fun isCreateEnabled(): Boolean = _state.value?.name?.isNotBlank() == true

    fun setEditMode(playlistId: Long, name: String?, description: String?, coverPath: String?) {
        _state.value = CreatePlaylistState(
            name = name ?: "",
            description = description ?: "",
            coverUri = coverPath
        )
        isEditMode = true
        editingPlaylistId = playlistId
    }

    fun createPlaylist() {
        val s = _state.value ?: return
        if (s.name.isBlank()) return
        viewModelScope.launch {
            if (isEditMode && editingPlaylistId != null) {
                playlistInteractor.updatePlaylistInfo(
                    id = editingPlaylistId!!,
                    name = s.name.trim(),
                    description = s.description.trim().ifBlank { null },
                    coverUri = s.coverUri
                )
            } else {
                playlistInteractor.createPlaylist(
                    name = s.name.trim(),
                    description = s.description.trim().ifBlank { null },
                    coverUri = s.coverUri
                )
            }
            _isCreated.value = true
        }
    }

    fun getCreatedName(): String = _state.value?.name?.trim().orEmpty()

    fun resetCreated() {
        _isCreated.value = false
    }
}