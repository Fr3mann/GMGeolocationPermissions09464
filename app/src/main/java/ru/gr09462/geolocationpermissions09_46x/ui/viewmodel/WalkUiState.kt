package ru.gr09462.geolocationpermissions09_46x.ui.viewmodel

import ru.gr09462.geolocationpermissions09_46x.data.db.WalkWithPoints
import ru.gr09462.geolocationpermissions09_46x.data.location.LocationError

sealed interface WalkListUiState {
    data object Loading : WalkListUiState
    data object Empty : WalkListUiState
    data class Content(val walks: List<WalkWithPoints>) : WalkListUiState
}

sealed interface WalkDetailUiState {
    data object Loading : WalkDetailUiState
    data object NotFound : WalkDetailUiState
    data class Content(val walkWithPoints: WalkWithPoints) : WalkDetailUiState
}

sealed interface PointCaptureUiState {
    data object Idle : PointCaptureUiState
    data object Locating : PointCaptureUiState
    data class Error(val error: LocationError) : PointCaptureUiState
}
