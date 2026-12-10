package com.toobeloong.trove.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.toobeloong.trove.WardrobeApplication
import com.toobeloong.trove.data.Member
import com.toobeloong.trove.data.Outfit
import com.toobeloong.trove.data.WardrobeItem
import com.toobeloong.trove.data.WearLog
import com.toobeloong.trove.data.remote.ApiConfig
import com.toobeloong.trove.data.remote.WardrobeApi
import com.toobeloong.trove.data.weather.WeatherException
import com.toobeloong.trove.data.weather.WeatherUiState
import com.toobeloong.trove.data.weather.fetchIpLocation
import com.toobeloong.trove.data.weather.fetchWeather
import com.toobeloong.trove.data.weather.fetchWeatherAt
import com.toobeloong.trove.util.ImageStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CloudState(
    val busy: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
    val configured: Boolean = WardrobeApi.isConfigured
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as WardrobeApplication
    private val repo = app.repository
    private val syncManager = app.syncManager

    val items: StateFlow<List<WardrobeItem>> = repo.observeItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val outfits: StateFlow<List<Outfit>> = repo.observeOutfits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val wearLogs: StateFlow<List<WearLog>> = repo.observeWearLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val members: StateFlow<List<Member>> = repo.observeMembers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _cloudState = MutableStateFlow(CloudState())
    val cloudState: StateFlow<CloudState> = _cloudState.asStateFlow()

    private val prefs = application.getSharedPreferences("wardrobe_prefs", Context.MODE_PRIVATE)
    private var weatherJob: Job? = null
    private var weatherRequestId = 0

    private val _weather = MutableStateFlow(WeatherUiState(city = prefs.getString("weather_city", "北京") ?: "北京"))
    val weather: StateFlow<WeatherUiState> = _weather.asStateFlow()

    init {
        viewModelScope.launch {
            if (WardrobeApi.isConfigured) {
                runCatching { syncManager.sync() }
            }
        }
        if (prefs.getBoolean("weather_city_manual", false)) {
            refreshWeather()
        } else {
            autoLocateCity()
        }
    }

    fun addItem(item: WardrobeItem, onSaved: (String) -> Unit = {}) = viewModelScope.launch {
        val id = repo.addItem(item)
        onSaved(id)
        autoSync()
    }

    fun updateItem(item: WardrobeItem) = viewModelScope.launch {
        repo.updateItem(item)
        autoSync()
    }

    fun deleteItem(id: String) = viewModelScope.launch {
        repo.deleteItem(id)
        autoSync()
    }

    fun addMember(member: Member, onSaved: (String) -> Unit = {}) = viewModelScope.launch {
        val id = repo.addMember(member)
        onSaved(id)
        autoSync()
    }

    fun updateMember(member: Member) = viewModelScope.launch {
        repo.updateMember(member)
        autoSync()
    }

    fun deleteMember(id: String) = viewModelScope.launch {
        repo.deleteMember(id)
        autoSync()
    }

    fun saveOutfit(outfit: Outfit, onSaved: (String) -> Unit = {}) = viewModelScope.launch {
        val id = repo.saveOutfit(outfit)
        onSaved(id)
        autoSync()
    }

    fun deleteOutfit(id: String) = viewModelScope.launch {
        repo.deleteOutfit(id)
        autoSync()
    }

    fun wearOutfit(id: String, onDone: () -> Unit) = viewModelScope.launch {
        repo.wearOutfit(id)
        onDone()
        autoSync()
    }

    fun importImage(uri: Uri, onReady: (String?) -> Unit) = viewModelScope.launch {
        val name = withContext(Dispatchers.IO) {
            ImageStore.save(getApplication(), uri)
        }
        onReady(name)
    }

    fun clearCloudMessage() {
        _cloudState.value = _cloudState.value.copy(message = null)
    }

    fun refreshWeather() {
        weatherJob?.cancel()
        val requestId = ++weatherRequestId
        _weather.value = _weather.value.copy(loading = true, error = null)
        weatherJob = viewModelScope.launch {
            loadWeatherForCity(_weather.value.city, requestId)
        }
    }

    fun useAutoLocation() {
        prefs.edit().putBoolean("weather_city_manual", false).apply()
        autoLocateCity()
    }

    private fun autoLocateCity() {
        if (prefs.getBoolean("weather_city_manual", false)) return
        weatherJob?.cancel()
        val requestId = ++weatherRequestId
        _weather.value = _weather.value.copy(loading = true, error = null)
        weatherJob = viewModelScope.launch {
            val location = runCatching { fetchIpLocation() }.getOrNull()
            if (requestId != weatherRequestId) return@launch
            if (location == null) {
                loadWeatherForCity(_weather.value.city, requestId)
                return@launch
            }
            try {
                val snapshot = fetchWeatherAt(location)
                if (requestId != weatherRequestId) return@launch
                prefs.edit().putString("weather_city", snapshot.city).apply()
                _weather.value = _weather.value.copy(
                    loading = false,
                    error = null,
                    weather = snapshot,
                    city = snapshot.city
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: WeatherException) {
                if (requestId == weatherRequestId) {
                    applyWeatherError(e.message ?: "天气加载失败，请稍后重试")
                }
            } catch (e: Exception) {
                if (requestId == weatherRequestId) {
                    applyWeatherError("天气加载失败，请稍后重试")
                }
            }
        }
    }

    private suspend fun loadWeatherForCity(city: String, requestId: Int) {
        try {
            val snapshot = fetchWeather(city)
            if (requestId != weatherRequestId) return
            prefs.edit().putString("weather_city", snapshot.city).apply()
            _weather.value = _weather.value.copy(
                loading = false,
                error = null,
                weather = snapshot,
                city = snapshot.city
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: WeatherException) {
            if (requestId == weatherRequestId) {
                applyWeatherError(e.message ?: "天气加载失败，请稍后重试")
            }
        } catch (e: Exception) {
            if (requestId == weatherRequestId) {
                applyWeatherError("天气加载失败，请稍后重试")
            }
        }
    }

    private fun applyWeatherError(message: String) {
        val requestedCity = _weather.value.city
        val fallbackCity = _weather.value.weather?.city ?: "北京"
        val displayMessage = if (fallbackCity != requestedCity && message.contains("没有找到")) {
            "$message，已恢复为 $fallbackCity"
        } else {
            message
        }
        prefs.edit().putString("weather_city", fallbackCity).apply()
        _weather.value = _weather.value.copy(
            loading = false,
            error = displayMessage,
            city = fallbackCity
        )
    }

    fun setCity(city: String) {
        val trimmed = city.trim()
        if (trimmed.isBlank()) return
        _weather.value = _weather.value.copy(city = trimmed)
        if (prefs.getBoolean("weather_city_manual", false)) {
            refreshWeather()
        } else {
            autoLocateCity()
        }
    }

    val serverAddress: String get() = WardrobeApi.endpoint
    val serverAddressIsCustom: Boolean get() = ApiConfig.isCustom(getApplication())
    val serverTokenIsSet: Boolean get() = WardrobeApi.hasToken

    fun saveServerConfig(rawAddress: String, rawToken: String) {
        if (!ApiConfig.isValid(rawAddress)) {
            _cloudState.value = CloudState(
                configured = WardrobeApi.isConfigured,
                message = "地址格式不正确，例如 http://192.168.1.100:8000",
                isError = true
            )
            return
        }
        ApiConfig.save(getApplication(), rawAddress)
        ApiConfig.saveToken(getApplication(), rawToken)
        WardrobeApi.refresh(getApplication())
        syncNow()
    }

    fun resetServerConfig() {
        ApiConfig.reset(getApplication())
        ApiConfig.resetToken(getApplication())
        WardrobeApi.refresh(getApplication())
        syncNow()
    }

    fun syncNow() = viewModelScope.launch {
        _cloudState.value = CloudState(busy = true)
        syncManager.sync(manual = true)
            .onSuccess { report ->
                _cloudState.value = CloudState(
                    message = if (report.pushed == 0 && report.pulled == 0) {
                        "同步完成：云端已是最新（核对 ${report.checked} 条）"
                    } else {
                        "同步完成：上传 ${report.pushed} 条 · 拉取 ${report.pulled} 条变更（核对 ${report.checked} 条）"
                    }
                )
            }
            .onFailure {
                _cloudState.value = CloudState(message = it.friendly(), isError = true)
            }
    }

    private suspend fun autoSync() {
        if (!WardrobeApi.isConfigured) return
        runCatching { syncManager.sync() }
    }

    companion object {
        fun factory(app: WardrobeApplication) = viewModelFactory {
            initializer { AppViewModel(app) }
        }
    }
}

private fun Throwable.friendly(): String = message ?: javaClass.simpleName
