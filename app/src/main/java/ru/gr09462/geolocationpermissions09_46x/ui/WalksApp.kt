package ru.gr09462.geolocationpermissions09_46x.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.gr09462.geolocationpermissions09_46x.ui.viewmodel.WalkViewModel

@Composable
fun WalksApp(viewModel: WalkViewModel = viewModel()) {
    val selectedWalkId by viewModel.selectedWalkId.collectAsStateWithLifecycle()

    if (selectedWalkId == null) {
        WalkListScreen(
            viewModel = viewModel,
            onWalkClick = viewModel::openWalk,
        )
    } else {
        WalkDetailScreen(
            viewModel = viewModel,
            onFinish = viewModel::finishWalk,
        )
    }
}
