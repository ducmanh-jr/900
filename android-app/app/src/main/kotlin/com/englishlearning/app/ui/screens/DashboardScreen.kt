package com.englishlearning.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.englishlearning.app.ui.TagPill
import com.englishlearning.app.ui.effects.BitcoinCoin3D
import com.englishlearning.app.ui.effects.CoinAmountRow
import com.englishlearning.app.ui.effects.Holographic3DCard
import com.englishlearning.app.ui.effects.LottieFxBadge
import com.englishlearning.app.ui.effects.Progress3DRing
import com.englishlearning.app.ui.effects.Spatial3DCard
import com.englishlearning.app.ui.effects.Tactile3DButton
import com.englishlearning.app.ui.theme.FluentColors
import com.englishlearning.app.update.AppUpdateInfo
import com.englishlearning.core.database.DailyActivityEntity
import com.englishlearning.core.database.LearningRepository
import com.englishlearning.core.database.SkillWeakness
import com.englishlearning.core.database.StudyGoalSettings
import com.englishlearning.core.database.VocabBookmark
import com.englishlearning.core.database.WalletState
import com.englishlearning.core.model.AdaptiveDashboard
import com.englishlearning.core.model.DailySummary
import com.englishlearning.core.model.StudyMission
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    dashboard: AdaptiveDashboard,
    dailySummary: DailySummary,
    recentActivities: List<DailyActivityEntity>,
    weakSkills: List<SkillWeakness>,
    pendingSyncCount: Int,
    totalQuestionsCount: Int,
    currentVersionLabel: String,
    availableUpdate: AppUpdateInfo?,
    isCheckingUpdate: Boolean,
    onLaunchMission: (StudyMission) -> Unit,
    onStartDiagnostic: () -> Unit,
    onStartQuick10: () -> Unit,
    onOpenDueVocab: () -> Unit,
    onOpenMistakes: () -> Unit,
    onOpenRoadmap: () -> Unit,
    onOpenLicenses: () -> Unit,
    onTriggerSync: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onCheckForUpdate: () -> Unit,
    onUpdateTargetScore: (Int) -> Unit,
    onStartSkillDrill: (String) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    vocabBookmark: VocabBookmark? = null,
    onResumeVocab: () -> Unit = {},
    studyGoals: StudyGoalSettings = StudyGoalSettings(),
    onOpenGoalsDialog: () -> Unit = {},
    onOpenLearningTree: () -> Unit = {},
    hasUsagePermission: Boolean = false,
    todayAppMinutes: Int = 0,
    todayPhoneMinutes: Int = 0,
    usageHistory: List<LearningRepository.DailyUsageRecord> = emptyList(),
    onRequestUsagePermission: () -> Unit = {},
    onOpenAllDaysUsage: () -> Unit = {},
    dailyBountyClaimed: Boolean = false,
    wallet: WalletState = WalletState(),
    onClaimDailyBounty: () -> Unit = {},
    onOpenShop3D: () -> Unit = {}
) {
    val score = dashboard.estimatedScore
    val animatedTotalScore by animateIntAsState(
        targetValue = score.totalScore,
        animationSpec = tween(durationMillis = 850),
        label = "heroScoreAnim"
    )
    var expandInsights by remember { mutableStateOf(false) }
    var expandSystemMenu by remember { mutableStateOf(false) }
    var showTargetPicker by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (availableUpdate != null) {
            item {
                Spatial3DCard(
                    containerColor = FluentColors.OneDriveBlueTint,
                    borderColor = FluentColors.OneDriveBlue.copy(alpha = 0.35f),
                    onClick = onOpenUpdateDialog
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.SystemUpdate, contentDescription = null, tint = FluentColors.OneDriveBlue)
                            Column {
                                Text(
                                    "Có bản cập nhật mới v${availableUpdate.versionName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = FluentColors.OneDriveBlueDark
                                )
                                Text(
                                    "Chạm để cập nhật ngay",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FluentColors.TextSecondary
                                )
                            }
                        }
                        TagPill("Cập nhật", textColor = Color.White, bgColor = FluentColors.OneDriveBlue)
                    }
                }
            }
        }

        // TIER 1: Spatial 3D Score Hero Card
        item {
            Holographic3DCard(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = FluentColors.SurfaceCard,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, FluentColors.OneDriveBlue.copy(alpha = 0.20f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        FluentColors.SurfaceCard,
                                        FluentColors.OneDriveBlueTint.copy(alpha = 0.65f),
                                        FluentColors.AccentVioletTint.copy(alpha = 0.50f)
                                    )
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TagPill(
                                            text = score.stage.scoreRange,
                                            textColor = FluentColors.OneDriveBlueDark,
                                            bgColor = FluentColors.SurfaceCard
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = FluentColors.WarningTint
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                LottieFxBadge(
                                                    assetName = "lottie_fire.json",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    "${dailySummary.streakDays} ngày",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = FluentColors.WarningAmber
                                                )
                                            }
                                        }
                                    }

                                    val totalAttemptCount = score.partPerformances.sumOf { it.totalAttempts }
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            text = if (score.totalScore == 0) "--" else "$animatedTotalScore",
                                            style = MaterialTheme.typography.displaySmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = FluentColors.TextPrimary
                                        )
                                        Text(
                                            text = " / ${score.targetScore} TOEIC",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = FluentColors.TextSecondary,
                                            modifier = Modifier
                                                .padding(bottom = 6.dp, start = 4.dp)
                                                .clickable { showTargetPicker = !showTargetPicker }
                                        )
                                    }

                                    if (score.totalScore == 0) {
                                        Text(
                                            "Chưa đo trình độ · Hãy làm bài kiểm tra 28 câu",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = FluentColors.OneDriveBlue,
                                            modifier = Modifier.clickable { onStartDiagnostic() }
                                        )
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "Nghe ${score.listeningScore}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = FluentColors.OneDriveBlue
                                            )
                                            Text("·", color = FluentColors.TextSecondary)
                                            Text(
                                                "Đọc ${score.readingScore}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = FluentColors.AccentViolet
                                            )
                                            if (totalAttemptCount < 20) {
                                                Text(
                                                    "· Sơ bộ ($totalAttemptCount câu)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = FluentColors.TextSecondary
                                                )
                                            }
                                        }
                                    }
                                }

                                val progressFraction = (score.totalScore.toFloat() / score.targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)
                                Progress3DRing(
                                    progress = progressFraction,
                                    size = 86.dp,
                                    strokeWidth = 9.dp
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "${(progressFraction * 100).toInt()}%",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = FluentColors.OneDriveBlueDark
                                        )
                                        Text(
                                            "Mục tiêu",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FluentColors.TextSecondary
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = showTargetPicker) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(550, 650, 750, 850, 900, 990).forEach { target ->
                                        FilterChip(
                                            selected = score.targetScore == target,
                                            onClick = {
                                                onUpdateTargetScore(target)
                                                showTargetPicker = false
                                            },
                                            label = { Text("$target", style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // TIER 1B: Prominent Bitcoin Coin Hub & Step-by-Step Earning Guide
        item {
            val xpTarget = studyGoals.dailyTargetXp.coerceAtLeast(1)
            val goalMet = dailySummary.todayXp >= xpTarget
            Spatial3DCard(
                containerColor = FluentColors.SurfaceCard,
                borderColor = FluentColors.WarningAmber.copy(alpha = 0.45f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    FluentColors.WarningTint.copy(alpha = 0.68f),
                                    FluentColors.SurfaceCard,
                                    FluentColors.OneDriveBlueTint.copy(alpha = 0.35f)
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Top Balance + 3D Spinning Coin + Open Wallet CTA
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenShop3D() },
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BitcoinCoin3D(
                                size = 54.dp,
                                spinContinuously = true
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "Ví Bitcoin TOEIC",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = FluentColors.TextPrimary
                                    )
                                    TagPill(
                                        "Hệ số ${wallet.currentMultiplierDisplay}x",
                                        textColor = FluentColors.OneDriveBlueDark,
                                        bgColor = FluentColors.OneDriveBlueTint
                                    )
                                }
                                CoinAmountRow(
                                    text = "${wallet.tokens} Xu khả dụng",
                                    textStyle = MaterialTheme.typography.titleMedium,
                                    textColor = FluentColors.WarningAmber,
                                    iconSize = 19.dp
                                )
                                Text(
                                    "Rank ${wallet.currentRank.rank}: ${wallet.currentRank.titleVi} · ${wallet.totalXp} XP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FluentColors.TextSecondary
                                )
                            }
                            Surface(
                                onClick = onOpenShop3D,
                                shape = RoundedCornerShape(12.dp),
                                color = FluentColors.WarningAmber
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                    Text("Mở Ví", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }

                        HorizontalDivider(color = FluentColors.WarningAmber.copy(alpha = 0.22f))

                        Text(
                            "Hướng dẫn kiếm Xu Bitcoin (chạm từng mục để thực hiện ngay):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = FluentColors.OneDriveBlueDark
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            CoinEarnGuideRow(
                                icon = Icons.Outlined.Style,
                                title = "1. Học & lật thẻ Từ vựng",
                                detail = "Lật mặt sau + đánh dấu đã nhớ (lượt đầu trong ngày)",
                                rewardLabel = "+3 Xu/từ",
                                onClick = onOpenDueVocab
                            )
                            CoinEarnGuideRow(
                                icon = Icons.Outlined.Quiz,
                                title = "2. Luyện câu hỏi TOEIC Part 1–7",
                                detail = "Chọn đúng (>1.5s) để giữ chuỗi Combo chuẩn xác",
                                rewardLabel = "+5~12 Xu/câu",
                                onClick = onStartQuick10
                            )
                            CoinEarnGuideRow(
                                icon = Icons.Outlined.Flag,
                                title = "3. Hoàn thành Mục tiêu & Staking",
                                detail = if (goalMet && !dailyBountyClaimed) "Đã đủ XP hôm nay — chạm để nhận thưởng ngay!"
                                else "Đạt $xpTarget XP/ngày (+60 Xu) hoặc cọc Staking lời +45%",
                                rewardLabel = "+60 Xu",
                                highlight = goalMet && !dailyBountyClaimed,
                                onClick = {
                                    if (goalMet && !dailyBountyClaimed) onClaimDailyBounty() else onOpenShop3D()
                                }
                            )
                            CoinEarnGuideRow(
                                icon = Icons.Outlined.AccountTree,
                                title = "4. Thi vượt ải Lộ trình 4 Kỹ năng",
                                detail = "Đạt Điểm Tổng hợp >= 75% mở ải mới không tốn Xu",
                                rewardLabel = "+80~150 Xu",
                                onClick = onOpenLearningTree
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = FluentColors.SurfaceCard.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, FluentColors.SubtleBorder)
                        ) {
                            Text(
                                "Quy tắc: Trả lời quá nhanh (<1.5s) sẽ không tính Xu chống spam; học từ vựng/ngữ pháp >=85% trước khi mở ải được giảm tới 45% phí Xu.",
                                style = MaterialTheme.typography.labelSmall,
                                color = FluentColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // TIER 2A: Primary Tactile 3D CTA Button
        item {
            val primaryLabel = when {
                vocabBookmark != null -> "Học tiếp: Unit ${vocabBookmark.unitIndex + 1}" +
                    (vocabBookmark.wordLemma?.let { " · $it" } ?: "")
                dashboard.dueVocabCount > 0 -> "Ôn ngay ${dashboard.dueVocabCount} từ đến hạn FSRS"
                else -> "Luyện nhanh 10 câu TOEIC hôm nay"
            }
            val primaryAction = when {
                vocabBookmark != null -> onResumeVocab
                dashboard.dueVocabCount > 0 -> onOpenDueVocab
                else -> onStartQuick10
            }

            Tactile3DButton(
                onClick = primaryAction,
                topColor = FluentColors.OneDriveBlue,
                edgeColor = FluentColors.OneDriveBlueDark
            ) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = primaryLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // TIER 2A+: Daily Bounty Chest 3D CTA
        item {
            val xpTarget = studyGoals.dailyTargetXp.coerceAtLeast(1)
            val goalMet = dailySummary.todayXp >= xpTarget
            Spatial3DCard(
                containerColor = if (goalMet && !dailyBountyClaimed) FluentColors.WarningTint else FluentColors.SurfaceCard,
                borderColor = if (goalMet && !dailyBountyClaimed) FluentColors.WarningAmber.copy(alpha = 0.55f) else FluentColors.SubtleBorder,
                onClick = if (goalMet && !dailyBountyClaimed) onClaimDailyBounty else null
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (goalMet && !dailyBountyClaimed) {
                        BitcoinCoin3D(
                            size = 42.dp,
                            spinContinuously = true
                        )
                    } else {
                        Icon(
                            imageVector = if (dailyBountyClaimed) Icons.Outlined.CheckCircle else Icons.Outlined.Flag,
                            contentDescription = null,
                            tint = if (dailyBountyClaimed) FluentColors.SuccessGreen else FluentColors.WarningAmber,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = when {
                                dailyBountyClaimed -> "Đã nhận Thưởng Mục tiêu hôm nay"
                                goalMet -> "Thưởng Xu Mục tiêu Ngày đã sẵn sàng!"
                                else -> "Thưởng Mục tiêu Ngày (${dailySummary.todayXp}/$xpTarget XP)"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (goalMet && !dailyBountyClaimed) FluentColors.WarningAmber else FluentColors.TextPrimary
                        )
                        Text(
                            text = when {
                                dailyBountyClaimed -> "Hẹn gặp lại bạn ở mốc Mục tiêu Ngày mai nhé."
                                goalMet -> "Chạm ngay để nhận thưởng Xu Bitcoin & +30 XP!"
                                else -> "Đạt mục tiêu $xpTarget XP/ngày để nhận thưởng Xu hôm nay."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = FluentColors.TextSecondary
                        )
                    }
                    if (goalMet && !dailyBountyClaimed) {
                        TagPill("Nhận ngay", textColor = Color.White, bgColor = FluentColors.WarningAmber)
                    }
                }
            }
        }

        // TIER 2B: 2x2 Bento Action Grid
        item {
            val xpTarget = studyGoals.dailyTargetXp.coerceAtLeast(1)
            val xpGoalProgress = (dailySummary.todayXp.toFloat() / xpTarget).coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BentoTileCard(
                        modifier = Modifier.weight(1f),
                        title = "Mục tiêu ngày",
                        subtitle = "${dailySummary.todayXp}/${studyGoals.dailyTargetXp} XP · ${dailySummary.dueCount} từ ôn",
                        icon = Icons.Outlined.Flag,
                        accentColor = FluentColors.SuccessGreen,
                        tintColor = FluentColors.SuccessTint,
                        progress = xpGoalProgress,
                        onClick = onOpenGoalsDialog
                    )
                    BentoTileCard(
                        modifier = Modifier.weight(1f),
                        title = "Cây Lộ trình",
                        subtitle = "4 Giai đoạn · Mở khóa kỹ năng",
                        icon = Icons.Outlined.AccountTree,
                        accentColor = FluentColors.AccentViolet,
                        tintColor = FluentColors.AccentVioletTint,
                        onClick = onOpenLearningTree
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BentoTileCard(
                        modifier = Modifier.weight(1f),
                        title = "Sổ tay lỗi sai",
                        subtitle = if (dashboard.unresolvedMistakesCount > 0) "${dashboard.unresolvedMistakesCount} câu cần sửa" else "Đã sạch lỗi sai",
                        icon = Icons.Outlined.HistoryEdu,
                        accentColor = if (dashboard.unresolvedMistakesCount > 0) FluentColors.ErrorRed else FluentColors.SuccessGreen,
                        tintColor = if (dashboard.unresolvedMistakesCount > 0) FluentColors.ErrorTint else FluentColors.SuccessTint,
                        onClick = onOpenMistakes
                    )
                    BentoTileCard(
                        modifier = Modifier.weight(1f),
                        title = "Đo trình độ",
                        subtitle = "Chẩn đoán nhanh & Lộ trình",
                        icon = Icons.Outlined.Quiz,
                        accentColor = FluentColors.AccentCyan,
                        tintColor = FluentColors.AccentCyanTint,
                        onClick = onStartDiagnostic
                    )
                }
            }
        }

        // TIER 3A: Clean 7-Day Streak Strip
        item {
            Spatial3DCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Nhịp học 7 ngày qua",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = FluentColors.TextPrimary
                        )
                        Text(
                            "${dailySummary.todayXp} XP hôm nay",
                            style = MaterialTheme.typography.labelSmall,
                            color = FluentColors.OneDriveBlue
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val today = LocalDate.now()
                        val activeDates = recentActivities.filter { it.xpEarned > 0 }.map { it.activityDate }.toSet()
                        for (offset in 6 downTo 0) {
                            val d = today.minusDays(offset.toLong())
                            val done = d.toString() in activeDates || (offset == 0 && dailySummary.todayXp > 0)
                            val dayLabel = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale("vi", "VN")).take(2)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(if (done) FluentColors.SuccessTint else FluentColors.SubtleSurface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (done) {
                                        Icon(
                                            Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = FluentColors.SuccessGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Text(
                                            "${d.dayOfMonth}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FluentColors.TextSecondary
                                        )
                                    }
                                }
                                Text(
                                    dayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (offset == 0) FluentColors.OneDriveBlue else FluentColors.TextSecondary,
                                    fontWeight = if (offset == 0) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }

        // TIER 3A-bis: Phone & App Screen Time 1h-24h Chart + Hourly Rewards
        item {
            ScreenTimeDashboardCard(
                hasUsagePermission = hasUsagePermission,
                todayAppMinutes = todayAppMinutes,
                todayPhoneMinutes = todayPhoneMinutes,
                usageHistory = usageHistory,
                onRequestUsagePermission = onRequestUsagePermission,
                onOpenAllDays = onOpenAllDaysUsage
            )
        }

        // TIER 3B: Collapsible Analytics & Weak Skills
        item {
            Spatial3DCard(onClick = { expandInsights = !expandInsights }) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.AutoGraph, contentDescription = null, tint = FluentColors.OneDriveBlue)
                            Column {
                                Text("Phân tích & Điểm yếu từng Part", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    dashboard.recommendationHeadline,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FluentColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            if (expandInsights) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = FluentColors.TextSecondary
                        )
                    }

                    AnimatedVisibility(visible = expandInsights) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizontalDivider(color = FluentColors.Divider)
                            val maxXp = (recentActivities.maxOfOrNull { it.xpEarned } ?: 50).coerceAtLeast(30)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                recentActivities.takeLast(14).forEach { act ->
                                    val ratio = (act.xpEarned.toFloat() / maxXp).coerceIn(0.08f, 1f)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height((60 * ratio).dp)
                                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                            .background(if (act.xpEarned > 0) FluentColors.OneDriveBlue else FluentColors.SubtleSurface)
                                    )
                                }
                            }

                            if (weakSkills.isNotEmpty()) {
                                Text("Kỹ năng cần ưu tiên:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                weakSkills.take(3).forEach { skill ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${skill.skillTag} (${skill.accuracyPercent}%)",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = { onStartSkillDrill(skill.skillTag) }) {
                                            Text("Luyện ngay")
                                        }
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = onOpenRoadmap,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Mở Lộ trình chi tiết")
                            }
                        }
                    }
                }
            }
        }

        // Today's Missions
        if (dashboard.missions.isNotEmpty()) {
            item {
                Text(
                    "Nhiệm vụ đề xuất hôm nay",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = FluentColors.TextPrimary
                )
            }
            items(dashboard.missions.take(3), key = { it.id }) { mission ->
                Spatial3DCard(onClick = { onLaunchMission(mission) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(mission.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(mission.detail, style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary)
                        }
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = FluentColors.OneDriveBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Collapsible System & Backup Footer
        item {
            Spatial3DCard(
                containerColor = FluentColors.SubtleSurface,
                onClick = { expandSystemMenu = !expandSystemMenu }
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Settings, contentDescription = null, tint = FluentColors.TextSecondary, modifier = Modifier.size(18.dp))
                            Text("Hệ thống · $currentVersionLabel · $totalQuestionsCount câu", style = MaterialTheme.typography.labelMedium, color = FluentColors.TextSecondary)
                        }
                        Icon(if (expandSystemMenu) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null, tint = FluentColors.TextSecondary)
                    }

                    AnimatedVisibility(visible = expandSystemMenu) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = onExportBackup, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Sao lưu", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(onClick = onImportBackup, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Khôi phục", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = onCheckForUpdate, enabled = !isCheckingUpdate, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Outlined.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isCheckingUpdate) "Đang kiểm..." else "Kiểm tra OTA", style = MaterialTheme.typography.labelSmall)
                                }
                                if (pendingSyncCount > 0) {
                                    OutlinedButton(onClick = onTriggerSync, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Đồng bộ ($pendingSyncCount)", style = MaterialTheme.typography.labelSmall)
                                    }
                                } else {
                                    OutlinedButton(onClick = onOpenLicenses, modifier = Modifier.weight(1f)) {
                                        Text("Bản quyền", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoTileCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    tintColor: Color,
    progress: Float? = null,
    onClick: () -> Unit
) {
    Spatial3DCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tintColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = FluentColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = FluentColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = accentColor,
                    trackColor = tintColor
                )
            }
        }
    }
}

@Composable
private fun ScreenTimeDashboardCard(
    hasUsagePermission: Boolean,
    todayAppMinutes: Int,
    todayPhoneMinutes: Int,
    usageHistory: List<com.englishlearning.core.database.LearningRepository.DailyUsageRecord>,
    onRequestUsagePermission: () -> Unit,
    onOpenAllDays: () -> Unit
) {
    fun fmtMin(mins: Int): String {
        val h = mins / 60
        val m = mins % 60
        return if (h > 0) "${h}g ${m}p" else "${m}p"
    }

    val completedHours = (todayAppMinutes / 60).coerceIn(0, 24)
    val minsIntoCurrentHour = todayAppMinutes % 60
    val nextMilestoneHour = (completedHours + 1).coerceAtMost(24)
    val minsToNextReward = (60 - minsIntoCurrentHour).coerceIn(1, 60)
    val evalText = when {
        todayAppMinutes >= 120 -> "Xuất sắc (≥ 2h)"
        todayAppMinutes >= 60 -> "Đạt chuẩn (≥ 1h)"
        todayAppMinutes >= 20 -> "Đang tiến bộ"
        else -> "Mới khởi động"
    }

    Spatial3DCard(onClick = onOpenAllDays) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.HourglassBottom, contentDescription = null, tint = FluentColors.AccentTeal, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Thời gian học & Điện thoại", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Chạm để xem tất cả các ngày", style = MaterialTheme.typography.labelSmall, color = FluentColors.OneDriveBlue)
                    }
                }
                TagPill(
                    text = evalText,
                    textColor = if (todayAppMinutes >= 60) FluentColors.SuccessGreen else FluentColors.OneDriveBlueDark,
                    bgColor = if (todayAppMinutes >= 60) FluentColors.SuccessTint else FluentColors.OneDriveBlueTint
                )
            }

            if (!hasUsagePermission) {
                Surface(
                    onClick = onRequestUsagePermission,
                    shape = RoundedCornerShape(10.dp),
                    color = FluentColors.WarningTint,
                    border = BorderStroke(1.dp, FluentColors.WarningAmber.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Cấp quyền đo thời gian sử dụng điện thoại",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = FluentColors.WarningAmber,
                            modifier = Modifier.weight(1f)
                        )
                        Text("Cấp quyền →", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = FluentColors.WarningAmber)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Học trên app", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                    Text(fmtMin(todayAppMinutes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlue)
                }
                if (hasUsagePermission) {
                    Column {
                        Text("Tổng ĐT hôm nay", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                        Text(fmtMin(todayPhoneMinutes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FluentColors.AccentTeal)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Thưởng mỗi 1h", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                    Text(
                        if (completedHours >= 6) "Đạt tối đa 6h (+600 XP)"
                        else "Còn ${minsToNextReward}p → ${nextMilestoneHour}h (+100 XP)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = FluentColors.WarningAmber
                    )
                }
            }

            // Dynamic 1h-24h 7-day evaluation bar chart
            val today = LocalDate.now()
            val byDate = usageHistory.associateBy { it.date }
            val recent7 = (6 downTo 0).map { offset ->
                val d = today.minusDays(offset.toLong())
                val rec = byDate[d.toString()]
                d to (rec?.appMinutes ?: 0)
            }
            val maxHoursScale = maxOf(3f, (recent7.maxOfOrNull { it.second } ?: 0) / 60f).coerceAtMost(24f)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                recent7.forEach { (date, mins) ->
                    val hours = mins / 60f
                    val frac = (hours / maxHoursScale).coerceIn(0.06f, 1f)
                    val barColor = when {
                        mins >= 120 -> FluentColors.AccentViolet
                        mins >= 60 -> FluentColors.SuccessGreen
                        mins > 0 -> FluentColors.OneDriveBlue
                        else -> FluentColors.SubtleSurface
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            if (mins >= 60) "${hours.toInt()}h" else if (mins > 0) "${mins}p" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = FluentColors.TextSecondary
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height((44 * frac).dp)
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(barColor)
                        )
                        Text(
                            date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale("vi", "VN")).take(2),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (date == today) FluentColors.OneDriveBlue else FluentColors.TextSecondary,
                            fontWeight = if (date == today) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CoinEarnGuideRow(
    icon: ImageVector,
    title: String,
    detail: String,
    rewardLabel: String,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (highlight) FluentColors.WarningTint else FluentColors.SurfaceCard,
        border = BorderStroke(
            1.dp,
            if (highlight) FluentColors.WarningAmber.copy(alpha = 0.65f) else FluentColors.SubtleBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (highlight) FluentColors.WarningAmber else FluentColors.WarningTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlight) Color.White else FluentColors.WarningAmber,
                    modifier = Modifier.size(17.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = FluentColors.TextPrimary
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = FluentColors.TextSecondary
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = FluentColors.WarningTint,
                border = BorderStroke(1.dp, FluentColors.WarningAmber.copy(alpha = 0.45f))
            ) {
                CoinAmountRow(
                    text = rewardLabel,
                    textStyle = MaterialTheme.typography.labelSmall,
                    textColor = FluentColors.WarningAmber,
                    iconSize = 13.dp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = FluentColors.TextSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
