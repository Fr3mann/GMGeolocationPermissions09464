package ru.gr09462.geolocationpermissions09_46x.data.location

import android.location.Location
import ru.gr09462.geolocationpermissions09_46x.data.db.TrackPoint

object WalkDistanceCalculator {
    fun orderedPoints(points: List<TrackPoint>): List<TrackPoint> =
        points.sortedWith(compareBy<TrackPoint> { it.createdAt }.thenBy { it.id })

    fun distanceMeters(from: TrackPoint, to: TrackPoint): Double {
        val result = FloatArray(1)
        Location.distanceBetween(from.lat, from.lon, to.lat, to.lon, result)
        return result[0].toDouble()
    }

    fun totalDistanceMeters(points: List<TrackPoint>): Double =
        orderedPoints(points).zipWithNext().sumOf { (from, to) -> distanceMeters(from, to) }
}
