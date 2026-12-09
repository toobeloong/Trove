package com.toobeloong.trove.ui.outfit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.toobeloong.trove.data.Outfit
import com.toobeloong.trove.data.WardrobeItem
import com.toobeloong.trove.ui.AppViewModel
import com.toobeloong.trove.ui.theme.AppSheet
import com.toobeloong.trove.ui.theme.AppTheme
import com.toobeloong.trove.ui.theme.FieldLabel
import com.toobeloong.trove.ui.theme.ItemPlaceholder
import com.toobeloong.trove.ui.theme.PrimaryButton
import com.toobeloong.trove.ui.theme.SecondaryTextButton
import com.toobeloong.trove.ui.theme.SheetHeader
import com.toobeloong.trove.util.ImageStore
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OutfitDetailDialog(
    vm: AppViewModel,
    outfit: Outfit,
    items: List<WardrobeItem>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onToast: (String) -> Unit
) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    val selectedItems = remember(outfit.itemIdList, items) {
        outfit.itemIdList.mapNotNull { id -> items.find { it.id == id } }
    }
    var confirmDelete by remember { mutableStateOf(false) }

    AppSheet(onDismiss = onDismiss, heightFraction = null) {
        SheetHeader(title = outfit.name, onClose = onDismiss)
        Column(
            Modifier
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfoPill(outfit.occasion)
                InfoPill("${outfit.itemIdList.size} 件")
                InfoPill(if (outfit.wornCount > 0) "穿过 ${outfit.wornCount} 次" else "还没穿过")
            }
            outfit.lastWornAt?.let { ts ->
                Spacer(Modifier.height(10.dp))
                val date = Instant.ofEpochMilli(ts)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                    .toString()
                Text("最近穿着 · $date", fontSize = 12.sp, color = colors.secondary)
            }
            Spacer(Modifier.height(20.dp))

            FieldLabel("包含衣物")
            Spacer(Modifier.height(10.dp))
            if (selectedItems.isEmpty()) {
                Text("这套搭配里的衣物已不在衣橱中", fontSize = 13.sp, color = colors.secondary)
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(selectedItems, key = { it.id }) { item ->
                        Column(Modifier.width(84.dp)) {
                            Box(
                                Modifier
                                    .size(84.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.fill),
                                contentAlignment = Alignment.Center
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
                                fontSize = 10.sp,
                                color = colors.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (outfit.notes.isNotBlank()) {
                Spacer(Modifier.height(20.dp))
                FieldLabel("备注")
                Spacer(Modifier.height(6.dp))
                Text(
                    outfit.notes,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = colors.secondary
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp)) {
            PrimaryButton(
                text = "今天穿这套",
                onClick = {
                    vm.wearOutfit(outfit.id) {
                        onToast("已记录：今天穿「${outfit.name}」")
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Filled.Check
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SecondaryTextButton(
                    text = "删除",
                    onClick = { confirmDelete = true },
                    color = colors.rose
                )
                Spacer(Modifier.weight(1f))
                SecondaryTextButton(text = "编辑搭配", onClick = onEdit)
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = colors.card,
            titleContentColor = colors.ink,
            textContentColor = colors.secondary,
            title = {
                Text(
                    "删除搭配？",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    "「${outfit.name}」将从搭配列表中移除，已穿的记录会保留。",
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.deleteOutfit(outfit.id)
                    onToast("已删除「${outfit.name}」")
                    onDismiss()
                }) {
                    Text("删除", color = colors.rose, fontWeight = FontWeight.Medium)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("取消", color = colors.secondary)
                }
            }
        )
    }
}

@Composable
private fun InfoPill(text: String) {
    val colors = AppTheme.colors
    Box(
        Modifier
            .clip(CircleShape)
            .background(colors.fill)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text, fontSize = 11.5.sp, color = colors.secondary)
    }
}
