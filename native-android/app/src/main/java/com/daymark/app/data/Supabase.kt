package com.daymark.app.data

import com.daymark.app.BuildConfig
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth

/**
 * Uses the existing EONIS Supabase project credentials supplied at build time.
 * Never place a service-role key in this Android client.
 */
object EonisSupabase {
    val isConfigured: Boolean
        get() = BuildConfig.SUPABASE_URL.isNotBlank() &&
            BuildConfig.SUPABASE_ANON_KEY.isNotBlank()

    val client by lazy {
        require(isConfigured) { "Supabase build configuration is missing." }
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_ANON_KEY
        ) {
            install(Auth)
        }
    }
}
