package com.hopescrolling.ui.screens

import com.hopescrolling.data.feed.Feed
import com.hopescrolling.data.update.UpdateState
import com.hopescrolling.util.FakeAppUpdateRepository
import com.hopescrolling.util.FakeFeedRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `uiState feeds emits the list from the repository`() = runTest {
        val repo = FakeFeedRepository()
        val feed = Feed(id = "1", name = "Test Feed", url = "https://example.com/feed")
        repo.add(feed)
        val viewModel = SettingsViewModel(repo, FakeAppUpdateRepository())

        assertEquals(listOf(feed), viewModel.uiState.first().feeds)
    }

    @Test
    fun `addFeed adds a feed with the given url`() = runTest {
        val repo = FakeFeedRepository()
        val viewModel = SettingsViewModel(repo, FakeAppUpdateRepository())

        viewModel.addFeed("https://example.com/feed")

        val feeds = viewModel.uiState.first().feeds
        assertEquals(1, feeds.size)
        assertEquals("https://example.com/feed", feeds[0].url)
    }

    @Test
    fun `deleteFeed removes the feed with the given id`() = runTest {
        val repo = FakeFeedRepository()
        val feed = Feed(id = "1", name = "Feed", url = "https://example.com/feed")
        repo.add(feed)
        val viewModel = SettingsViewModel(repo, FakeAppUpdateRepository())

        viewModel.deleteFeed("1")

        assertEquals(emptyList<Feed>(), viewModel.uiState.first().feeds)
    }

    @Test
    fun `addFeed prepends https when url has no scheme`() = runTest {
        val repo = FakeFeedRepository()
        val viewModel = SettingsViewModel(repo, FakeAppUpdateRepository())

        viewModel.addFeed("example.com/feed")

        val feeds = viewModel.uiState.first().feeds
        assertEquals(1, feeds.size)
        assertEquals("https://example.com/feed", feeds[0].url)
        assertEquals("example.com", feeds[0].name)
    }

    @Test
    fun `addFeed uses hostname as default name for fully-qualified url`() = runTest {
        val repo = FakeFeedRepository()
        val viewModel = SettingsViewModel(repo, FakeAppUpdateRepository())

        viewModel.addFeed("https://feeds.example.com/rss")

        val feeds = viewModel.uiState.first().feeds
        assertEquals(1, feeds.size)
        assertEquals("https://feeds.example.com/rss", feeds[0].url)
        assertEquals("feeds.example.com", feeds[0].name)
    }

    @Test
    fun `renameFeed updates the name of the feed with the given id`() = runTest {
        val repo = FakeFeedRepository()
        val feed = Feed(id = "1", name = "Old Name", url = "https://example.com/feed")
        repo.add(feed)
        val viewModel = SettingsViewModel(repo, FakeAppUpdateRepository())

        viewModel.renameFeed("1", "New Name")

        val updated = viewModel.uiState.first().feeds.first { it.id == "1" }
        assertEquals("New Name", updated.name)
        assertEquals("https://example.com/feed", updated.url)
    }

    @Test
    fun `uiState updateState is Loading immediately before check completes`() {
        val testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        val viewModel = SettingsViewModel(FakeFeedRepository(), FakeAppUpdateRepository())

        assertEquals(UpdateState.Loading, viewModel.uiState.value.updateState)
    }

    @Test
    fun `uiState updateState transitions to UpToDate when repository returns UpToDate`() = runTest {
        val viewModel = SettingsViewModel(FakeFeedRepository(), FakeAppUpdateRepository(UpdateState.UpToDate))

        val state = viewModel.uiState.first { it.updateState != UpdateState.Loading }.updateState

        assertEquals(UpdateState.UpToDate, state)
    }

    @Test
    fun `uiState updateState transitions to UpdateAvailable when update exists`() = runTest {
        val expected = UpdateState.UpdateAvailable("v2", "https://example.com/app.apk")
        val viewModel = SettingsViewModel(FakeFeedRepository(), FakeAppUpdateRepository(expected))

        val state = viewModel.uiState.first { it.updateState != UpdateState.Loading }.updateState

        assertEquals(expected, state)
    }

    @Test
    fun `uiState updateState transitions to Error when repository returns Error`() = runTest {
        val viewModel = SettingsViewModel(FakeFeedRepository(), FakeAppUpdateRepository(UpdateState.Error))

        val state = viewModel.uiState.first { it.updateState != UpdateState.Loading }.updateState

        assertEquals(UpdateState.Error, state)
    }

    @Test
    fun `uiState isDownloading is false initially`() = runTest {
        val viewModel = SettingsViewModel(FakeFeedRepository(), FakeAppUpdateRepository())

        assertEquals(false, viewModel.uiState.value.isDownloading)
    }

    @Test
    fun `startDownload sets uiState isDownloading to true`() = runTest {
        val viewModel = SettingsViewModel(FakeFeedRepository(), FakeAppUpdateRepository())

        viewModel.startDownload()

        assertEquals(true, viewModel.uiState.value.isDownloading)
    }
}
