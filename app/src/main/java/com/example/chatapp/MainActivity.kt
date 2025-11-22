package com.example.chatapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.example.chatapp.ui.navigation.AppNavigation
import com.example.chatapp.ui.theme.ChatAppTheme

class MainActivity : ComponentActivity() {

    // 1. Đăng ký bộ lắng nghe kết quả khi người dùng bấm "Cho phép" hoặc "Từ chối"
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            // Người dùng chọn "Allow"
            Toast.makeText(this, "Đã bật thông báo!", Toast.LENGTH_SHORT).show()
        } else {
            // Người dùng chọn "Don't allow"
            Toast.makeText(this, "Bạn đã từ chối nhận thông báo :(", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 2. Gọi hàm xin quyền ngay khi mở App
        askNotificationPermission()

        setContent {
            ChatAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()
                }
            }
        }
    }

    // 3. Hàm kiểm tra phiên bản Android và xin quyền
    private fun askNotificationPermission() {
        // Chỉ Android 13 (API 33 - Tiramisu) trở lên mới cần xin quyền này
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                // Đã có quyền rồi -> Không làm gì cả
            } else {
                // Chưa có quyền -> Hiện bảng hỏi người dùng
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}