package com.example.ui

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

object SecureStorageHelper {
    private const val PREF_FILE_NAME = "secure_user_prefs"
    private const val KEY_JWT_TOKEN = "jwt_auth_token"
    private const val KEY_BIOMETRIC_PREF = "biometric_auth_pref"

    private fun getEncryptedSharedPreferences(context: Context): EncryptedSharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        return EncryptedSharedPreferences.create(
            context,
            PREF_FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        ) as EncryptedSharedPreferences
    }

    fun saveToken(context: Context, token: String) {
        try {
            val prefs = getEncryptedSharedPreferences(context)
            prefs.edit().putString(KEY_JWT_TOKEN, token).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getToken(context: Context): String? {
        return try {
            val prefs = getEncryptedSharedPreferences(context)
            prefs.getString(KEY_JWT_TOKEN, null)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun clearToken(context: Context) {
        try {
            val prefs = getEncryptedSharedPreferences(context)
            prefs.edit().remove(KEY_JWT_TOKEN).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun saveBiometricPreference(context: Context, enabled: Boolean) {
        try {
            val prefs = getEncryptedSharedPreferences(context)
            prefs.edit().putBoolean(KEY_BIOMETRIC_PREF, enabled).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getBiometricPreference(context: Context): Boolean {
        return try {
            val prefs = getEncryptedSharedPreferences(context)
            prefs.getBoolean(KEY_BIOMETRIC_PREF, false)
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
