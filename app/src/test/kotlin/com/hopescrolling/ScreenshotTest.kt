package com.hopescrolling

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.asImage
import coil3.test.FakeImageLoaderEngine
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import com.hopescrolling.data.article.ArticleContent
import com.hopescrolling.data.article.ContentItem
import com.hopescrolling.data.article.TextRun
import com.hopescrolling.data.article.httpRssFeedFetcher
import com.hopescrolling.data.feed.Feed
import com.hopescrolling.data.rss.DefaultRssParser
import com.hopescrolling.ui.screens.ArticleReaderScreen
import com.hopescrolling.ui.screens.ArticleReaderViewModel
import com.hopescrolling.ui.screens.SettingsScreen
import com.hopescrolling.ui.screens.SettingsViewModel
import com.hopescrolling.ui.screens.TimelineScreen
import com.hopescrolling.data.rss.Article
import com.hopescrolling.ui.screens.TimelineViewModel
import com.hopescrolling.ui.theme.HopescrollingTheme
import com.hopescrolling.util.FakeArticleContentFetcher
import com.hopescrolling.util.FakeArticleRepository
import com.hopescrolling.util.FakeAppUpdateRepository
import com.hopescrolling.util.FakeFeedRepository
import com.hopescrolling.util.FakeReadStateRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class, coil3.annotation.DelicateCoilApi::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
@RunWith(RobolectricTestRunner::class)
class ScreenshotTest {

    companion object {
        private val screenshotsDir = File("../screenshots")

        @BeforeClass
        @JvmStatic
        fun clearScreenshots() {
            screenshotsDir.deleteRecursively()
            screenshotsDir.mkdirs()
        }
    }

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val placeholder = Bitmap.createBitmap(720, 300, Bitmap.Config.ARGB_8888)
            .also { Canvas(it).drawColor(Color.DKGRAY) }
        val engine = FakeImageLoaderEngine.Builder()
            .default(placeholder.asImage())
            .build()
        SingletonImageLoader.setUnsafe(ImageLoader.Builder(context).components { add(engine) }.build())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        SingletonImageLoader.reset()
    }

    private fun saveScreenshot(name: String) {
        composeTestRule.waitForIdle()
        val decorView = composeTestRule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(
            decorView.width.coerceAtLeast(1),
            decorView.height.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        decorView.draw(Canvas(bitmap))
        FileOutputStream(File(screenshotsDir, "$name.png")).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    private fun setTimelineContent(viewModel: TimelineViewModel) {
        composeTestRule.setContent {
            HopescrollingTheme {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {},
                            actions = {
                                IconButton(onClick = {}) {
                                    Icon(Icons.Default.Settings, contentDescription = "Manage feeds")
                                }
                            },
                        )
                    },
                ) { padding ->
                    Box(modifier = Modifier.padding(padding)) {
                        TimelineScreen(viewModel = viewModel, onOpen = {})
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    private fun setSettingsContent(viewModel: SettingsViewModel) {
        composeTestRule.setContent {
            HopescrollingTheme {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {},
                            navigationIcon = {
                                IconButton(onClick = {}) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                }
                            },
                        )
                    },
                ) { padding ->
                    Box(modifier = Modifier.padding(padding)) {
                        SettingsScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }

    @Test
    fun screenshot_timelineScreen() {
        val articles = listOf(
            Article(title = "Android 16 Developer Preview Released", link = "https://a.com/1", description = "Google has released the first developer preview of Android 16, featuring new APIs for adaptive layouts.", pubDate = "Tue, 01 Apr 2026 09:00:00 GMT", feedSourceId = "android"),
            Article(title = "Kotlin 2.2 Brings Improved Type Inference", link = "https://a.com/2", description = "The latest Kotlin release ships smarter type inference and faster incremental compilation.", pubDate = "Mon, 31 Mar 2026 14:30:00 GMT", feedSourceId = "kotlin"),
            Article(title = "Jetpack Compose Stability Update", link = "https://a.com/3", description = null, pubDate = "Sun, 30 Mar 2026 08:00:00 GMT", feedSourceId = "android"),
        )
        val viewModel = TimelineViewModel(FakeArticleRepository(articles = articles), FakeReadStateRepository())
        setTimelineContent(viewModel)
        saveScreenshot("timeline_screen")
        assertTrue(File(screenshotsDir, "timeline_screen.png").exists())
    }

    @Test
    fun screenshot_timelineScreen_withReadArticle() {
        val articles = listOf(
            Article(title = "Already Read Article", link = "https://a.com/1", description = "This article has been read and should appear dimmed.", pubDate = "Tue, 01 Apr 2026 09:00:00 GMT", feedSourceId = "android"),
            Article(title = "Unread Article", link = "https://a.com/2", description = "This article has not been read yet.", pubDate = "Mon, 31 Mar 2026 14:30:00 GMT", feedSourceId = "kotlin"),
        )
        val readStateRepo = FakeReadStateRepository()
        val viewModel = TimelineViewModel(FakeArticleRepository(articles = articles), readStateRepo)
        viewModel.markRead("https://a.com/1")
        setTimelineContent(viewModel)
        saveScreenshot("timeline_screen_read_state")
        assertTrue(File(screenshotsDir, "timeline_screen_read_state.png").exists())
    }

    @Test
    fun screenshot_timelineScreen_pragmaticEngineer() {
        val url = "https://newsletter.pragmaticengineer.com/feed"
        val xml = try {
            runBlocking { httpRssFeedFetcher().fetch(url) }
        } catch (e: Exception) {
            org.junit.Assume.assumeNoException("Skipping: network unavailable", e)
            error("unreachable")
        }
        val articles = DefaultRssParser.parse(xml, "pragmatic-engineer")
            .map { it.copy(sourceName = "The Pragmatic Engineer") }
            .take(10)
        val viewModel = TimelineViewModel(FakeArticleRepository(articles = articles), FakeReadStateRepository())
        setTimelineContent(viewModel)
        saveScreenshot("timeline_pragmatic_engineer")
        assertTrue(File(screenshotsDir, "timeline_pragmatic_engineer.png").exists())
    }

    @Test
    fun screenshot_timelineScreen_refreshFab() {
        val articles = (1..15).map { i ->
            Article(
                title = "Article $i",
                link = "https://a.com/$i",
                description = "Description for article $i.",
                pubDate = "Tue, 01 Apr 2026 09:00:00 GMT",
                feedSourceId = "feed1",
                sourceName = "Tech Blog",
            )
        }
        val viewModel = TimelineViewModel(FakeArticleRepository(articles = articles), FakeReadStateRepository())
        setTimelineContent(viewModel)
        composeTestRule.onNodeWithTag("timeline_articles").performScrollToIndex(8)
        saveScreenshot("timeline_screen_refresh_fab")
        assertTrue(File(screenshotsDir, "timeline_screen_refresh_fab.png").exists())
    }

    @Test
    fun screenshot_timelineScreen_error() {
        val repo = FakeArticleRepository(error = RuntimeException("Failed to load feeds"))
        val viewModel = TimelineViewModel(repo, FakeReadStateRepository())
        setTimelineContent(viewModel)
        saveScreenshot("timeline_screen_error")
        assertTrue(File(screenshotsDir, "timeline_screen_error.png").exists())
    }

    @Test
    fun screenshot_timelineScreen_loading() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        val viewModel = TimelineViewModel(FakeArticleRepository(), FakeReadStateRepository())
        setTimelineContent(viewModel)
        saveScreenshot("timeline_screen_loading")
        assertTrue(File(screenshotsDir, "timeline_screen_loading.png").exists())
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun screenshot_articleReaderScreen_success() {
        val content = ArticleContent(
            title = "Kotlin 2.2 Brings Improved Type Inference",
            items = listOf(
                ContentItem.Paragraph(listOf(TextRun("The latest Kotlin release ships smarter type inference and faster incremental compilation, making large codebases feel snappier during development."))),
                ContentItem.Image("https://example.com/kotlin-inference.png"),
                ContentItem.Paragraph(listOf(TextRun("Among the most anticipated improvements is context-sensitive overload resolution, which reduces the need for explicit type annotations in common patterns."))),
                ContentItem.Paragraph(listOf(TextRun("The Kotlin team has also invested in tooling: IDE plugins now surface type-inference hints inline, helping developers understand why a particular overload was chosen."))),
            ),
        )
        val viewModel = ArticleReaderViewModel(
            FakeArticleContentFetcher(Result.success(content)),
            "https://example.com/article",
        )
        composeTestRule.setContent {
            HopescrollingTheme {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {},
                            navigationIcon = {
                                IconButton(onClick = {}) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                }
                            },
                            actions = {
                                IconButton(onClick = {}) {
                                    Icon(Icons.Default.OpenInBrowser, contentDescription = "Open in browser")
                                }
                            },
                        )
                    },
                ) { padding ->
                    Box(modifier = Modifier.padding(padding)) {
                        ArticleReaderScreen(viewModel = viewModel)
                    }
                }
            }
        }
        saveScreenshot("article_reader_success")
        assertTrue(File(screenshotsDir, "article_reader_success.png").exists())
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun screenshot_articleReaderScreen_svgImage() {
        val content = ArticleContent(
            title = "SVG Image Article",
            items = listOf(
                ContentItem.Paragraph(listOf(TextRun("This article contains an SVG diagram."))),
                ContentItem.Image("https://example.com/architecture.svg", altText = "Architecture diagram"),
                ContentItem.Paragraph(listOf(TextRun("The diagram above shows the system architecture."))),
            ),
        )
        val viewModel = ArticleReaderViewModel(
            FakeArticleContentFetcher(Result.success(content)),
            "https://example.com/article",
        )
        composeTestRule.setContent {
            HopescrollingTheme {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {},
                            navigationIcon = {
                                IconButton(onClick = {}) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                }
                            },
                            actions = {
                                IconButton(onClick = {}) {
                                    Icon(Icons.Default.OpenInBrowser, contentDescription = "Open in browser")
                                }
                            },
                        )
                    },
                ) { padding ->
                    Box(modifier = Modifier.padding(padding)) {
                        ArticleReaderScreen(viewModel = viewModel)
                    }
                }
            }
        }
        composeTestRule.onNodeWithTag("reader_image_0").assertIsDisplayed()
        saveScreenshot("article_reader_svg_image")
        assertTrue(File(screenshotsDir, "article_reader_svg_image.png").exists())
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun screenshot_articleReaderScreen_contentOrder() {
        val content = ArticleContent(
            title = "Document Order: Paragraphs, Links, and Images",
            items = listOf(
                ContentItem.Paragraph(listOf(TextRun("This paragraph appears first. It introduces the topic before the link below."))),
                ContentItem.Link("Read the full specification", "https://example.com/spec"),
                ContentItem.Paragraph(listOf(TextRun("This paragraph appears after the link but before the image."))),
                ContentItem.Image("https://example.com/diagram.png"),
                ContentItem.Paragraph(listOf(TextRun("This paragraph appears after the image, at the end of the article."))),
            ),
        )
        val viewModel = ArticleReaderViewModel(
            FakeArticleContentFetcher(Result.success(content)),
            "https://example.com/article",
        )
        composeTestRule.setContent {
            HopescrollingTheme {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {},
                            navigationIcon = {
                                IconButton(onClick = {}) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                }
                            },
                            actions = {
                                IconButton(onClick = {}) {
                                    Icon(Icons.Default.OpenInBrowser, contentDescription = "Open in browser")
                                }
                            },
                        )
                    },
                ) { padding ->
                    Box(modifier = Modifier.padding(padding)) {
                        ArticleReaderScreen(viewModel = viewModel)
                    }
                }
            }
        }
        saveScreenshot("article_reader_content_order")
        assertTrue(File(screenshotsDir, "article_reader_content_order.png").exists())
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun screenshot_articleReaderScreen_inlineLinks() {
        val content = ArticleContent(
            title = "Inline Links",
            items = listOf(
                ContentItem.Paragraph(listOf(
                    TextRun("Read "),
                    TextRun("the proposal", "https://example.com/proposal"),
                    TextRun(" and "),
                    TextRun("the spec", "https://example.com/spec"),
                    TextRun(" for full details."),
                )),
            ),
        )
        val viewModel = ArticleReaderViewModel(
            FakeArticleContentFetcher(Result.success(content)),
            "https://example.com/article",
        )
        composeTestRule.setContent {
            HopescrollingTheme {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {},
                            navigationIcon = {
                                IconButton(onClick = {}) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                }
                            },
                            actions = {
                                IconButton(onClick = {}) {
                                    Icon(Icons.Default.OpenInBrowser, contentDescription = "Open in browser")
                                }
                            },
                        )
                    },
                ) { padding ->
                    Box(modifier = Modifier.padding(padding)) {
                        ArticleReaderScreen(viewModel = viewModel)
                    }
                }
            }
        }
        saveScreenshot("article_reader_inline_links")
        assertTrue(File(screenshotsDir, "article_reader_inline_links.png").exists())
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun screenshot_articleReaderScreen_error() {
        val viewModel = ArticleReaderViewModel(
            FakeArticleContentFetcher(Result.failure(RuntimeException("Failed to load article"))),
            "https://example.com/article",
        )
        composeTestRule.setContent {
            HopescrollingTheme {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {},
                            navigationIcon = {
                                IconButton(onClick = {}) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                }
                            },
                        )
                    },
                ) { padding ->
                    Box(modifier = Modifier.padding(padding)) {
                        ArticleReaderScreen(viewModel = viewModel)
                    }
                }
            }
        }
        saveScreenshot("article_reader_error")
        assertTrue(File(screenshotsDir, "article_reader_error.png").exists())
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun screenshot_articleReaderScreen_imageLoadError() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val engine = FakeImageLoaderEngine.Builder()
            .intercept(
                { data: Any -> data.toString().endsWith(".svg") },
                FakeImageLoaderEngine.OptionalInterceptor { _ -> throw RuntimeException("Test: image load failed") },
            )
            .default(Bitmap.createBitmap(720, 300, Bitmap.Config.ARGB_8888).also { Canvas(it).drawColor(Color.DKGRAY) }.asImage())
            .build()
        SingletonImageLoader.setUnsafe(ImageLoader.Builder(context).components { add(engine) }.build())

        val content = ArticleContent(
            title = "Image Load Error",
            items = listOf(
                ContentItem.Paragraph(listOf(TextRun("The image below failed to load."))),
                ContentItem.Image("https://example.com/broken.svg", altText = "Architecture diagram"),
                ContentItem.Image("https://example.com/no-alt.svg", altText = null),
                ContentItem.Paragraph(listOf(TextRun("Both error states are shown above."))),
            ),
        )
        val viewModel = ArticleReaderViewModel(
            FakeArticleContentFetcher(Result.success(content)),
            "https://example.com/article",
        )
        composeTestRule.setContent {
            HopescrollingTheme {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {},
                            navigationIcon = {
                                IconButton(onClick = {}) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                }
                            },
                            actions = {
                                IconButton(onClick = {}) {
                                    Icon(Icons.Default.OpenInBrowser, contentDescription = "Open in browser")
                                }
                            },
                        )
                    },
                ) { padding ->
                    Box(modifier = Modifier.padding(padding)) {
                        ArticleReaderScreen(viewModel = viewModel)
                    }
                }
            }
        }
        composeTestRule.onNodeWithText("Architecture diagram").assertIsDisplayed()
        composeTestRule.onNodeWithText("Image unavailable").assertIsDisplayed()
        saveScreenshot("article_reader_image_load_error")
        assertTrue(File(screenshotsDir, "article_reader_image_load_error.png").exists())
    }

    @Test
    fun screenshot_settingsScreen_empty() {
        val viewModel = SettingsViewModel(FakeFeedRepository(), FakeAppUpdateRepository())
        setSettingsContent(viewModel)
        saveScreenshot("settings_screen_empty")
        assertTrue(File(screenshotsDir, "settings_screen_empty.png").exists())
    }

    @Test
    fun screenshot_settingsScreen_withFeeds() {
        val repo = FakeFeedRepository()
        repo.feeds.value = listOf(
            Feed(id = "1", name = "Tech Blog", url = "https://tech.example.com/feed"),
            Feed(id = "2", name = "News Feed", url = "https://news.example.com/feed"),
        )
        val viewModel = SettingsViewModel(repo, FakeAppUpdateRepository())
        setSettingsContent(viewModel)
        saveScreenshot("settings_screen_with_feeds")
        assertTrue(File(screenshotsDir, "settings_screen_with_feeds.png").exists())
    }
}
