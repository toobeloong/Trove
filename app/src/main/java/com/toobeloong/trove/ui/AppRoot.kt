package com.toobeloong.trove.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toobeloong.trove.data.Outfit
import com.toobeloong.trove.data.WardrobeItem
import com.toobeloong.trove.ui.outfit.OutfitDetailDialog
import com.toobeloong.trove.ui.outfit.OutfitEditorDialog
import com.toobeloong.trove.ui.outfit.OutfitScreen
import com.toobeloong.trove.ui.stats.StatsScreen
import com.toobeloong.trove.ui.theme.AppTheme
import com.toobeloong.trove.ui.theme.ThemeMode
import com.toobeloong.trove.ui.theme.pressScale
import com.toobeloong.trove.ui.wardrobe.ItemEditorDialog
import com.toobeloong.trove.ui.wardrobe.WardrobeScreen
import kotlinx.coroutines.delay

private data class TabSpec(
    val label: String,
    val eyebrow: String,
    val icon: ImageVector
)

private val Tabs = listOf(
    TabSpec("衣橱", "CURATED WARDROBE", Icons.Filled.Checkroom),
    TabSpec("搭配", "LOOKBOOK", Icons.Filled.Style),
    TabSpec("统计", "INSIGHTS", Icons.Filled.BarChart)
)

@Composable
fun AppRoot(
    vm: AppViewModel,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    val colors = AppTheme.colors
    val isDark = AppTheme.isDark
    val items by vm.items.collectAsStateWithLifecycle()
    val outfits by vm.outfits.collectAsStateWithLifecycle()
    val wearLogs by vm.wearLogs.collectAsStateWithLifecycle()
    val members by vm.members.collectAsStateWithLifecycle()
    val weather by vm.weather.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showItemEditor by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<WardrobeItem?>(null) }
    var showOutfitEditor by remember { mutableStateOf(false) }
    var editingOutfit by remember { mutableStateOf<Outfit?>(null) }
    var viewingOutfit by remember { mutableStateOf<Outfit?>(null) }
    var toastMessage by remember { mutableStateOf<String?>(null) }
    var lastToast by remember { mutableStateOf("") }

    LaunchedEffect(toastMessage) {
        toastMessage?.let { message ->
            lastToast = message
            delay(1800)
            toastMessage = null
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.canvasTop, colors.canvas)))
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                AppHeader(
                    tab = tab,
                    itemCount = items.size,
                    outfitCount = outfits.size,
                    isDark = isDark,
                    onToggleTheme = {
                        onThemeModeChange(if (isDark) ThemeMode.LIGHT else ThemeMode.DARK)
                    }
                )
            },
            bottomBar = {
                FloatingTabBar(selected = tab, onSelect = { tab = it })
            },
            floatingActionButton = {
                AnimatedVisibility(
                    visible = tab != 2,
                    enter = fadeIn(tween(200)) + scaleIn(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = 600f
                        ),
                        initialScale = 0.8f
                    ),
                    exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.85f)
                ) {
                    FloatingActionButton(
                        onClick = {
                            if (tab == 0) {
                                editingItem = null
                                showItemEditor = true
                            } else {
                                editingOutfit = null
                                showOutfitEditor = true
                            }
                        },
                        shape = CircleShape,
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
                        elevation = FloatingActionButtonDefaults.elevation(
                            defaultElevation = 8.dp,
                            pressedElevation = 3.dp
                        )
                    ) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = if (tab == 0) "添加衣物" else "新建搭配",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        ) { padding ->
            AnimatedContent(
                targetState = tab,
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                transitionSpec = {
                    val forward = targetState > initialState
                    (fadeIn(tween(260)) + slideInHorizontally(tween(320)) {
                        if (forward) it / 10 else -it / 10
                    }).togetherWith(
                        fadeOut(tween(160)) + slideOutHorizontally(tween(280)) {
                            if (forward) -it / 14 else it / 14
                        }
                    )
                },
                label = "tabContent"
            ) { current ->
                when (current) {
                    0 -> WardrobeScreen(
                        items = items,
                        outfits = outfits,
                        members = members,
                        weather = weather,
                        onRefreshWeather = { vm.refreshWeather() },
                        onCityChange = { vm.setCity(it) },
                        onUseAutoLocation = { vm.useAutoLocation() },
                        onItemClick = {
                            editingItem = it
                            showItemEditor = true
                        }
                    )

                    1 -> OutfitScreen(
                        outfits = outfits,
                        items = items,
                        onOutfitClick = { viewingOutfit = it }
                    )

                    else -> StatsScreen(
                        vm = vm,
                        items = items,
                        outfits = outfits,
                        wearLogs = wearLogs,
                        members = members,
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = toastMessage != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 136.dp),
            enter = fadeIn(tween(180)) + slideInVertically(tween(240)) { it / 2 },
            exit = fadeOut(tween(160))
        ) {
            Surface(
                shape = CircleShape,
                color = colors.toastBackground,
                contentColor = colors.toastText,
                shadowElevation = 12.dp
            ) {
                Text(
                    lastToast,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.1.sp
                )
            }
        }
    }

    if (showItemEditor) {
        ItemEditorDialog(
            vm = vm,
            item = editingItem,
            members = members,
            onDismiss = {
                showItemEditor = false
                editingItem = null
            },
            onToast = { toastMessage = it }
        )
    }

    if (showOutfitEditor) {
        OutfitEditorDialog(
            vm = vm,
            outfit = editingOutfit,
            items = items,
            members = members,
            onDismiss = {
                showOutfitEditor = false
                editingOutfit = null
            },
            onToast = { toastMessage = it }
        )
    }

    viewingOutfit?.let { outfit ->
        OutfitDetailDialog(
            vm = vm,
            outfit = outfit,
            items = items,
            onDismiss = { viewingOutfit = null },
            onEdit = {
                viewingOutfit = null
                editingOutfit = outfit
                showOutfitEditor = true
            },
            onToast = { toastMessage = it }
        )
    }
}

@Composable
private fun AppHeader(
    tab: Int,
    itemCount: Int,
    outfitCount: Int,
    isDark: Boolean,
    onToggleTheme: () -> Unit
) {
    val colors = AppTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 5 })
                            .togetherWith(fadeOut(tween(110)))
                    },
                    label = "headerEyebrow"
                ) { current ->
                    Text(
                        Tabs[current].eyebrow,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.8.sp,
                        color = colors.tertiary
                    )
                }
                Spacer(Modifier.height(5.dp))
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        (fadeIn(tween(240)) + slideInVertically(tween(280)) { it / 6 })
                            .togetherWith(fadeOut(tween(120)))
                    },
                    label = "headerTitle"
                ) { current ->
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            Tabs[current].label,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.6).sp,
                            color = colors.ink
                        )
                        val countLabel = when (current) {
                            0 -> "$itemCount 件"
                            1 -> "$outfitCount 套"
                            else -> ""
                        }
                        if (countLabel.isNotBlank()) {
                            Spacer(Modifier.size(9.dp))
                            Text(
                                countLabel,
                                fontSize = 12.sp,
                                color = colors.secondary,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                    }
                }
            }
            ThemeToggle(isDark = isDark, onClick = onToggleTheme)
        }
    }
}

@Composable
private fun ThemeToggle(isDark: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .size(42.dp)
            .pressScale(interaction, 0.88f)
            .clip(CircleShape)
            .background(colors.fill)
            .clickable(interaction, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = isDark,
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(initialScale = 0.7f))
                    .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.7f))
            },
            label = "themeIcon"
        ) { dark ->
            Icon(
                if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                contentDescription = if (dark) "切换到浅色模式" else "切换到深色模式",
                tint = colors.secondary,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun FloatingTabBar(selected: Int, onSelect: (Int) -> Unit) {
    val colors = AppTheme.colors
    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.card,
            shadowElevation = 14.dp,
            border = BorderStroke(0.5.dp, colors.hairline)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .padding(5.dp)
            ) {
                Tabs.forEachIndexed { index, spec ->
                    val isSelected = selected == index
                    val interaction = remember { MutableInteractionSource() }
                    val background by animateColorAsState(
                        targetValue = if (isSelected) colors.ink else Color.Transparent,
                        animationSpec = tween(240),
                        label = "tabBackground"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) colors.card else colors.secondary,
                        animationSpec = tween(240),
                        label = "tabContent"
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .pressScale(interaction, 0.94f)
                            .clip(RoundedCornerShape(23.dp))
                            .background(background)
                            .clickable(interaction, indication = null) { onSelect(index) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            spec.icon,
                            contentDescription = spec.label,
                            tint = contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            spec.label,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = contentColor
                        )
                    }
                }
            }
        }
    }
}
