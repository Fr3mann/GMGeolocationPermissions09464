package ru.gr09462.geolocationpermissions09_46x.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.gr09462.geolocationpermissions09_46x.R
import ru.gr09462.geolocationpermissions09_46x.data.LocationPoint
import ru.gr09462.geolocationpermissions09_46x.viewmodels.LocationUiState
import ru.gr09462.geolocationpermissions09_46x.viewmodels.LocationViewModel

private val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_COARSE_LOCATION,
    Manifest.permission.ACCESS_FINE_LOCATION,
)

@Composable
fun LocationScreen(viewModel: LocationViewModel = viewModel()){
    val state by viewModel.state.collectAsStateWithLifecycle()
    val savedLocations by viewModel.savedLocations.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context){ context.findActivity() }

    // Флаг «системный диалог уже показывали». Нужен, чтобы отличить
    // «первый раз» от «отказано навсегда» (оба дают shouldShow... == false).
    // rememberSaveable переживает поворот; в реальном проекте — DataStore.
    var permissionRequested by rememberSaveable { mutableStateOf(false) }

    // Launcher системного диалога. Создаётся безусловно на этапе композиции —
    // это требование Activity Result API (регистрация до STARTED).
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _: Map<String, Boolean> ->
        viewModel.refresh()
    }

    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose {
            viewModel.stop()
        }
    }

    when (val s = state){
        LocationUiState.NoPermission -> PermissionContent(
            // true = пользователь уже отказал один раз, но не «навсегда»:
            // система рекомендует объяснить подробнее и дать повторить.
            showRationale = LOCATION_PERMISSIONS.any {
                ActivityCompat.shouldShowRequestPermissionRationale(activity, it)
            },
            requestedBefore = permissionRequested,
            onRequestPermission = {
                permissionRequested = true                    // запоминаем факт запроса
                permissionLauncher.launch(LOCATION_PERMISSIONS) // оба разрешения одним диалогом
            },
            onOpenSettings = { context.openAppSettings() },     // путь при «навсегда отказано»
        )

        LocationUiState.LocationDisabled -> MessageContent(
            text = stringResource(R.string.geo_off),
            buttonText = stringResource(R.string.btn_open_geo_settings),
            onClick = { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) },
        )

        LocationUiState.Waiting -> WaitingContent()

        is LocationUiState.Coordinates -> CoordinatesContent(
            state = s,
            onShowSavedLocations = viewModel::showSavedLocations,
        )
    }

    savedLocations?.let { locations ->
        SavedLocationsDialog(
            locations = locations,
            onDismiss = viewModel::dismissSavedLocations,
        )
    }

}

@Composable
private fun PermissionContent(
    showRationale: Boolean,
    requestedBefore: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    // Уже спрашивали, а система больше не советует спрашивать → отказ окончательный.
    val permanentlyDenied = requestedBefore && !showRationale

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // СВОЁ объяснение ценности — всегда до системного диалога.
        Text(
            text = stringResource(R.string.current_coordinates_screen),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        when {
            permanentlyDenied -> {
                Text(
                    text = stringResource(R.string.ask_manually_geo_enabling),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = onOpenSettings) { Text(stringResource(R.string.btn_open_settings)) }
            }
            else -> {
                if (showRationale) {
                    // Rationale — дополнительное пояснение ПОСЛЕ первого отказа.
                    Text(
                        text = stringResource(R.string.expecting_user_permission),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                }
                Button(onClick = onRequestPermission) {
                    Text(if (showRationale)
                        stringResource(R.string.btn_try_again)
                    else
                        stringResource(R.string.btn_allow_geolocating)
                    )
                }
            }
        }
    }
}

@Composable
private fun WaitingContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.waiting),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun MessageContent(text: String, buttonText: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = text, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onClick) { Text(buttonText) }
    }
}

@Composable
private fun CoordinatesContent(
    state: LocationUiState.Coordinates,
    onShowSavedLocations: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.lat), style = MaterialTheme.typography.labelLarge)
        Text("%.6f".format(state.latitude), style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.lon), style = MaterialTheme.typography.labelLarge)
        Text("%.6f".format(state.longitude), style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.accuracy, state.accuracyMeters.toInt(), state.provider))
        if (!state.precise) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.coarse_warning),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = onShowSavedLocations) {
            Text(stringResource(R.string.btn_show_saved_locations))
        }
    }
}

@Composable
private fun SavedLocationsDialog(
    locations: List<LocationPoint>,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.saved_locations_title)) },
        text = {
            if (locations.isEmpty()) {
                Text(stringResource(R.string.saved_locations_empty))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    items(items = locations, key = LocationPoint::id) { point ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                        ) {
                            Text("${stringResource(R.string.lat)}: %.6f".format(point.latitude))
                            Text("${stringResource(R.string.lon)}: %.6f".format(point.longitude))
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_close))
            }
        },
    )
}

/** LocalContext в Compose может быть обёрткой — разматываем до Activity. */
private tailrec fun Context.findActivity(): Activity = when(this){
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> error("Activity not found")
}

/** Deep-link в настройки нашего приложения — единственный путь при окончательном отказе. */
private fun Context.openAppSettings(){
    startActivity(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null)
        )
    )
}