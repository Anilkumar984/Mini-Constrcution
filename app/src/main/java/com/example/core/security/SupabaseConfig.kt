package com.example.core.security

import com.example.BuildConfig

object SupabaseConfig {
    val url: String get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
    val anonKey: String get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = url.startsWith("https://") &&
            !url.contains("YOUR_PROJECT_REF") &&
            anonKey.isNotBlank() &&
            !anonKey.contains("YOUR_SUPABASE_PUBLISHABLE_ANON_KEY")

    val realtimeWebSocketUrl: String
        get() = url.replaceFirst("https://", "wss://")
            .replaceFirst("http://", "ws://") +
            "/realtime/v1/websocket?apikey=$anonKey&vsn=1.0.0"
}
