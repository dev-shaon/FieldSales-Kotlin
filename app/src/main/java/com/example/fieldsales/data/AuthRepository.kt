package com.example.fieldsales.data

import android.content.Context
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email

class AuthRepository(context: Context) {
    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    fun savedUserId(): String? = prefs.getString("user_id", null)

    suspend fun login(email: String, password: String): Result<String> = try {
        Supabase.client.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
        val id = Supabase.client.auth.currentUserOrNull()?.id ?: error("No user")
        prefs.edit().putString("user_id", id).apply()
        Result.success(id)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun logout() {
        try { Supabase.client.auth.signOut() } catch (_: Exception) {}
        prefs.edit().clear().apply()
    }
}