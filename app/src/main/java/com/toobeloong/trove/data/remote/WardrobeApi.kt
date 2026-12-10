package com.toobeloong.trove.data.remote

import android.content.Context
import android.util.Base64
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * 手机家用服务器（SQLite）上的 Trove 同步接口。
 *
 * 取代原先的 Supabase 云同步，接口语义与原 PostgREST 调用一一对应：
 *  - upsert: POST /api/wardrobe/{kind}/upsert（按 id 合并）
 *  - select: GET  /api/wardrobe/{kind}?user_id=..&updated_after=..
 *
 * 服务地址可在 App 内修改（统计 → 手机数据库同步），保存后调用 [refresh] 热切换。
 */
object WardrobeApi {
    @Volatile
    private var baseUrl: String = ""

    @Volatile
    private var apiToken: String = ""

    /** 应用启动时调用，读取已保存或默认的服务器地址与访问令牌 */
    fun init(context: Context) {
        baseUrl = ApiConfig.current(context)
        apiToken = ApiConfig.currentToken(context)
    }

    /** 配置变更后调用，无需重启即可切换服务器 */
    fun refresh(context: Context) {
        baseUrl = ApiConfig.current(context)
        apiToken = ApiConfig.currentToken(context)
    }

    val isConfigured: Boolean get() = baseUrl.isNotBlank()
    val endpoint: String get() = baseUrl
    val hasToken: Boolean get() = apiToken.isNotBlank()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
        coerceInputValues = true
    }

    private val client = HttpClient(OkHttp) {
        install(HttpTimeout) {
            requestTimeoutMillis = 20_000
            connectTimeoutMillis = 8_000
        }
    }

    private suspend fun fetch(kind: String, userId: String, since: String?): String =
        client.get("$baseUrl/api/wardrobe/$kind") {
            if (apiToken.isNotBlank()) header("X-Trove-Token", apiToken)
            parameter("user_id", userId)
            if (!since.isNullOrBlank()) parameter("updated_after", since)
        }.bodyAsText()

    private suspend fun push(kind: String, body: String): Int {
        val raw = client.post("$baseUrl/api/wardrobe/$kind/upsert") {
            if (apiToken.isNotBlank()) header("X-Trove-Token", apiToken)
            contentType(ContentType.Application.Json)
            setBody(body)
        }.bodyAsText()
        return runCatching {
            Json.parseToJsonElement(raw).jsonObject["upserted"]?.jsonPrimitive?.int
        }.getOrNull() ?: 0
    }

    suspend fun selectItems(userId: String, since: String?): List<ItemDto> =
        json.decodeFromString(ListSerializer(ItemDto.serializer()), fetch("items", userId, since))

    suspend fun selectOutfits(userId: String, since: String?): List<OutfitDto> =
        json.decodeFromString(ListSerializer(OutfitDto.serializer()), fetch("outfits", userId, since))

    suspend fun selectLogs(userId: String, since: String?): List<WearLogDto> =
        json.decodeFromString(ListSerializer(WearLogDto.serializer()), fetch("logs", userId, since))

    suspend fun upsertItems(rows: List<ItemDto>): Int =
        push("items", json.encodeToString(ListSerializer(ItemDto.serializer()), rows))

    suspend fun upsertOutfits(rows: List<OutfitDto>): Int =
        push("outfits", json.encodeToString(ListSerializer(OutfitDto.serializer()), rows))

    suspend fun upsertLogs(rows: List<WearLogDto>): Int =
        push("logs", json.encodeToString(ListSerializer(WearLogDto.serializer()), rows))

    suspend fun selectMembers(userId: String, since: String?): List<MemberDto> =
        json.decodeFromString(ListSerializer(MemberDto.serializer()), fetch("members", userId, since))

    suspend fun upsertMembers(rows: List<MemberDto>): Int =
        push("members", json.encodeToString(ListSerializer(MemberDto.serializer()), rows))

    /** 上传图片文件（幂等：服务器已有同名文件时直接忽略内容） */
    suspend fun uploadImage(name: String, bytes: ByteArray): Boolean {
        val body = buildJsonObject {
            put("name", name)
            put("data", Base64.encodeToString(bytes, Base64.NO_WRAP))
        }.toString()
        val raw = client.post("$baseUrl/api/wardrobe/images") {
            if (apiToken.isNotBlank()) header("X-Trove-Token", apiToken)
            contentType(ContentType.Application.Json)
            setBody(body)
        }.bodyAsText()
        return runCatching {
            Json.parseToJsonElement(raw).jsonObject["name"]?.jsonPrimitive != null
        }.getOrDefault(false)
    }

    /** 从服务器下载图片文件；服务器没有该文件时返回 null */
    suspend fun downloadImage(name: String): ByteArray? {
        val response = client.get("$baseUrl/images/$name") {
            if (apiToken.isNotBlank()) header("X-Trove-Token", apiToken)
        }
        if (response.status != HttpStatusCode.OK) return null
        return response.bodyAsBytes()
    }
}
