package com.example.chatapp.network

import android.content.Context
import com.example.chatapp.models.*
import com.google.gson.JsonObject
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

interface ApiService {

    @POST("login")
    suspend fun login(@Body request: AuthRequest): Response<LoginResponse>

    @POST("register")
    suspend fun register(@Body request: AuthRequest): Response<RegisterResponse>

    @Multipart
    @POST("upload")
    suspend fun uploadFile(@Part file: MultipartBody.Part): Response<UploadResponse>

    @Multipart
    @POST("upload")
    suspend fun uploadImages(@Part images: List<MultipartBody.Part>): Response<List<UploadResponse>>

    // --- ĐOẠN SỬA QUAN TRỌNG ---
    @Multipart
    @POST("update-profile")
    suspend fun updateProfile(
        // Bắt buộc có email để Server biết update cho ai
        @Part("email") email: RequestBody,

        // BẮT BUỘC CÓ (KHÔNG ĐƯỢC NULL) - Server cần key này để update tên
        @Part("display_name") displayName: RequestBody?,

        // Ảnh có thể null (nếu user không chọn ảnh mới)
        @Part avatar: MultipartBody.Part?
    ): Response<JsonObject>
    // ---------------------------

    @POST("friend-request")
    suspend fun sendFriendRequest(@Body body: Map<String, String>): Response<JsonObject>

    @POST("friend-response")
    suspend fun respondFriendRequest(@Body body: Map<String, String>): Response<JsonObject>

    @GET("friends")
    suspend fun getFriends(): Response<List<User>>

    @GET("users")
    suspend fun getAllUsers(): Response<List<User>>

    @GET("messages")
    suspend fun getMessages(
        @Query("with") partnerEmail: String,
        @Query("email") emailFallback: String? = null
    ): Response<List<Message>>

    fun updateFcmToken(mapOf: Map<String, String>)


    companion object {
        // Dùng 10.0.2.2 cho Emulator Android Studio
        private const val BASE_URL = "http://10.0.2.2:3000/"

        fun create(context: Context): ApiService {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            }

            val client = OkHttpClient.Builder()
                .addInterceptor(logging)
                .addInterceptor(AuthInterceptor())
                .connectTimeout(40, TimeUnit.SECONDS)
                .readTimeout(40, TimeUnit.SECONDS)
                .writeTimeout(40, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService::class.java)
        }
    }
}