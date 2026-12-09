package com.toobeloong.trove.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

data class DirtyBundle(
    val items: List<WardrobeItem> = emptyList(),
    val outfits: List<Outfit> = emptyList(),
    val logs: List<WearLog> = emptyList(),
    val members: List<Member> = emptyList()
) {
    fun count(): Int = items.size + outfits.size + logs.size + members.size
}

data class RemoteBundle(
    val items: List<WardrobeItem> = emptyList(),
    val outfits: List<Outfit> = emptyList(),
    val logs: List<WearLog> = emptyList(),
    val members: List<Member> = emptyList()
)

data class RemoteApplyResult(
    val inserted: Int = 0,
    val updated: Int = 0,
    val unchanged: Int = 0
) {
    val changed: Int get() = inserted + updated
}

class AppRepository(private val db: WardrobeDatabase) {
    private val itemDao = db.itemDao()
    private val outfitDao = db.outfitDao()
    private val wearLogDao = db.wearLogDao()
    private val memberDao = db.memberDao()

    fun observeItems(): Flow<List<WardrobeItem>> = itemDao.observeAll()
    fun observeOutfits(): Flow<List<Outfit>> = outfitDao.observeAll()
    fun observeWearLogs(): Flow<List<WearLog>> = wearLogDao.observeRecent()
    fun observeMembers(): Flow<List<Member>> = memberDao.observeAll()

    suspend fun addItem(item: WardrobeItem): String {
        val now = System.currentTimeMillis()
        val id = newId()
        itemDao.insert(item.copy(id = id, createdAt = now, updatedAt = now, dirty = true))
        return id
    }

    suspend fun updateItem(item: WardrobeItem) =
        itemDao.update(item.copy(updatedAt = System.currentTimeMillis(), dirty = true))

    suspend fun deleteItem(id: String) =
        itemDao.softDelete(id, System.currentTimeMillis())

    suspend fun saveOutfit(outfit: Outfit): String {
        val now = System.currentTimeMillis()
        if (outfit.id.isBlank()) {
            val id = newId()
            outfitDao.insert(outfit.copy(id = id, createdAt = now, updatedAt = now, dirty = true))
            return id
        }
        outfitDao.update(outfit.copy(updatedAt = now, dirty = true))
        return outfit.id
    }

    suspend fun deleteOutfit(id: String) =
        outfitDao.softDelete(id, System.currentTimeMillis())

    suspend fun addMember(member: Member): String {
        val now = System.currentTimeMillis()
        val id = newId()
        memberDao.insert(member.copy(id = id, createdAt = now, updatedAt = now, dirty = true))
        return id
    }

    suspend fun updateMember(member: Member) =
        memberDao.update(member.copy(updatedAt = System.currentTimeMillis(), dirty = true))

    suspend fun deleteMember(id: String) =
        memberDao.softDelete(id, System.currentTimeMillis())

    suspend fun wearOutfit(outfitId: String) {
        val outfit = outfitDao.getById(outfitId) ?: return
        val now = System.currentTimeMillis()
        wearLogDao.insert(
            WearLog(
                id = newId(),
                outfitId = outfit.id,
                itemIds = outfit.itemIds,
                wornOn = LocalDate.now().toString(),
                occasion = outfit.occasion,
                createdAt = now
            )
        )
        outfitDao.update(
            outfit.copy(
                wornCount = outfit.wornCount + 1,
                lastWornAt = now,
                updatedAt = now,
                dirty = true
            )
        )
    }

    suspend fun collectDirty(): DirtyBundle = DirtyBundle(
        items = itemDao.getDirty(),
        outfits = outfitDao.getDirty(),
        logs = wearLogDao.getDirty(),
        members = memberDao.getDirty()
    )

    suspend fun markSynced(bundle: DirtyBundle) = db.withTransaction {
        if (bundle.items.isNotEmpty()) itemDao.markClean(bundle.items.map { it.id })
        if (bundle.outfits.isNotEmpty()) outfitDao.markClean(bundle.outfits.map { it.id })
        if (bundle.logs.isNotEmpty()) wearLogDao.markClean(bundle.logs.map { it.id })
        if (bundle.members.isNotEmpty()) memberDao.markClean(bundle.members.map { it.id })
    }

    suspend fun applyRemote(remote: RemoteBundle): RemoteApplyResult = db.withTransaction {
        val localItems = itemDao.getAll().associateBy { it.id }
        val localOutfits = outfitDao.getAll().associateBy { it.id }
        val localLogs = wearLogDao.getAll().associateBy { it.id }
        val localMembers = memberDao.getAll().associateBy { it.id }

        var inserted = 0
        var updated = 0
        var unchanged = 0

        val items = remote.items.map { it.copy(dirty = false) }
        items.forEach { remoteItem ->
            val local = localItems[remoteItem.id]
            when {
                local == null -> inserted++
                local.copy(dirty = false) == remoteItem -> unchanged++
                else -> updated++
            }
        }

        val outfits = remote.outfits.map { it.copy(dirty = false) }
        outfits.forEach { remoteOutfit ->
            val local = localOutfits[remoteOutfit.id]
            when {
                local == null -> inserted++
                local.copy(dirty = false) == remoteOutfit -> unchanged++
                else -> updated++
            }
        }

        val logs = remote.logs.map { it.copy(dirty = false) }
        logs.forEach { remoteLog ->
            val local = localLogs[remoteLog.id]
            when {
                local == null -> inserted++
                local.copy(dirty = false) == remoteLog -> unchanged++
                else -> updated++
            }
        }

        val members = remote.members.map { it.copy(dirty = false) }
        members.forEach { remoteMember ->
            val local = localMembers[remoteMember.id]
            when {
                local == null -> inserted++
                local.copy(dirty = false) == remoteMember -> unchanged++
                else -> updated++
            }
        }

        if (items.isNotEmpty()) itemDao.upsertAll(items)
        if (outfits.isNotEmpty()) outfitDao.upsertAll(outfits)
        if (logs.isNotEmpty()) wearLogDao.upsertAll(logs)
        if (members.isNotEmpty()) memberDao.upsertAll(members)

        RemoteApplyResult(inserted = inserted, updated = updated, unchanged = unchanged)
    }

    private fun newId(): String = UUID.randomUUID().toString()
}
