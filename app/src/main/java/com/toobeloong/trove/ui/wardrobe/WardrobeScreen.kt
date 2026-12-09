package com.toobeloong.trove.ui.wardrobe

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.toobeloong.trove.data.Member
import com.toobeloong.trove.data.Outfit
import com.toobeloong.trove.data.WardrobeItem
import com.toobeloong.trove.data.weather.WeatherUiState
import com.toobeloong.trove.ui.EmptyState
import com.toobeloong.trove.ui.StatChip
import com.toobeloong.trove.ui.formatPrice
import com.toobeloong.trove.ui.formatPriceCompact
import com.toobeloong.trove.ui.theme.AppChip
import com.toobeloong.trove.ui.theme.AppSearchField
import com.toobeloong.trove.ui.theme.AppTheme
import com.toobeloong.trove.ui.theme.ItemPlaceholder
import com.toobeloong.trove.ui.theme.SegmentedControl
import com.toobeloong.trove.ui.theme.pressHighlight
import com.toobeloong.trove.ui.theme.pressScale
import com.toobeloong.trove.ui.weather.WeatherCard
import com.toobeloong.trove.util.ImageStore

@Composable
fun WardrobeScreen(
    items: List<WardrobeItem>,
    outfits: List<Outfit>,
    members: List<Member>,
    weather: WeatherUiState,
    onRefreshWeather: () -> Unit,
    onCityChange: (String) -> Unit,
    onUseAutoLocation: () -> Unit,
    onItemClick: (WardrobeItem) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("全部") }
    var memberFilter by remember { mutableStateOf<String?>(null) }
    var viewMode by rememberSaveable { mutableIntStateOf(0) }

    val filtered = remember(items, search, category, memberFilter) {
        items.filter { item ->
            val matchesCategory = category == "全部" || item.category == category
            val matchesMember = memberFilter == null || item.memberId == memberFilter
            val keyword = search.trim()
            val matchesSearch = keyword.isBlank() ||
                item.name.contains(keyword, ignoreCase = true) ||
                item.brand.contains(keyword, ignoreCase = true) ||
                item.color.contains(keyword, ignoreCase = true)
            matchesCategory && matchesSearch && matchesMember
        }
    }

    val header: @Composable () -> Unit = {
        WardrobeHeader(
            items = items,
            outfits = outfits,
            weather = weather,
            onRefreshWeather = onRefreshWeather,
            onCityChange = onCityChange,
            onUseAutoLocation = onUseAutoLocation,
            search = search,
            onSearchChange = { search = it },
            category = category,
            onCategoryChange = { category = it },
            members = members,
            memberFilter = memberFilter,
            onMemberFilterChange = { memberFilter = it },
            viewMode = viewMode,
            onViewModeChange = { viewMode = it },
            resultCount = filtered.size
        )
    }

    when (viewMode) {
        0 -> WardrobeGrid(
            filtered = filtered,
            empty = items.isEmpty(),
            onItemClick = onItemClick,
            header = header
        )

        1 -> WardrobeList(
            filtered = filtered,
            empty = items.isEmpty(),
            onItemClick = onItemClick,
            header = header
        )

        else -> WardrobeMatrix(
            filtered = filtered,
            empty = items.isEmpty(),
            onItemClick = onItemClick,
            header = header
        )
    }
}

@Composable
private fun WardrobeHeader(
    items: List<WardrobeItem>,
    outfits: List<Outfit>,
    weather: WeatherUiState,
    onRefreshWeather: () -> Unit,
    onCityChange: (String) -> Unit,
    onUseAutoLocation: () -> Unit,
    search: String,
    onSearchChange: (String) -> Unit,
    category: String,
    onCategoryChange: (String) -> Unit,
    members: List<Member>,
    memberFilter: String?,
    onMemberFilterChange: (String?) -> Unit,
    viewMode: Int,
    onViewModeChange: (Int) -> Unit,
    resultCount: Int
) {
    val colors = AppTheme.colors
    val viewIcons = listOf(Icons.Filled.GridView, Icons.Filled.ViewAgenda, Icons.Filled.GridOn)
    val viewLabels = listOf("网格视图", "列表视图", "矩阵视图")

    Column(Modifier.fillMaxWidth()) {
        WeatherCard(
            weather = weather,
            outfits = outfits,
            items = items,
            onRefresh = onRefreshWeather,
            onCityChange = onCityChange,
            onUseAutoLocation = onUseAutoLocation
        )
        Spacer(Modifier.height(14.dp))
        SummaryCard(items)
        Spacer(Modifier.height(14.dp))
        AppSearchField(
            value = search,
            onValueChange = onSearchChange,
            placeholder = "搜索单品、品牌或颜色"
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                items(listOf("全部") + WardrobeItem.CATEGORIES) { c ->
                    AppChip(
                        label = c,
                        selected = category == c,
                        onClick = { onCategoryChange(c) }
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            SegmentedControl(
                count = 3,
                selectedIndex = viewMode,
                onSelect = onViewModeChange,
                modifier = Modifier.width(112.dp),
                height = 32.dp
            ) { index, selected ->
                Icon(
                    viewIcons[index],
                    contentDescription = viewLabels[index],
                    tint = if (selected) colors.ink else colors.secondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        if (members.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                item {
                    AppChip(
                        label = "全部成员",
                        selected = memberFilter == null,
                        onClick = { onMemberFilterChange(null) }
                    )
                }
                items(members, key = { it.id }) { m ->
                    AppChip(
                        label = m.name,
                        selected = memberFilter == m.id,
                        onClick = { onMemberFilterChange(m.id) }
                    )
                }
            }
        }
        if (search.isNotBlank() || category != "全部" || memberFilter != null) {
            Spacer(Modifier.height(10.dp))
            Text("$resultCount 件单品", fontSize = 12.sp, color = colors.secondary)
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun SummaryCard(items: List<WardrobeItem>) {
    val colors = AppTheme.colors
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.card,
        border = BorderStroke(0.5.dp, colors.hairline)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatChip("单品", "${items.size}", Modifier.weight(1f))
            VerticalRule()
            StatChip("衣橱价值", formatPrice(items.sumOf { it.price }), Modifier.weight(1f))
            VerticalRule()
            StatChip("收藏", "${items.count { it.favorite }}", Modifier.weight(1f))
        }
    }
}

@Composable
private fun VerticalRule() {
    Box(
        Modifier
            .width(0.5.dp)
            .height(30.dp)
            .background(AppTheme.colors.hairline)
    )
}

private fun groupByCategory(items: List<WardrobeItem>): List<Pair<String, List<WardrobeItem>>> {
    val known = WardrobeItem.CATEGORIES
    val knownGroups = known
        .map { category -> category to items.filter { it.category == category } }
        .filter { it.second.isNotEmpty() }
    val unknown = items.filter { it.category !in known }
    if (unknown.isEmpty()) return knownGroups
    return if (knownGroups.any { it.first == "其他" }) {
        knownGroups.map { (category, list) ->
            if (category == "其他") category to (list + unknown) else category to list
        }
    } else {
        knownGroups + ("其他" to unknown)
    }
}

@Composable
private fun WardrobeGrid(
    filtered: List<WardrobeItem>,
    empty: Boolean,
    onItemClick: (WardrobeItem) -> Unit,
    header: @Composable () -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 30.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Box(Modifier.padding(bottom = 4.dp)) { header() }
        }

        if (filtered.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                ) { EmptyWardrobe(empty) }
            }
        } else {
            items(count = filtered.size, key = { index -> filtered[index].id }) { index ->
                val item = filtered[index]
                ItemCard(item = item, onClick = { onItemClick(item) })
            }
        }
    }
}

@Composable
private fun WardrobeList(
    filtered: List<WardrobeItem>,
    empty: Boolean,
    onItemClick: (WardrobeItem) -> Unit,
    header: @Composable () -> Unit
) {
    val colors = AppTheme.colors
    val grouped = remember(filtered) { groupByCategory(filtered) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 30.dp)
    ) {
        item {
            Box(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) { header() }
        }

        if (filtered.isEmpty()) {
            item {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                ) { EmptyWardrobe(empty) }
            }
        } else {
            grouped.forEach { (category, list) ->
                item(key = "header-$category") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            category,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("${list.size}", fontSize = 11.sp, color = colors.secondary)
                    }
                }
                itemsIndexed(list, key = { _, item -> item.id }) { index, item ->
                    Box(Modifier.padding(horizontal = 20.dp)) {
                        Surface(
                            color = colors.card,
                            shape = rowShape(index, list.size)
                        ) {
                            ItemRow(item = item, onClick = { onItemClick(item) })
                        }
                    }
                    if (index < list.lastIndex) {
                        HorizontalDivider(
                            color = colors.hairline,
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(start = 98.dp, end = 20.dp)
                        )
                    }
                }
                item(key = "spacer-$category") { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

private fun rowShape(index: Int, count: Int): Shape = when {
    count == 1 -> RoundedCornerShape(22.dp)
    index == 0 -> RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    index == count - 1 -> RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp)
    else -> RectangleShape
}

@Composable
private fun EmptyWardrobe(empty: Boolean) {
    EmptyState(
        icon = if (empty) Icons.Filled.Checkroom else Icons.Filled.Search,
        title = if (empty) "衣橱还空着" else "没有找到",
        subtitle = if (empty) "点右下角的加号，把第一件单品收进来" else "换个关键词或分类试试"
    )
}

@Composable
private fun ItemRow(item: WardrobeItem, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressHighlight(interaction)
            .clickable(interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp))
        ) {
            val file = ImageStore.file(context, item.imagePath)
            if (file != null) {
                AsyncImage(
                    model = file,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                ItemPlaceholder(item.category, fontSize = 18)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = colors.ink
            )
            Spacer(Modifier.height(2.dp))
            Text(
                listOf(item.category, item.color)
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
                fontSize = 11.5.sp,
                color = colors.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (item.price > 0) {
            Text(
                formatPriceCompact(item.price),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink
            )
            Spacer(Modifier.width(8.dp))
        }
        Icon(
            if (item.favorite) Icons.Filled.Favorite else Icons.Filled.ChevronRight,
            contentDescription = if (item.favorite) "收藏" else null,
            tint = if (item.favorite) colors.rose else colors.tertiary,
            modifier = Modifier.size(if (item.favorite) 14.dp else 16.dp)
        )
    }
}

@Composable
private fun ItemCard(item: WardrobeItem, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .clip(RoundedCornerShape(22.dp))
            .background(colors.card)
            .clickable(interaction, indication = null, onClick = onClick)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.82f)
        ) {
            val file = ImageStore.file(context, item.imagePath)
            if (file != null) {
                AsyncImage(
                    model = file,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                ItemPlaceholder(item.category, fontSize = 34)
            }
            if (item.favorite) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(9.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.92f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Favorite,
                        contentDescription = "收藏",
                        tint = colors.rose,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Column(Modifier.padding(horizontal = 12.dp, vertical = 11.dp)) {
            Text(
                item.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = colors.ink
            )
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    listOf(item.category, item.color)
                        .filter { it.isNotBlank() }
                        .joinToString(" · "),
                    fontSize = 11.sp,
                    color = colors.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (item.price > 0) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        formatPriceCompact(item.price),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink
                    )
                }
            }
        }
    }
}

@Composable
private fun WardrobeMatrix(
    filtered: List<WardrobeItem>,
    empty: Boolean,
    onItemClick: (WardrobeItem) -> Unit,
    header: @Composable () -> Unit
) {
    val colors = AppTheme.colors
    val grouped = remember(filtered) { groupByCategory(filtered) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Box(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) { header() }

        if (filtered.isEmpty()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(300.dp)
            ) { EmptyWardrobe(empty) }
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 6.dp, bottom = 30.dp),
                color = colors.card,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(0.5.dp, colors.hairline)
            ) {
                Column(Modifier.padding(bottom = 14.dp)) {
                    grouped.forEach { (category, list) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .drawBehind {
                                    drawRect(
                                        color = colors.fill,
                                        size = Size(84.dp.toPx(), size.height)
                                    )
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(84.dp)
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    category,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.ink,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 16.sp
                                )
                            }
                            LazyRow(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                            ) {
                                items(list, key = { it.id }) { item ->
                                    MatrixCell(item = item, onClick = { onItemClick(item) })
                                }
                            }
                        }
                        if (category != grouped.lastOrNull()?.first) {
                            HorizontalDivider(color = colors.hairline, thickness = 0.5.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MatrixCell(item: WardrobeItem, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .width(78.dp)
            .pressScale(interaction, 0.94f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(interaction, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(78.dp)
                .clip(RoundedCornerShape(16.dp))
        ) {
            val file = ImageStore.file(context, item.imagePath)
            if (file != null) {
                AsyncImage(
                    model = file,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                ItemPlaceholder(item.category, fontSize = 24)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            item.name,
            fontSize = 10.5.sp,
            color = colors.secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
