package com.englishlearning.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.englishlearning.app.ui.FluentCard
import com.englishlearning.app.ui.FluentIconBadge
import com.englishlearning.app.ui.TagPill
import com.englishlearning.app.ui.ToeicViewModel
import com.englishlearning.app.ui.theme.FluentColors
import com.englishlearning.core.model.MockTestMode
import com.englishlearning.core.model.MockTestSessionRecord
import com.englishlearning.core.model.ToeicQuestion

@Composable
fun MockTestScreen(
    activeSession: Pair<MockTestSessionRecord, List<ToeicQuestion>>?,
    completedSessions: List<MockTestSessionRecord>,
    viewModel: ToeicViewModel
) {
    LazyColumn(
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (activeSession != null) {
            val (session, qs) = activeSession
            item {
                FluentCard(
                    containerColor = FluentColors.WarningTint,
                    borderColor = FluentColors.WarningAmber.copy(alpha = 0.35f)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Bài thi đang làm dở: ${session.mode.titleVi}", fontWeight = FontWeight.Bold, color = FluentColors.WarningAmber)
                        Text(
                            "Đã trả lời ${session.answers.size}/${qs.size} câu · Còn lại ${session.timeRemainingSec / 60} phút",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.resumeActiveMock() },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                            ) {
                                Text("Tiếp tục thi")
                            }
                            OutlinedButton(
                                onClick = { viewModel.discardActiveMock() },
                                border = BorderStroke(1.dp, FluentColors.WarningAmber)
                            ) {
                                Text("Hủy bài", color = FluentColors.WarningAmber)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Chọn chế độ thi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }

        val modes = listOf(
            Triple(
                MockTestMode.FULL_MOCK_200,
                "Chuẩn cấu trúc 7 Part (P1:6, P2:25, P3:39, P4:30, P5:30, P6:16, P7:54) · 120 phút.",
                "Đề xuất tuần 1–2 lần ở giai đoạn Mastery"
            ),
            Triple(
                MockTestMode.DIAGNOSTIC_28,
                "Đánh giá đầu vào 7 Part (4 câu/Part từ mức 400–800) để calibrate lộ trình cá nhân.",
                "Khuyên dùng khi mới bắt đầu"
            ),
            Triple(
                MockTestMode.MINI_READING_50,
                "Mô phỏng Reading Part 5–6–7 rút gọn (50 câu · 38 phút) rèn áp lực thời gian.",
                "Luyện tốc độ Reading"
            )
        )

        items(modes) { (mode, desc, tag) ->
            FluentCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            FluentIconBadge(
                                icon = if (mode == MockTestMode.DIAGNOSTIC_28) Icons.Outlined.Assessment else Icons.Outlined.Quiz
                            )
                            Column {
                                Text(mode.titleVi, fontWeight = FontWeight.Bold, color = FluentColors.TextPrimary)
                                TagPill(tag)
                            }
                        }
                    }
                    Text(desc, style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary)
                    Button(
                        onClick = { viewModel.startMockTest(mode) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Bắt đầu ${mode.titleVi}")
                    }
                }
            }
        }

        if (completedSessions.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.History, contentDescription = null, tint = FluentColors.OneDriveBlue)
                    Text("Lịch sử & So sánh kết quả", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }
            items(completedSessions, key = { it.id }) { rec ->
                FluentCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(rec.mode.titleVi, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Listening ${rec.estimatedListening} · Reading ${rec.estimatedReading} · Đã làm ${rec.answers.size}/${rec.questionIds.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = FluentColors.TextSecondary
                            )
                        }
                        TagPill(
                            text = "${rec.estimatedTotal}/990",
                            textColor = if (rec.estimatedTotal >= 900) FluentColors.SuccessGreen else FluentColors.OneDriveBlueDark,
                            bgColor = if (rec.estimatedTotal >= 900) FluentColors.SuccessTint else FluentColors.OneDriveBlueTint
                        )
                    }
                }
            }
        }
    }
}
