package com.toobeloong.trove.ui.weather

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WbCloudy
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.toobeloong.trove.data.Outfit
import com.toobeloong.trove.data.WardrobeItem
import com.toobeloong.trove.data.weather.WeatherSnapshot
import com.toobeloong.trove.data.weather.WeatherUiState
import com.toobeloong.trove.data.weather.weatherAdvice
import com.toobeloong.trove.ui.theme.AppSheet
import com.toobeloong.trove.ui.theme.AppTextField
import com.toobeloong.trove.ui.theme.AppTheme
import com.toobeloong.trove.ui.theme.PrimaryButton
import com.toobeloong.trove.ui.theme.SecondaryTextButton
import com.toobeloong.trove.ui.theme.SheetHeader
import kotlin.math.roundToInt

@Composable
fun WeatherCard(
    weather: WeatherUiState,
    outfits: List<Outfit>,
    items: List<WardrobeItem>,
    onRefresh: () -> Unit,
    onCityChange: (String) -> Unit,
    onUseAutoLocation: () -> Unit
) {
    val colors = AppTheme.colors
    val snapshot = weather.weather
    var showCityPicker by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.card,
        border = BorderStroke(0.5.dp, colors.hairline)
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(colors.accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = weatherIcon(snapshot?.weatherCode ?: 0, snapshot?.isDay ?: true),
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { showCityPicker = true }
                    ) {
                        Text(
                            text = weather.city,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Filled.ChevronRight,
                            contentDescription = "切换城市",
                            tint = colors.tertiary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (weather.loading) "正在获取天气…" else snapshot?.let { weatherDescription(it.weatherCode) } ?: "",
                        fontSize = 11.sp,
                        color = colors.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (snapshot != null && !weather.loading) {
                    Text(
                        text = "${snapshot.temperature.roundToInt()}°",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1).sp,
                        color = colors.ink
                    )
                } else if (weather.loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = colors.accent
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .size(28.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onRefresh
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = "刷新天气",
                        tint = colors.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (snapshot != null) {
                val advice = remember(snapshot, outfits, items) {
                    weatherAdvice(snapshot, outfits, items)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = advice.headline,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = advice.detail,
                    fontSize = 11.5.sp,
                    color = colors.secondary,
                    lineHeight = 17.sp
                )
                if (advice.recommendedOutfitName != null) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = colors.accentSoft
                        ) {
                            Text(
                                text = "推荐搭配",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.accent,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = advice.recommendedOutfitName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (weather.error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "更新失败 · 点右上角重试",
                        fontSize = 10.5.sp,
                        color = colors.tertiary
                    )
                }
            } else if (weather.error != null) {
                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = weather.error,
                        fontSize = 12.sp,
                        color = colors.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onRefresh) {
                        Text(
                            text = "重试",
                            fontSize = 12.sp,
                            color = colors.accent
                        )
                    }
                }
            }
        }
    }

    if (showCityPicker) {
        CityPickerSheet(
            currentCity = weather.city,
            onDismiss = { showCityPicker = false },
            onCityChange = onCityChange,
            onUseAutoLocation = onUseAutoLocation
        )
    }
}

@Composable
private fun CityPickerSheet(
    currentCity: String,
    onDismiss: () -> Unit,
    onCityChange: (String) -> Unit,
    onUseAutoLocation: () -> Unit
) {
    val colors = AppTheme.colors
    var cityInput by remember(currentCity) { mutableStateOf(currentCity) }

    AppSheet(onDismiss = onDismiss, heightFraction = null) {
        SheetHeader("天气城市", onDismiss)
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 24.dp)
        ) {
            Text(
                text = "输入城市名，天气会自动更新",
                fontSize = 12.sp,
                color = colors.secondary
            )
            Spacer(Modifier.height(18.dp))
            AppTextField(
                value = cityInput,
                onValueChange = { cityInput = it },
                label = "城市",
                placeholder = "例如：上海"
            )
            Spacer(Modifier.height(18.dp))
            PrimaryButton(
                text = "保存并更新",
                onClick = {
                    val trimmed = cityInput.trim()
                    if (trimmed.isNotBlank()) {
                        onCityChange(trimmed)
                    }
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            SecondaryTextButton(
                text = "使用自动定位（按网络）",
                onClick = {
                    onUseAutoLocation()
                    onDismiss()
                },
                color = colors.secondary
            )
        }
    }
}

private fun weatherIcon(code: Int, isDay: Boolean): ImageVector = when (code) {
    0, 1 -> if (isDay) Icons.Filled.WbSunny else Icons.Filled.NightlightRound
    2 -> Icons.Filled.WbCloudy
    3, 45, 48 -> Icons.Filled.Cloud
    in 51..67, in 80..82 -> Icons.Filled.Grain
    in 71..77, 85, 86 -> Icons.Filled.AcUnit
    in 95..99 -> Icons.Filled.Thunderstorm
    else -> Icons.Filled.Cloud
}

private fun weatherDescription(code: Int): String = when (code) {
    0, 1 -> "晴"
    2 -> "多云"
    3 -> "阴"
    45, 48 -> "雾"
    in 51..57 -> "毛毛雨"
    in 61..67 -> "雨"
    in 71..77 -> "雪"
    in 80..82 -> "阵雨"
    85, 86 -> "阵雪"
    in 95..99 -> "雷暴"
    else -> "多云"
}
