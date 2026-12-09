package com.toobeloong.trove.ui.outfit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.toobeloong.trove.data.Member
import com.toobeloong.trove.data.Outfit
import com.toobeloong.trove.data.WardrobeItem
import com.toobeloong.trove.ui.AppViewModel
import com.toobeloong.trove.ui.theme.AppChip
import com.toobeloong.trove.ui.theme.AppSheet
import com.toobeloong.trove.ui.theme.AppTextField
import com.toobeloong.trove.ui.theme.AppTheme
import com.toobeloong.trove.ui.theme.FieldLabel
import com.toobeloong.trove.ui.theme.ItemPlaceholder
import com.toobeloong.trove.ui.theme.PrimaryButton
import com.toobeloong.trove.ui.theme.SecondaryTextButton
import com.toobeloong.trove.ui.theme.SheetActionBar
import com.toobeloong.trove.ui.theme.SheetHeader
import com.toobeloong.trove.util.ImageStore

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OutfitEditorDialog(
    vm: AppViewModel,
    outfit: Outfit?,
    items: List<WardrobeItem>,
    members: List<Member>,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    val colors = AppTheme.colors
    var name by remember { mutableStateOf(outfit?.name ?: "") }
    var occasion by remember { mutableStateOf(outfit?.occasion ?: "日常") }
    var notes by remember { mutableStateOf(outfit?.notes ?: "") }
    var memberId by remember { mutableStateOf(outfit?.memberId) }
    val selectedIds = remember {
        mutableStateListOf<String>().apply { addAll(outfit?.itemIdList.orEmpty()) }
    }

    AppSheet(onDismiss = onDismiss, heightFraction = 0.94f) {
        SheetHeader(
            title = if (outfit == null) "新建搭配" else "编辑搭配",
            onClose = onDismiss
        )
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 20.dp)
        ) {
            AppTextField(
                value = name,
                onValueChange = { name = it },
                label = "搭配名称",
                placeholder = "例如：周五通勤",
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))

            FieldLabel("场合")
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Outfit.OCCASIONS.forEach { o ->
                    AppChip(
                        label = o,
                        selected = occasion == o,
                        onClick = { occasion = o }
                    )
                }
            }
            if (members.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                FieldLabel("归属人")
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppChip(
                        label = "未指定",
                        selected = memberId == null,
                        onClick = { memberId = null }
                    )
                    members.forEach { member ->
                        AppChip(
                            label = member.name,
                            selected = memberId == member.id,
                            onClick = { memberId = member.id }
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            AppTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "备注",
                placeholder = "这一套想表达的感觉…",
                singleLine = false,
                minLines = 1,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "选择衣物",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "已选 ${selectedIds.size} 件",
                    fontSize = 12.sp,
                    color = colors.secondary
                )
            }
            Spacer(Modifier.height(10.dp))

            if (items.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text("衣橱里还没有衣物，先去添加吧", fontSize = 13.sp, color = colors.secondary)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items, key = { it.id }) { item ->
                        val selected = selectedIds.contains(item.id)
                        val shape = RoundedCornerShape(14.dp)
                        Column(
                            Modifier.clickable {
                                if (selected) selectedIds.remove(item.id)
                                else selectedIds.add(item.id)
                            }
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.82f)
                                    .clip(shape)
                                    .background(colors.fill)
                                    .then(
                                        if (selected) {
                                            Modifier.border(2.dp, colors.accent, shape)
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                val file = ImageStore.file(LocalContext.current, item.imagePath)
                                if (file != null) {
                                    AsyncImage(
                                        model = file,
                                        contentDescription = item.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().aspectRatio(0.82f)
                                    )
                                } else {
                                    ItemPlaceholder(item.category, fontSize = 24)
                                }
                                if (selected) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(0.82f)
                                            .background(colors.accentSoft)
                                    )
                                    Box(
                                        Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(5.dp)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(colors.accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                item.name,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (selected) colors.ink else colors.secondary
                            )
                        }
                    }
                }
            }
        }

        SheetActionBar {
            if (outfit != null) {
                SecondaryTextButton(
                    text = "删除",
                    onClick = {
                        vm.deleteOutfit(outfit.id)
                        onToast("已删除「${outfit.name}」")
                        onDismiss()
                    },
                    color = colors.rose
                )
            }
            Spacer(Modifier.weight(1f))
            SecondaryTextButton(text = "取消", onClick = onDismiss)
            Spacer(Modifier.width(8.dp))
            PrimaryButton(
                text = "保存",
                onClick = {
                    if (name.isBlank()) {
                        onToast("请填写搭配名称")
                        return@PrimaryButton
                    }
                    if (selectedIds.isEmpty()) {
                        onToast("至少选择一件衣物")
                        return@PrimaryButton
                    }
                    val entity = (outfit ?: Outfit(id = "", name = "")).copy(
                        name = name.trim(),
                        occasion = occasion,
                        notes = notes.trim(),
                        memberId = memberId,
                        itemIds = selectedIds.joinToString(",")
                    )
                    vm.saveOutfit(entity)
                    onToast(if (outfit == null) "已创建「${entity.name}」" else "已保存")
                    onDismiss()
                }
            )
        }
    }
}
