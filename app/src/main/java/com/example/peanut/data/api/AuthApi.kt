package com.example.peanut.data.api

import com.example.peanut.data.model.ApiResponse
import com.example.peanut.data.model.LoginRequest
import com.example.peanut.data.model.RegisterRequest
import com.example.peanut.data.model.User
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

interface AuthApi {

    @POST("auth.php")
    fun login(
        @Body request: LoginRequest
    ): Call<ApiResponse<User>>

    @POST("auth.php")
    fun register(
        @Body request: RegisterRequest
    ): Call<ApiResponse<User>>

    @GET("auth.php?action=me")
    fun getProfile(
        @Header("Authorization") token: String
    ): Call<ApiResponse<User>>

    @GET("auth.php?action=list_users")
    fun getUsers(
        @Header("Authorization") token: String,
        @Query("role") role: String? = null
    ): Call<ApiResponse<User>>
}
