package com.hopescrolling.util

import com.hopescrolling.data.feed.Feed
import com.hopescrolling.data.feed.FeedRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeFeedRepository : FeedRepository {
    val feeds = MutableStateFlow<List<Feed>>(emptyList())

    override fun getAll(): Flow<List<Feed>> = feeds

    override suspend fun add(feed: Feed) {
        feeds.value = feeds.value + feed
    }

    override suspend fun remove(id: String) {
        feeds.value = feeds.value.filter { it.id != id }
    }

    override suspend fun update(feed: Feed) {
        feeds.value = feeds.value.map { if (it.id == feed.id) feed else it }
    }
}
