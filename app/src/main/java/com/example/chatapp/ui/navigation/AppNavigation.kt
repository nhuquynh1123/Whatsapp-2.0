package com.example.chatapp.ui.navigation

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.chatapp.ui.screens.ChatScreen
import com.example.chatapp.ui.screens.LoginScreen
import com.example.chatapp.ui.screens.ProfileScreen
import com.example.chatapp.ui.screens.RegisterScreen
import com.example.chatapp.ui.screens.UserListScreen
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Register : Screen("register")

    object UserList : Screen("userList/{userEmail}") {
        fun createRoute(userEmail: String): String {
            val safeEmail = if (userEmail.isNotBlank()) userEmail else "unknown"
            return "userList/$safeEmail"
        }
    }

    object Chat : Screen("chat/{senderEmail}/{receiverEmail}") {
        fun createRoute(senderEmail: String, receiverEmail: String) =
            "chat/$senderEmail/$receiverEmail"
    }

    object Profile : Screen("profile/{email}/{name}/{avatar}") {
        fun createRoute(email: String, name: String?, avatar: String?): String {
            val safeEmail = if (email.isNotBlank()) {
                URLEncoder.encode(email, StandardCharsets.UTF_8.toString())
            } else "unknown"

            val safeName = if (!name.isNullOrBlank()) {
                URLEncoder.encode(name, StandardCharsets.UTF_8.toString())
            } else "User"

            // Nếu avatar null, truyền chuỗi "null"
            val safeAvatar = if (!avatar.isNullOrBlank()) {
                URLEncoder.encode(avatar, StandardCharsets.UTF_8.toString())
            } else "null"

            return "profile/$safeEmail/$safeName/$safeAvatar"
        }
    }
}

@Composable
fun AppNavigation(navController: NavHostController = rememberNavController()) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("ChatApp", Context.MODE_PRIVATE)
    var startDestination by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val savedEmail = prefs.getString("user_email", null)
        startDestination = if (!savedEmail.isNullOrBlank()) {
            Screen.UserList.createRoute(savedEmail)
        } else {
            Screen.Login.route
        }
    }

    if (startDestination != null) {
        NavHost(
            navController = navController,
            startDestination = startDestination!!
        ) {
            composable(Screen.Login.route) {
                LoginScreen(
                    onNavigateToRegister = { navController.navigate(Screen.Register.route) },
                    onLoginSuccess = { email ->
                        prefs.edit().putString("user_email", email).apply()
                        navController.navigate(Screen.UserList.createRoute(email)) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.Register.route) {
                RegisterScreen(
                    onRegisterSuccess = { email ->
                        prefs.edit().putString("user_email", email).apply()
                        navController.navigate(Screen.UserList.createRoute(email)) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    },
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Screen.UserList.route,
                arguments = listOf(navArgument("userEmail") { type = NavType.StringType })
            ) { backStackEntry ->
                val userEmail = backStackEntry.arguments?.getString("userEmail") ?: ""

                UserListScreen(
                    currentUserEmail = userEmail,
                    onUserClick = { receiverEmail ->
                        navController.navigate(Screen.Chat.createRoute(userEmail, receiverEmail))
                    },
                    onNavigateToProfile = { name, avatarUrl ->
                        navController.navigate(Screen.Profile.createRoute(userEmail, name, avatarUrl))
                    },
                    onLogout = {
                        prefs.edit().clear().apply()
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = Screen.Chat.route,
                arguments = listOf(
                    navArgument("senderEmail") { type = NavType.StringType },
                    navArgument("receiverEmail") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val senderEmail = backStackEntry.arguments?.getString("senderEmail") ?: ""
                val receiverEmail = backStackEntry.arguments?.getString("receiverEmail") ?: ""
                ChatScreen(senderEmail, receiverEmail) { navController.popBackStack() }
            }

            // --- ĐÂY LÀ PHẦN SỬA LỖI CRASH ---
            composable(
                route = Screen.Profile.route,
                arguments = listOf(
                    navArgument("email") { type = NavType.StringType },
                    navArgument("name") { type = NavType.StringType },

                    // QUAN TRỌNG: Thêm nullable = true cho avatar
                    navArgument("avatar") {
                        type = NavType.StringType
                        nullable = true
                    }
                )
            ) { backStackEntry ->
                val emailRaw = backStackEntry.arguments?.getString("email") ?: ""
                val nameRaw = backStackEntry.arguments?.getString("name") ?: "User"
                val avatarRaw = backStackEntry.arguments?.getString("avatar")

                // Giải mã
                val email = URLDecoder.decode(emailRaw, StandardCharsets.UTF_8.toString())
                val name = URLDecoder.decode(nameRaw, StandardCharsets.UTF_8.toString())

                // Xử lý logic: Nếu chuỗi là "null" hoặc null thật -> Trả về null
                val avatar = if (avatarRaw == "null" || avatarRaw.isNullOrBlank()) null
                else URLDecoder.decode(avatarRaw, StandardCharsets.UTF_8.toString())

                ProfileScreen(
                    currentEmail = email,
                    currentName = name,
                    currentAvatarUrl = avatar,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}