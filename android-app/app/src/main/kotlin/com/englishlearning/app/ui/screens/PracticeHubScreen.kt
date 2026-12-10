package com.englishlearning.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.englishlearning.app.ui.ToeicUiState
import com.englishlearning.app.ui.ToeicViewModel
import com.englishlearning.core.model.MistakeRecord

@Composable
fun PracticeHubScreen(
    uiState: ToeicUiState,
    mistakes: List<MistakeRecord>,
    viewModel: ToeicViewModel
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = uiState.practiceHubTab == 0,
                onClick = { viewModel.selectPracticeHubTab(0) },
                label = { Text("Nghe (P1–4)") }
            )
            FilterChip(
                selected = uiState.practiceHubTab == 1,
                onClick = { viewModel.selectPracticeHubTab(1) },
                label = { Text("Đọc (P5–7)") }
            )
            FilterChip(
                selected = uiState.practiceHubTab == 2,
                onClick = { viewModel.selectPracticeHubTab(2) },
                label = { Text("Sổ lỗi (${mistakes.count { !it.resolved }})") }
            )
        }

        when (uiState.practiceHubTab) {
            0 -> ListeningScreen(uiState = uiState, viewModel = viewModel)
            1 -> ReadingScreen(uiState = uiState, viewModel = viewModel)
            else -> MistakeNotebookScreen(mistakes = mistakes, viewModel = viewModel)
        }
    }
}
