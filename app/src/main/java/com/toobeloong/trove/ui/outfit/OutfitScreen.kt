package com.toobeloong.trove.ui.outfit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.toobeloong.trove.data.Outfit
import com.toobeloong.trove.data.WardrobeItem
import com.toobeloong.trove.ui.EmptyState
import com.toobeloong.trove.ui.theme.AppTheme
import com.toobeloong.trove.ui.theme.ItemPlaceholder
import com.toobeloong.trove.ui.theme.pressScale
import com.toobeloong.trove.util.ImageStore
import java.time.Instant
import java.time.ZoneId

@Composable
fun OutfitScreen(
    outfits: List<Outfit>,
    items: List<WardrobeItem>,
    onOutfitClick: (Outfit) -> Unit
) {
    if (outfits.isEmpty()) {
        EmptyState(
            icon = Icons.Filled.Style,
            title = "还没有搭配",
            subtitle = "点右下角的加号，把单品组合成一套"
        )
        return
    }
    val itemsById = remember(items) { items.associateBy { it.id } }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(outfits, key = { it.id }) { outfit ->
            OutfitCard(
                outfit = outfit,
                itemsById = itemsById,
                onClick = { onOutfitClick(outfit) }
            )
        }
    }
}

@Composable
private fun OutfitCard(
    outfit: Outfit,
    itemsById: Map<String, WardrobeItem>,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.card)
            .clickable(interaction, indication = null, onClick = onClick)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(86.dp)
                    .clip(RoundedCornerShape(18.dp))
            ) {
                val coverPath = outfit.itemIdList.firstNotNullOfOrNull { id ->
                    itemsById[id]?.imagePath
                }
                val cover = ImageStore.file(context, coverPath)
                if (cover != null) {
                    AsyncImage(
                        model = cover,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    ItemPlaceholder("搭", fontSize = 28)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    outfit.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.3).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = colors.ink
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${outfit.itemIdList.size} 件 · ${outfit.occasion}",
                    fontSize = 12.sp,
                    color = colors.secondary
                )
                Spacer(Modifier.height(7.dp))
                val lastWorn = outfit.lastWornAt?.let { ts ->
                    Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).toLocalDate().toString()
                }
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(colors.fill)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        if (outfit.wornCount > 0) {
                            "穿过 ${outfit.wornCount} 次" + (lastWorn?.let { " · $it" } ?: "")
                        } else {
                            "还没穿过"
                        },
                        fontSize = 10.5.sp,
                        color = colors.secondary
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = colors.tertiary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
