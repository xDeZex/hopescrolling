package com.hopescrolling.data.article

import kotlin.test.assertContains
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class RssFeedFetcherTest {
    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `successful 200 response returns body`() = runTest {
        server.enqueue(MockResponse().setBody("<rss/>").setResponseCode(200))
        val fetcher = httpRssFeedFetcher(UnconfinedTestDispatcher(testScheduler))
        val result = fetcher.fetch(server.url("/feed").toString())
        assertEquals("<rss/>", result)
    }

    @Test
    fun `404 response throws IOException with status code`() = runTest {
        server.enqueue(MockResponse().setResponseCode(404))
        val fetcher = httpRssFeedFetcher(UnconfinedTestDispatcher(testScheduler))
        val url = server.url("/feed").toString()
        val ex = assertFailsWith<IOException> { fetcher.fetch(url) }
        assertContains(ex.message.orEmpty(), "404", message = "Expected 404 in message: ${ex.message}")
    }

    @Test
    fun `500 response throws IOException with status code`() = runTest {
        server.enqueue(MockResponse().setResponseCode(500))
        val fetcher = httpRssFeedFetcher(UnconfinedTestDispatcher(testScheduler))
        val url = server.url("/feed").toString()
        val ex = assertFailsWith<IOException> { fetcher.fetch(url) }
        assertContains(ex.message.orEmpty(), "500", message = "Expected 500 in message: ${ex.message}")
    }

    @Test
    fun `malformed url throws IOException`() = runTest {
        val fetcher = httpRssFeedFetcher(UnconfinedTestDispatcher(testScheduler))
        val ex = assertFailsWith<IOException> { fetcher.fetch("not-a-url") }
        assertContains(ex.message.orEmpty(), "not-a-url", message = "Expected malformed URL in message: ${ex.message}")
    }

    @Test
    fun `200 response with empty body returns empty string`() = runTest {
        server.enqueue(MockResponse().setBody("").setResponseCode(200))
        val fetcher = httpRssFeedFetcher(UnconfinedTestDispatcher(testScheduler))
        val result = fetcher.fetch(server.url("/feed").toString())
        assertEquals("", result)
    }

    @Test
    fun `301 redirect is followed to new url`() = runTest {
        val finalUrl = server.url("/final").toString()
        server.enqueue(MockResponse().setResponseCode(301).addHeader("Location", finalUrl))
        server.enqueue(MockResponse().setBody("<rss/>").setResponseCode(200))
        val fetcher = httpRssFeedFetcher(UnconfinedTestDispatcher(testScheduler))
        val result = fetcher.fetch(server.url("/original").toString())
        assertEquals("<rss/>", result)
    }

    @Test
    fun `302 redirect is followed to new url`() = runTest {
        val finalUrl = server.url("/final").toString()
        server.enqueue(MockResponse().setResponseCode(302).addHeader("Location", finalUrl))
        server.enqueue(MockResponse().setBody("<rss/>").setResponseCode(200))
        val fetcher = httpRssFeedFetcher(UnconfinedTestDispatcher(testScheduler))
        val result = fetcher.fetch(server.url("/original").toString())
        assertEquals("<rss/>", result)
    }

    @Test
    fun `too many redirects throws IOException`() = runTest {
        val url = server.url("/feed").toString()
        repeat(5) { server.enqueue(MockResponse().setResponseCode(301).addHeader("Location", url)) }
        val fetcher = httpRssFeedFetcher(UnconfinedTestDispatcher(testScheduler))
        val ex = assertFailsWith<IOException> { fetcher.fetch(url) }
        assertContains(ex.message.orEmpty(), "Too many redirects", message = "Expected 'Too many redirects' in: ${ex.message}")
    }

    @Test
    fun `relative Location header is resolved against base url`() = runTest {
        server.enqueue(MockResponse().setResponseCode(301).addHeader("Location", "/final"))
        server.enqueue(MockResponse().setBody("<rss/>").setResponseCode(200))
        val fetcher = httpRssFeedFetcher(UnconfinedTestDispatcher(testScheduler))
        val result = fetcher.fetch(server.url("/original").toString())
        assertEquals("<rss/>", result)
    }

    @Test
    fun `201 response returns body`() = runTest {
        server.enqueue(MockResponse().setBody("<atom/>").setResponseCode(201))
        val fetcher = httpRssFeedFetcher(UnconfinedTestDispatcher(testScheduler))
        val result = fetcher.fetch(server.url("/feed").toString())
        assertEquals("<atom/>", result)
    }
}
