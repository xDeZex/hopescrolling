package com.hopescrolling.ui.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.asImage
import coil3.test.FakeImageLoaderEngine
import com.hopescrolling.data.article.ArticleContent
import com.hopescrolling.data.article.ArticleContentFetcher
import com.hopescrolling.data.article.ContentItem
import com.hopescrolling.data.article.TextRun
import com.hopescrolling.util.FakeArticleContentFetcher
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.shadows.ShadowToast

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class, coil3.annotation.DelicateCoilApi::class)
@RunWith(RobolectricTestRunner::class)
class ArticleReaderScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val engine = FakeImageLoaderEngine.Builder()
            .default(ColorDrawable(Color.TRANSPARENT).asImage())
            .build()
        SingletonImageLoader.setUnsafe(ImageLoader.Builder(context).components { add(engine) }.build())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        SingletonImageLoader.reset()
    }

    @Test
    fun readerScreen_errorState_showsRetryButton() {
        val viewModel = ArticleReaderViewModel(
            FakeArticleContentFetcher(Result.failure(RuntimeException("error"))),
            "https://example.com/article",
        )
        composeTestRule.setContent { ArticleReaderScreen(viewModel = viewModel) }

        composeTestRule.onNodeWithTag("reader_retry").assertIsDisplayed()
    }

    @Test
    fun readerScreen_tappingRetry_showsLoadingState() {
        var fetchCount = 0
        val fetcher = object : ArticleContentFetcher {
            override suspend fun fetch(url: String): Result<ArticleContent> {
                fetchCount++
                return if (fetchCount == 1) Result.failure(RuntimeException("error"))
                else awaitCancellation()
            }
        }
        val viewModel = ArticleReaderViewModel(fetcher, "https://example.com/article")
        composeTestRule.setContent { ArticleReaderScreen(viewModel = viewModel) }

        composeTestRule.onNodeWithTag("reader_retry").performClick()

        composeTestRule.onNodeWithTag("reader_loading").assertIsDisplayed()
    }

    @Test
    fun readerScreen_tappingRetry_afterSuccess_showsContent() {
        val content = ArticleContent(title = "Retry Success", items = listOf(ContentItem.Paragraph(listOf(TextRun("Content")))))
        var fetchCount = 0
        val fetcher = object : ArticleContentFetcher {
            override suspend fun fetch(url: String): Result<ArticleContent> {
                fetchCount++
                return if (fetchCount == 1) Result.failure(RuntimeException("error"))
                else Result.success(content)
            }
        }
        val viewModel = ArticleReaderViewModel(fetcher, "https://example.com/article")
        composeTestRule.setContent { ArticleReaderScreen(viewModel = viewModel) }

        composeTestRule.onNodeWithTag("reader_retry").performClick()

        composeTestRule.onNodeWithTag("reader_title").assertIsDisplayed()
        composeTestRule.onNodeWithText("Retry Success").assertIsDisplayed()
    }

    @Test
    fun readerScreen_errorState_showsOpenInBrowserButton() {
        val viewModel = ArticleReaderViewModel(
            FakeArticleContentFetcher(Result.failure(RuntimeException("error"))),
            "https://example.com/article",
        )
        composeTestRule.setContent { ArticleReaderScreen(viewModel = viewModel) }

        composeTestRule.onNodeWithTag("reader_open_in_browser").assertIsDisplayed()
    }

    @Test
    fun readerScreen_tappingOpenInBrowser_firesIntentWithArticleUrl() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val viewModel = ArticleReaderViewModel(
            FakeArticleContentFetcher(Result.failure(RuntimeException("error"))),
            "https://example.com/article",
        )
        composeTestRule.setContent { ArticleReaderScreen(viewModel = viewModel) }

        composeTestRule.onNodeWithTag("reader_open_in_browser").performClick()

        val intent = Shadows.shadowOf(app).nextStartedActivity
        assertEquals("https://example.com/article", intent?.data?.toString())
    }

    @Test
    fun readerScreen_tappingOpenInBrowser_showsToastWhenNoBrowserFound() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        Shadows.shadowOf(app).checkActivities(true)
        val viewModel = ArticleReaderViewModel(
            FakeArticleContentFetcher(Result.failure(RuntimeException("error"))),
            "https://example.com/article",
        )
        composeTestRule.setContent { ArticleReaderScreen(viewModel = viewModel) }

        composeTestRule.onNodeWithTag("reader_open_in_browser").performClick()

        assertEquals("No browser app found", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun readerScreen_showsErrorMessage() {
        val viewModel = ArticleReaderViewModel(
            FakeArticleContentFetcher(Result.failure(RuntimeException("connection refused"))),
            "https://example.com/article",
        )
        composeTestRule.setContent { ArticleReaderScreen(viewModel = viewModel) }

        composeTestRule.onNodeWithTag("reader_error").assertIsDisplayed()
    }

    @Test
    fun readerScreen_showsToastWhenNoBrowserAppFound() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        Shadows.shadowOf(app).checkActivities(true)

        val content = ArticleContent(
            title = "Article",
            items = listOf(
                ContentItem.Paragraph(listOf(TextRun("Para"))),
                ContentItem.Link("A link", "https://example.com/ref"),
            ),
        )
        val viewModel = ArticleReaderViewModel(FakeArticleContentFetcher(Result.success(content)), "https://example.com")
        composeTestRule.setContent { ArticleReaderScreen(viewModel = viewModel) }

        composeTestRule.onNodeWithTag("reader_link_0").performClick()

        assertEquals("No browser app found", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun readerScreen_showsLinksAsClickable() {
        val content = ArticleContent(
            title = "Article with links",
            items = listOf(
                ContentItem.Paragraph(listOf(TextRun("Para"))),
                ContentItem.Link("Reference 1", "https://example.com/ref1"),
                ContentItem.Link("Reference 2", "https://example.com/ref2"),
            ),
        )
        val viewModel = ArticleReaderViewModel(FakeArticleContentFetcher(Result.success(content)), "https://example.com")
        composeTestRule.setContent { ArticleReaderScreen(viewModel = viewModel) }

        composeTestRule.onNodeWithTag("reader_link_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reader_link_0").assertHasClickAction()
        composeTestRule.onNodeWithTag("reader_link_1").assertIsDisplayed()
    }

    @Test
    fun readerScreen_showsImagesOnSuccess() {
        val content = ArticleContent(
            title = "Article with images",
            items = listOf(
                ContentItem.Paragraph(listOf(TextRun("Para"))),
                ContentItem.Image("https://example.com/photo.jpg"),
                ContentItem.Image("https://example.com/chart.png"),
            ),
        )
        val viewModel = ArticleReaderViewModel(FakeArticleContentFetcher(Result.success(content)), "https://example.com")
        composeTestRule.setContent { ArticleReaderScreen(viewModel = viewModel) }

        composeTestRule.onNodeWithTag("reader_image_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reader_image_1").assertIsDisplayed()
    }

    @Test
    fun readerScreen_imageWithAltText_hasContentDescription() {
        val content = ArticleContent(
            title = "Article",
            items = listOf(ContentItem.Image("https://example.com/photo.jpg", altText = "A scenic photo")),
        )
        val viewModel = ArticleReaderViewModel(FakeArticleContentFetcher(Result.success(content)), "https://example.com")
        composeTestRule.setContent { ArticleReaderScreen(viewModel = viewModel) }

        composeTestRule.onNodeWithTag("reader_image_0")
            .assertIsDisplayed()
            .assert(hasContentDescription("A scenic photo"))
    }

    @Test
    fun readerScreen_imageWithNullAltText_hasNoContentDescription() {
        val content = ArticleContent(
            title = "Article",
            items = listOf(ContentItem.Image("https://example.com/photo.jpg", altText = null)),
        )
        val viewModel = ArticleReaderViewModel(FakeArticleContentFetcher(Result.success(content)), "https://example.com")
        composeTestRule.setContent { ArticleReaderScreen(viewModel = viewModel) }

        composeTestRule.onNodeWithTag("reader_image_0")
            .assertIsDisplayed()
            .assert(hasContentDescription("", substring = true).not())
    }

    @Test
    fun readerScreen_showsTitleAndParagraphsOnSuccess() {
        val content = ArticleContent(title = "Great Article", items = listOf(ContentItem.Paragraph(listOf(TextRun("First paragraph."))), ContentItem.Paragraph(listOf(TextRun("Second paragraph.")))))
        val viewModel = ArticleReaderViewModel(FakeArticleContentFetcher(Result.success(content)), "https://example.com")
        composeTestRule.setContent { ArticleReaderScreen(viewModel = viewModel) }

        composeTestRule.onNodeWithTag("reader_title").assertIsDisplayed()
        composeTestRule.onNodeWithText("Great Article").assertIsDisplayed()
        composeTestRule.onNodeWithText("First paragraph.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Second paragraph.").assertIsDisplayed()
    }

    @Test
    fun readerScreen_showsLoadingIndicatorWhileLoading() {
        val viewModel = ArticleReaderViewModel(FakeArticleContentFetcher(result = null), "https://example.com")
        composeTestRule.setContent { ArticleReaderScreen(viewModel = viewModel) }

        composeTestRule.onNodeWithTag("reader_loading").assertIsDisplayed()
    }

    @Test
    fun readerScreen_rendersLinksInDocumentOrder() {
        val content = ArticleContent(
            title = "Mixed",
            items = listOf(
                ContentItem.Paragraph(listOf(TextRun("First para"))),
                ContentItem.Link("A Link", "https://example.com/link1"),
                ContentItem.Paragraph(listOf(TextRun("Second para"))),
            ),
        )
        val viewModel = ArticleReaderViewModel(FakeArticleContentFetcher(Result.success(content)), "https://example.com")
        composeTestRule.setContent { ArticleReaderScreen(viewModel = viewModel) }

        composeTestRule.onNodeWithTag("reader_paragraph_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reader_link_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reader_link_0").assertHasClickAction()
        composeTestRule.onNodeWithTag("reader_paragraph_1").assertIsDisplayed()
    }

    @Test
    fun readerScreen_rendersImagesInDocumentOrder() {
        val content = ArticleContent(
            title = "Mixed",
            items = listOf(
                ContentItem.Paragraph(listOf(TextRun("First para"))),
                ContentItem.Image("https://example.com/photo.jpg"),
                ContentItem.Paragraph(listOf(TextRun("Second para"))),
            ),
        )
        val viewModel = ArticleReaderViewModel(FakeArticleContentFetcher(Result.success(content)), "https://example.com")
        composeTestRule.setContent { ArticleReaderScreen(viewModel = viewModel) }

        composeTestRule.onNodeWithTag("reader_paragraph_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reader_image_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reader_paragraph_1").assertIsDisplayed()
    }

    @Test
    fun readerScreen_paragraphWithUrlRun_isDisplayed() {
        val content = ArticleContent(
            title = "Article",
            items = listOf(
                ContentItem.Paragraph(listOf(
                    TextRun("Read "),
                    TextRun("this article", "https://example.com"),
                    TextRun(" for details."),
                )),
            ),
        )
        val viewModel = ArticleReaderViewModel(FakeArticleContentFetcher(Result.success(content)), "https://example.com")
        composeTestRule.setContent { ArticleReaderScreen(viewModel = viewModel) }

        composeTestRule.onNodeWithTag("reader_paragraph_0").assertIsDisplayed()
        composeTestRule.onNodeWithText("Read this article for details.").assertIsDisplayed()
    }

    @Test
    fun readerScreen_tappingLinkRun_opensUrl() {
        val openedUrls = mutableListOf<String>()
        val fakeUriHandler = object : UriHandler { override fun openUri(uri: String) { openedUrls.add(uri) } }

        val content = ArticleContent(
            title = "Article",
            items = listOf(ContentItem.Paragraph(listOf(TextRun("open this", "https://example.com/target")))),
        )
        val viewModel = ArticleReaderViewModel(FakeArticleContentFetcher(Result.success(content)), "https://example.com")
        composeTestRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides fakeUriHandler) {
                ArticleReaderScreen(viewModel = viewModel)
            }
        }

        composeTestRule.onNodeWithText("open this").performClick()

        assertEquals(listOf("https://example.com/target"), openedUrls)
    }

    @Test
    fun readerScreen_plainParagraphClick_doesNotOpenUrl() {
        val openedUrls = mutableListOf<String>()
        val fakeUriHandler = object : UriHandler { override fun openUri(uri: String) { openedUrls.add(uri) } }

        val content = ArticleContent(
            title = "Article",
            items = listOf(ContentItem.Paragraph(listOf(TextRun("Plain text only.")))),
        )
        val viewModel = ArticleReaderViewModel(FakeArticleContentFetcher(Result.success(content)), "https://example.com")
        composeTestRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides fakeUriHandler) {
                ArticleReaderScreen(viewModel = viewModel)
            }
        }

        composeTestRule.onNodeWithText("Plain text only.").performClick()

        assertEquals(emptyList<String>(), openedUrls)
    }

    @Test
    fun readerScreen_imageFailsToLoad_withAltText_showsAltTextPlaceholder() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val engine = FakeImageLoaderEngine.Builder()
            .intercept(
                { data: Any -> data.toString() == "https://example.com/fail.svg" },
                FakeImageLoaderEngine.OptionalInterceptor { _ -> throw RuntimeException("Test: image load failed") },
            )
            .default(ColorDrawable(Color.TRANSPARENT).asImage())
            .build()
        SingletonImageLoader.setUnsafe(ImageLoader.Builder(context).components { add(engine) }.build())

        val content = ArticleContent(
            title = "Article",
            items = listOf(ContentItem.Image("https://example.com/fail.svg", altText = "Revenue chart")),
        )
        val viewModel = ArticleReaderViewModel(FakeArticleContentFetcher(Result.success(content)), "https://example.com")
        composeTestRule.setContent { ArticleReaderScreen(viewModel = viewModel) }

        composeTestRule.onNodeWithText("Revenue chart").assertIsDisplayed()
    }

    @Test
    fun readerScreen_imageFailsToLoad_withNoAltText_showsGenericPlaceholder() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val engine = FakeImageLoaderEngine.Builder()
            .intercept(
                { data: Any -> data.toString() == "https://example.com/fail.svg" },
                FakeImageLoaderEngine.OptionalInterceptor { _ -> throw RuntimeException("Test: image load failed") },
            )
            .default(ColorDrawable(Color.TRANSPARENT).asImage())
            .build()
        SingletonImageLoader.setUnsafe(ImageLoader.Builder(context).components { add(engine) }.build())

        val content = ArticleContent(
            title = "Article",
            items = listOf(ContentItem.Image("https://example.com/fail.svg", altText = null)),
        )
        val viewModel = ArticleReaderViewModel(FakeArticleContentFetcher(Result.success(content)), "https://example.com")
        composeTestRule.setContent { ArticleReaderScreen(viewModel = viewModel) }

        composeTestRule.onNodeWithText("Image unavailable").assertIsDisplayed()
    }

    @Test
    fun readerScreen_imageLoadsSuccessfully_showsNoErrorPlaceholder() {
        val content = ArticleContent(
            title = "Article",
            items = listOf(ContentItem.Image("https://example.com/photo.jpg", altText = "A photo")),
        )
        val viewModel = ArticleReaderViewModel(FakeArticleContentFetcher(Result.success(content)), "https://example.com")
        composeTestRule.setContent { ArticleReaderScreen(viewModel = viewModel) }

        composeTestRule.onNodeWithTag("reader_image_0").assertIsDisplayed()
        composeTestRule.onNodeWithText("Image unavailable").assertDoesNotExist()
    }
}
