package com.hopescrolling.data.article

import com.hopescrolling.data.feed.FeedRepository
import com.hopescrolling.data.rss.Article
import com.hopescrolling.data.rss.DefaultRssParser
import com.hopescrolling.data.rss.RssParser
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first

class DefaultArticleRepository(
    private val feedRepository: FeedRepository,
    private val fetcher: RssFeedFetcher,
    private val parser: RssParser = DefaultRssParser,
) : ArticleRepository {
    override suspend fun getArticles(): List<Article> = coroutineScope {
        feedRepository.getAll().first()
            .map { feed ->
                async {
                    runCatching {
                        parser.parse(fetcher.fetch(feed.url), feed.id)
                            .map { it.copy(sourceName = feed.name) }
                    }.getOrElse { emptyList() }
                }
            }
            .awaitAll()
            .flatten()
            .sortedByDescending { parsePubDate(it.pubDate) }
            .distinctBy { it.link }
    }
}
