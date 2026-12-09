package com.example.task_3.data.api

import java.util.Locale
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** A small, deterministic subset of the Yandex Geocoder contract. Never calls Yandex. */
internal object MockYandexGeocoder {
    const val KEY = "mock"
    const val SERVICE_HEADER = "yandex-geocoder-contract"

    fun response(query: String): JsonElement {
        val known = query.trim().lowercase(Locale.ROOT) in KNOWN_QUERIES
        return buildJsonObject {
            putJsonObject("response") {
                putJsonObject("GeoObjectCollection") {
                    putJsonObject("metaDataProperty") {
                        putJsonObject("GeocoderResponseMetaData") {
                            put("request", query)
                            put("found", if (known) "1" else "0")
                            put("results", "10")
                        }
                    }
                    put(
                        "featureMember",
                        if (known) JsonArray(listOf(city())) else JsonArray(emptyList()),
                    )
                }
            }
        }
    }

    private fun city(): JsonElement = buildJsonObject {
        putJsonObject("GeoObject") {
            put("name", CITY_NAME)
            put("description", COUNTRY_NAME)
            putJsonObject("metaDataProperty") {
                putJsonObject("GeocoderMetaData") {
                    put("kind", "locality")
                    put("precision", "other")
                    put("text", "$COUNTRY_NAME, $CITY_NAME")
                    putJsonObject("Address") {
                        put("country_code", "RU")
                        put("formatted", "$COUNTRY_NAME, $CITY_NAME")
                        putJsonArray("Components") {
                            add(
                                buildJsonObject {
                                    put("kind", "country")
                                    put("name", COUNTRY_NAME)
                                }
                            )
                            add(
                                buildJsonObject {
                                    put("kind", "locality")
                                    put("name", CITY_NAME)
                                }
                            )
                        }
                    }
                }
            }
            putJsonObject("Point") { put("pos", CITY_COORDINATES) }
        }
    }

    private const val CITY_NAME = "Санкт-Петербург"
    private const val COUNTRY_NAME = "Россия"
    private const val CITY_COORDINATES = "30.3141 59.9386"
    private val KNOWN_QUERIES = setOf("санкт-петербург", "санкт петербург", "saint petersburg")
}
