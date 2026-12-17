package ru.gr09462.geolocationpermissions09_46x.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.gr09462.geolocationpermissions09_46x.data.db.TrackPoint
import ru.gr09462.geolocationpermissions09_46x.data.db.WalkWithPoints
import ru.gr09462.geolocationpermissions09_46x.data.location.LocationError
import ru.gr09462.geolocationpermissions09_46x.data.location.WalkDistanceCalculator
import ru.gr09462.geolocationpermissions09_46x.ui.viewmodel.PointCaptureUiState
import ru.gr09462.geolocationpermissions09_46x.ui.viewmodel.WalkDetailUiState
import ru.gr09462.geolocationpermissions09_46x.ui.viewmodel.WalkViewModel

private val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalkDetailScreen(
    viewModel: WalkViewModel,
    onFinish: () -> Unit,
) {
    val detailState by viewModel.walkDetailState.collectAsStateWithLifecycle()
    val captureState by viewModel.pointCaptureState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    var hasLocationPermission by remember { mutableStateOf(context.hasLocationPermission()) }
    var hasPrecisePermission by remember { mutableStateOf(context.hasPreciseLocationPermission()) }
    var permissionRequested by rememberSaveable { mutableStateOf(false) }
    var pendingPointRequest by rememberSaveable { mutableStateOf(false) }

    fun refreshPermissions() {
        hasLocationPermission = context.hasLocationPermission()
        hasPrecisePermission = context.hasPreciseLocationPermission()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        refreshPermissions()
        val shouldAddPoint = pendingPointRequest
        pendingPointRequest = false
        if (shouldAddPoint && context.hasLocationPermission()) {
            viewModel.addPoint()
        }
    }

    LifecycleResumeEffect(Unit) {
        refreshPermissions()
        onPauseOrDispose { }
    }

    BackHandler(onBack = onFinish)

    val showRationale = activity != null && LOCATION_PERMISSIONS.any { permission ->
        ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
    }
    val permanentlyDenied = permissionRequested && !hasLocationPermission && !showRationale

    fun requestPoint() {
        when {
            hasLocationPermission -> viewModel.addPoint()
            permanentlyDenied -> context.openAppSettings()
            else -> {
                permissionRequested = true
                pendingPointRequest = true
                permissionLauncher.launch(LOCATION_PERMISSIONS)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val content = detailState as? WalkDetailUiState.Content
                    Text(content?.walkWithPoints?.walk?.title ?: "Прогулка")
                },
            )
        },
    ) { innerPadding ->
        when (val currentState = detailState) {
            WalkDetailUiState.Loading -> LoadingContent("Загружаем прогулку…")
            WalkDetailUiState.NotFound -> MessageContent(
                text = "Прогулка не найдена.",
                buttonText = "К списку прогулок",
                onClick = onFinish,
                modifier = Modifier.padding(innerPadding),
            )

            is WalkDetailUiState.Content -> WalkDetailContent(
                walkWithPoints = currentState.walkWithPoints,
                captureState = captureState,
                hasLocationPermission = hasLocationPermission,
                hasPrecisePermission = hasPrecisePermission,
                showRationale = showRationale,
                permanentlyDenied = permanentlyDenied,
                onMarkPoint = ::requestPoint,
                onOpenAppSettings = context::openAppSettings,
                onOpenLocationSettings = {
                    context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                },
                onFinish = onFinish,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

@Composable
private fun WalkDetailContent(
    walkWithPoints: WalkWithPoints,
    captureState: PointCaptureUiState,
    hasLocationPermission: Boolean,
    hasPrecisePermission: Boolean,
    showRationale: Boolean,
    permanentlyDenied: Boolean,
    onMarkPoint: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val points = WalkDistanceCalculator.orderedPoints(walkWithPoints.points)
    val isLocating = captureState == PointCaptureUiState.Locating

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Text(
            text = "Начата: ${formatWalkDate(walkWithPoints.walk.startedAt)}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(12.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "Итоговая длина",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatDistance(WalkDistanceCalculator.totalDistanceMeters(points)),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Точек",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = points.size.toString(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        if (hasLocationPermission && !hasPrecisePermission) {
            Text(
                text = "Разрешена приблизительная геолокация: координаты могут быть менее точными.",
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (!hasLocationPermission) {
            PermissionCard(
                showRationale = showRationale,
                permanentlyDenied = permanentlyDenied,
                onRequestPermission = onMarkPoint,
                onOpenSettings = onOpenAppSettings,
            )
        }

        if (captureState is PointCaptureUiState.Error) {
            LocationErrorContent(
                error = captureState.error,
                onOpenLocationSettings = onOpenLocationSettings,
            )
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onMarkPoint,
            enabled = !isLocating,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (hasLocationPermission) "Отметить точку" else "Разрешить и отметить точку")
        }

        if (isLocating) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 3.dp,
                )
                Spacer(Modifier.width(12.dp))
                Text("Определяем координаты…")
            }
        } else {
            Spacer(Modifier.height(12.dp))
        }

        Text(
            text = "Точки маршрута",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(4.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (points.isEmpty()) {
                item {
                    Text(
                        text = "Точек пока нет. Нажмите «Отметить точку», когда будете готовы сохранить текущее местоположение.",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                itemsIndexed(items = points, key = { _, point -> point.id }) { index, point ->
                    PointCard(
                        point = point,
                        previousPoint = points.getOrNull(index - 1),
                        number = index + 1,
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onFinish,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
        ) {
            Text("Завершить")
        }
    }
}

@Composable
private fun PointCard(
    point: TrackPoint,
    previousPoint: TrackPoint?,
    number: Int,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Точка $number",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = formatPointTime(point.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text("Широта: ${formatCoordinate(point.lat)}")
            Text("Долгота: ${formatCoordinate(point.lon)}")
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (previousPoint == null) {
                    "Начальная точка маршрута"
                } else {
                    "От предыдущей: ${formatDistance(WalkDistanceCalculator.distanceMeters(previousPoint, point))}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PermissionCard(
    showRationale: Boolean,
    permanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Нет разрешения на геолокацию",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = when {
                    permanentlyDenied ->
                        "Разрешение отклонено. Откройте настройки приложения и разрешите доступ к местоположению."
                    showRationale ->
                        "Разрешение нужно только для сохранения точек прогулки. Координаты никуда не отправляются."
                    else ->
                        "Для добавления точек нужен доступ к точному или приблизительному местоположению."
                },
            )
            TextButton(
                onClick = if (permanentlyDenied) onOpenSettings else onRequestPermission,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(if (permanentlyDenied) "Открыть настройки" else "Разрешить геолокацию")
            }
        }
    }
}

@Composable
private fun LocationErrorContent(
    error: LocationError,
    onOpenLocationSettings: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = when (error) {
                    LocationError.PERMISSION_DENIED ->
                        "Нет разрешения на геолокацию. Точка не добавлена."
                    LocationError.PROVIDERS_DISABLED ->
                        "Геолокация выключена или нет доступного провайдера. Включите её и повторите попытку. Точка не добавлена."
                    LocationError.TIMEOUT ->
                        "Не удалось определить координаты за 10 секунд. Проверьте сигнал и попробуйте ещё раз. Точка не добавлена."
                    LocationError.UNAVAILABLE ->
                        "Провайдер не вернул координаты. Попробуйте ещё раз. Точка не добавлена."
                },
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            if (error == LocationError.PROVIDERS_DISABLED) {
                TextButton(
                    onClick = onOpenLocationSettings,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text("Открыть настройки геолокации")
                }
            }
        }
    }
}

@Composable
private fun MessageContent(
    text: String,
    buttonText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = text, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onClick) { Text(buttonText) }
    }
}

private fun Context.hasLocationPermission(): Boolean =
    LOCATION_PERMISSIONS.any { permission ->
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    }

private fun Context.hasPreciseLocationPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun Context.openAppSettings() {
    startActivity(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null),
        ),
    )
}
