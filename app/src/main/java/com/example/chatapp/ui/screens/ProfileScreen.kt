package com.example.chatapp.ui.screens

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.chatapp.network.ApiService
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    currentEmail: String,
    currentName: String,
    currentAvatarUrl: String?,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val api = remember { ApiService.create(context) }

    // State
    var displayName by remember { mutableStateOf(currentName) }
    var avatarUri by remember { mutableStateOf<Uri?>(null) } // Uri ảnh mới chọn
    var isLoading by remember { mutableStateOf(false) }

    // Bộ chọn ảnh
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            avatarUri = uri
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Hồ sơ cá nhân") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // --- KHU VỰC AVATAR ---
            Box(
                modifier = Modifier.size(120.dp),
                contentAlignment = Alignment.BottomEnd
            ) {
                // Hiển thị Avatar
                AsyncImage(
                    model = avatarUri ?: currentAvatarUrl ?: "https://ui-avatars.com/api/?name=$currentEmail&background=random",
                    contentDescription = "Avatar",
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(Color.LightGray)
                        .clickable { imagePicker.launch("image/*") }, // Click để đổi ảnh
                    contentScale = ContentScale.Crop
                )

                // Nút icon camera nhỏ
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(36.dp)
                        .clickable { imagePicker.launch("image/*") }
                ) {
                    Icon(
                        Icons.Default.CameraAlt,
                        contentDescription = "Đổi ảnh",
                        tint = Color.White,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- FORM THÔNG TIN ---

            // Email (Read only)
            OutlinedTextField(
                value = currentEmail,
                onValueChange = {},
                label = { Text("Email") },
                readOnly = true,
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Tên hiển thị (Editable)
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Tên hiển thị") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                trailingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))

            // --- NÚT LƯU ---
            Button(
                onClick = {
                    if (isLoading) return@Button
                    isLoading = true

                    scope.launch {
                        try {
                            updateProfile(
                                context = context,
                                api = api,
                                email = currentEmail,
                                newName = displayName,
                                avatarUri = avatarUri,
                                onSuccess = {
                                    isLoading = false
                                    Toast.makeText(context, "Cập nhật thành công!", Toast.LENGTH_SHORT).show()
                                    // Có thể navigate back hoặc refresh data ở đây
                                },
                                onError = {
                                    isLoading = false
                                    Toast.makeText(context, "Cập nhật thất bại", Toast.LENGTH_SHORT).show()
                                }
                            )
                        } catch (e: Exception) {
                            isLoading = false
                            e.printStackTrace()
                            Toast.makeText(context, "Lỗi: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Đang lưu...")
                } else {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Lưu thay đổi", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// --- HÀM LOGIC GỌI API ---
suspend fun updateProfile(
    context: Context,
    api: ApiService,
    email: String,
    newName: String,
    avatarUri: Uri?,
    onSuccess: () -> Unit,
    onError: () -> Unit
) {
    // 1. Tạo RequestBody cho Email (Bắt buộc)
    val emailPart = email.toRequestBody("text/plain".toMediaTypeOrNull())

    // 2. Tạo RequestBody cho Tên (Optional)
    val namePart = if (newName.isNotBlank()) {
        newName.toRequestBody("text/plain".toMediaTypeOrNull())
    } else null

    // 3. Tạo Multipart cho Avatar (Optional)
    val avatarPart: MultipartBody.Part? = if (avatarUri != null) {
        val file = uriToFileProfile(context, avatarUri) // Hàm convert Uri -> File
        val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
        MultipartBody.Part.createFormData("avatar", file.name, requestFile)
    } else {
        null
    }

    // 4. Gọi API
    val response = api.updateProfile(
        email = emailPart,
        displayName = namePart,
        avatar = avatarPart
    )

    if (response.isSuccessful) {
        onSuccess()
    } else {
        onError()
    }
}

// Hàm hỗ trợ convert Uri sang File (Giống bên ChatScreen nhưng đổi tên để tránh trùng)
fun uriToFileProfile(context: Context, uri: Uri): File {
    val file = File(context.cacheDir, "avatar_temp.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        file.outputStream().use { output -> input.copyTo(output) }
    }
    return file
}