// app/src/main/java/com/example/chatapp/ui/screens/RegisterScreen.kt
package com.example.chatapp.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chatapp.models.AuthRequest
import com.example.chatapp.network.ApiService
import kotlinx.coroutines.launch

@Composable
fun RegisterScreen(
    onRegisterSuccess: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val api = remember { ApiService.create(context) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Đăng ký", fontSize = 28.sp, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(32.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Mật khẩu") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = { Text("Nhập lại mật khẩu") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        errorMessage?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(24.dp))

        Button(
            onClick = {
                when {
                    email.isBlank() || !email.contains("@") -> errorMessage = "Email không hợp lệ"
                    password.length < 6 -> errorMessage = "Mật khẩu ít nhất 6 ký tự"
                    password != confirmPassword -> errorMessage = "Mật khẩu không khớp"
                    else -> {
                        isLoading = true
                        scope.launch {
                            try {
                                val response = api.register(AuthRequest(email, password))
                                if (response.isSuccessful && response.body()?.success == true) {
                                    val body = response.body()!!

                                    context.getSharedPreferences("ChatApp", 0).edit().apply {
                                        putString("user_email", email)
                                        putString("token", body.token)   // THAY "jwt_token" → "token"                                        apply()
                                    }

                                    onRegisterSuccess(email)
                                } else {
                                    errorMessage = response.body()?.message ?: "Email đã tồn tại"
                                }
                            } catch (e: Exception) {
                                errorMessage = "Lỗi kết nối"
                            } finally {
                                isLoading = false
                            }
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            enabled = !isLoading
        ) {
            if (isLoading) CircularProgressIndicator(Modifier.size(24.dp))
            else Text("Đăng ký", fontSize = 18.sp)
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "Đã có tài khoản? Đăng nhập",
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable { onNavigateBack() }
        )
    }
}