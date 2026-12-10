package com.toobeloong.trove.ui.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toobeloong.trove.data.Member
import com.toobeloong.trove.data.Outfit
import com.toobeloong.trove.data.WardrobeItem
import com.toobeloong.trove.data.WearLog
import com.toobeloong.trove.ui.AppViewModel
import com.toobeloong.trove.ui.BarTrack
import com.toobeloong.trove.ui.formatPrice
import com.toobeloong.trove.ui.theme.AppChip
import com.toobeloong.trove.ui.theme.AppTextField
import com.toobeloong.trove.ui.theme.AppTheme
import com.toobeloong.trove.ui.theme.FieldLabel
import com.toobeloong.trove.ui.theme.PrimaryButton
import com.toobeloong.trove.ui.theme.SegmentedControl
import com.toobeloong.trove.ui.theme.ThemeMode

@Composable
fun StatsScreen(
    vm: AppViewModel,
    items: List<WardrobeItem>,
    outfits: List<Outfit>,
    wearLogs: List<WearLog>,
    members: List<Member>,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    val colors = AppTheme.colors
    val cloud by vm.cloudState.collectAsStateWithLifecycle()
    val totalValue = items.sumOf { it.price }
    val favoriteCount = items.count { it.favorite }
    val mostWorn = remember(outfits) {
        outfits.filter { it.wornCount > 0 }.sortedByDescending { it.wornCount }.take(3)
    }
    val categoryStats = remember(items) {
        val known = WardrobeItem.CATEGORIES
        val groups = known
            .map { category -> category to items.count { it.category == category } }
            .filter { it.second > 0 }
        val unknownCount = items.count { it.category !in known }
        when {
            unknownCount == 0 -> groups
            groups.any { it.first == "其他" } -> groups.map { (category, count) ->
                if (category == "其他") category to (count + unknownCount) else category to count
            }
            else -> groups + ("其他" to unknownCount)
        }
    }
    val maxCategory = categoryStats.maxOfOrNull { it.second } ?: 1

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                KpiCard(
                    label = "单品总数",
                    value = "${items.size}",
                    unit = "件",
                    icon = Icons.Filled.Checkroom,
                    tint = colors.accent,
                    tintSoft = colors.accentSoft,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    label = "衣橱总价值",
                    value = formatPrice(totalValue),
                    unit = "",
                    icon = Icons.Filled.AttachMoney,
                    tint = colors.green,
                    tintSoft = colors.greenSoft,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                KpiCard(
                    label = "收藏",
                    value = "$favoriteCount",
                    unit = "件",
                    icon = Icons.Filled.Favorite,
                    tint = colors.rose,
                    tintSoft = colors.roseSoft,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    label = "穿着记录",
                    value = "${wearLogs.size}",
                    unit = "次",
                    icon = Icons.Filled.Event,
                    tint = colors.gold,
                    tintSoft = colors.gold.copy(alpha = 0.14f),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            SectionCard("分类分布") {
                if (categoryStats.isEmpty()) {
                    Text("添加衣物后这里会显示分类占比", fontSize = 13.sp, color = colors.secondary)
                } else {
                    categoryStats.forEach { (category, count) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                category,
                                fontSize = 12.sp,
                                color = colors.ink,
                                modifier = Modifier.width(44.dp)
                            )
                            Box(Modifier.weight(1f)) {
                                BarTrack(count.toFloat() / maxCategory)
                            }
                            Text(
                                "$count",
                                fontSize = 12.sp,
                                color = colors.secondary,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(32.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionCard("最常穿的搭配") {
                if (mostWorn.isEmpty()) {
                    Text("穿上几套搭配后，这里会出现你的常穿 Top 3", fontSize = 13.sp, color = colors.secondary)
                } else {
                    mostWorn.forEachIndexed { index, outfit ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${index + 1}".padStart(2, '0'),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.tertiary,
                                modifier = Modifier.width(26.dp)
                            )
                            Text(
                                outfit.name,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = colors.ink,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                Modifier
                                    .background(colors.fill, CircleShape)
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    "${outfit.wornCount} 次",
                                    fontSize = 11.sp,
                                    color = colors.secondary
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionCard("最近穿着") {
                if (wearLogs.isEmpty()) {
                    Text("还没有穿着记录，去搭配页点「今天穿这套」", fontSize = 13.sp, color = colors.secondary)
                } else {
                    wearLogs.take(6).forEach { log ->
                        val outfitName = outfits.find { it.id == log.outfitId }?.name
                            ?: "单品记录"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                log.wornOn.takeLast(5),
                                fontSize = 11.sp,
                                color = colors.tertiary,
                                modifier = Modifier.width(46.dp)
                            )
                            Text(
                                outfitName,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = colors.ink,
                                modifier = Modifier.weight(1f)
                            )
                            if (log.occasion.isNotBlank()) {
                                Text(log.occasion, fontSize = 11.sp, color = colors.secondary)
                            }
                        }
                    }
                }
            }
        }

        item {
            var showMemberDialog by remember { mutableStateOf(false) }
            var editingMember by remember { mutableStateOf<Member?>(null) }
            SectionCard("家庭成员") {
                if (members.isEmpty()) {
                    Text(
                        "添加家庭成员后，衣物可以标记归属人，并按人筛选和统计。",
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = colors.secondary
                    )
                } else {
                    members.forEach { member ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    editingMember = member
                                    showMemberDialog = true
                                }
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .background(colors.accentSoft, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    member.role.take(1),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.accent
                                )
                            }
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    member.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.ink
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "${member.role} · ${items.count { it.memberId == member.id }} 件单品",
                                    fontSize = 11.5.sp,
                                    color = colors.secondary
                                )
                            }
                            Icon(
                                Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = colors.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = {
                        editingMember = null
                        showMemberDialog = true
                    }
                ) {
                    Text("+ 添加成员", fontSize = 13.sp, color = colors.accent)
                }
            }
            if (showMemberDialog) {
                MemberEditorDialog(
                    member = editingMember,
                    onSave = { name, role ->
                        val current = editingMember
                        if (current == null) {
                            vm.addMember(Member(name = name, role = role, sortOrder = members.size))
                        } else {
                            vm.updateMember(current.copy(name = name, role = role))
                        }
                        showMemberDialog = false
                        editingMember = null
                    },
                    onDelete = { member ->
                        vm.deleteMember(member.id)
                        showMemberDialog = false
                        editingMember = null
                    },
                    onDismiss = {
                        showMemberDialog = false
                        editingMember = null
                    }
                )
            }
        }

        item {
            SectionCard("外观") {
                SegmentedControl(
                    count = 3,
                    selectedIndex = themeMode.ordinal,
                    onSelect = { index ->
                        ThemeMode.values().getOrNull(index)?.let(onThemeModeChange)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = 36.dp
                ) { index, selected ->
                    Text(
                        listOf("自动", "浅色", "深色")[index],
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) colors.ink else colors.secondary
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "「自动」会跟随系统切换浅色或深色外观。",
                    fontSize = 12.sp,
                    color = colors.secondary
                )
            }
        }

        item {
            var showAddressDialog by remember { mutableStateOf(false) }
            SectionCard("手机数据库同步") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .background(
                                if (cloud.configured) colors.green else colors.tertiary,
                                CircleShape
                            )
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "多设备同步",
                        fontSize = 14.sp,
                        color = colors.ink,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        if (cloud.configured) "已启用" else "未配置",
                        fontSize = 12.sp,
                        color = if (cloud.configured) colors.green else colors.tertiary
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("服务器", fontSize = 12.sp, color = colors.secondary)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        vm.serverAddress.ifBlank { "未设置" },
                        fontSize = 12.sp,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { showAddressDialog = true }) {
                        Text("修改", fontSize = 12.sp, color = colors.accent)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("访问令牌", fontSize = 12.sp, color = colors.secondary)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        if (vm.serverTokenIsSet) "已设置" else "未设置（可选）",
                        fontSize = 12.sp,
                        color = colors.ink,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { showAddressDialog = true }) {
                        Text("设置", fontSize = 12.sp, color = colors.accent)
                    }
                }
                cloud.message?.let { message ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        message,
                        fontSize = 12.sp,
                        color = if (cloud.isError) colors.rose else colors.secondary
                    )
                }
                if (!cloud.configured) {
                    Spacer(Modifier.height(12.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(colors.fill, RoundedCornerShape(13.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            "在 local.properties 中配置 TROVE_API_BASE（服务器地址，可选 TROVE_API_TOKEN）后即可启用。",
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp,
                            color = colors.secondary
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    text = if (cloud.busy) "同步中…" else "立即同步",
                    onClick = { vm.syncNow() },
                    enabled = cloud.configured && !cloud.busy,
                    modifier = Modifier.fillMaxWidth(),
                    icon = if (cloud.busy) null else Icons.Filled.Cloud
                )
            }
            if (showAddressDialog) {
                ServerAddressDialog(
                    initial = vm.serverAddress,
                    tokenIsSet = vm.serverTokenIsSet,
                    onSave = { address, token ->
                        showAddressDialog = false
                        vm.saveServerConfig(address, token)
                    },
                    onReset = {
                        showAddressDialog = false
                        vm.resetServerConfig()
                    },
                    onDismiss = { showAddressDialog = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemberEditorDialog(
    member: Member?,
    onSave: (String, String) -> Unit,
    onDelete: (Member) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    var name by remember { mutableStateOf(member?.name ?: "") }
    var role by remember { mutableStateOf(member?.role ?: "爸爸") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = colors.card,
        titleContentColor = colors.ink,
        textContentColor = colors.secondary,
        title = {
            Text(
                if (member == null) "添加家庭成员" else "编辑家庭成员",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column {
                AppTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "称呼",
                    placeholder = "例如：老爸、妈妈"
                )
                Spacer(Modifier.height(12.dp))
                FieldLabel("角色")
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Member.ROLES.forEach { r ->
                        AppChip(
                            label = r,
                            selected = role == r,
                            onClick = { role = r }
                        )
                    }
                }
                if (member != null) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { onDelete(member) }) {
                        Text("删除成员", fontSize = 12.sp, color = colors.rose)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isBlank()) return@TextButton
                    onSave(name.trim(), role)
                }
            ) {
                Text("保存", color = colors.accent, fontWeight = FontWeight.Medium)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = colors.secondary)
            }
        }
    )
}

@Composable
private fun ServerAddressDialog(
    initial: String,
    tokenIsSet: Boolean,
    onSave: (String, String) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    var value by remember { mutableStateOf(initial) }
    var token by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = colors.card,
        titleContentColor = colors.ink,
        textContentColor = colors.secondary,
        title = {
            Text(
                "服务器设置",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column {
                Text(
                    "手机服务器的访问地址，例如 http://192.168.1.100:8000",
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                Spacer(Modifier.height(14.dp))
                AppTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = "API 地址",
                    placeholder = "http://192.168.1.100:8000"
                )
                Spacer(Modifier.height(14.dp))
                AppTextField(
                    value = token,
                    onValueChange = { token = it },
                    label = "访问令牌（可选）",
                    placeholder = if (tokenIsSet) "已设置，留空则保持不变" else "与服务端 TROVE_TOKEN 一致"
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "服务端以 TROVE_TOKEN 环境变量启动时，这里的令牌必须与服务端一致。",
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = colors.secondary
                )
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = onReset) {
                    Text("恢复默认设置", fontSize = 12.sp, color = colors.secondary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(value, token) }) {
                Text("保存并同步", color = colors.accent, fontWeight = FontWeight.Medium)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = colors.secondary)
            }
        }
    )
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    unit: String,
    icon: ImageVector,
    tint: Color,
    tintSoft: Color,
    modifier: Modifier
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = colors.card,
        border = BorderStroke(0.5.dp, colors.hairline)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label,
                    fontSize = 11.5.sp,
                    color = colors.secondary,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    Modifier
                        .size(30.dp)
                        .background(tintSoft, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    value,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1).sp,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (unit.isNotBlank()) {
                    Spacer(Modifier.width(3.dp))
                    Text(
                        unit,
                        fontSize = 11.sp,
                        color = colors.secondary,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    val colors = AppTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.card,
        border = BorderStroke(0.5.dp, colors.hairline)
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(
                title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
                color = colors.ink
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}
