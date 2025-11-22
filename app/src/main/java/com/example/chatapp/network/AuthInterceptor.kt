package com.example.chatapp.network

import com.example.chatapp.ChatApp
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        // Lấy token từ SharedPreferences
        val token = ChatApp.instance
            ?.getSharedPreferences("ChatApp", 0)
            ?.getString("token", null)

        // Nếu không có token → tiếp tục request bình thường
        if (token.isNullOrEmpty()) {
            return chain.proceed(originalRequest)
        }

        // Thêm Authorization header
        val requestWithToken = originalRequest.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()

        return chain.proceed(requestWithToken)
    }
}
