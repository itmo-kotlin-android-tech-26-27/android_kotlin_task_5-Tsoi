package com.example.task_3.ui.location

import com.example.task_3.data.network.LocationConfig
import com.example.task_3.domain.SectionLocation
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.floor
import kotlin.math.tan

data class MapTile(val url: String, val markerX: Double, val markerY: Double)

/** One visible Web Mercator tile; marker coordinates are fractions of that exact tile. */
fun mapTileFor(location: SectionLocation, zoom: Int = DEFAULT_MAP_ZOOM): MapTile {
    require(zoom in MIN_MAP_ZOOM..MAX_MAP_ZOOM)
    val count = 1 shl zoom
    val latitude = location.latitude.coerceIn(-MAX_MERCATOR_LATITUDE, MAX_MERCATOR_LATITUDE)
    val radians = Math.toRadians(latitude)
    val x =
        ((location.longitude + LONGITUDE_HALF_RANGE) / LONGITUDE_RANGE * count).coerceIn(
            0.0,
            count.toDouble(),
        )
    val y = ((1.0 - asinh(tan(radians)) / PI) / 2.0 * count).coerceIn(0.0, count.toDouble())
    val tileX = floor(x).toInt().coerceIn(0, count - 1)
    val tileY = floor(y).toInt().coerceIn(0, count - 1)
    return MapTile(
        url = "${LocationConfig.TILE_BASE_URL}/$zoom/$tileX/$tileY.png",
        markerX = (x - tileX).coerceIn(0.0, 1.0),
        markerY = (y - tileY).coerceIn(0.0, 1.0),
    )
}

private const val DEFAULT_MAP_ZOOM = 16
private const val MIN_MAP_ZOOM = 0
private const val MAX_MAP_ZOOM = 19
private const val MAX_MERCATOR_LATITUDE = 85.05112878
private const val LONGITUDE_HALF_RANGE = 180.0
private const val LONGITUDE_RANGE = 360.0
