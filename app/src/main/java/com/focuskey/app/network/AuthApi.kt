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
        const val DEFAULT_BASE_URL ="http://10.30.20.130:8000/"

        //getting ready for retrofit to parse the right http
        fun formatBaseUrl(input: String): String{
            var url = input.trim()
            if (!url.startsWith("http://") && !url.startsWith("https://")){
                url = "http://$url"
            }

            if (!url.endsWith("/")){
                url = "$url/"
            }
            return url
        }

        fun create(baseUrl: String = DEFAULT_BASE_URL): AuthApi {
            val formattedUrl = formatBaseUrl(baseUrl)
            return Retrofit.Builder()
                .baseUrl(formattedUrl)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(AuthApi::class.java)
        }
    }

}
