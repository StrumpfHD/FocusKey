package com.focuskey.app.network

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST

data class AuthRequest(
    val email: String,
    val password: String
)

data class TokenResponse(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("token_type") val tokenType: String,
    @SerializedName("user_email") val userEmail: String
)

interface AuthApi {
    @POST("/auth/register")
    suspend fun register(@Body request: AuthRequest): Map<String, String>

    @POST("/auth/login")
    suspend fun login(@Body request: AuthRequest): TokenResponse

    companion object {
        // HINWEIS FÜR DIE IP-ADRESSE:
        // - Android Emulator: "http://10.0.2.2:8000/"
        // - Physisches Handy im selben WLAN: Die lokale Mac-IP (z.B. "http://192.168.1.50:8000/")
        private const val BASE_URL = "http://10.30.20.130" +
                ":8000/"

        fun create(): AuthApi {
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(AuthApi::class.java)
        }
    }
}
