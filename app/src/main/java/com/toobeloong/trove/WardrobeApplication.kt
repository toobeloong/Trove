package com.toobeloong.trove

import android.app.Application
import com.toobeloong.trove.data.AppRepository
import com.toobeloong.trove.data.WardrobeDatabase
import com.toobeloong.trove.data.remote.WardrobeApi
import com.toobeloong.trove.data.remote.WardrobeSyncManager

class WardrobeApplication : Application() {
    val database: WardrobeDatabase by lazy { WardrobeDatabase.get(this) }
    val repository: AppRepository by lazy { AppRepository(database) }
    val syncManager: WardrobeSyncManager by lazy { WardrobeSyncManager(this, repository) }

    override fun onCreate() {
        super.onCreate()
        WardrobeApi.init(this)
    }
}
