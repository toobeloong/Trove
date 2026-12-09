package com.toobeloong.trove.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [WardrobeItem::class, Outfit::class, WearLog::class, Member::class],
    version = 2,
    exportSchema = false
)
abstract class WardrobeDatabase : RoomDatabase() {
    abstract fun itemDao(): ItemDao
    abstract fun outfitDao(): OutfitDao
    abstract fun wearLogDao(): WearLogDao
    abstract fun memberDao(): MemberDao

    companion object {
        @Volatile
        private var instance: WardrobeDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE wardrobe_items ADD COLUMN memberId TEXT")
                db.execSQL("ALTER TABLE wardrobe_outfits ADD COLUMN memberId TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `wardrobe_members` (" +
                        "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `role` TEXT NOT NULL, " +
                        "`sortOrder` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, `dirty` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_wardrobe_members_dirty` " +
                        "ON `wardrobe_members` (`dirty`)"
                )
            }
        }

        fun get(context: Context): WardrobeDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    WardrobeDatabase::class.java,
                    "wardrobe.db"
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
