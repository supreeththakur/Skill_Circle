package com.skillcircle.backend

import com.skillcircle.platform.AppStorage

object SupabaseConfig {
    private const val DEFAULT_SUPABASE_URL = "https://cgpwsrpackhjgeqcpclo.supabase.co"
    private const val DEFAULT_SUPABASE_ANON_KEY = "sb_publishable_DeuLHxOxGmzjWUXsg28hPw_umfLJOls"

    private const val KEY_URL = "supabase_url"
    private const val KEY_ANON_KEY = "supabase_anon_key"

    val url: String
        get() = AppStorage.getString(KEY_URL, DEFAULT_SUPABASE_URL)
            .trim()
            .trimEnd('/')
            .ifBlank { DEFAULT_SUPABASE_URL }

    val anonKey: String
        get() = AppStorage.getString(KEY_ANON_KEY, DEFAULT_SUPABASE_ANON_KEY)
            .trim()
            .ifBlank { DEFAULT_SUPABASE_ANON_KEY }

    val isConfigured: Boolean
        get() = url.startsWith("https://") &&
            url.contains(".supabase.co") &&
            anonKey.length > 20

    fun saveCredentials(projectUrl: String, key: String) {
        AppStorage.putString(KEY_URL, projectUrl.trim().trimEnd('/'))
        AppStorage.putString(KEY_ANON_KEY, key.trim())
    }

    fun resetToDefaultCredentials() {
        AppStorage.putString(KEY_URL, DEFAULT_SUPABASE_URL)
        AppStorage.putString(KEY_ANON_KEY, DEFAULT_SUPABASE_ANON_KEY)
    }
}
