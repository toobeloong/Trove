package com.toobeloong.trove.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {
    @Query("SELECT * FROM wardrobe_items WHERE deletedAt IS NULL ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<WardrobeItem>>

    @Query("SELECT * FROM wardrobe_items WHERE id = :id")
    suspend fun getById(id: String): WardrobeItem?

    @Query("SELECT * FROM wardrobe_items WHERE dirty = 1 LIMIT :limit")
    suspend fun getDirty(limit: Int = 300): List<WardrobeItem>

    @Query("SELECT * FROM wardrobe_items")
    suspend fun getAll(): List<WardrobeItem>

    @Insert
    suspend fun insert(item: WardrobeItem)

    @Update
    suspend fun update(item: WardrobeItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<WardrobeItem>)

    @Query("UPDATE wardrobe_items SET dirty = 0 WHERE id IN (:ids)")
    suspend fun markClean(ids: List<String>)

    @Query("UPDATE wardrobe_items SET deletedAt = :now, updatedAt = :now, dirty = 1 WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface OutfitDao {
    @Query("SELECT * FROM wardrobe_outfits WHERE deletedAt IS NULL ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Outfit>>

    @Query("SELECT * FROM wardrobe_outfits WHERE id = :id")
    suspend fun getById(id: String): Outfit?

    @Query("SELECT * FROM wardrobe_outfits WHERE dirty = 1 LIMIT :limit")
    suspend fun getDirty(limit: Int = 200): List<Outfit>

    @Query("SELECT * FROM wardrobe_outfits")
    suspend fun getAll(): List<Outfit>

    @Insert
    suspend fun insert(outfit: Outfit)

    @Update
    suspend fun update(outfit: Outfit)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Outfit>)

    @Query("UPDATE wardrobe_outfits SET dirty = 0 WHERE id IN (:ids)")
    suspend fun markClean(ids: List<String>)

    @Query("UPDATE wardrobe_outfits SET deletedAt = :now, updatedAt = :now, dirty = 1 WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface WearLogDao {
    @Query("SELECT * FROM wardrobe_wear_logs ORDER BY createdAt DESC LIMIT 60")
    fun observeRecent(): Flow<List<WearLog>>

    @Query("SELECT * FROM wardrobe_wear_logs WHERE dirty = 1 LIMIT :limit")
    suspend fun getDirty(limit: Int = 300): List<WearLog>

    @Query("SELECT * FROM wardrobe_wear_logs")
    suspend fun getAll(): List<WearLog>

    @Insert
    suspend fun insert(log: WearLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<WearLog>)

    @Query("UPDATE wardrobe_wear_logs SET dirty = 0 WHERE id IN (:ids)")
    suspend fun markClean(ids: List<String>)
}

@Dao
interface MemberDao {
    @Query("SELECT * FROM wardrobe_members WHERE deletedAt IS NULL ORDER BY sortOrder, createdAt")
    fun observeAll(): Flow<List<Member>>

    @Query("SELECT * FROM wardrobe_members WHERE id = :id")
    suspend fun getById(id: String): Member?

    @Query("SELECT * FROM wardrobe_members WHERE dirty = 1 LIMIT :limit")
    suspend fun getDirty(limit: Int = 200): List<Member>

    @Query("SELECT * FROM wardrobe_members")
    suspend fun getAll(): List<Member>

    @Insert
    suspend fun insert(member: Member)

    @Update
    suspend fun update(member: Member)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(members: List<Member>)

    @Query("UPDATE wardrobe_members SET dirty = 0 WHERE id IN (:ids)")
    suspend fun markClean(ids: List<String>)

    @Query("UPDATE wardrobe_members SET deletedAt = :now, updatedAt = :now, dirty = 1 WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}
