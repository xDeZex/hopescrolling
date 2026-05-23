package com.hopescrolling.data.article

data class TextRun(val text: String, val url: String? = null)

sealed class ContentItem {
    data class Paragraph(val runs: List<TextRun>) : ContentItem()
    data class Image(val url: String, val altText: String? = null) : ContentItem()
    data class Link(val text: String, val url: String) : ContentItem()
}

data class ArticleContent(
    val title: String,
    val items: List<ContentItem> = emptyList(),
)
