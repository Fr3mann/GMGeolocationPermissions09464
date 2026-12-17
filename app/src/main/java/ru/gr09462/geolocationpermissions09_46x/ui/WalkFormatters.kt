package ru.gr09462.geolocationpermissions09_46x.ui

import java.text.DateFormat
import java.util.Date
import java.util.Locale

internal fun formatDistance(meters: Double): String =
    if (meters < 1_000.0) {
        String.format(Locale.getDefault(), "%.0f м", meters)
    } else {
        String.format(Locale.getDefault(), "%.2f км", meters / 1_000.0)
    }

internal fun formatWalkDate(timestamp: Long): String =
    DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(timestamp))

internal fun formatPointTime(timestamp: Long): String =
    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(timestamp))

internal fun formatCoordinate(value: Double): String =
    String.format(Locale.getDefault(), "%.5f", value)
