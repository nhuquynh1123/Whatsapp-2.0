package com.example.chatapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Person // Icon cho Profile
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.chatapp.models.User
import com.example.chatapp.network.ApiService
import com.example.chatapp.network.SocketManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserListScreen(
    currentUserEmail: String,
    onUserClick: (String) -> Unit,
    onLogout: () -> Unit,
    // --- SỬA DÒNG NÀY: Nhận 2 tham số (Tên, AvatarUrl) ---
    onNavigateToProfile: (String, String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val apiService = remember { ApiService.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    var users by remember { mutableStateOf<List<User>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Hàm tải danh sách bạn bè
    val loadFriends = {
        scope.launch {
            isLoading = true
            errorMessage = null
            try {
                val response = apiService.getFriends()
                if (response.isSuccessful) {
                    users = response.body() ?: emptyList()
                } else {
                    errorMessage = "Lỗi tải danh sách: ${response.code()}"
                }
            } catch (e: Exception) {
                errorMessage = "Lỗi kết nối: ${e.message}"
                e.printStackTrace()
            } finally {
                isLoading = false
            }
        }
    }

    // Kết nối Socket và tải dữ liệu lần đầu
    LaunchedEffect(Unit) {
        loadFriends()
        // Lưu ý: Nếu bạn chạy máy thật thì đổi IP 10.0.2.2 thành IP máy tính
        SocketManager.connect("http://10.0.2.2:3000")
        SocketManager.registerUser(currentUserEmail)

        // Lắng nghe sự kiện real-time
        SocketManager.onFriendRequest = { loadFriends() }
        SocketManager.onFriendAccepted = { loadFriends() }
    }

    // Dialog xác nhận đăng xuất
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Đăng xuất") },
            text = { Text("Bạn có chắc chắn muốn đăng xuất?") },
            confirmButton = {
                TextButton(onClick = {
                    context.getSharedPreferences("ChatApp", android.content.Context.MODE_PRIVATE)
                        .edit().clear().apply()
                    SocketManager.disconnect()
                    showLogoutDialog = false
                    onLogout()
                }) {
                    Text("Đăng xuất", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("Hủy") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ChatApp", fontWeight = FontWeight.Bold) },
                actions = {
                    // --- NÚT MỞ HỒ SƠ CÁ NHÂN ---
                    IconButton(onClick = {
                        // Lấy tên từ email để hiển thị tạm
                        val defaultName = if (currentUserEmail.contains("@"))
                            currentUserEmail.split("@").first()
                        else "Me"

                        // Chuyển sang màn hình Profile (Avatar null để hiện mặc định)
                        onNavigateToProfile(defaultName, null)
                    }) {
                        Icon(Icons.Default.Person, "Hồ sơ cá nhân")
                    }

                    // Nút Đăng xuất
                    IconButton(onClick = { showLogoutDialog = true }) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, "Đăng xuất")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when {
                isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                errorMessage != null -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { loadFriends() }) {
                            Text("Thử lại")
                        }
                    }
                }
                users.isEmpty() -> {
                    Text(
                        text = "Chưa có bạn bè\nGửi lời mời kết bạn đi nào!",
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    LazyColumn(contentPadding = PaddingValues(8.dp)) {
                        items(users) { user ->
                            UserItem(
                                user = user,
                                onUserClick = { onUserClick(user.email) },
                                onSendRequest = {
                                    scope.launch {
                                        try {
                                            apiService.sendFriendRequest(mapOf("to" to user.email))
                                            snackbarHostState.showSnackbar("Đã gửi lời mời!")
                                            loadFriends() // Reload lại để cập nhật trạng thái
                                        } catch (e: Exception) {
                                            snackbarHostState.showSnackbar("Lỗi: ${e.message}")
                                        }
                                    }
                                },
                                onAcceptRequest = {
                                    scope.launch {
                                        try {
                                            apiService.respondFriendRequest(
                                                mapOf("from" to user.email, "accept" to "true")
                                            )
                                            loadFriends() // Reload lại để cập nhật trạng thái
                                        } catch (e: Exception) {
                                            snackbarHostState.showSnackbar("Lỗi: ${e.message}")
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserItem(
    user: User,
    onUserClick: () -> Unit,
    onSendRequest: () -> Unit,
    onAcceptRequest: () -> Unit
) {
    val relation = user.relation ?: "none"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(enabled = relation == "friend", onClick = onUserClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar
            if (!user.avatar.isNullOrEmpty()) {
                AsyncImage(
                    model = user.avatar,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp).clip(CircleShape),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (user.email.isNotEmpty()) user.email.first().uppercaseChar().toString() else "?",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            // Thông tin người dùng
            Column(Modifier.weight(1f)) {
                Text(
                    text = user.displayName ?: user.email.split("@").first(),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )
                Text(
                    text = when (relation) {
                        "friend" -> if (user.status == "online") "Đang hoạt động" else "Offline"
                        "pending" -> "Đã gửi lời mời"
                        "sent" -> "Đang chờ chấp nhận"
                        else -> "Người lạ"
                    },
                    color = if (relation == "friend" && user.status == "online")
                        Color(0xFF4CAF50) else Color.Gray,
                    fontSize = 14.sp
                )
            }

            // Nút hành động (Kết bạn/Chấp nhận)
            when (relation) {
                "none" -> {
                    IconButton(onClick = onSendRequest) {
                        Icon(Icons.Default.PersonAdd, "Kết bạn", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                "sent" -> {
                    Button(
                        onClick = onAcceptRequest,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("Chấp nhận", fontSize = 12.sp)
                    }
                }
                "pending" -> {
                    Text("Đã gửi", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                }
                "friend" -> {
                    // Dấu chấm xanh nếu online
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(
                                if (user.status == "online") Color(0xFF4CAF50) else Color.LightGray
                            )
                    )
                }
            }
        }
    }
}