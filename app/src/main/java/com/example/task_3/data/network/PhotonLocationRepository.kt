package com.example.task_3.data.network

import com.example.task_3.domain.LocationRepository
import com.example.task_3.domain.SectionLocation
import javax.inject.Inject
import kotlinx.serialization.SerializationException

class PhotonLocationRepository @Inject constructor(private val api: LocationApi) :
    LocationRepository {
    override suspend fun findLocation(query: String): SectionLocation? {
        val feature = api.search(query).features.firstOrNull() ?: return null
        // GeoJSON coordinates are longitude, latitude, in this order.
        val longitude = feature.geometry.coordinates.getOrNull(0)
        val latitude = feature.geometry.coordinates.getOrNull(1)
        if (
            longitude == null ||
                latitude == null ||
                !longitude.isFinite() ||
                !latitude.isFinite() ||
                longitude !in -180.0..180.0 ||
                latitude !in -90.0..90.0
        ) {
            throw SerializationException("Invalid GeoJSON point")
        }
        val properties = feature.properties
        val streetAddress =
            listOfNotNull(properties.street, properties.housenumber)
                .filter { it.isNotBlank() }
                .joinToString(" ")
        val displayName =
            listOfNotNull(
                    properties.name,
                    streetAddress.takeIf { it.isNotBlank() },
                    properties.city ?: properties.state,
                    properties.country,
                )
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(", ")
                .ifBlank { query }
        return SectionLocation(displayName, latitude, longitude)
    }
}
