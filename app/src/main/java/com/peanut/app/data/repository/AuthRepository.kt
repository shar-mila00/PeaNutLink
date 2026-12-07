package com.peanut.app.data.repository

import com.peanut.app.data.api.PeanutApi
import com.peanut.app.data.local.TokenManager
import com.peanut.app.domain.models.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val api: PeanutApi,
    private val tokenManager: TokenManager
) {
    suspend fun login(request: LoginRequest): Resource<User> = withContext(Dispatchers.IO) {
        try {
            val response = api.login(request)
            tokenManager.saveSession(response.token, response.user.id, response.user.role.name)
            Resource.Success(response.user)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Login failed")
        }
    }

    suspend fun register(request: RegisterRequest): Resource<User> = withContext(Dispatchers.IO) {
        try {
            val response = api.register(request)
            tokenManager.saveSession(response.token, response.user.id, response.user.role.name)
            Resource.Success(response.user)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Registration failed")
        }
    }

    suspend fun getMe(): Resource<User> = withContext(Dispatchers.IO) {
        try {
            val user = api.getMe()
            Resource.Success(user)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to fetch profile")
        }
    }

    suspend fun updateProfile(request: UpdateProfileRequest): Resource<User> = withContext(Dispatchers.IO) {
        try {
            val user = api.updateProfile(request)
            Resource.Success(user)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to update profile")
        }
    }

    suspend fun uploadPhoto(file: File): Resource<User> = withContext(Dispatchers.IO) {
        try {
            val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
            val body = MultipartBody.Part.createFormData("photo", file.name, requestFile)
            val user = api.uploadPhoto(body)
            Resource.Success(user)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to upload photo")
        }
    }

    suspend fun logout() {
        tokenManager.clearSession()
    }
}
