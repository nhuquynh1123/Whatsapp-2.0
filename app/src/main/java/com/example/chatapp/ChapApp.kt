// app/src/main/java/com/example/chatapp/ChatApp.kt
package com.example.chatapp

import android.app.Application

class ChatApp : Application() {
    companion object {
        var instance: ChatApp? = null
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }
}