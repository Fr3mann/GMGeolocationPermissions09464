package ru.gr09462.geolocationpermissions09_46x.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class LocationDatabase(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION,
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_NAME (
                $COLUMN_ID INTEGER PRIMARY KEY,
                $COLUMN_LATITUDE REAL NOT NULL,
                $COLUMN_LONGITUDE REAL NOT NULL,
                UNIQUE ($COLUMN_LATITUDE, $COLUMN_LONGITUDE)
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun insertIfAbsent(latitude: Double, longitude: Double): Boolean {
        val values = ContentValues().apply {
            put(COLUMN_LATITUDE, latitude)
            put(COLUMN_LONGITUDE, longitude)
        }
        return writableDatabase.insertWithOnConflict(
            TABLE_NAME,
            null,
            values,
            SQLiteDatabase.CONFLICT_IGNORE,
        ) != -1L
    }

    fun getAll(): List<LocationPoint> {
        val points = mutableListOf<LocationPoint>()
        readableDatabase.query(
            TABLE_NAME,
            arrayOf(COLUMN_ID, COLUMN_LATITUDE, COLUMN_LONGITUDE),
            null,
            null,
            null,
            null,
            "$COLUMN_ID DESC",
        ).use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(COLUMN_ID)
            val latitudeIndex = cursor.getColumnIndexOrThrow(COLUMN_LATITUDE)
            val longitudeIndex = cursor.getColumnIndexOrThrow(COLUMN_LONGITUDE)
            while (cursor.moveToNext()) {
                points += LocationPoint(
                    id = cursor.getLong(idIndex),
                    latitude = cursor.getDouble(latitudeIndex),
                    longitude = cursor.getDouble(longitudeIndex),
                )
            }
        }
        return points
    }

    private companion object {
        const val DATABASE_NAME = "locations.db"
        const val DATABASE_VERSION = 1
        const val TABLE_NAME = "location_points"
        const val COLUMN_ID = "id"
        const val COLUMN_LATITUDE = "latitude"
        const val COLUMN_LONGITUDE = "longitude"
    }
}
