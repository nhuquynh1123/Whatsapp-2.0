// app/src/main/java/com/example/chatapp/models/Models.kt
package com.example.chatapp.models

import com.google.gson.annotations.SerializedName

data class User(
    val id: Int? = null,
    val email: String,
    val avatar: String? = null,
    val status: String = "offline",
    @SerializedName("last_seen") val lastSeen: String? = null,
    @SerializedName("display_name") val displayName: String? = null,
    val relation: String? = "none"
)

data class Message(
    val id: Int? = null,
    val sender: String,
    val receiver: String? = null,
    val content: String = "",
    @SerializedName("image_urls") val imageUrls: List<String> = emptyList(),
    val type: String = "text",
    @SerializedName("is_read") val isRead: Int = 0,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("deleted_for") val deletedFor: String? = null
)

// PHẢI CÓ TOKEN Ở ĐÂY – BẮT BUỘC!!!
data class LoginResponse(
    val success: Boolean,
    val user: User? = null,
    val token: String,           // BẮT BUỘC CÓ
    val message: String? = null,
    val error: String? = null
)

data class RegisterResponse(
    val success: Boolean,
    val token: String,           // BẮT BUỘC CÓ
    val message: String? = null,
    val error: String? = null
)

data class UploadResponse(val url: String)

data class SendMessageData(
    val sender: String,
    val receiver: String? = null,
    val content: String = "",
    val imageUrls: List<String> = emptyList()
)

data class UserStatusData(val email: String, val status: String)
data class TypingData(val sender: String, val receiver: String)