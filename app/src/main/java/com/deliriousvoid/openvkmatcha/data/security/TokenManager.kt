package com.deliriousvoid.openvkmatcha.data.security

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import androidx.security.crypto.MasterKey
import com.deliriousvoid.openvkmatcha.Constants

class TokenManager(private val context: Context) {
    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        SecurityUtils.getEncryptedSharedPreferences(
            context,
            PREF_NAME,
            masterKey
        )
    }

    fun saveToken(token: String) {
        prefs.edit().putString(KEY_TOKEN, token).apply()
    }

    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)

    fun saveInstance(url: String) {
        val cleanUrl = url.trimEnd('/')
        prefs.edit().putString(KEY_INSTANCE, cleanUrl).apply()
    }

    fun getInstance(): String = prefs.getString(KEY_INSTANCE, Constants.DEFAULT_INSTANCE)!!

    fun getWebInstance(): String {
        val instance = getInstance()
        return if (instance.contains("://api.")) {
            instance.replace("://api.", "://")
        } else {
            instance
        }
    }

    fun getWebInstanceHost(): String {
        return try {
            Uri.parse(getWebInstance()).host ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    fun isMainInstance(instanceUrl: String? = null): Boolean {
        val url = instanceUrl ?: getInstance()
        val host = try {
            val cleanUrl = if (url.contains("://api.")) url.replace("://api.", "://") else url
            Uri.parse(if (cleanUrl.contains("://")) cleanUrl else "https://$cleanUrl").host?.lowercase() ?: ""
        } catch (_: Exception) {
            ""
        }
        return host == "openvk.org" || host.endsWith(".openvk.org") || host == "openvk.xyz" || host.endsWith(".openvk.xyz")
    }

    fun updateAccount(token: String, instance: String) {
        prefs.edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_INSTANCE, instance.trimEnd('/'))
            .apply()
    }

    fun getClientName(): String = prefs.getString(KEY_CLIENT_NAME, Constants.CLIENT_NAME) ?: Constants.CLIENT_NAME

    fun saveClientName(name: String) {
        prefs.edit().putString(KEY_CLIENT_NAME, name).apply()
    }

    fun hasToken(): Boolean = !getToken().isNullOrBlank()

    fun clear() {
        prefs.edit().remove(KEY_TOKEN).apply()
    }

    companion object {
        private const val PREF_NAME = "matcha_prefs"
        private const val KEY_TOKEN = "access_token"
        private const val KEY_INSTANCE = "instance_url"
        private const val KEY_CLIENT_NAME = "client_name"
    }
}
