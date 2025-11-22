package com.example.chatapp.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.chatapp.models.Message
import com.example.chatapp.models.SendMessageData
import com.example.chatapp.network.ApiService
import com.example.chatapp.network.SocketManager
import com.example.chatapp.ui.theme.MessageReceived
import com.example.chatapp.ui.theme.MessageSent
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    senderEmail: String,
    receiverEmail: String,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val api = remember { ApiService.create(context) }

    var messages by remember { mutableStateOf<List<Message>>(emptyList()) }
    var inputText by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var isSending by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    // --- ĐÂY LÀ ĐOẠN BẠN ĐANG THIẾU ---
    // Gọi API lấy lịch sử tin nhắn khi vừa vào màn hình
    LaunchedEffect(receiverEmail) {
        if (senderEmail.isBlank() || receiverEmail.isBlank()) return@LaunchedEffect

        try {
            val response = api.getMessages(
                partnerEmail = receiverEmail,
                emailFallback = senderEmail
            )
            if (response.isSuccessful && response.body() != null) {
                messages = response.body()!!
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    // ----------------------------------

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        selectedImageUri = uri
    }

    // Socket Listeners (Nhận tin nhắn mới)
    LaunchedEffect(Unit) {
        SocketManager.onMessageReceived = { msg ->
            val s = msg.sender ?: ""
            val r = msg.receiver ?: ""
            if ((s == senderEmail && r == receiverEmail) || (s == receiverEmail && r == senderEmail)) {
                messages = messages + msg
            }
        }

        SocketManager.onMessageDeleted = { id ->
            messages = messages.filter { it.id != id }
        }

        SocketManager.onMessagesRead = { from, reader ->
            if (from == receiverEmail && reader == senderEmail) {
                messages = messages.map {
                    if (it.sender == receiverEmail && it.receiver == senderEmail) it.copy(isRead = 1) else it
                }
            }
        }
    }

    // Đánh dấu đã đọc
    LaunchedEffect(receiverEmail) {
        if (receiverEmail.isNotBlank()) {
            SocketManager.markAsRead(receiverEmail)
        }
    }

    // Tự động cuộn xuống cuối
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            SocketManager.onMessageReceived = null
            SocketManager.onMessageDeleted = null
            SocketManager.onMessagesRead = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val name = if (receiverEmail.contains("@")) receiverEmail.split("@")[0] else receiverEmail
                    Text(name)
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {

            // Danh sách tin nhắn
            LazyColumn(
                modifier = Modifier.weight(1f),
                state = listState,
                contentPadding = PaddingValues(8.dp)
            ) {
                items(messages) { message ->
                    MessageBubble(
                        message = message,
                        isMine = message.sender == senderEmail,
                        onDelete = { forEveryone ->
                            message.id?.let { SocketManager.deleteMessage(it, forEveryone) }
                        }
                    )
                }
            }

            // Thanh nhập tin nhắn
            Surface(shadowElevation = 8.dp) {
                Column(Modifier.padding(8.dp)) {
                    if (selectedImageUri != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Đã chọn 1 ảnh", color = Color.Blue)
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { selectedImageUri = null }) { Text("Hủy") }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { imagePicker.launch("image/*") }) {
                            Icon(Icons.Default.AttachFile, contentDescription = "Ảnh")
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Nhập tin nhắn...") },
                            shape = RoundedCornerShape(24.dp)
                        )

                        IconButton(
                            onClick = {
                                if (inputText.isBlank() && selectedImageUri == null) return@IconButton
                                isSending = true
                                scope.launch {
                                    try {
                                        val imageUrls = if (selectedImageUri != null) {
                                            val file = uriToFile(context, selectedImageUri!!)
                                            val part = MultipartBody.Part.createFormData("file", file.name, file.asRequestBody("image/*".toMediaTypeOrNull()))
                                            val resp = api.uploadFile(part)
                                            if (resp.isSuccessful) listOf(resp.body()!!.url) else emptyList()
                                        } else emptyList()

                                        SocketManager.sendMessage(
                                            SendMessageData(senderEmail, receiverEmail, inputText.trim(), imageUrls)
                                        )
                                        inputText = ""
                                        selectedImageUri = null
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    } finally {
                                        isSending = false
                                    }
                                }
                            },
                            enabled = !isSending
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Gửi")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MessageBubble(message: Message, isMine: Boolean, onDelete: (Boolean) -> Unit) {
    var showMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        if (!isMine) {
            Text(
                text = message.sender?.split("@")?.firstOrNull() ?: "Unknown",
                fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(start = 12.dp)
            )
        }

        Box {
            Column {
                if (!message.imageUrls.isNullOrEmpty()) {
                    AsyncImage(
                        model = message.imageUrls.first(),
                        contentDescription = null,
                        modifier = Modifier.size(200.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                if (!message.content.isNullOrEmpty()) {
                    Surface(
                        color = if (isMine) MessageSent else MessageReceived,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.widthIn(max = 300.dp)
                    ) {
                        Text(text = message.content, modifier = Modifier.padding(12.dp), color = if (isMine) Color.White else Color.Black)
                    }
                }
            }

            if (isMine) {
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(text = { Text("Xóa cho tôi") }, onClick = { onDelete(false); showMenu = false })
                    DropdownMenuItem(text = { Text("Xóa tất cả") }, onClick = { onDelete(true); showMenu = false })
                }
                IconButton(onClick = { showMenu = true }, modifier = Modifier.align(Alignment.TopEnd)) {
                    Icon(Icons.Default.MoreVert, null, tint = Color.Gray, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

private fun uriToFile(context: android.content.Context, uri: Uri): File {
    val file = File(context.cacheDir, "chat_upload_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        file.outputStream().use { output -> input.copyTo(output) }
    }
    return file
}