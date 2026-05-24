package com.hopescrolling.data.feed

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DataStoreFeedRepository(
    private val dataStore: DataStore<Preferences>
) : FeedRepository {

    // Key strings kept as "source_*" for backwards compatibility with existing user data
    private val FEED_IDS = stringSetPreferencesKey("source_ids")

    private fun feedNameKey(id: String) = stringPreferencesKey("source_name_$id")
    private fun feedUrlKey(id: String) = stringPreferencesKey("source_url_$id")

    override fun getAll(): Flow<List<Feed>> {
        return dataStore.data.map { prefs ->
            val ids = prefs[FEED_IDS] ?: emptySet()
            ids.mapNotNull { id ->
                val name = prefs[feedNameKey(id)] ?: return@mapNotNull null
                val url = prefs[feedUrlKey(id)] ?: return@mapNotNull null
                Feed(id = id, name = name, url = url)
            }
        }
    }

    override suspend fun add(feed: Feed) {
        dataStore.edit { prefs ->
            val ids = prefs[FEED_IDS]?.toMutableSet() ?: mutableSetOf()
            ids.add(feed.id)
            prefs[FEED_IDS] = ids
            prefs[feedNameKey(feed.id)] = feed.name
            prefs[feedUrlKey(feed.id)] = feed.url
        }
    }

    override suspend fun remove(id: String) {
        dataStore.edit { prefs ->
            val ids = prefs[FEED_IDS]?.toMutableSet() ?: mutableSetOf()
            ids.remove(id)
            prefs[FEED_IDS] = ids
            prefs.remove(feedNameKey(id))
            prefs.remove(feedUrlKey(id))
        }
    }

    override suspend fun update(feed: Feed) {
        dataStore.edit { prefs ->
            prefs[feedNameKey(feed.id)] = feed.name
            prefs[feedUrlKey(feed.id)] = feed.url
        }
    }
}
