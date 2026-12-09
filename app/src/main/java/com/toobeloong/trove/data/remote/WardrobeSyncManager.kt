package com.toobeloong.trove.data.remote

import android.content.Context
import com.toobeloong.trove.data.AppRepository
import com.toobeloong.trove.data.RemoteBundle
import com.toobeloong.trove.util.ImageStore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

data class SyncReport(
    val pushed: Int,
    val pulled: Int,
    val checked: Int = 0
)

/**
 * 与手机家用服务器上的 MariaDB 同步（取代原先的 Supabase）。
 * 本地 Room 仍是第一数据源，断网/服务不可用时只影响同步，不影响使用。
 */
class WardrobeSyncManager(context: Context, private val repo: AppRepository) {
    private val syncMutex = Mutex()
    private val appContext = context.applicationContext
    private val prefs = context.applicationContext
        .getSharedPreferences("wardrobe_sync", Context.MODE_PRIVATE)

    private fun deviceId(): String {
        prefs.getString("device_id", null)?.let { return it }
        val id = UUID.randomUUID().toString()
        prefs.edit().putString("device_id", id).apply()
        return id
    }

    private fun lastPullAt(): Long = prefs.getLong("last_pull_at", 0L)

    /** 家用服务器单用户场景：固定 user_id，多设备共享同一衣橱 */
    fun currentUserId(): String =
        prefs.getString("user_id", null) ?: DEFAULT_USER.also {
            prefs.edit().putString("user_id", it).apply()
        }

    suspend fun sync(manual: Boolean = false): Result<SyncReport> =
        syncMutex.withLock { syncInternal(manual) }

    private suspend fun syncInternal(manual: Boolean): Result<SyncReport> = runCatching {
        requireConfigured()
        val userId = currentUserId()
        val device = deviceId()

        val dirty = repo.collectDirty()
        var pushed = 0
        if (dirty.items.isNotEmpty()) {
            uploadImages(dirty.items.mapNotNull { it.imagePath })
            WardrobeApi.upsertItems(dirty.items.map { ItemDto.from(it, userId, device) })
        }
        if (dirty.outfits.isNotEmpty()) {
            uploadImages(dirty.outfits.mapNotNull { it.imagePath })
            WardrobeApi.upsertOutfits(dirty.outfits.map { OutfitDto.from(it, userId, device) })
        }
        if (dirty.logs.isNotEmpty()) {
            WardrobeApi.upsertLogs(dirty.logs.map { WearLogDto.from(it, userId, device) })
        }
        if (dirty.members.isNotEmpty()) {
            WardrobeApi.upsertMembers(dirty.members.map { MemberDto.from(it, userId, device) })
        }
        if (dirty.count() > 0) {
            repo.markSynced(dirty)
            pushed = dirty.count()
        }

        // 手动同步做全量核对，自动同步走增量，避免用户误以为「同步无效」
        val since = iso((lastPullAt() - 60_000L).coerceAtLeast(0L))
        val items = WardrobeApi.selectItems(userId, if (manual) null else since)
            .map { it.toEntity() }
        downloadMissingImages(items.mapNotNull { it.imagePath })
        val outfits = WardrobeApi.selectOutfits(userId, if (manual) null else since)
            .map { it.toEntity() }
        downloadMissingImages(outfits.mapNotNull { it.imagePath })
        val logs = WardrobeApi.selectLogs(userId, if (manual) null else since)
            .map { it.toEntity() }
        val members = WardrobeApi.selectMembers(userId, if (manual) null else since)
            .map { it.toEntity() }

        val applied = repo.applyRemote(
            RemoteBundle(items = items, outfits = outfits, logs = logs, members = members)
        )
        prefs.edit().putLong("last_pull_at", System.currentTimeMillis()).apply()

        SyncReport(
            pushed = pushed,
            pulled = applied.changed,
            checked = items.size + outfits.size + logs.size + members.size
        )
    }

    private suspend fun uploadImages(names: List<String>) {
        val uploaded = prefs.getStringSet("uploaded_images", emptySet())?.toMutableSet() ?: mutableSetOf()
        var changed = false
        for (name in names.distinct()) {
            if (name.isBlank() || uploaded.contains(name)) continue
            val bytes = ImageStore.readBytes(appContext, name) ?: continue
            val ok = runCatching { WardrobeApi.uploadImage(name, bytes) }.getOrDefault(false)
            if (ok) {
                uploaded.add(name)
                changed = true
            }
        }
        if (changed) prefs.edit().putStringSet("uploaded_images", uploaded).apply()
    }

    private suspend fun downloadMissingImages(names: List<String>) {
        for (name in names.distinct()) {
            if (name.isBlank() || ImageStore.file(appContext, name) != null) continue
            val bytes = runCatching { WardrobeApi.downloadImage(name) }.getOrNull() ?: continue
            ImageStore.saveBytes(appContext, name, bytes)
        }
    }

    private fun requireConfigured() {
        if (!WardrobeApi.isConfigured) {
            error("未配置手机数据库地址，请在 local.properties 填写 TROVE_API_BASE")
        }
    }

    companion object {
        private const val DEFAULT_USER = "home"
    }
}
