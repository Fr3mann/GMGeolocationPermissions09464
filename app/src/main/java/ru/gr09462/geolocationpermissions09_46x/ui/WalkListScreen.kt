package ru.gr09462.geolocationpermissions09_46x.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.gr09462.geolocationpermissions09_46x.data.db.WalkWithPoints
import ru.gr09462.geolocationpermissions09_46x.data.location.WalkDistanceCalculator
import ru.gr09462.geolocationpermissions09_46x.ui.viewmodel.WalkListUiState
import ru.gr09462.geolocationpermissions09_46x.ui.viewmodel.WalkViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalkListScreen(
    viewModel: WalkViewModel,
    onWalkClick: (Long) -> Unit,
) {
    val state by viewModel.walkListState.collectAsStateWithLifecycle()
    var showStartDialog by rememberSaveable { mutableStateOf(false) }
    var walkToDelete by remember { mutableStateOf<WalkWithPoints?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Мои прогулки") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showStartDialog = true }) {
                Text("Начать прогулку")
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (val currentState = state) {
                WalkListUiState.Loading -> LoadingContent("Загружаем прогулки…")
                WalkListUiState.Empty -> EmptyWalksContent()
                is WalkListUiState.Content -> WalksList(
                    walks = currentState.walks,
                    onWalkClick = onWalkClick,
                    onDeleteClick = { walkToDelete = it },
                )
            }
        }
    }

    if (showStartDialog) {
        StartWalkDialog(
            onDismiss = { showStartDialog = false },
            onStart = { title ->
                viewModel.startWalk(title)
                showStartDialog = false
            },
        )
    }

    walkToDelete?.let { walkWithPoints ->
        AlertDialog(
            onDismissRequest = { walkToDelete = null },
            title = { Text("Удалить прогулку?") },
            text = {
                Text("«${walkWithPoints.walk.title}» и все её точки будут удалены без возможности восстановления.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteWalk(walkWithPoints.walk)
                        walkToDelete = null
                    },
                ) {
                    Text("Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = { walkToDelete = null }) {
                    Text("Отмена")
                }
            },
        )
    }
}

@Composable
private fun WalksList(
    walks: List<WalkWithPoints>,
    onWalkClick: (Long) -> Unit,
    onDeleteClick: (WalkWithPoints) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items = walks, key = { it.walk.id }) { walkWithPoints ->
            WalkCard(
                walkWithPoints = walkWithPoints,
                onClick = { onWalkClick(walkWithPoints.walk.id) },
                onDelete = { onDeleteClick(walkWithPoints) },
            )
        }
    }
}

@Composable
private fun WalkCard(
    walkWithPoints: WalkWithPoints,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val walk = walkWithPoints.walk
    val points = walkWithPoints.points
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = walk.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = formatWalkDate(walk.startedAt),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Точек: ${points.size}")
                    Text(
                        text = formatDistance(WalkDistanceCalculator.totalDistanceMeters(points)),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                TextButton(onClick = onDelete) {
                    Text("Удалить")
                }
            }
        }
    }
}

@Composable
private fun StartWalkDialog(
    onDismiss: () -> Unit,
    onStart: (String) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новая прогулка") },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Название") },
                placeholder = { Text("Например, Вечерний парк") },
                singleLine = true,
            )
        },
        confirmButton = {
            Button(
                onClick = { onStart(title) },
                enabled = title.isNotBlank(),
            ) {
                Text("Начать")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        },
    )
}

@Composable
private fun EmptyWalksContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Пока нет прогулок",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Начните прогулку и отмечайте точки маршрута, чтобы увидеть пройденный путь.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun LoadingContent(text: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text(text = text, textAlign = TextAlign.Center)
    }
}
