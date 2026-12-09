package com.toobeloong.trove.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "wardrobe_items", indices = [Index("dirty"), Index("category")])
data class WardrobeItem(
    @PrimaryKey val id: String = "",
    val name: String,
    val category: String = "上装",
    val color: String = "",
    val season: String = "四季",
    val brand: String = "",
    val size: String = "",
    val price: Double = 0.0,
    val imagePath: String? = null,
    val notes: String = "",
    val favorite: Boolean = false,
    val status: String = "在穿",
    val memberId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
    val dirty: Boolean = true
) {
    companion object {
        val CATEGORIES = listOf("上装", "下装", "外套", "裙装", "鞋履", "配饰", "其他")
        val SEASONS = listOf("四季", "春", "夏", "秋", "冬")
        val STATUSES = listOf("在穿", "闲置", "收纳", "已捐")
    }
}

@Entity(tableName = "wardrobe_outfits", indices = [Index("dirty")])
data class Outfit(
    @PrimaryKey val id: String = "",
    val name: String,
    val itemIds: String = "",
    val occasion: String = "日常",
    val season: String = "四季",
    val imagePath: String? = null,
    val notes: String = "",
    val wornCount: Int = 0,
    val lastWornAt: Long? = null,
    val memberId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
    val dirty: Boolean = true
) {
    val itemIdList: List<String>
        get() = itemIds.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    companion object {
        val OCCASIONS = listOf("日常", "通勤", "约会", "运动", "旅行", "正式")
    }
}

@Entity(tableName = "wardrobe_wear_logs", indices = [Index("wornOn"), Index("dirty")])
data class WearLog(
    @PrimaryKey val id: String = "",
    val outfitId: String? = null,
    val itemIds: String = "",
    val wornOn: String,
    val occasion: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

@Entity(tableName = "wardrobe_members", indices = [Index("dirty")])
data class Member(
    @PrimaryKey val id: String = "",
    val name: String,
    val role: String = "其他",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
    val dirty: Boolean = true
) {
    companion object {
        val ROLES = listOf("爸爸", "妈妈", "儿子", "女儿", "爷爷", "奶奶", "外公", "外婆", "其他")
    }
}
