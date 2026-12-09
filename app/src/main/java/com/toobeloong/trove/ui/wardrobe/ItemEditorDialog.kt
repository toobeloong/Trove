package com.toobeloong.trove.ui.wardrobe

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.toobeloong.trove.data.Member
import com.toobeloong.trove.data.WardrobeItem
import com.toobeloong.trove.ui.AppViewModel
import com.toobeloong.trove.ui.theme.AppChip
import com.toobeloong.trove.ui.theme.AppSheet
import com.toobeloong.trove.ui.theme.AppTextField
import com.toobeloong.trove.ui.theme.AppTheme
import com.toobeloong.trove.ui.theme.FieldLabel
import com.toobeloong.trove.ui.theme.PrimaryButton
import com.toobeloong.trove.ui.theme.SecondaryTextButton
import com.toobeloong.trove.ui.theme.SheetActionBar
import com.toobeloong.trove.ui.theme.SheetHeader
import com.toobeloong.trove.util.ImageStore

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemEditorDialog(
    vm: AppViewModel,
    item: WardrobeItem?,
    members: List<Member>,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    var name by remember { mutableStateOf(item?.name ?: "") }
    var category by remember { mutableStateOf(item?.category ?: "上装") }
    var color by remember { mutableStateOf(item?.color ?: "") }
    var season by remember { mutableStateOf(item?.season ?: "四季") }
    var brand by remember { mutableStateOf(item?.brand ?: "") }
    var size by remember { mutableStateOf(item?.size ?: "") }
    var priceText by remember {
        mutableStateOf(item?.price?.takeIf { it > 0 }?.let { "%.0f".format(it) } ?: "")
    }
    var notes by remember { mutableStateOf(item?.notes ?: "") }
    var favorite by remember { mutableStateOf(item?.favorite ?: false) }
    var status by remember { mutableStateOf(item?.status ?: "在穿") }
    var memberId by remember { mutableStateOf(item?.memberId) }
    var imagePath by remember { mutableStateOf(item?.imagePath) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            vm.importImage(uri) { saved -> imagePath = saved }
        }
    }

    AppSheet(onDismiss = onDismiss, heightFraction = 0.94f) {
        SheetHeader(
            title = if (item == null) "添加单品" else "编辑单品",
            onClose = onDismiss
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.fill)
                    .clickable {
                        picker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                val file = ImageStore.file(context, imagePath)
                if (file != null) {
                    AsyncImage(
                        model = file,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(10.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("更换照片", color = Color.White, fontSize = 11.5.sp)
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Filled.PhotoCamera,
                            contentDescription = null,
                            tint = colors.tertiary,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("添加照片", fontSize = 13.sp, color = colors.secondary)
                    }
                }
            }
            if (imagePath != null) {
                Row {
                    SecondaryTextButton(
                        text = "移除照片",
                        onClick = { imagePath = null },
                        color = colors.rose
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            AppTextField(
                value = name,
                onValueChange = { name = it },
                label = "名称",
                placeholder = "例如：奶油白针织开衫",
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))

            FieldLabel("分类")
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WardrobeItem.CATEGORIES.forEach { c ->
                    AppChip(
                        label = c,
                        selected = category == c,
                        onClick = { category = c }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            FieldLabel("季节")
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WardrobeItem.SEASONS.forEach { s ->
                    AppChip(
                        label = s,
                        selected = season == s,
                        onClick = { season = s }
                    )
                }
            }
            if (members.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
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
            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AppTextField(
                    value = color,
                    onValueChange = { color = it },
                    label = "颜色",
                    placeholder = "米白",
                    modifier = Modifier.weight(1f)
                )
                AppTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = "品牌",
                    placeholder = "可选",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AppTextField(
                    value = size,
                    onValueChange = { size = it },
                    label = "尺码",
                    placeholder = "M / 38",
                    modifier = Modifier.weight(1f)
                )
                AppTextField(
                    value = priceText,
                    onValueChange = { input ->
                        priceText = input.filter { it.isDigit() || it == '.' }.take(9)
                    },
                    label = "价格",
                    placeholder = "0",
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
            Spacer(Modifier.height(16.dp))

            FieldLabel("状态")
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WardrobeItem.STATUSES.forEach { s ->
                    AppChip(
                        label = s,
                        selected = status == s,
                        onClick = { status = s }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            AppTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "备注",
                placeholder = "版型、搭配灵感或护理方式…",
                singleLine = false,
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))

            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.fill)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "加入收藏",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "在衣橱首页优先展示",
                        fontSize = 11.5.sp,
                        color = colors.secondary
                    )
                }
                Switch(
                    checked = favorite,
                    onCheckedChange = { favorite = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onAccent,
                        checkedTrackColor = colors.accent,
                        uncheckedThumbColor = colors.card,
                        uncheckedTrackColor = colors.fillStrong,
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }
            Spacer(Modifier.height(20.dp))
        }

        SheetActionBar {
            if (item != null) {
                SecondaryTextButton(
                    text = "删除",
                    onClick = {
                        vm.deleteItem(item.id)
                        onToast("已删除「${item.name}」")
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
                        onToast("请填写名称")
                        return@PrimaryButton
                    }
                    val entity = (item ?: WardrobeItem(id = "", name = "")).copy(
                        name = name.trim(),
                        category = category,
                        color = color.trim(),
                        season = season,
                        brand = brand.trim(),
                        size = size.trim(),
                        price = priceText.toDoubleOrNull() ?: 0.0,
                        imagePath = imagePath,
                        notes = notes.trim(),
                        favorite = favorite,
                        status = status,
                        memberId = memberId
                    )
                    if (item == null) vm.addItem(entity) else vm.updateItem(entity)
                    onToast(if (item == null) "已添加「${entity.name}」" else "已保存")
                    onDismiss()
                }
            )
        }
    }
}
