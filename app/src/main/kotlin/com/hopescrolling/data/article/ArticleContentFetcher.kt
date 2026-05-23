package com.hopescrolling.data.article

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.TextNode
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

interface ArticleContentFetcher {
    suspend fun fetch(url: String): Result<ArticleContent>
}

fun jsoupArticleContentFetcher(dispatcher: CoroutineDispatcher = Dispatchers.IO): ArticleContentFetcher =
    JsoupArticleContentFetcher(dispatcher)

private class JsoupArticleContentFetcher(
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ArticleContentFetcher {
    override suspend fun fetch(url: String): Result<ArticleContent> = withContext(dispatcher) {
        runCatching {
            val doc = fetchDocument(url)
            parseContent(doc)
        }
    }

    private fun fetchDocument(url: String): Document = fetchDocumentFollowingRedirects(url, remainingRedirects = 5)

    private fun fetchDocumentFollowingRedirects(url: String, remainingRedirects: Int): Document {
        if (remainingRedirects <= 0) throw IOException("Too many redirects for $url")
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 10_000
        connection.readTimeout = 30_000
        return try {
            val responseCode = connection.responseCode
            when {
                responseCode in 300..399 -> {
                    val location = connection.getHeaderField("Location")
                        ?: throw IOException("Redirect with no Location header for $url")
                    fetchDocumentFollowingRedirects(URL(URL(url), location).toString(), remainingRedirects - 1)
                }
                responseCode !in 200..299 -> throw IOException("HTTP $responseCode")
                else -> {
                    val charsetName = connection.contentType
                        ?.substringAfter("charset=", "")
                        ?.substringBefore(";")
                        ?.trim()
                        ?.removeSurrounding("\"")
                        ?.takeIf { it.isNotBlank() }
                    Jsoup.parse(connection.inputStream, charsetName, url)
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun parseContent(doc: Document): ArticleContent {
        val title = doc.title()
        val contentEl = findContentElement(doc)
        val blockTags = setOf("p", "li")
        val seenLinkHrefs = mutableSetOf<String>()
        val items = buildList {
            for (el in contentEl.select("p, li, img[src], a[href]")) {
                when (el.tagName()) {
                    in blockTags -> {
                        val runs = extractRuns(el)
                        if (runs.isNotEmpty()) add(ContentItem.Paragraph(runs))
                    }
                    "img" -> {
                        val srcAttr = el.attr("src")
                        if (srcAttr.isNotBlank()) {
                            val alt = el.attr("alt").trim().takeIf { it.isNotBlank() }
                            add(ContentItem.Image(el.absUrl("src"), altText = alt))
                        }
                    }
                    "a" -> {
                        if (el.parents().none { it.tagName() in blockTags } && el.select("img").isEmpty()) {
                            val text = el.text().trim()
                            val href = el.absUrl("href")
                            if (text.isNotBlank() && href.isNotBlank() && !isNavLabel(text) && seenLinkHrefs.add(href)) {
                                add(ContentItem.Link(text, href))
                            }
                        }
                    }
                }
            }
        }
        val rawText = contentEl.text()
        val finalItems = if (items.isEmpty() && rawText.isNotBlank())
            listOf(ContentItem.Paragraph(listOf(TextRun(rawText))))
        else
            items
        return ArticleContent(title = title, items = finalItems)
    }

    private fun extractRuns(el: Element): List<TextRun> {
        val runs = mutableListOf<TextRun>()
        for (node in el.childNodes()) {
            when {
                node is TextNode -> {
                    val normalized = node.text()
                    val raw = node.wholeText
                    val text = when {
                        normalized.isNotBlank() -> normalized
                        raw.isNotEmpty() && raw.all { c -> c == ' ' } -> " "
                        else -> null
                    }
                    if (text != null) runs.add(TextRun(text, null))
                }
                node is Element && node.tagName() == "a" -> {
                    val text = node.text()
                    val href = node.absUrl("href").takeIf { it.isNotBlank() }
                    if (text.isNotBlank()) runs.add(TextRun(text, href))
                }
                node is Element && node.tagName() in inlineWrapperTags -> {
                    runs.addAll(extractRuns(node))
                }
                else -> { /* skip block-level children (ul, ol, etc.) */ }
            }
        }
        return runs
    }

    companion object {
        private val inlineWrapperTags = setOf(
            "strong", "em", "b", "i", "span", "u", "s", "del", "ins",
            "mark", "small", "sup", "sub", "abbr", "cite", "q", "code",
        )

        private val navLabels = setOf(
            "share", "tweet", "facebook", "home", "about", "contact",
            "subscribe", "newsletter", "follow", "sign in", "log in",
            "login", "register", "menu", "navigation", "skip to content",
            "back to top", "related", "comments", "read more", "see also",
            "more", "next", "previous", "prev", "search", "tags", "categories",
        )

        private fun isNavLabel(text: String): Boolean =
            text.lowercase() in navLabels
    }

    private fun findContentElement(doc: Document): Element =
        doc.selectFirst("article")
            ?: doc.selectFirst("[role=main]")
            ?: doc.selectFirst("main")
            ?: doc.select("div").maxByOrNull { it.text().length }
            ?: doc.body()
}
