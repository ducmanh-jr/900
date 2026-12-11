package com.englishlearning.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.englishlearning.app.ui.FluentCard
import com.englishlearning.app.ui.FluentIconBadge
import com.englishlearning.app.ui.TagPill
import com.englishlearning.app.ui.theme.FluentColors
import com.englishlearning.app.update.AppUpdateInfo
import com.englishlearning.core.database.DailyActivityEntity
import com.englishlearning.core.database.SkillWeakness
import com.englishlearning.core.database.StudyGoalSettings
import com.englishlearning.core.database.VocabBookmark
import com.englishlearning.core.model.AdaptiveDashboard
import com.englishlearning.core.model.DailySummary
import com.englishlearning.core.model.StudyMission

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
    onOpenLearningTree: () -> Unit = {}
) {
    val score = dashboard.estimatedScore
    var expandPartStats by remember { mutableStateOf(false) }
    var expandSystemMenu by remember { mutableStateOf(false) }
    var showTargetPicker by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Only surface update banner when a newer release exists
        if (availableUpdate != null) {
            item {
                FluentCard(
                    borderColor = FluentColors.SuccessGreen.copy(alpha = 0.45f),
                    containerColor = FluentColors.SuccessTint,
                    onClick = onOpenUpdateDialog
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FluentIconBadge(
                            icon = Icons.Outlined.SystemUpdate,
                            tint = FluentColors.SuccessGreen,
                            bg = FluentColors.SurfaceCard
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Có bản cập nhật mới v${availableUpdate.versionName}",
                                fontWeight = FontWeight.Bold,
                                color = FluentColors.SuccessGreen
                            )
                            Text(
                                text = "Chạm để tải & cài đè giữ nguyên toàn bộ dữ liệu.",
                                style = MaterialTheme.typography.bodySmall,
                                color = FluentColors.TextPrimary
                            )
                        }
                    }
                }
            }
        }

        if (vocabBookmark != null && !vocabBookmark.wordLemma.isNullOrBlank()) {
            item {
                FluentCard(
                    containerColor = FluentColors.OneDriveBlueTint,
                    onClick = onResumeVocab
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FluentIconBadge(
                            icon = Icons.Outlined.PlayArrow,
                            tint = FluentColors.OneDriveBlue,
                            bg = FluentColors.SurfaceCard
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Tiếp tục Từ vựng · Unit ${vocabBookmark.unitIndex + 1}",
                                fontWeight = FontWeight.Bold,
                                color = FluentColors.OneDriveBlueDark
                            )
                            Text(
                                text = "Buổi trước bạn đang dừng ở từ \"${vocabBookmark.wordLemma}\". Chạm để học tiếp ngay.",
                                style = MaterialTheme.typography.bodySmall,
                                color = FluentColors.TextPrimary
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = FluentColors.OneDriveBlueDark
                        )
                    }
                }
            }
        }

        // 1. TOEIC 900 Compass Card (Focused, clear primary CTA)
        item {
            FluentCard(
                borderColor = FluentColors.OneDriveBlue.copy(alpha = 0.25f),
                containerColor = FluentColors.OneDriveBlueTint
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = "Điểm ước tính hiện tại",
                                style = MaterialTheme.typography.labelMedium,
                                color = FluentColors.TextSecondary
                            )
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${score.totalScore}",
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = FluentColors.OneDriveBlueDark
                                )
                                Text(
                                    text = " / ${score.targetScore}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = FluentColors.TextSecondary,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                        }
                        TagPill(
                            text = score.stage.scoreRange,
                            textColor = FluentColors.OneDriveBlueDark,
                            bgColor = FluentColors.SurfaceCard
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Mục tiêu hiện tại: ${score.targetScore}/990",
                            style = MaterialTheme.typography.labelSmall,
                            color = FluentColors.OneDriveBlueDark
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showTargetPicker = true }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(13.dp), tint = FluentColors.OneDriveBlueDark)
                            Text("Đổi mục tiêu", style = MaterialTheme.typography.labelSmall, color = FluentColors.OneDriveBlueDark, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (score.totalScore.toFloat() / score.targetScore).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape),
                        color = FluentColors.OneDriveBlue,
                        trackColor = FluentColors.SurfaceCard
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = FluentColors.SurfaceCard
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Listening", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                Text(
                                    text = if (score.listeningScore > 0) "${score.listeningScore}/495" else "--",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = FluentColors.SurfaceCard
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Reading", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                Text(
                                    text = if (score.readingScore > 0) "${score.readingScore}/495" else "--",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    Text(
                        text = dashboard.recommendationHeadline,
                        style = MaterialTheme.typography.bodySmall,
                        color = FluentColors.TextPrimary
                    )

                    val primaryMission = dashboard.missions.firstOrNull()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                if (!dashboard.diagnosticCompleted) onStartDiagnostic()
                                else if (primaryMission != null) onLaunchMission(primaryMission)
                                else onStartQuick10()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                        ) {
                            Icon(
                                if (!dashboard.diagnosticCompleted) Icons.Outlined.Assessment else Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(if (!dashboard.diagnosticCompleted) "Làm Diagnostic Test" else "Học nhiệm vụ ưu tiên")
                        }

                        OutlinedButton(
                            onClick = onStartQuick10,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, FluentColors.OneDriveBlue)
                        ) {
                            Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(16.dp), tint = FluentColors.OneDriveBlue)
                            Spacer(Modifier.size(4.dp))
                            Text("10 câu", color = FluentColors.OneDriveBlue)
                        }
                    }
                }
            }
        }

        // Daily / Weekly / Monthly Goals + Reminder Card
        item {
            StudyGoalsSummaryCard(
                dailySummary = dailySummary,
                recentActivities = recentActivities,
                studyGoals = studyGoals,
                onOpenGoalsDialog = onOpenGoalsDialog
            )
        }

        item {
            FluentCard(onClick = onOpenLearningTree) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FluentIconBadge(
                        icon = Icons.Outlined.Map,
                        tint = FluentColors.OneDriveBlueDark,
                        bg = FluentColors.OneDriveBlueTint
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Sơ đồ cây Lộ trình 4 Giai đoạn", fontWeight = FontWeight.Bold, color = FluentColors.TextPrimary)
                        Text("14 bài học trọng tâm từ Nền tảng 400 đến Tinh thông 900+", style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary)
                    }
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = FluentColors.TextSecondary)
                }
            }
        }

        // 2. Clickable Quick Metrics Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenDueVocab),
                    shape = RoundedCornerShape(14.dp),
                    color = FluentColors.SurfaceCard,
                    border = BorderStroke(1.dp, FluentColors.SubtleBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("${dailySummary.dueCount}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = FluentColors.OneDriveBlue)
                        Text("Từ đến hạn", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                    }
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenMistakes),
                    shape = RoundedCornerShape(14.dp),
                    color = FluentColors.SurfaceCard,
                    border = BorderStroke(1.dp, FluentColors.SubtleBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("${dashboard.unresolvedMistakesCount}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = FluentColors.WarningAmber)
                        Text("Sổ lỗi", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = FluentColors.SurfaceCard,
                    border = BorderStroke(1.dp, FluentColors.SubtleBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("${dailySummary.todayXp}/${dailySummary.dailyGoalXp}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = FluentColors.SuccessGreen)
                        Text(
                            text = if (dailySummary.streakDays > 0) "XP · Chuỗi ${dailySummary.streakDays}d" else "XP hôm nay",
                            style = MaterialTheme.typography.labelSmall,
                            color = FluentColors.TextSecondary
                        )
                    }
                }
            }
        }

        // 3. Top 3 Priority Missions (Concise, no visual overload)
        if (dashboard.missions.isNotEmpty()) {
            item {
                Text(
                    text = "Đề xuất cho hôm nay",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = FluentColors.TextPrimary
                )
            }
            items(dashboard.missions.take(3), key = { it.id }) { mission ->
                FluentCard(onClick = { onLaunchMission(mission) }) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FluentIconBadge(icon = Icons.Outlined.PlayArrow)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                TagPill(mission.priorityTag)
                                Text(mission.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                            Text(mission.detail, style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary, maxLines = 2)
                        }
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = FluentColors.TextSecondary)
                    }
                }
            }
        }

        // 4. Collapsible Part 1-7 Mastery Breakdown (Collapsed by default!)
        item {
            FluentCard(onClick = { expandPartStats = !expandPartStats }) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.AutoGraph, contentDescription = null, tint = FluentColors.OneDriveBlue, modifier = Modifier.size(20.dp))
                            Column {
                                Text("Phân tích năng lực 7 Part", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                Text("Chạm để xem độ chính xác & tốc độ từng Part", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                            }
                        }
                        Icon(
                            if (expandPartStats) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = FluentColors.TextSecondary
                        )
                    }

                    AnimatedVisibility(visible = expandPartStats) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(color = FluentColors.Divider)
                            score.partPerformances.forEach { stat ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stat.part.titleVi, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                        Text(
                                            text = if (stat.totalAttempts > 0) "${stat.correctCount}/${stat.totalAttempts} đúng · TB ${stat.avgTimeSec}s/câu" else "Chưa làm",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (stat.isSlowTrap) FluentColors.WarningAmber else FluentColors.TextSecondary
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (stat.isSlowTrap) {
                                            TagPill("Chậm", textColor = FluentColors.WarningAmber, bgColor = FluentColors.WarningTint)
                                        }
                                        Text(
                                            text = if (stat.totalAttempts > 0) "${stat.accuracyPercent}%" else "--",
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                stat.totalAttempts == 0 -> FluentColors.TextSecondary
                                                stat.accuracyPercent >= 80 -> FluentColors.SuccessGreen
                                                stat.accuracyPercent >= 60 -> FluentColors.OneDriveBlue
                                                else -> FluentColors.WarningAmber
                                            }
                                        )
                                    }
                                }
                            }
                            if (recentActivities.isNotEmpty()) {
                                HorizontalDivider(color = FluentColors.Divider)
                                Text("Hoạt động gần đây (XP / ngày)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                val maxXp = (recentActivities.maxOfOrNull { it.xpEarned } ?: 50).coerceAtLeast(50)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    recentActivities.takeLast(14).forEach { act ->
                                        val ratio = (act.xpEarned.toFloat() / maxXp).coerceIn(0.08f, 1f)
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Bottom
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height((46f * ratio).dp)
                                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                                    .background(
                                                        if (act.goalCompleted) FluentColors.SuccessGreen
                                                        else FluentColors.OneDriveBlue.copy(alpha = 0.65f)
                                                    )
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = act.activityDate.takeLast(2),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = FluentColors.TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                            if (weakSkills.isNotEmpty()) {
                                HorizontalDivider(color = FluentColors.Divider)
                                Text("Chủ điểm hay sai cần xử lý ngay", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                weakSkills.forEach { sk ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(sk.skillTag, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                            Text(
                                                "Part ${sk.partCode} · Đúng ${sk.accuracyPercent}% (${sk.totalAttempts} câu)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = FluentColors.WarningAmber
                                            )
                                        }
                                        TextButton(onClick = { onStartSkillDrill(sk.skillTag) }) {
                                            Text("Luyện")
                                        }
                                    }
                                }
                            }
                            Text(
                                text = "* Điểm số trên app là điểm ước tính thực hành; đề thi chính thức ETS quy đổi theo phương pháp thống kê.",
                                style = MaterialTheme.typography.labelSmall,
                                color = FluentColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // 5. Collapsible System, Roadmap, OTA & Licenses (Collapsed by default!)
        item {
            FluentCard(onClick = { expandSystemMenu = !expandSystemMenu }) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Settings, contentDescription = null, tint = FluentColors.TextSecondary, modifier = Modifier.size(20.dp))
                            Column {
                                Text("Hệ thống & Cập nhật ($currentVersionLabel)", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                Text("$totalQuestionsCount câu hỏi · Lộ trình 4 giai đoạn · Bản quyền", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                            }
                        }
                        Icon(
                            if (expandSystemMenu) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = FluentColors.TextSecondary
                        )
                    }

                    AnimatedVisibility(visible = expandSystemMenu) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(color = FluentColors.Divider)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onOpenRoadmap,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Outlined.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Lộ trình 900", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = onOpenLicenses,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Bản quyền", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onExportBackup,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Xuất sao lưu", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = onImportBackup,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Khôi phục", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = if (availableUpdate != null) onOpenUpdateDialog else onCheckForUpdate,
                                    enabled = !isCheckingUpdate
                                ) {
                                    Text(
                                        when {
                                            isCheckingUpdate -> "Đang kiểm tra..."
                                            availableUpdate != null -> "Cập nhật v${availableUpdate.versionName}"
                                            else -> "Kiểm tra cập nhật OTA"
                                        }
                                    )
                                }
                                if (pendingSyncCount > 0) {
                                    TextButton(onClick = onTriggerSync) {
                                        Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("Đồng bộ ($pendingSyncCount)")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTargetPicker) {
        val presets = listOf(550, 650, 750, 800, 850, 900, 950, 990)
        AlertDialog(
            onDismissRequest = { showTargetPicker = false },
            title = { Text("Chọn mục tiêu điểm TOEIC", fontWeight = FontWeight.Bold) },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { pt ->
                        FilterChip(
                            selected = score.targetScore == pt,
                            onClick = {
                                onUpdateTargetScore(pt)
                                showTargetPicker = false
                            },
                            label = { Text("$pt") }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTargetPicker = false }) {
                    Text("Đóng")
                }
            }
        )
    }
}

@Composable
private fun StudyGoalsSummaryCard(
    dailySummary: DailySummary,
    recentActivities: List<DailyActivityEntity>,
    studyGoals: StudyGoalSettings,
    onOpenGoalsDialog: () -> Unit
) {
    val today = java.time.LocalDate.now()
    val weekStart = today.with(java.time.DayOfWeek.MONDAY).toString()
    val monthStart = today.withDayOfMonth(1).toString()

    val weekItems = remember(recentActivities, weekStart) {
        recentActivities.filter { it.activityDate >= weekStart }
    }
    val monthItems = remember(recentActivities, monthStart) {
        recentActivities.filter { it.activityDate >= monthStart }
    }

    val weekXp = maxOf(dailySummary.todayXp, weekItems.sumOf { it.xpEarned })
    val weekDays = maxOf(if (dailySummary.todayXp > 0) 1 else 0, weekItems.count { it.xpEarned > 0 || it.minutesLearned > 0 })
    val monthXp = maxOf(weekXp, monthItems.sumOf { it.xpEarned })
    val monthDays = maxOf(weekDays, monthItems.count { it.xpEarned > 0 || it.minutesLearned > 0 })

    val reminderLabel = if (studyGoals.reminderEnabled) {
        String.format(java.util.Locale.US, "Nhắc học %02d:%02d hằng ngày", studyGoals.reminderHour, studyGoals.reminderMinute)
    } else {
        "Chưa bật nhắc giờ"
    }

    FluentCard(onClick = onOpenGoalsDialog) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = if (studyGoals.reminderEnabled) FluentColors.OneDriveBlue else FluentColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("Mục tiêu Ngày / Tuần / Tháng", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                TagPill(
                    text = reminderLabel,
                    textColor = if (studyGoals.reminderEnabled) FluentColors.SuccessGreen else FluentColors.TextSecondary,
                    bgColor = if (studyGoals.reminderEnabled) FluentColors.SuccessTint else FluentColors.SubtleSurface
                )
            }

            GoalProgressRow(
                label = "Hôm nay",
                valueText = "${dailySummary.todayXp} / ${studyGoals.dailyTargetXp} XP",
                progress = dailySummary.todayXp.toFloat() / studyGoals.dailyTargetXp.coerceAtLeast(1)
            )
            GoalProgressRow(
                label = "Tuần này",
                valueText = "$weekXp / ${studyGoals.weeklyTargetXp} XP · $weekDays/${studyGoals.weeklyTargetDays} ngày",
                progress = weekXp.toFloat() / studyGoals.weeklyTargetXp.coerceAtLeast(1)
            )
            GoalProgressRow(
                label = "Tháng này",
                valueText = "$monthXp / ${studyGoals.monthlyTargetXp} XP · $monthDays/${studyGoals.monthlyTargetDays} ngày",
                progress = monthXp.toFloat() / studyGoals.monthlyTargetXp.coerceAtLeast(1)
            )

            // 7-Day Streak Calendar Strip (T2..CN)
            val monday = today.with(java.time.DayOfWeek.MONDAY)
            val activeDates = remember(recentActivities, dailySummary.todayXp) {
                val set = recentActivities.filter { it.xpEarned > 0 || it.minutesLearned > 0 }.map { it.activityDate }.toMutableSet()
                if (dailySummary.todayXp > 0) set.add(today.toString())
                set
            }
            val dayLabels = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                dayLabels.forEachIndexed { idx, lbl ->
                    val dStr = monday.plusDays(idx.toLong()).toString()
                    val isDone = dStr in activeDates
                    val isToday = dStr == today.toString()
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(lbl, style = MaterialTheme.typography.labelSmall, color = if (isToday) FluentColors.OneDriveBlueDark else FluentColors.TextSecondary)
                        Surface(
                            modifier = Modifier.size(26.dp),
                            shape = CircleShape,
                            color = if (isDone) FluentColors.SuccessGreen else FluentColors.SubtleSurface,
                            border = BorderStroke(
                                if (isToday) 1.5.dp else 1.dp,
                                if (isToday) FluentColors.OneDriveBlue else FluentColors.SubtleBorder
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isDone) "✓" else "·",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDone) androidx.compose.ui.graphics.Color.White else FluentColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalProgressRow(
    label: String,
    valueText: String,
    progress: Float
) {
    val clamped = progress.coerceIn(0f, 1f)
    val reached = progress >= 1f
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = if (reached) "$valueText · Đạt!" else valueText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal,
                color = if (reached) FluentColors.SuccessGreen else FluentColors.TextSecondary
            )
        }
        LinearProgressIndicator(
            progress = { clamped },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = if (reached) FluentColors.SuccessGreen else FluentColors.OneDriveBlue,
            trackColor = FluentColors.SubtleSurface
        )
    }
}
