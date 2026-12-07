package com.peanut.app.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peanut.app.data.local.TokenManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface AuthState {
    object Loading : AuthState
    data class Authenticated(val token: String) : AuthState
    object Unauthenticated : AuthState
}

@HiltViewModel
class RootViewModel @Inject constructor(
    val tokenManager: TokenManager
) : ViewModel() {

    val authState: StateFlow<AuthState> = tokenManager.tokenFlow
        .map { token ->
            if (token.isNullOrBlank()) {
                AuthState.Unauthenticated
            } else {
                AuthState.Authenticated(token)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AuthState.Loading
        )
}
