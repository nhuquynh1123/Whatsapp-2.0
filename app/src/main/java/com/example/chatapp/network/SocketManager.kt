package com.example.chatapp.network

import com.example.chatapp.models.Message
import com.example.chatapp.models.SendMessageData
import io.socket.client.IO
import io.socket.client.Socket
import org.json.JSONArray
import org.json.JSONObject

// socket manager (chỉ cập nhật phần parse / connect guard)
object SocketManager {
    private var socket: Socket? = null

    var onMessageReceived: ((Message) -> Unit)? = null
    var onMessageDeleted: ((Int) -> Unit)? = null
    var onMessagesRead: ((sender: String, reader: String) -> Unit)? = null
    var onFriendRequest: ((String) -> Unit)? = null
    var onFriendAccepted: (() -> Unit)? = null

    fun connect(url: String = "http://10.0.2.2:3000") {
        if (socket?.connected() == true) return
        socket = IO.socket(url)
        socket?.connect()
        setupListeners()
    }

    private fun setupListeners() {
        socket?.apply {
            on("receive_message") { args ->
                val data = try { args[0] as JSONObject } catch (e: Exception) { null } ?: return@on
                // Thận trọng: server có thể gửi camelCase hoặc snake_case -> kiểm tra cả 2
                val imageArr = when {
                    data.has("imageUrls") -> data.optJSONArray("imageUrls")
                    data.has("image_urls") -> data.optJSONArray("image_urls")
                    else -> null
                }
                val imageUrls = imageArr?.let { arr -> (0 until arr.length()).map { arr.getString(it) } } ?: emptyList()

                val isRead = when {
                    data.has("isRead") -> data.optInt("isRead", 0)
                    data.has("is_read") -> data.optInt("is_read", 0)
                    else -> 0
                }

                val msg = Message(
                    id = data.optInt("id"),
                    sender = data.optString("sender"),
                    receiver = data.optString("receiver"),
                    content = data.optString("content"),
                    imageUrls = imageUrls,
                    type = data.optString("type", "text"),
                    isRead = isRead,
                    createdAt = data.optString("createdAt").ifBlank { data.optString("created_at") }
                )
                onMessageReceived?.invoke(msg)
            }

            on("message_deleted") { args ->
                val data = args.getOrNull(0) as? JSONObject ?: return@on
                // server sends { messageId: id }
                val id = data.optInt("messageId", -1)
                if (id != -1) onMessageDeleted?.invoke(id)
            }

            on("messages_read") { args ->
                val data = args.getOrNull(0) as? JSONObject ?: return@on
                val sender = data.optString("sender", data.optString("from"))
                val reader = data.optString("reader")
                onMessagesRead?.invoke(sender, reader)
            }

            on("friend_request") { args ->
                val data = args.getOrNull(0) as? JSONObject ?: return@on
                val from = data.optString("from")
                onFriendRequest?.invoke(from)
            }

            on("friend_accepted") {
                onFriendAccepted?.invoke()
            }
        }
    }

    fun sendMessage(data: SendMessageData) {
        if (socket == null || socket?.connected() != true) return
        val json = JSONObject().apply {
            put("sender", data.sender)
            put("receiver", data.receiver)
            put("content", data.content)
            put("imageUrls", org.json.JSONArray(data.imageUrls))
        }
        socket?.emit("send_message", json)
    }

    fun markAsRead(partner: String) {
        if (socket == null || socket?.connected() != true) return
        socket?.emit("mark_as_read", JSONObject().put("partner", partner))
    }

    fun deleteMessage(messageId: Int, forEveryone: Boolean = false) {
        if (socket == null || socket?.connected() != true) return
        socket?.emit("delete_message", JSONObject().apply {
            put("messageId", messageId)
            put("forEveryone", forEveryone)
        })
    }

    fun registerUser(email: String) {
        if (socket == null || socket?.connected() != true) return
        socket?.emit("register_user", email)
    }

    fun disconnect() {
        socket?.disconnect()
        socket = null
    }
}
