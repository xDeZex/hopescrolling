package com.hopescrolling.data.feed

import kotlinx.coroutines.flow.Flow

interface FeedRepository {
    fun getAll(): Flow<List<Feed>>
    suspend fun add(feed: Feed)
    suspend fun remove(id: String)
    suspend fun update(feed: Feed)
}
