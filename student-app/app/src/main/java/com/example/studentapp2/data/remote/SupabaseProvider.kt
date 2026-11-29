package com.example.studentapp2.data.remote

import com.example.studentappgpm.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest

object SupabaseProvider {
    const val AUTH_CALLBACK_URI = "mygpm://auth/callback"

    private var instance: SupabaseClient? = null

    fun createClientOrNull(): SupabaseClient? {
        instance?.let { return it }

        val url = BuildConfig.MYGPM_SUPABASE_URL.trim()
        val publishableKey = BuildConfig.MYGPM_SUPABASE_PUBLISHABLE_KEY.trim()
        if (url.isEmpty() || publishableKey.isEmpty()) return null

        return createSupabaseClient(
            supabaseUrl = url,
            supabaseKey = publishableKey
        ) {
            install(Auth)
            install(Postgrest)
        }.also { instance = it }
    }
}
