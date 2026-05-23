package com.hopescrolling.data.article

import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ArticleContentFetcherTest {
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

    private fun para(text: String) = ContentItem.Paragraph(listOf(TextRun(text)))

    @Test
    fun `plain paragraph with no links produces single run with null url`() = runTest {
        val html = "<html><body><article><p>Some plain text.</p></article></body></html>"
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        assertEquals(
            listOf(ContentItem.Paragraph(listOf(TextRun("Some plain text.", null)))),
            content.items,
        )
    }

    @Test
    fun `paragraph with one inline link produces three runs`() = runTest {
        val html = """<html><body><article><p>Read <a href="https://example.com">this article</a> for details.</p></article></body></html>"""
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        assertEquals(
            listOf(ContentItem.Paragraph(listOf(
                TextRun("Read "),
                TextRun("this article", "https://example.com"),
                TextRun(" for details."),
            ))),
            content.items,
        )
    }

    @Test
    fun `list item with inline link produces run with href`() = runTest {
        val html = """<html><body><article><ul><li>See <a href="https://example.com/ref">reference</a> here.</li></ul></article></body></html>"""
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        val para = content.items.filterIsInstance<ContentItem.Paragraph>().first()
        val linkRun = para.runs.first { it.url != null }
        assertEquals("reference", linkRun.text)
        assertEquals("https://example.com/ref", linkRun.url)
    }

    @Test
    fun `adjacent links in same paragraph produce separate runs`() = runTest {
        val html = """<html><body><article><p><a href="https://a.com">First</a><a href="https://b.com">Second</a></p></article></body></html>"""
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        assertEquals(
            listOf(ContentItem.Paragraph(listOf(
                TextRun("First", "https://a.com"),
                TextRun("Second", "https://b.com"),
            ))),
            content.items,
        )
    }

    @Test
    fun `space between adjacent links is preserved as a run`() = runTest {
        val html = """<html><body><article><p><a href="https://a.com">A</a> <a href="https://b.com">B</a></p></article></body></html>"""
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        val para = content.items.filterIsInstance<ContentItem.Paragraph>().first()
        assertEquals(listOf(
            TextRun("A", "https://a.com"),
            TextRun(" "),
            TextRun("B", "https://b.com"),
        ), para.runs)
    }

    @Test
    fun `anchor without href produces plain run with null url`() = runTest {
        val html = """<html><body><article><p>Name only: <a>No href</a> here.</p></article></body></html>"""
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        val para = content.items.filterIsInstance<ContentItem.Paragraph>().first()
        val noHrefRun = para.runs.first { it.text == "No href" }
        assertEquals(null, noHrefRun.url)
    }

    @Test
    fun `standalone link directly inside li without p wrapper produces paragraph run not Link item`() = runTest {
        val html = """<html><body><article><ul><li><a href="https://x.com">Label</a></li></ul></article></body></html>"""
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        val paragraphs = content.items.filterIsInstance<ContentItem.Paragraph>()
        assertEquals(1, paragraphs.size)
        assertEquals(listOf(TextRun("Label", "https://x.com")), paragraphs.first().runs)
        assertTrue(content.items.filterIsInstance<ContentItem.Link>().isEmpty())
    }

    @Test
    fun `nested list does not duplicate inner item text in outer paragraph`() = runTest {
        val html = """<html><body><article><ul><li>Outer<ul><li>Inner</li></ul></li></ul></article></body></html>"""
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        val paragraphs = content.items.filterIsInstance<ContentItem.Paragraph>()
        val allText = paragraphs.flatMap { it.runs }.map { it.text }
        assertEquals(1, allText.count { it.trim() == "Inner" })
        val outerPara = paragraphs.first { p -> p.runs.any { it.text.trim() == "Outer" } }
        assertEquals(listOf(TextRun("Outer")), outerPara.runs)
    }

    @Test
    fun `anchor nested inside inline element preserves link url`() = runTest {
        val html = """<html><body><article><p>See <strong><a href="https://example.com">deep link</a></strong> here.</p></article></body></html>"""
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        val para = content.items.filterIsInstance<ContentItem.Paragraph>().first()
        val linkRun = para.runs.first { it.url != null }
        assertEquals("deep link", linkRun.text)
        assertEquals("https://example.com", linkRun.url)
    }

    @Test
    fun `whitespace-only text nodes surrounding an inline element are dropped`() = runTest {
        val html = "<html><body><article><p>\n  <a href=\"https://a.com\">Link</a>\n</p></article></body></html>"
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        val para = content.items.filterIsInstance<ContentItem.Paragraph>().first()
        assertEquals(1, para.runs.size)
        assertEquals("Link", para.runs.first().text)
        assertEquals("https://a.com", para.runs.first().url)
    }

    @Test
    fun `accepts injected dispatcher`() = runTest {
        server.enqueue(MockResponse().setBody("<html><body><article><p>Hello</p></article></body></html>").setResponseCode(200))
        val result = jsoupArticleContentFetcher(UnconfinedTestDispatcher(testScheduler)).fetch(server.url("/").toString())
        assertTrue(result.isSuccess)
    }

    @Test
    fun `returns failure on network error`() = runTest {
        val url = server.url("/").toString()
        server.shutdown()

        val result = jsoupArticleContentFetcher().fetch(url)

        assertTrue(result.isFailure)
    }

    @Test
    fun `returns failure on non-200 response`() = runTest {
        server.enqueue(MockResponse().setResponseCode(404))

        val result = jsoupArticleContentFetcher().fetch(server.url("/").toString())

        assertTrue(result.isFailure)
    }

    @Test
    fun `falls back to largest div by text length`() = runTest {
        val longText = "This is the longer content div with much more text than the other one here and then some more."
        val html = """
            <html><body>
                <div><p>Short</p></div>
                <div><p>$longText</p><p>And another paragraph here too.</p></div>
            </body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val result = jsoupArticleContentFetcher().fetch(server.url("/").toString())

        val content = result.getOrThrow()
        assertTrue(content.items.filterIsInstance<ContentItem.Paragraph>().any { it.runs.singleOrNull()?.text == longText })
    }

    @Test
    fun `falls back to main element when no article or role=main`() = runTest {
        val html = """
            <html><head><title>Test</title></head>
            <body>
                <nav><p>Nav link</p></nav>
                <main><p>Main content</p></main>
            </body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val result = jsoupArticleContentFetcher().fetch(server.url("/").toString())

        val content = result.getOrThrow()
        assertEquals(listOf(para("Main content")), content.items)
    }

    @Test
    fun `falls back to role=main when no article element`() = runTest {
        val html = """
            <html><head><title>Test</title></head>
            <body>
                <nav><p>Nav link</p></nav>
                <div role="main"><p>Main role content</p></div>
            </body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val result = jsoupArticleContentFetcher().fetch(server.url("/").toString())

        val content = result.getOrThrow()
        assertEquals(listOf(para("Main role content")), content.items)
    }

    @Test
    fun `article element takes priority over role=main`() = runTest {
        val html = """
            <html><body>
                <div role="main"><p>Role main content</p></div>
                <article><p>Article content</p></article>
            </body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val result = jsoupArticleContentFetcher().fetch(server.url("/").toString())

        val content = result.getOrThrow()
        assertEquals(listOf(para("Article content")), content.items)
    }

    @Test
    fun `extracts standalone links not inside paragraphs`() = runTest {
        val html = """
            <html><head><title>Article</title></head>
            <body><article>
                <p>See <a href="https://example.com/inline">inline link</a> in this paragraph.</p>
                <a href="https://example.com/standalone1">Standalone Link 1</a>
                <a href="https://example.com/standalone2">Standalone Link 2</a>
            </article></body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        assertEquals(
            listOf(
                ContentItem.Paragraph(listOf(
                    TextRun("See "),
                    TextRun("inline link", "https://example.com/inline"),
                    TextRun(" in this paragraph."),
                )),
                ContentItem.Link("Standalone Link 1", "https://example.com/standalone1"),
                ContentItem.Link("Standalone Link 2", "https://example.com/standalone2"),
            ),
            content.items,
        )
    }

    @Test
    fun `extracts image URLs from article element`() = runTest {
        val html = """
            <html><head><title>My Article</title></head>
            <body><article>
                <p>First para</p>
                <img src="https://example.com/photo.jpg" alt="A photo"/>
                <p>Second para</p>
                <img src="https://example.com/chart.png" alt="A chart"/>
            </article></body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        assertEquals(
            listOf(
                para("First para"),
                ContentItem.Image("https://example.com/photo.jpg", altText = "A photo"),
                para("Second para"),
                ContentItem.Image("https://example.com/chart.png", altText = "A chart"),
            ),
            content.items,
        )
    }

    @Test
    fun `extracts title and paragraphs from article element`() = runTest {
        val html = """
            <html><head><title>My Article</title></head>
            <body><article><p>First para</p><p>Second para</p></article></body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val result = jsoupArticleContentFetcher().fetch(server.url("/").toString())

        assertTrue(result.isSuccess)
        val content = result.getOrThrow()
        assertEquals("My Article", content.title)
        assertEquals(listOf(para("First para"), para("Second para")), content.items)
    }

    @Test
    fun `preserves document order of paragraphs images and links`() = runTest {
        val html = """
            <html><body><article>
                <p>First para</p>
                <a href="https://example.com/link1">A Link</a>
                <p>Second para</p>
            </article></body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        assertEquals(
            listOf(
                para("First para"),
                ContentItem.Link("A Link", "https://example.com/link1"),
                para("Second para"),
            ),
            content.items,
        )
    }

    @Test
    fun `does not emit link for image-wrapping anchor`() = runTest {
        val html = """
            <html><body><article>
                <p>Before</p>
                <a href="https://example.com/photo"><img src="https://example.com/photo.jpg"/></a>
                <p>After</p>
            </article></body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        assertEquals(
            listOf(
                para("Before"),
                ContentItem.Image("https://example.com/photo.jpg"),
                para("After"),
            ),
            content.items,
        )
    }

    @Test
    fun `preserves document order of paragraphs and images`() = runTest {
        val html = """
            <html><body><article>
                <p>First para</p>
                <img src="https://example.com/photo.jpg"/>
                <p>Second para</p>
            </article></body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        assertEquals(
            listOf(
                para("First para"),
                ContentItem.Image("https://example.com/photo.jpg"),
                para("Second para"),
            ),
            content.items,
        )
    }

    @Test
    fun `falls back to element text when article has no p or li tags`() = runTest {
        val html = "<html><body><article>Direct text with no paragraph tags.</article></body></html>"
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        assertEquals(
            listOf(ContentItem.Paragraph(listOf(TextRun("Direct text with no paragraph tags.")))),
            content.items,
        )
    }

    @Test
    fun `falls back to Jsoup auto-detection when Content-Type has no charset`() = runTest {
        val html = "<html><body><article><p>Hello</p></article></body></html>"
        server.enqueue(
            MockResponse()
                .setBody(html)
                .setHeader("Content-Type", "text/html")
                .setResponseCode(200)
        )

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        val text = content.items.filterIsInstance<ContentItem.Paragraph>().first().runs.first().text
        assertEquals("Hello", text)
    }

    @Test
    fun `decodes body when Content-Type charset is quoted`() = runTest {
        val isoHtml = "<html><body><article><p>Café au lait</p></article></body></html>"
        val isoBytes = isoHtml.toByteArray(Charsets.ISO_8859_1)
        val buffer = okio.Buffer().write(isoBytes)
        server.enqueue(
            MockResponse()
                .setBody(buffer)
                .setHeader("Content-Type", "text/html; charset=\"iso-8859-1\"")
                .setResponseCode(200)
        )

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        val text = content.items.filterIsInstance<ContentItem.Paragraph>().first().runs.first().text
        assertEquals("Café au lait", text)
    }

    @Test
    fun `decodes body using charset declared in Content-Type header`() = runTest {
        val isoHtml = "<html><body><article><p>Café au lait</p></article></body></html>"
        val isoBytes = isoHtml.toByteArray(Charsets.ISO_8859_1)
        val buffer = okio.Buffer().write(isoBytes)
        server.enqueue(
            MockResponse()
                .setBody(buffer)
                .setHeader("Content-Type", "text/html; charset=iso-8859-1")
                .setResponseCode(200)
        )

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        val text = content.items.filterIsInstance<ContentItem.Paragraph>().first().runs.first().text
        assertEquals("Café au lait", text)
    }

    @Test
    fun `filters standalone links whose text matches common nav labels`() = runTest {
        val html = """
            <html><body><article>
                <p>Real content here.</p>
                <a href="https://example.com/share">Share</a>
                <a href="https://example.com/home">Home</a>
                <a href="https://example.com/subscribe">Subscribe</a>
                <a href="https://example.com/real">A real link</a>
            </article></body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        val links = content.items.filterIsInstance<ContentItem.Link>()
        assertEquals(1, links.size)
        assertEquals("A real link", links.first().text)
    }

    @Test
    fun `nav label filtering is case-insensitive`() = runTest {
        val html = """
            <html><body><article>
                <p>Content</p>
                <a href="https://example.com/share">SHARE</a>
                <a href="https://example.com/login">Login</a>
                <a href="https://example.com/keep">Keep this</a>
            </article></body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        val links = content.items.filterIsInstance<ContentItem.Link>()
        assertEquals(listOf(ContentItem.Link("Keep this", "https://example.com/keep")), links)
    }

    @Test
    fun `deduplicates standalone links with the same href keeping the first`() = runTest {
        val html = """
            <html><body><article>
                <p>Content</p>
                <a href="https://example.com/article">Read the article</a>
                <a href="https://example.com/article">Read the article</a>
                <a href="https://example.com/other">Other link</a>
            </article></body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        val links = content.items.filterIsInstance<ContentItem.Link>()
        assertEquals(2, links.size)
        assertEquals("Read the article", links[0].text)
        assertEquals("Other link", links[1].text)
    }

    @Test
    fun `filters additional common nav labels like more next and search`() = runTest {
        val html = """
            <html><body><article>
                <p>Content</p>
                <a href="https://example.com/more">More</a>
                <a href="https://example.com/next">Next</a>
                <a href="https://example.com/search">Search</a>
                <a href="https://example.com/tweet">Tweet</a>
                <a href="https://example.com/keep">Keep this</a>
            </article></body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        val links = content.items.filterIsInstance<ContentItem.Link>()
        assertEquals(listOf(ContentItem.Link("Keep this", "https://example.com/keep")), links)
    }

    @Test
    fun `nav label filtering does not match text that merely contains a label as substring`() = runTest {
        val html = """
            <html><body><article>
                <p>Content</p>
                <a href="https://example.com/read-more-here">Read more about our newsletter</a>
                <a href="https://example.com/real">Real link</a>
            </article></body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        val links = content.items.filterIsInstance<ContentItem.Link>()
        assertEquals(2, links.size)
        assertEquals("Read more about our newsletter", links[0].text)
        assertEquals("Real link", links[1].text)
    }

    @Test
    fun `captures alt text from img element`() = runTest {
        val html = """
            <html><body><article>
                <img src="https://example.com/photo.jpg" alt="A descriptive caption"/>
            </article></body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        assertEquals(
            listOf(ContentItem.Image("https://example.com/photo.jpg", altText = "A descriptive caption")),
            content.items,
        )
    }

    @Test
    fun `alt text is null when img has no alt attribute`() = runTest {
        val html = """
            <html><body><article>
                <img src="https://example.com/photo.jpg"/>
            </article></body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        assertEquals(
            listOf(ContentItem.Image("https://example.com/photo.jpg", altText = null)),
            content.items,
        )
    }

    @Test
    fun `alt text is null when img has empty alt attribute`() = runTest {
        val html = """
            <html><body><article>
                <img src="https://example.com/photo.jpg" alt=""/>
            </article></body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        assertEquals(
            listOf(ContentItem.Image("https://example.com/photo.jpg", altText = null)),
            content.items,
        )
    }

    @Test
    fun `alt text is null when img has whitespace-only alt attribute`() = runTest {
        val html = """
            <html><body><article>
                <img src="https://example.com/photo.jpg" alt="   "/>
            </article></body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        assertEquals(
            listOf(ContentItem.Image("https://example.com/photo.jpg", altText = null)),
            content.items,
        )
    }

    @Test
    fun `ignores img elements with empty src`() = runTest {
        val html = """
            <html><body><article>
                <p>Para</p>
                <img src=""/>
            </article></body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        assertEquals(listOf(para("Para")), content.items)
    }

    @Test
    fun `301 redirect is followed to new url`() = runTest {
        val html = "<html><body><article><p>Redirected</p></article></body></html>"
        val finalUrl = server.url("/final").toString()
        server.enqueue(MockResponse().setResponseCode(301).addHeader("Location", finalUrl))
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/original").toString()).getOrThrow()

        assertEquals(listOf(para("Redirected")), content.items)
    }

    @Test
    fun `302 redirect is followed to new url`() = runTest {
        val html = "<html><body><article><p>Redirected 302</p></article></body></html>"
        val finalUrl = server.url("/final").toString()
        server.enqueue(MockResponse().setResponseCode(302).addHeader("Location", finalUrl))
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/original").toString()).getOrThrow()

        assertEquals(listOf(para("Redirected 302")), content.items)
    }

    @Test
    fun `too many redirects returns failure`() = runTest {
        val url = server.url("/feed").toString()
        repeat(5) { server.enqueue(MockResponse().setResponseCode(301).addHeader("Location", url)) }

        val result = jsoupArticleContentFetcher().fetch(url)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("Too many redirects") == true)
    }

    @Test
    fun `relative Location header is resolved against base url`() = runTest {
        val html = "<html><body><article><p>Relative redirect</p></article></body></html>"
        server.enqueue(MockResponse().setResponseCode(301).addHeader("Location", "/final"))
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/original").toString()).getOrThrow()

        assertEquals(listOf(para("Relative redirect")), content.items)
    }

    @Test
    fun `redirect with no Location header returns failure`() = runTest {
        server.enqueue(MockResponse().setResponseCode(301))

        val result = jsoupArticleContentFetcher().fetch(server.url("/original").toString())

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("no Location header") == true)
    }

    @Test
    fun `img inside p with caption text emits image then caption without duplication`() = runTest {
        val html = """
            <html><body><article>
                <p><img src="https://example.com/photo.jpg"/> Caption text</p>
            </article></body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        assertEquals(
            listOf(
                ContentItem.Image("https://example.com/photo.jpg"),
                para("Caption text"),
            ),
            content.items,
        )
    }

    @Test
    fun `img inside p with no other text emits only image no empty paragraph`() = runTest {
        val html = """
            <html><body><article>
                <p><img src="https://example.com/photo.jpg"/></p>
            </article></body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        assertEquals(
            listOf(ContentItem.Image("https://example.com/photo.jpg")),
            content.items,
        )
    }

    @Test
    fun `img in middle of p emits image then paragraph with surrounding text runs`() = runTest {
        val html = """
            <html><body><article>
                <p>Text before <img src="https://example.com/photo.jpg"/> text after</p>
            </article></body></html>
        """.trimIndent()
        server.enqueue(MockResponse().setBody(html).setResponseCode(200))

        val content = jsoupArticleContentFetcher().fetch(server.url("/").toString()).getOrThrow()

        assertEquals(
            listOf(
                ContentItem.Image("https://example.com/photo.jpg"),
                ContentItem.Paragraph(listOf(
                    TextRun("Text before "),
                    TextRun(" text after"),
                )),
            ),
            content.items,
        )
    }
}
