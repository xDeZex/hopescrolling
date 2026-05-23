package com.hopescrolling.ui.screens

import com.hopescrolling.data.article.ArticleContent
import com.hopescrolling.data.article.ArticleContentFetcher
import com.hopescrolling.data.article.ContentItem
import com.hopescrolling.data.article.TextRun
import com.hopescrolling.util.FakeArticleContentFetcher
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
class ArticleReaderViewModelTest {

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `uiState emits Error after failed fetch`() = runTest {
        val viewModel = ArticleReaderViewModel(
            FakeArticleContentFetcher(Result.failure(RuntimeException("network error"))),
            "https://example.com/article",
        )

        val state = viewModel.uiState.first { it is ArticleReaderUiState.Error } as ArticleReaderUiState.Error

        assertEquals("network error", state.message)
    }

    @Test
    fun `uiState emits Success with content after successful fetch`() = runTest {
        val content = ArticleContent(title = "My Title", items = listOf(ContentItem.Paragraph(listOf(TextRun("Para 1"))), ContentItem.Paragraph(listOf(TextRun("Para 2")))))
        val viewModel = ArticleReaderViewModel(
            FakeArticleContentFetcher(Result.success(content)),
            "https://example.com/article",
        )

        val state = viewModel.uiState.first { it is ArticleReaderUiState.Success }

        assertEquals(ArticleReaderUiState.Success(content), state)
    }

    @Test
    fun `successful retry transitions state to Success`() = runTest {
        val content = ArticleContent(title = "Retry Article", items = listOf(ContentItem.Paragraph(listOf(TextRun("Content")))))
        var callCount = 0
        val fetcher = object : ArticleContentFetcher {
            override suspend fun fetch(url: String): Result<ArticleContent> =
                if (callCount++ == 0) Result.failure(RuntimeException("error")) else Result.success(content)
        }
        val viewModel = ArticleReaderViewModel(fetcher, "https://example.com/article")
        viewModel.uiState.first { it is ArticleReaderUiState.Error }

        viewModel.retry()

        val state = viewModel.uiState.first { it is ArticleReaderUiState.Success }
        assertEquals(ArticleReaderUiState.Success(content), state)
    }

    @Test
    fun `retry resets state to Loading before re-fetch completes`() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        val viewModel = ArticleReaderViewModel(
            FakeArticleContentFetcher(Result.failure(RuntimeException("error"))),
            "https://example.com/article",
        )
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.retry()

        assertEquals(ArticleReaderUiState.Loading, viewModel.uiState.value)
        dispatcher.scheduler.advanceUntilIdle()
        assert(viewModel.uiState.value is ArticleReaderUiState.Error)
    }

    @Test
    fun `failed retry transitions state to Error`() = runTest {
        val viewModel = ArticleReaderViewModel(
            FakeArticleContentFetcher(Result.failure(RuntimeException("still failing"))),
            "https://example.com/article",
        )
        viewModel.uiState.first { it is ArticleReaderUiState.Error }

        viewModel.retry()

        val state = viewModel.uiState.first { it is ArticleReaderUiState.Error } as ArticleReaderUiState.Error
        assertEquals("still failing", state.message)
    }

    @Test
    fun `uiState is Loading before fetch completes`() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        val viewModel = ArticleReaderViewModel(FakeArticleContentFetcher(), "https://example.com/article")

        assertEquals(ArticleReaderUiState.Loading, viewModel.uiState.value)
    }
}
