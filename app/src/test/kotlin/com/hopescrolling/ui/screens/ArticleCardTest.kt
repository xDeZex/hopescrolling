package com.hopescrolling.ui.screens

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.hopescrolling.data.rss.Article
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ArticleCardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun articleCard_tapCallsOnOpenWithArticleUrl() {
        val article = Article(
            title = "Test Article",
            link = "https://example.com/post",
            description = null,
            pubDate = null,
            feedSourceId = "f1",
        )
        val openedUrls = mutableListOf<String>()
        composeTestRule.setContent {
            ArticleCard(
                article = article,
                index = 0,
                isRead = false,
                onRead = {},
                onOpen = { url -> openedUrls.add(url) },
            )
        }

        composeTestRule.onNodeWithTag("article_card_0").performClick()

        assertEquals(listOf("https://example.com/post"), openedUrls)
    }

    @Test
    fun articleCard_tapCallsOnReadBeforeOnOpen() {
        val article = Article(
            title = "Test Article",
            link = "https://example.com/post",
            description = null,
            pubDate = null,
            feedSourceId = "f1",
        )
        val callOrder = mutableListOf<String>()
        composeTestRule.setContent {
            ArticleCard(
                article = article,
                index = 0,
                isRead = false,
                onRead = { callOrder.add("onRead") },
                onOpen = { callOrder.add("onOpen") },
            )
        }

        composeTestRule.onNodeWithTag("article_card_0").performClick()

        assertEquals(listOf("onRead", "onOpen"), callOrder)
    }
}
