package ru.gr09462.geolocationpermissions09_46x.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.gr09462.geolocationpermissions09_46x.data.db.AppDatabase
import ru.gr09462.geolocationpermissions09_46x.data.db.TrackPoint
import ru.gr09462.geolocationpermissions09_46x.data.db.Walk
import ru.gr09462.geolocationpermissions09_46x.data.location.DeviceLocationResult
import ru.gr09462.geolocationpermissions09_46x.data.location.LocationTracker

@OptIn(ExperimentalCoroutinesApi::class)
class WalkViewModel(application: Application) : AndroidViewModel(application) {
    private val walkDao = AppDatabase.getInstance(application).walkDao()
    private val locationTracker = LocationTracker(application)

    private val _selectedWalkId = MutableStateFlow<Long?>(null)
    val selectedWalkId: StateFlow<Long?> = _selectedWalkId.asStateFlow()

    private val _pointCaptureState = MutableStateFlow<PointCaptureUiState>(PointCaptureUiState.Idle)
    val pointCaptureState: StateFlow<PointCaptureUiState> = _pointCaptureState.asStateFlow()

    private var pointCaptureJob: Job? = null

    val walkListState: StateFlow<WalkListUiState> = walkDao.observeWalksWithPoints()
        .map { walks ->
            if (walks.isEmpty()) WalkListUiState.Empty else WalkListUiState.Content(walks)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WalkListUiState.Loading,
        )

    val walkDetailState: StateFlow<WalkDetailUiState> = _selectedWalkId
        .flatMapLatest { walkId ->
            if (walkId == null) {
                flowOf(WalkDetailUiState.Loading)
            } else {
                walkDao.observeWalkWithPoints(walkId)
                    .map { walkWithPoints ->
                        if (walkWithPoints == null) {
                            WalkDetailUiState.NotFound
                        } else {
                            WalkDetailUiState.Content(walkWithPoints)
                        }
                    }
                    .onStart { emit(WalkDetailUiState.Loading) }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WalkDetailUiState.Loading,
        )

    fun startWalk(title: String) {
        val normalizedTitle = title.trim()
        if (normalizedTitle.isEmpty()) return

        viewModelScope.launch {
            val walkId = walkDao.insertWalk(
                Walk(
                    title = normalizedTitle,
                    startedAt = System.currentTimeMillis(),
                ),
            )
            _pointCaptureState.value = PointCaptureUiState.Idle
            _selectedWalkId.value = walkId
        }
    }

    fun openWalk(walkId: Long) {
        pointCaptureJob?.cancel()
        _pointCaptureState.value = PointCaptureUiState.Idle
        _selectedWalkId.value = walkId
    }

    fun finishWalk() {
        pointCaptureJob?.cancel()
        pointCaptureJob = null
        _pointCaptureState.value = PointCaptureUiState.Idle
        _selectedWalkId.value = null
    }

    fun deleteWalk(walk: Walk) {
        viewModelScope.launch {
            walkDao.deleteWalk(walk)
        }
    }

    fun addPoint() {
        val walkId = _selectedWalkId.value ?: return
        if (pointCaptureJob?.isActive == true) return

        pointCaptureJob = viewModelScope.launch {
            _pointCaptureState.value = PointCaptureUiState.Locating
            when (val result = locationTracker.getCurrentLocation()) {
                is DeviceLocationResult.Success -> {
                    walkDao.insertPoint(
                        TrackPoint(
                            walkId = walkId,
                            lat = result.lat,
                            lon = result.lon,
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                    _pointCaptureState.value = PointCaptureUiState.Idle
                }

                is DeviceLocationResult.Failure -> {
                    _pointCaptureState.value = PointCaptureUiState.Error(result.error)
                }
            }
        }
    }
}
