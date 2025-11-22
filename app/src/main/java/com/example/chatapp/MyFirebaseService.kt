package com.example.chatapp

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.chatapp.network.ApiService
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.random.Random

class MyFirebaseService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("FCM_TOKEN", "Token mới: $token")
        sendTokenToServer(token)
    }

    // Hàm này chạy khi có tin nhắn đến
    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        // Lấy thông tin tin nhắn
        val title = message.notification?.title ?: "Tin nhắn mới"
        val body = message.notification?.body ?: message.data["body"] ?: "Bạn có tin nhắn"

        Log.d("FCM_MSG", "Nhận tin: $body - Đang tạo thông báo...")

        // GỌI HÀM HIỆN THÔNG BÁO
        showNotification(title, body)
    }

    private fun showNotification(title: String, body: String) {
        // ID này phải khớp với meta-data trong Manifest (nếu có)
        val channelId = "chat_messages"
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // 1. Tạo Channel (Bắt buộc cho Android 8.0+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Tin nhắn chat",
                NotificationManager.IMPORTANCE_HIGH // QUAN TRỌNG: HIGH mới hiện lên và rung
            ).apply {
                enableVibration(true)
                description = "Thông báo tin nhắn từ bạn bè"
            }
            notificationManager.createNotificationChannel(channel)
        }

        // 2. Tạo Intent để khi bấm vào thông báo thì mở MainActivity
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

        // Sửa lỗi crash trên Android 12+ (bắt buộc dùng FLAG_IMMUTABLE)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )

        // 3. Xây dựng giao diện
        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info) // Hoặc R.drawable.ic_launcher_foreground
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVibrate(longArrayOf(1000, 1000, 1000)) // Rung mạnh
            .setContentIntent(pendingIntent)

        // 4. Hiển thị
        notificationManager.notify(Random.nextInt(), builder.build())
    }

    private fun sendTokenToServer(token: String) {
        val context = applicationContext
        val prefs = context.getSharedPreferences("ChatApp", Context.MODE_PRIVATE)
        val email = prefs.getString("user_email", null)

        if (email != null) {
            val api = ApiService.create(context)
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    api.updateFcmToken(mapOf("email" to email, "fcmToken" to token))
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}