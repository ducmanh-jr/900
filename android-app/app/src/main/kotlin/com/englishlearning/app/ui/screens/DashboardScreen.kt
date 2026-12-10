package com.englishlearning.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.englishlearning.core.model.AdaptiveDashboard
import com.englishlearning.core.model.DailySummary
import com.englishlearning.core.model.StudyMission

@Composable
fun DashboardScreen(
    dashboard: AdaptiveDashboard,
    dailySummary: DailySummary,
    pendingSyncCount: Int,
    totalQuestionsCount: Int,
    currentVersionLabel: String,
    availableUpdate: AppUpdateInfo?,
    isCheckingUpdate: Boolean,
    onLaunchMission: (StudyMission) -> Unit,
    onStartDiagnostic: () -> Unit,
    onStartQuick10: () -> Unit,
    onOpenRoadmap: () -> Unit,
    onOpenLicenses: () -> Unit,
    onTriggerSync: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onCheckForUpdate: () -> Unit
) {
    val score = dashboard.estimatedScore

    LazyColumn(
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                                text = "Chạm để tải & cài đè giữ nguyên toàn bộ dữ liệu học tập.",
                                style = MaterialTheme.typography.bodySmall,
                                color = FluentColors.TextPrimary
                            )
                        }
                    }
                }
            }
        }
        // 1. TOEIC 900 Target Hero Card
        item {
            FluentCard(
                borderColor = FluentColors.OneDriveBlue.copy(alpha = 0.25f),
                containerColor = FluentColors.OneDriveBlueTint
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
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
                                    text = " / ${score.targetScore} (mục tiêu)",
                                    style = MaterialTheme.typography.bodyMedium,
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

                    LinearProgressIndicator(
                        progress = { (score.totalScore.toFloat() / score.targetScore).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = FluentColors.OneDriveBlue,
                        trackColor = FluentColors.SurfaceCard
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = FluentColors.SurfaceCard
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Listening", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                Text("${score.listeningScore} / 495", fontWeight = FontWeight.Bold, color = FluentColors.TextPrimary)
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = FluentColors.SurfaceCard
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Reading", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                Text("${score.readingScore} / 495", fontWeight = FontWeight.Bold, color = FluentColors.TextPrimary)
                            }
                        }
                    }

                    Text(
                        text = "${score.stage.labelVi}: ${dashboard.recommendationHeadline}",
                        style = MaterialTheme.typography.bodySmall,
                        color = FluentColors.TextPrimary
                    )
                    Text(
                        text = "* Điểm thực hành ước tính (TOEIC chính thức quy đổi theo phương pháp thống kê ETS).",
                        style = MaterialTheme.typography.labelSmall,
                        color = FluentColors.TextSecondary
                    )
                }
            }
        }

        // 2. Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onStartDiagnostic,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                ) {
                    Icon(Icons.Outlined.Assessment, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(if (dashboard.diagnosticCompleted) "Thi lại đầu vào" else "Diagnostic Test")
                }
                OutlinedButton(
                    onClick = onStartQuick10,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, FluentColors.OneDriveBlue)
                ) {
                    Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(18.dp), tint = FluentColors.OneDriveBlue)
                    Spacer(Modifier.size(6.dp))
                    Text("Nhanh 10 câu", color = FluentColors.OneDriveBlue)
                }
            }
        }

        // 3. Today's Stats Strip
        item {
            FluentCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text("${dailySummary.dueCount}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = FluentColors.OneDriveBlue)
                        Text("Từ đến hạn", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text("${dashboard.unresolvedMistakesCount}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = FluentColors.WarningAmber)
                        Text("Câu Sổ lỗi", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text("$totalQuestionsCount", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = FluentColors.SuccessGreen)
                        Text("Ngân hàng đề", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                    }
                }
            }
        }

        // 4. Adaptive Study Plan Missions
        item {
            Text(
                text = "Kế hoạch học cá nhân hóa hôm nay",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = FluentColors.TextPrimary
            )
        }

        items(dashboard.missions, key = { it.id }) { mission ->
            FluentCard(onClick = { onLaunchMission(mission) }) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FluentIconBadge(icon = Icons.Outlined.PlayArrow)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            TagPill(mission.priorityTag)
                            Text(
                                text = mission.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = FluentColors.TextPrimary
                            )
                        }
                        Text(
                            text = mission.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = FluentColors.TextSecondary
                        )
                    }
                }
            }
        }

        // 5. Part 1-7 Mastery Breakdown
        if (score.partPerformances.isNotEmpty()) {
            item {
                FluentCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.AutoGraph, contentDescription = null, tint = FluentColors.OneDriveBlue)
                            Text("Năng lực 7 Part & Tốc độ xử lý", fontWeight = FontWeight.SemiBold, color = FluentColors.TextPrimary)
                        }
                        HorizontalDivider(color = FluentColors.Divider)
                        score.partPerformances.forEach { stat ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stat.part.titleVi, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    if (stat.totalAttempts > 0) {
                                        Text(
                                            text = "${stat.correctCount}/${stat.totalAttempts} đúng · TB ${stat.avgTimeSec}s/câu (mục tiêu ${stat.part.targetSecondsPerQuestion}s)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (stat.isSlowTrap) FluentColors.WarningAmber else FluentColors.TextSecondary
                                        )
                                    } else {
                                        Text("Chưa có dữ liệu", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                    }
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
                    }
                }
            }
        }

        // 6. Roadmap, Sync & Open Data Licenses
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenRoadmap,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Lộ trình 4 giai đoạn", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenLicenses,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Nguồn & Bản quyền", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (pendingSyncCount > 0) {
            item {
                FluentCard(onClick = onTriggerSync) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.CloudSync, contentDescription = null, tint = FluentColors.OneDriveBlue)
                        Text(
                            "Có $pendingSyncCount sự kiện học tập trong Outbox Sync Queue · Chạm để đồng bộ",
                            style = MaterialTheme.typography.bodySmall,
                            color = FluentColors.OneDriveBlueDark
                        )
                    }
                }
            }
        }

        item {
            FluentCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Phiên bản $currentVersionLabel", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                        Text("Tự động kiểm tra cập nhật từ GitHub", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                    }
                    OutlinedButton(
                        onClick = if (availableUpdate != null) onOpenUpdateDialog else onCheckForUpdate,
                        enabled = !isCheckingUpdate,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            when {
                                isCheckingUpdate -> "Đang kiểm tra..."
                                availableUpdate != null -> "Cập nhật v${availableUpdate.versionName}"
                                else -> "Kiểm tra cập nhật"
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}
