package ru.gr09462.geolocationpermissions09_46x.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "walks")
data class Walk(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val startedAt: Long,
)
