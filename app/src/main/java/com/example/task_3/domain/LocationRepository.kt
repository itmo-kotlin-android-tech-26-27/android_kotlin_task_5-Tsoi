package com.example.task_3.domain

interface LocationRepository {
    suspend fun findLocation(query: String): SectionLocation?
}
