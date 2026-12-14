package com.englishlearning.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import java.io.File
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.englishlearning.app.ui.FluentCard
import com.englishlearning.app.ui.TagPill
import com.englishlearning.app.ui.ToeicUiState
import com.englishlearning.app.ui.ToeicViewModel
import com.englishlearning.app.ui.effects.CoinAmountRow
import com.englishlearning.app.ui.effects.CoinBitcoinIcon
import com.englishlearning.app.ui.effects.FilamentGlbStage
import com.englishlearning.app.ui.effects.Tactile3DButton
import com.englishlearning.app.ui.theme.FluentColors
import com.englishlearning.core.database.RankLadder
import com.englishlearning.core.database.ShopCatalog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopAndWalletDialog(
    uiState: ToeicUiState,
    viewModel: ToeicViewModel
) {
    val context = LocalContext.current
    val wallet = uiState.wallet
    val subTab = uiState.shopSubTab
    var previewGlb by remember { mutableStateOf("chest_gold.glb") }
    var previewTitle by remember { mutableStateOf("Rương Kho báu 3D · Chạm để xoay 360°") }
    val showroomItems = remember {
        val base = mutableListOf(
            Triple("chest_gold.glb", "Rương Báu", "Rương Kho báu 3D"),
            Triple("mage.glb", "Pháp sư 3D", "Học giả Pháp sư · Có chuyển động"),
            Triple("coin_stack.glb", "Kho Xu", "Kho Token 3D"),
            Triple("shield_gold.glb", "Khiên Vàng", "Khiên Bảo vệ 3D"),
            Triple("key.glb", "Chìa Khóa", "Chìa Mở khóa 3D"),
            Triple("potion_green.glb", "Thuốc x2", "Thuốc Tăng tốc Token 3D"),
            Triple("torch_lit.glb", "Ngọn Đuốc", "Ngọn Đuốc Streak 3D"),
            Triple("banner_blue.glb", "Cờ Rank", "Cờ Huy hiệu 3D")
        )
        val proModels = listOf(
            Triple("knight.glb", "Hiệp sĩ Pro", "Hiệp sĩ Giáp vàng 3D"),
            Triple("rogue.glb", "Lữ khách Pro", "Lữ khách Bí ẩn 3D"),
            Triple("barbarian.glb", "Chiến binh Pro", "Chiến binh Mạnh mẽ 3D"),
            Triple("sword_shield_gold.glb", "Kiếm Khiên Pro", "Kiếm & Khiên Hoàng gia"),
            Triple("candle_triple.glb", "Đèn Nến Pro", "Chân nến Thư viện"),
            Triple("banner_shield_blue.glb", "Huy hiệu Pro", "Cờ Khiên Danh dự"),
            Triple("table_study.glb", "Bàn Học Pro", "Bàn Nghiên cứu Hoàng gia"),
            Triple("shelf_candles.glb", "Kệ Sách Pro", "Kệ Sách Tri thức"),
            Triple("pillar_decorated.glb", "Trụ Đá Pro", "Cột Đền Danh vọng"),
            Triple("chest_wood.glb", "Rương Gỗ Pro", "Rương Cổ điển"),
            Triple("keyring.glb", "Chùm Chìa Pro", "Chùm Chìa khóa Ải"),
            Triple("torch_mounted.glb", "Đuốc Tường Pro", "Ngọn Đuốc Thắp sáng"),
            Triple("candle_lit.glb", "Nến Bàn Pro", "Ngọn Nến Tập trung"),
            Triple("bottle_b_green.glb", "Bình Thuốc Pro", "Thuốc Năng lượng 3D")
        )
        proModels.forEach { entry ->
            if (File(context.filesDir, "pro_resources/models/${entry.first}").exists()) {
                base += entry
            }
        }
        base
    }

    Dialog(
        onDismissRequest = { viewModel.closeShopDialog() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            containerColor = FluentColors.CanvasBackground,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = FluentColors.CanvasBackground),
                    navigationIcon = {
                        IconButton(onClick = { viewModel.closeShopDialog() }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Đóng")
                        }
                    },
                    title = {
                        Column {
                            Text("Ví Token & Cửa hàng 3D", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Rank ${wallet.currentRank.rank}: ${wallet.currentRank.titleVi} · ${wallet.totalXp} XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = FluentColors.OneDriveBlue
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.toggleGameSfx() }) {
                            Icon(
                                if (uiState.gameSfxEnabled) Icons.AutoMirrored.Outlined.VolumeUp else Icons.AutoMirrored.Outlined.VolumeOff,
                                contentDescription = "Âm thanh Game",
                                tint = FluentColors.OneDriveBlue
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = FluentColors.WarningTint,
                            border = BorderStroke(1.dp, FluentColors.WarningAmber.copy(alpha = 0.4f)),
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            CoinAmountRow(
                                text = "${wallet.tokens}",
                                textColor = FluentColors.WarningAmber,
                                textStyle = MaterialTheme.typography.labelLarge,
                                iconSize = 17.dp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                )
            }
        ) { padding ->
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Real-time Google Filament 3D PBR Stage
                        item {
                            FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(previewTitle, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                                        TagPill("3D Thật")
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(200.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                Brush.radialGradient(
                                                    listOf(Color(0xFF283462), Color(0xFF101730))
                                                )
                                            )
                                    ) {
                                        FilamentGlbStage(
                                            assetFileName = previewGlb,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        showroomItems.forEach { (glb, label, title) ->
                                            FilterChip(
                                                selected = previewGlb == glb,
                                                onClick = {
                                                    previewGlb = glb
                                                    previewTitle = title
                                                },
                                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Clean Coin & Inventory strip (easy to understand)
                        item {
                            FluentCard {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Ví Xu & Vật phẩm hỗ trợ", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = FluentColors.WarningTint
                                        ) {
                                            CoinAmountRow(
                                                text = "${wallet.tokens} Xu",
                                                textColor = FluentColors.WarningAmber,
                                                textStyle = MaterialTheme.typography.labelSmall,
                                                iconSize = 14.dp,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        TagPill("Khiên: ${wallet.streakFreezes}/3", textColor = FluentColors.SuccessGreen, bgColor = FluentColors.SuccessTint)
                                        TagPill("50/50: ${wallet.lifeline5050}", textColor = FluentColors.OneDriveBlueDark, bgColor = FluentColors.OneDriveBlueTint)
                                        if (wallet.isBoosterActive()) {
                                            val remMin = ((wallet.boosterExpiresAtMs - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1)
                                            TagPill("x2 (${remMin}p)", textColor = FluentColors.WarningAmber, bgColor = FluentColors.WarningTint)
                                        }
                                    }
                                    Text(
                                        "Cách kiếm Xu đơn giản: lật & học xong mỗi từ (+3 Xu), làm đúng câu luyện tập (+5 Xu), mở Rương mỗi ngày (+60 Xu).",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FluentColors.TextSecondary
                                    )
                                }
                            }
                        }

                        when (subTab) {
                            0 -> {
                                // Focus Contract
                                item {
                                    val activeToday = wallet.focusContractStake > 0
                                    FluentCard(containerColor = FluentColors.AccentVioletTint) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(Icons.Outlined.Shield, contentDescription = null, tint = FluentColors.AccentViolet)
                                                Text("Hợp đồng Kỷ luật Hôm nay", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FluentColors.AccentViolet)
                                            }
                                            Text(
                                                if (activeToday) "Đã đặt cọc ${wallet.focusContractStake} Xu. Hoàn thành mục tiêu XP ngày để nhận lại 90 Xu (nếu bỏ lỡ sẽ mất cọc)."
                                                else "Tự chọn đặt cọc 50 Xu cam kết đạt mục tiêu XP hôm nay. Thành công nhận 90 Xu (+40 Xu lời), thất bại mất cọc!",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            if (!activeToday) {
                                                Tactile3DButton(
                                                    onClick = { viewModel.startFocusContract() },
                                                    topColor = FluentColors.AccentViolet,
                                                    edgeColor = Color(0xFF5B21B6)
                                                ) {
                                                    CoinAmountRow(text = "Đặt cọc 50 Kỷ luật ngay", textColor = Color.White, iconSize = 16.dp)
                                                }
                                            }
                                        }
                                    }
                                }

                                items(ShopCatalog.items.filter { !it.isCosmetic }, key = { it.id }) { item ->
                                    val finalPrice = wallet.discountedPrice(item.basePriceTokens)
                                    val glb = when (item.id) {
                                        "streak_freeze" -> "shield_gold.glb"
                                        "booster_2x" -> "potion_green.glb"
                                        "pack_5050" -> "key.glb"
                                        else -> "torch_lit.glb"
                                    }
                                    FluentCard(onClick = {
                                        previewGlb = glb
                                        previewTitle = item.titleVi
                                    }) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(item.titleVi, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text(item.descriptionVi, style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary)
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Button(
                                                onClick = { viewModel.buyOrEquipShopItem(item.id) },
                                                colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                CoinAmountRow(text = "$finalPrice", textColor = Color.White, iconSize = 15.dp)
                                            }
                                        }
                                    }
                                }
                            }

                            1 -> {
                                // Rank Pass 50 -> 100 -> 150 ... 5000 XP
                                item {
                                    val next = wallet.nextRank
                                    FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("Lộ trình Thăng hạng (50 · 100 · 150 XP+)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                                            Text(
                                                if (next != null) "Hiện tại: Rank ${wallet.currentRank.rank} (${wallet.totalXp} XP) · Còn ${next.minXp - wallet.totalXp} XP lên Rank ${next.rank}: ${next.titleVi}"
                                                else "Bạn đã đạt đỉnh cao nhất Rank 9 · Huyền thoại 990!",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            val frac = if (next != null) {
                                                val span = (next.minXp - wallet.currentRank.minXp).coerceAtLeast(1)
                                                ((wallet.totalXp - wallet.currentRank.minXp).toFloat() / span).coerceIn(0f, 1f)
                                            } else 1f
                                            LinearProgressIndicator(
                                                progress = { frac },
                                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                                                color = FluentColors.OneDriveBlue,
                                                trackColor = FluentColors.SurfaceCard
                                            )
                                        }
                                    }
                                }

                                items(RankLadder.tiers, key = { it.rank }) { tier ->
                                    val reached = wallet.totalXp >= tier.minXp
                                    FluentCard(containerColor = if (reached) FluentColors.SuccessTint else FluentColors.SurfaceCard) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                Icon(
                                                    if (reached) Icons.Outlined.CheckCircle else Icons.Outlined.Lock,
                                                    contentDescription = null,
                                                    tint = if (reached) FluentColors.SuccessGreen else FluentColors.TextSecondary
                                                )
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text("Rank ${tier.rank} · ${tier.titleVi} (${tier.minXp} XP)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                    Text(tier.unlockFeatureVi, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                                    CoinAmountRow(
                                                        text = "Thưởng: +${tier.bonusTokens}" +
                                                            (if (tier.bonus5050 > 0) " · +${tier.bonus5050} 50/50" else "") +
                                                            (if (tier.bonusFreeze > 0) " · +${tier.bonusFreeze} Khiên" else ""),
                                                        textStyle = MaterialTheme.typography.labelSmall,
                                                        textColor = FluentColors.WarningAmber,
                                                        fontWeight = FontWeight.SemiBold,
                                                        iconSize = 13.dp
                                                    )
                                                }
                                            }
                                            TagPill(
                                                if (reached) "Đã đạt" else "Khóa",
                                                textColor = if (reached) FluentColors.SuccessGreen else FluentColors.TextSecondary,
                                                bgColor = FluentColors.SurfaceCard
                                            )
                                        }
                                    }
                                }
                            }

                            2 -> {
                                // Cosmetics (Themes & 3D Confetti)
                                item {
                                    OutlinedButton(
                                        onClick = { viewModel.equipDefaultCosmetic() },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Dùng lại Giao diện & Pháo hoa Mặc định (Trắng sứ)")
                                    }
                                }
                                items(ShopCatalog.items.filter { it.isCosmetic }, key = { it.id }) { item ->
                                    val owned = item.id in wallet.unlockedCosmetics
                                    val equipped = wallet.activeThemeId == item.id || wallet.activeConfettiId == item.id
                                    val price = wallet.discountedPrice(item.basePriceTokens)
                                    FluentCard(containerColor = if (equipped) FluentColors.OneDriveBlueTint else FluentColors.SurfaceCard) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(item.titleVi, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text(item.descriptionVi, style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary)
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Button(
                                                onClick = { viewModel.buyOrEquipShopItem(item.id) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (equipped) FluentColors.SuccessGreen else FluentColors.AccentViolet
                                                ),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                when {
                                                    equipped -> Text("Đang dùng")
                                                    owned -> Text("Trang bị")
                                                    else -> CoinAmountRow(text = "$price", textColor = Color.White, iconSize = 15.dp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            else -> {
                                // Wallet Ledger
                                if (wallet.recentTransactions.isEmpty()) {
                                    item {
                                        FluentCard {
                                            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text("Chưa có giao dịch Token nào. Hãy học từ vựng hoặc làm bài để nhận thưởng!", style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary)
                                            }
                                        }
                                    }
                                } else {
                                    val fmt = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
                                    items(wallet.recentTransactions, key = { it.id }) { tx ->
                                        FluentCard {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(tx.reasonVi, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                                    Text(fmt.format(Date(tx.timestampMs)), style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                                }
                                                val sign = if (tx.deltaTokens > 0) "+" else ""
                                                val color = when {
                                                    tx.deltaTokens > 0 -> FluentColors.SuccessGreen
                                                    tx.deltaTokens < 0 -> FluentColors.ErrorRed
                                                    else -> FluentColors.TextSecondary
                                                }
                                                CoinAmountRow(
                                                    text = "$sign${tx.deltaTokens}",
                                                    textStyle = MaterialTheme.typography.titleSmall,
                                                    textColor = color,
                                                    iconSize = 15.dp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Fixed 4-column bottom dock so all labels fit cleanly on 360dp screens
                Surface(
                    color = FluentColors.SurfaceCard,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, FluentColors.Divider)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val navItems = listOf(
                            Triple(0, "Cửa hàng", Icons.Outlined.Storefront),
                            Triple(1, "Rank Pass", Icons.Outlined.EmojiEvents),
                            Triple(2, "Giao diện", Icons.Outlined.Palette),
                            Triple(3, "Lịch sử", Icons.AutoMirrored.Outlined.ReceiptLong)
                        )
                        navItems.forEach { (idx, label, icon) ->
                            val selected = subTab == idx
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.selectShopSubTab(idx) },
                                color = if (selected) FluentColors.OneDriveBlueIndicator else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (selected) FluentColors.OneDriveBlueDark else FluentColors.TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) FluentColors.OneDriveBlueDark else FluentColors.TextSecondary,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
