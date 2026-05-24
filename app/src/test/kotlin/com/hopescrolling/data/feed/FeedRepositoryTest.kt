package com.hopescrolling.data.feed

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FeedRepositoryTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun createRepository(): FeedRepository {
        val dataStore = PreferenceDataStoreFactory.create {
            temporaryFolder.newFile("test.preferences_pb")
        }
        return DataStoreFeedRepository(dataStore)
    }

    @Test
    fun `fresh repository emits empty list`() = runTest {
        val repo = createRepository()
        val result = repo.getAll().first()
        assertEquals(emptyList<Feed>(), result)
    }

    @Test
    fun `add a feed and getAll emits list containing that feed`() = runTest {
        val repo = createRepository()
        val feed = Feed(id = "1", name = "Test Feed", url = "https://example.com/feed")
        repo.add(feed)
        val result = repo.getAll().first()
        assertEquals(listOf(feed), result)
    }

    @Test
    fun `remove an added feed and getAll no longer contains it`() = runTest {
        val repo = createRepository()
        val feed = Feed(id = "1", name = "Test Feed", url = "https://example.com/feed")
        repo.add(feed)
        repo.remove(feed.id)
        val result = repo.getAll().first()
        assertEquals(emptyList<Feed>(), result)
    }

    @Test
    fun `add two feeds remove one only the other remains`() = runTest {
        val repo = createRepository()
        val feed1 = Feed(id = "1", name = "Feed One", url = "https://example.com/feed1")
        val feed2 = Feed(id = "2", name = "Feed Two", url = "https://example.com/feed2")
        repo.add(feed1)
        repo.add(feed2)
        repo.remove(feed1.id)
        val result = repo.getAll().first()
        assertEquals(listOf(feed2), result)
    }

    @Test
    fun `update changes name and url of the correct feed without affecting others`() = runTest {
        val repo = createRepository()
        val feed1 = Feed(id = "1", name = "Old Name", url = "https://example.com/feed1")
        val feed2 = Feed(id = "2", name = "Other Feed", url = "https://example.com/feed2")
        repo.add(feed1)
        repo.add(feed2)
        repo.update(feed1.copy(name = "New Name", url = "https://example.com/updated"))
        val result = repo.getAll().first()
        val updated = result.first { it.id == "1" }
        val untouched = result.first { it.id == "2" }
        assertEquals("New Name", updated.name)
        assertEquals("https://example.com/updated", updated.url)
        assertEquals(feed2, untouched)
    }
}
