package ru.gr09462.geolocationpermissions09_46x.data.db

import androidx.room.Embedded
import androidx.room.Relation

data class WalkWithPoints(
    @Embedded val walk: Walk,
    @Relation(parentColumn = "id", entityColumn = "walkId")
    val points: List<TrackPoint>,
)
