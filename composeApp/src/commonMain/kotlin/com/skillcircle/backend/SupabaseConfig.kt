package com.skillcircle.backend

import com.skillcircle.platform.AppStorage

object SupabaseConfig {
    // Optionally hardcode your Supabase Project URL and Anon Key here,
    // or configure them anytime inside the app under Account -> Settings -> Supabase Backend.
    private const val DEFAULT_SUPABASE_URL = ""
    private const val DEFAULT_SUPABASE_ANON_KEY = ""

    private const val KEY_URL = "supabase_url"
    private const val KEY_ANON_KEY = "supabase_anon_key"

    val url: String
        get() = AppStorage.getString(KEY_URL, DEFAULT_SUPABASE_URL).trim().trimEnd('/')

    val anonKey: String
        get() = AppStorage.getString(KEY_ANON_KEY, DEFAULT_SUPABASE_ANON_KEY).trim()

    val isConfigured: Boolean
        get() = url.startsWith("https://") &&
            url.contains(".supabase.co") &&
            anonKey.length > 20

    fun saveCredentials(projectUrl: String, key: String) {
        AppStorage.putString(KEY_URL, projectUrl.trim().trimEnd('/'))
        AppStorage.putString(KEY_ANON_KEY, key.trim())
    }

    fun clearCredentials() {
        AppStorage.putString(KEY_URL, "")
        AppStorage.putString(KEY_ANON_KEY, "")
    }
}
