package com.peanut.app.ui.screens.signup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peanut.app.data.repository.AuthRepository
import com.peanut.app.domain.models.RegisterRequest
import com.peanut.app.domain.models.Resource
import com.peanut.app.domain.models.Role
import com.peanut.app.domain.models.User
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SignUpViewModel @Inject constructor(
    private val repository: AuthRepository
) : ViewModel() {

    private val _signUpState = MutableStateFlow<Resource<User>?>(null)
    val signUpState: StateFlow<Resource<User>?> = _signUpState

    fun register(name: String, email: String, phone: String, pass: String, confirmPass: String, role: Role) {
        if (pass != confirmPass) {
            _signUpState.value = Resource.Error("Passwords do not match")
            return
        }
        viewModelScope.launch {
            _signUpState.value = Resource.Loading
            _signUpState.value = repository.register(RegisterRequest(name, email, phone, pass, role))
        }
    }
}
