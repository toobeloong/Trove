package com.toobeloong.trove.data.remote

import android.content.Context
import com.toobeloong.trove.BuildConfig

/**
 * 服务器地址与访问令牌配置：优先使用 App 内保存的值，未设置时回落到构建期默认值。
 * 用户可在「统计 → 手机数据库同步」中修改，保存后无需重新打包。
 */
object ApiConfig {
    private const val PREFS = "trove_api"
    private const val KEY_BASE_URL = "base_url"
    private const val KEY_TOKEN = "api_token"

    val defaultBaseUrl: String
        get() = BuildConfig.TROVE_API_BASE.trim().trimEnd('/')

    val defaultToken: String
        get() = BuildConfig.TROVE_API_TOKEN.trim()

    fun current(context: Context): String =
        prefs(context).getString(KEY_BASE_URL, null)
            ?.takeIf { it.isNotBlank() }
            ?: defaultBaseUrl

    fun currentToken(context: Context): String =
        prefs(context).getString(KEY_TOKEN, null)
            ?.takeIf { it.isNotBlank() }
            ?: defaultToken

    fun save(context: Context, raw: String) {
        val normalized = normalize(raw)
        prefs(context).edit().apply {
            if (normalized.isBlank() || normalized == defaultBaseUrl) {
                remove(KEY_BASE_URL)
            } else {
                putString(KEY_BASE_URL, normalized)
            }
        }.apply()
    }

    fun saveToken(context: Context, raw: String) {
        val value = raw.trim()
        prefs(context).edit().apply {
            if (value.isBlank() || value == defaultToken) {
                remove(KEY_TOKEN)
            } else {
                putString(KEY_TOKEN, value)
            }
        }.apply()
    }

    fun reset(context: Context) {
        prefs(context).edit().remove(KEY_BASE_URL).apply()
    }

    fun resetToken(context: Context) {
        prefs(context).edit().remove(KEY_TOKEN).apply()
    }

    fun isCustom(context: Context): Boolean =
        prefs(context).getString(KEY_BASE_URL, null)?.isNotBlank() == true

    fun isTokenCustom(context: Context): Boolean =
        prefs(context).getString(KEY_TOKEN, null)?.isNotBlank() == true

    /** 允许用户输入 “192.168.1.100:8000”，自动补全 http:// 并去掉尾部斜杠 */
    fun normalize(raw: String): String {
        var value = raw.trim().trimEnd('/')
        if (value.isEmpty()) return ""
        if (!value.startsWith("http://") && !value.startsWith("https://")) {
            value = "http://$value"
        }
        return value
    }

    fun isValid(value: String): Boolean {
        val normalized = normalize(value)
        if (!normalized.startsWith("http://") && !normalized.startsWith("https://")) return false
        val host = normalized.removePrefix("http://").removePrefix("https://")
            .substringBefore('/').substringBefore(':')
        return host.isNotBlank() && (host.contains('.') || host.equals("localhost", ignoreCase = true))
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
