package com.peanut.app.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peanut.app.data.repository.AuthRepository
import com.peanut.app.domain.models.Resource
import com.peanut.app.domain.models.UpdateProfileRequest
import com.peanut.app.domain.models.User
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class AccountSettingsViewModel @Inject constructor(
    private val repository: AuthRepository
) : ViewModel() {

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser

    private val _updateState = MutableStateFlow<Resource<User>?>(null)
    val updateState: StateFlow<Resource<User>?> = _updateState

    init {
        loadProfile()
    }

    fun loadProfile() {
        viewModelScope.launch {
            val res = repository.getMe()
            if (res is Resource.Success) {
                _currentUser.value = res.data
            }
        }
    }

    fun updateProfile(name: String, phone: String) {
        viewModelScope.launch {
            _updateState.value = Resource.Loading
            val res = repository.updateProfile(UpdateProfileRequest(name, phone))
            _updateState.value = res
            if (res is Resource.Success) {
                _currentUser.value = res.data
            }
        }
    }

    fun uploadPhoto(file: File) {
        viewModelScope.launch {
            _updateState.value = Resource.Loading
            val res = repository.uploadPhoto(file)
            _updateState.value = res
            if (res is Resource.Success) {
                _currentUser.value = res.data
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
        }
    }
}
