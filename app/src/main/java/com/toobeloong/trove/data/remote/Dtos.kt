@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package com.toobeloong.trove.data.remote

import com.toobeloong.trove.data.Member
import com.toobeloong.trove.data.Outfit
import com.toobeloong.trove.data.WardrobeItem
import com.toobeloong.trove.data.WearLog
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.OffsetDateTime

internal fun iso(millis: Long): String = Instant.ofEpochMilli(millis).toString()

internal fun parseIso(value: String?): Long {
    if (value.isNullOrBlank()) return 0L
    return runCatching { OffsetDateTime.parse(value).toInstant().toEpochMilli() }
        .recoverCatching { Instant.parse(value).toEpochMilli() }
        .getOrDefault(0L)
}

internal fun isoOrNull(millis: Long?): String? = millis?.let(::iso)

@Serializable
data class ItemDto(
    val id: String,
    @SerialName("user_id") val userId: String? = null,
    val name: String,
    @EncodeDefault val category: String = "上装",
    @EncodeDefault val color: String = "",
    @EncodeDefault val season: String = "四季",
    @EncodeDefault val brand: String = "",
    @EncodeDefault val size: String = "",
    @EncodeDefault val price: Double = 0.0,
    @SerialName("image_path") val imagePath: String? = null,
    @EncodeDefault val notes: String = "",
    @EncodeDefault val favorite: Boolean = false,
    @EncodeDefault val status: String = "在穿",
    @SerialName("member_id") val memberId: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("deleted_at") val deletedAt: String? = null,
    @SerialName("device_id") val deviceId: String? = null
) {
    fun toEntity() = WardrobeItem(
        id = id,
        name = name,
        category = category,
        color = color,
        season = season,
        brand = brand,
        size = size,
        price = price,
        imagePath = imagePath,
        notes = notes,
        favorite = favorite,
        status = status,
        memberId = memberId,
        createdAt = parseIso(createdAt),
        updatedAt = parseIso(updatedAt),
        deletedAt = deletedAt?.let(::parseIso)
    )

    companion object {
        fun from(entity: WardrobeItem, userId: String, deviceId: String?) = ItemDto(
            id = entity.id,
            userId = userId,
            name = entity.name,
            category = entity.category,
            color = entity.color,
            season = entity.season,
            brand = entity.brand,
            size = entity.size,
            price = entity.price,
            imagePath = entity.imagePath,
            notes = entity.notes,
            favorite = entity.favorite,
            status = entity.status,
            memberId = entity.memberId,
            createdAt = iso(entity.createdAt),
            updatedAt = iso(entity.updatedAt),
            deletedAt = isoOrNull(entity.deletedAt),
            deviceId = deviceId
        )
    }
}

@Serializable
data class OutfitDto(
    val id: String,
    @SerialName("user_id") val userId: String? = null,
    val name: String,
    @EncodeDefault @SerialName("item_ids") val itemIds: String = "",
    @EncodeDefault val occasion: String = "日常",
    @EncodeDefault val season: String = "四季",
    @SerialName("image_path") val imagePath: String? = null,
    @EncodeDefault val notes: String = "",
    @EncodeDefault @SerialName("worn_count") val wornCount: Int = 0,
    @SerialName("last_worn_at") val lastWornAt: String? = null,
    @SerialName("member_id") val memberId: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("deleted_at") val deletedAt: String? = null,
    @SerialName("device_id") val deviceId: String? = null
) {
    fun toEntity() = Outfit(
        id = id,
        name = name,
        itemIds = itemIds,
        occasion = occasion,
        season = season,
        imagePath = imagePath,
        notes = notes,
        wornCount = wornCount,
        lastWornAt = lastWornAt?.let(::parseIso)?.takeIf { it > 0 },
        memberId = memberId,
        createdAt = parseIso(createdAt),
        updatedAt = parseIso(updatedAt),
        deletedAt = deletedAt?.let(::parseIso)
    )

    companion object {
        fun from(entity: Outfit, userId: String, deviceId: String?) = OutfitDto(
            id = entity.id,
            userId = userId,
            name = entity.name,
            itemIds = entity.itemIds,
            occasion = entity.occasion,
            season = entity.season,
            imagePath = entity.imagePath,
            notes = entity.notes,
            wornCount = entity.wornCount,
            lastWornAt = isoOrNull(entity.lastWornAt),
            memberId = entity.memberId,
            createdAt = iso(entity.createdAt),
            updatedAt = iso(entity.updatedAt),
            deletedAt = isoOrNull(entity.deletedAt),
            deviceId = deviceId
        )
    }
}

@Serializable
data class WearLogDto(
    val id: String,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("outfit_id") val outfitId: String? = null,
    @EncodeDefault @SerialName("item_ids") val itemIds: String = "",
    @SerialName("worn_on") val wornOn: String,
    @EncodeDefault val occasion: String = "",
    @EncodeDefault val notes: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("device_id") val deviceId: String? = null
) {
    fun toEntity() = WearLog(
        id = id,
        outfitId = outfitId,
        itemIds = itemIds,
        wornOn = wornOn,
        occasion = occasion,
        notes = notes,
        createdAt = parseIso(createdAt)
    )

    companion object {
        fun from(entity: WearLog, userId: String, deviceId: String?) = WearLogDto(
            id = entity.id,
            userId = userId,
            outfitId = entity.outfitId,
            itemIds = entity.itemIds,
            wornOn = entity.wornOn,
            occasion = entity.occasion,
            notes = entity.notes,
            createdAt = iso(entity.createdAt),
            deviceId = deviceId
        )
    }
}

@Serializable
data class MemberDto(
    val id: String,
    @SerialName("user_id") val userId: String? = null,
    val name: String,
    @EncodeDefault val role: String = "其他",
    @EncodeDefault @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("deleted_at") val deletedAt: String? = null,
    @SerialName("device_id") val deviceId: String? = null
) {
    fun toEntity() = Member(
        id = id,
        name = name,
        role = role,
        sortOrder = sortOrder,
        createdAt = parseIso(createdAt),
        updatedAt = parseIso(updatedAt),
        deletedAt = deletedAt?.let(::parseIso)
    )

    companion object {
        fun from(entity: Member, userId: String, deviceId: String?) = MemberDto(
            id = entity.id,
            userId = userId,
            name = entity.name,
            role = entity.role,
            sortOrder = entity.sortOrder,
            createdAt = iso(entity.createdAt),
            updatedAt = iso(entity.updatedAt),
            deletedAt = isoOrNull(entity.deletedAt),
            deviceId = deviceId
        )
    }
}
