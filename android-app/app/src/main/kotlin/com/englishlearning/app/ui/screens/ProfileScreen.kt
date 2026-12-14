package com.englishlearning.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.englishlearning.app.ui.FluentCard
import com.englishlearning.app.ui.FluentIconBadge
import com.englishlearning.app.ui.RewardCatalog
import com.englishlearning.app.ui.TagPill
import com.englishlearning.app.ui.effects.FilamentGlbStage
import com.englishlearning.app.ui.effects.Holographic3DCard
import com.englishlearning.app.ui.effects.LottieFxBadge
import com.englishlearning.app.ui.ToeicUiState
import com.englishlearning.app.ui.ToeicViewModel
import com.englishlearning.app.ui.theme.FluentColors
import com.englishlearning.core.model.AdaptiveDashboard
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    dashboard: AdaptiveDashboard,
    uiState: ToeicUiState,
    viewModel: ToeicViewModel,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit
) {
    LaunchedEffect(uiState.words.size) {
        if (uiState.words.isNotEmpty()) {
            viewModel.refreshOfflinePackStatus()
        }
    }

    val pack = uiState.offlinePackStatus
    val score = dashboard.estimatedScore
    val missingCount = pack.missingImagePaths.size
    val totalVisual = pack.totalVisualWords.coerceAtLeast(1)

    LazyColumn(
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Learner Profile Card
        item {
            FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FilamentGlbStage(
                            assetFileName = if (pack.pro3dModelCount >= 1) "knight.glb" else "mage.glb",
                            modifier = Modifier.size(64.dp),
                            interactive = true,
                            autoRotateSpeedDegPerSec = 36f
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Hồ sơ Học tập · TOEIC 990",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = FluentColors.OneDriveBlueDark
                            )
                            Text(
                                "${score.stage.labelVi} · Điểm ước tính: ${score.totalScore} / ${score.targetScore}",
                                style = MaterialTheme.typography.bodySmall,
                                color = FluentColors.TextPrimary
                            )
                        }
                        TagPill("v${viewModel.currentAppVersionLabel}")
                    }

                    Text("Mục tiêu điểm TOEIC:", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(650, 750, 850, 900, 950).forEach { target ->
                            FilterChip(
                                selected = score.targetScore == target,
                                onClick = { viewModel.updateTargetScore(target) },
                                label = { Text("$target") }
                            )
                        }
                    }
                }
            }
        }

        // 2. Unified Resource Pack Updater ("Cập nhật Tài nguyên & Kho 3D Pro")
        item {
            FluentCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.CloudDownload, contentDescription = null, tint = FluentColors.OneDriveBlue)
                            Text("Cập nhật Tài nguyên & Kho 3D Pro", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        TagPill(
                            text = if (missingCount == 0 && pack.pro3dModelCount >= pack.pro3dExpectedCount) "Đủ 100%" else "${pack.availableOfflineCount + pack.pro3dModelCount} mục",
                            textColor = if (missingCount == 0 && pack.pro3dModelCount >= pack.pro3dExpectedCount) FluentColors.SuccessGreen else FluentColors.OneDriveBlueDark,
                            bgColor = if (missingCount == 0 && pack.pro3dModelCount >= pack.pro3dExpectedCount) FluentColors.SuccessTint else FluentColors.OneDriveBlueTint
                        )
                    }

                    Text(
                        "Tải thêm kho Nhân vật & Vật phẩm 3D PBR mở rộng (${pack.pro3dModelCount}/${pack.pro3dExpectedCount} model HD), Lottie hiệu ứng & toàn bộ ${pack.totalVisualWords} ảnh ngữ cảnh từ vựng để học offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FluentColors.TextSecondary
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TagPill(
                            text = "3D Pro: ${pack.pro3dModelCount}/${pack.pro3dExpectedCount}" +
                                if (pack.pro3dSizeMb > 0.1f) String.format(Locale.US, " (%.1f MB)", pack.pro3dSizeMb) else "",
                            textColor = FluentColors.AccentViolet,
                            bgColor = FluentColors.AccentVioletTint
                        )
                        TagPill(
                            text = "Ảnh: ${pack.availableOfflineCount}/${pack.totalVisualWords}" +
                                if (pack.downloadedSizeMb > 0.1f) String.format(Locale.US, " (%.1f MB)", pack.downloadedSizeMb) else "",
                            textColor = FluentColors.OneDriveBlueDark,
                            bgColor = FluentColors.OneDriveBlueTint
                        )
                    }

                    LinearProgressIndicator(
                        progress = {
                            if (pack.isDownloading && pack.downloadTotalCount > 0) {
                                (pack.downloadProgressCount.toFloat() / pack.downloadTotalCount).coerceIn(0f, 1f)
                            } else {
                                val doneTotal = pack.availableOfflineCount + pack.pro3dModelCount
                                val allTotal = (pack.totalVisualWords + pack.pro3dExpectedCount).coerceAtLeast(1)
                                (doneTotal.toFloat() / allTotal).coerceIn(0f, 1f)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape),
                        color = if (missingCount == 0 && pack.pro3dModelCount >= pack.pro3dExpectedCount) FluentColors.SuccessGreen else FluentColors.OneDriveBlue,
                        trackColor = FluentColors.SubtleSurface
                    )

                    Text(
                        text = when {
                            pack.isUpdatingProResources -> pack.proUpdateMessage.ifBlank { "Đang cập nhật tài nguyên..." }
                            pack.isDownloading -> "Đang tải ${pack.downloadProgressCount}/${pack.downloadTotalCount} ảnh còn thiếu..."
                            missingCount == 0 && pack.pro3dModelCount >= pack.pro3dExpectedCount -> "Đã cài đặt đầy đủ 100% Tài nguyên 3D Pro & Ảnh offline!"
                            else -> "Sẵn sàng cập nhật gói 3D Pro & $missingCount ảnh từ vựng còn thiếu"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = FluentColors.TextPrimary,
                        fontWeight = FontWeight.Medium
                    )

                    if (pack.isDownloading || pack.isUpdatingProResources) {
                        OutlinedButton(
                            onClick = { viewModel.cancelMissingImagesDownload() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Tạm dừng tải (giữ nguyên phần đã tải)")
                        }
                    } else {
                        Button(
                            onClick = { viewModel.updateAllProResourcesAndImages() },
                            colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (missingCount == 0 && pack.pro3dModelCount >= pack.pro3dExpectedCount) {
                                    "Kiểm tra & Cập nhật Tài nguyên Pro"
                                } else {
                                    "Cập nhật Tài nguyên Pro + Ảnh ngay"
                                }
                            )
                        }
                    }

                    if (!pack.isDownloading && !pack.isUpdatingProResources && pack.downloadedSizeMb > 0.1f) {
                        OutlinedButton(
                            onClick = { viewModel.clearDownloadedOfflineImages() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, FluentColors.SubtleBorder)
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp), tint = FluentColors.TextSecondary)
                            Spacer(Modifier.width(6.dp))
                            Text("Giải phóng bộ nhớ ảnh đã tải thêm", color = FluentColors.TextSecondary)
                        }
                    }
                }
            }
        }

        // 3. Goals & Audio Settings
        item {
            FluentCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Cài đặt Học tập & Giọng đọc", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                    val g = uiState.studyGoals
                    val reminderText = if (g.reminderEnabled) {
                        String.format(Locale.US, "Đang bật lúc %02d:%02d hằng ngày", g.reminderHour, g.reminderMinute)
                    } else "Chưa bật nhắc giờ"

                    OutlinedButton(
                        onClick = { viewModel.openGoalsDialog() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mục tiêu Ngày/Tuần/Tháng & Nhắc giờ ($reminderText)")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp), tint = FluentColors.TextSecondary)
                            Text("Giọng đọc mặc định:", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = uiState.preferredAccentIndex == 0,
                                onClick = { if (uiState.preferredAccentIndex != 0) viewModel.togglePreferredAccent() },
                                label = { Text("Anh - Mỹ (US)") }
                            )
                            FilterChip(
                                selected = uiState.preferredAccentIndex == 1,
                                onClick = { if (uiState.preferredAccentIndex != 1) viewModel.togglePreferredAccent() },
                                label = { Text("Anh - Anh (UK)") }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tốc độ đọc TTS:", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.85f to "0.85x", 1.0f to "1.0x", 1.15f to "1.15x").forEach { (spd, lbl) ->
                                FilterChip(
                                    selected = uiState.ttsSpeed == spd,
                                    onClick = { viewModel.setTtsSpeed(spd) },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Giao diện:", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0 to "Hệ thống", 1 to "Sáng", 2 to "Tối").forEach { (mode, lbl) ->
                                FilterChip(
                                    selected = uiState.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Cỡ chữ Đọc hiểu:", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.9f to "Nhỏ", 1.0f to "Vừa", 1.15f to "Lớn").forEach { (sc, lbl) ->
                                FilterChip(
                                    selected = kotlin.math.abs(uiState.readingFontScale - sc) < 0.05f,
                                    onClick = { viewModel.setReadingFontScale(sc) },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Khóa lộ trình theo 4 Kỹ năng", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            Text("Đạt Nghe·Nói·Đọc·Viết để mở khóa chặng tiếp", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                        }
                        Switch(
                            checked = uiState.strictUnlockEnabled,
                            onCheckedChange = { viewModel.toggleStrictUnlock() }
                        )
                    }
                }
            }
        }

        // 3b. Trophy & Reward Badges Showcase
        item {
            val allBadges = RewardCatalog.badges
            val earnedCount = allBadges.count { it.id in uiState.unlockedRewardBadges }
            FluentCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = Color(0xFFD97706))
                            Text("Bộ sưu tập Cúp & Huy hiệu", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        TagPill("$earnedCount / ${allBadges.size}")
                    }
                    allBadges.forEach { badge ->
                        val earned = badge.id in uiState.unlockedRewardBadges
                        val cardContent: @Composable () -> Unit = {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (earned) FluentColors.OneDriveBlueTint else FluentColors.SubtleSurface,
                                border = BorderStroke(1.dp, if (earned) FluentColors.OneDriveBlue.copy(alpha = 0.3f) else FluentColors.SubtleBorder),
                                shadowElevation = if (earned) 2.dp else 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (earned) {
                                        LottieFxBadge(
                                            assetName = "lottie_trophy.json",
                                            modifier = Modifier.size(26.dp)
                                        )
                                    } else {
                                        Icon(
                                            Icons.Outlined.EmojiEvents,
                                            contentDescription = null,
                                            tint = FluentColors.TextSecondary.copy(alpha = 0.4f),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(badge.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = if (earned) FluentColors.TextPrimary else FluentColors.TextSecondary)
                                        Text(badge.description, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                    }
                                    TagPill(
                                        text = if (earned) badge.tierLabel else "Chưa mở",
                                        textColor = if (earned) FluentColors.SuccessGreen else FluentColors.TextSecondary,
                                        bgColor = if (earned) FluentColors.SuccessTint else FluentColors.SurfaceCard
                                    )
                                }
                            }
                        }
                        if (earned) {
                            Holographic3DCard(modifier = Modifier.fillMaxWidth()) {
                                cardContent()
                            }
                        } else {
                            cardContent()
                        }
                    }
                }
            }
        }

        // 4. Backup, OTA Update & Licenses
        item {
            FluentCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sao lưu & Hệ thống", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onExportBackup, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                            Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Xuất JSON")
                        }
                        OutlinedButton(onClick = onImportBackup, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                            Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Khôi phục")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.checkForAppUpdate(silent = false) },
                            enabled = !uiState.isCheckingUpdate,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Outlined.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (uiState.isCheckingUpdate) "Đang kiểm tra..." else "Kiểm tra OTA")
                        }
                        OutlinedButton(
                            onClick = { viewModel.setShowLicensesDialog(true) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Nguồn mở")
                        }
                    }
                }
            }
        }
    }
}
