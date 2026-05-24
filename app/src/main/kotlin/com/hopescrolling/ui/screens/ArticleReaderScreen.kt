package com.hopescrolling.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.hopescrolling.data.article.ContentItem
import com.hopescrolling.data.article.TextRun
import com.hopescrolling.ui.theme.Spacing

@Composable
fun ArticleReaderScreen(viewModel: ArticleReaderViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("reader_screen"),
    ) {
        when (val state = uiState) {
            is ArticleReaderUiState.Loading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(modifier = Modifier.testTag("reader_loading"))
            }

            is ArticleReaderUiState.Success -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Text(
                    text = state.content.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("reader_title"),
                )
                // Local vars reset to 0 each composition pass — safe, not captured across recompositions.
                var imageCount = 0
                var paraCount = 0
                var linkCount = 0
                state.content.items.forEach { item ->
                    when (item) {
                        is ContentItem.Image -> ArticleImage(item = item, imageIndex = imageCount++)
                        is ContentItem.Paragraph -> Text(
                            text = runsToAnnotatedString(item.runs, MaterialTheme.colorScheme.primary),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("reader_paragraph_${paraCount++}"),
                        )
                        // ContentItem.Link uses openInBrowser (Activity intent), not LocalUriHandler
                        is ContentItem.Link -> TextButton(
                            onClick = { openInBrowser(context, item.url) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reader_link_${linkCount++}"),
                        ) {
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            is ArticleReaderUiState.Error -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(Spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reader_error"),
                )
                TextButton(
                    onClick = { viewModel.retry() },
                    modifier = Modifier.testTag("reader_retry"),
                ) {
                    Text("Retry")
                }
                TextButton(
                    onClick = { viewModel.openInBrowser(context) },
                    modifier = Modifier.testTag("reader_open_in_browser"),
                ) {
                    Text("Open in browser")
                }
            }
        }
    }
}

@Composable
private fun ArticleImage(item: ContentItem.Image, imageIndex: Int) {
    var hasError by remember(item.url) { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 1.dp)
            .semantics(mergeDescendants = true) { testTag = "reader_image_$imageIndex" },
    ) {
        if (hasError) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.small,
                    )
                    .padding(Spacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Icon(
                    imageVector = Icons.Outlined.BrokenImage,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                    text = item.altText ?: "Image unavailable",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            AsyncImage(
                model = item.url,
                contentDescription = item.altText,
                modifier = Modifier.fillMaxWidth(),
                onError = { hasError = true },
            )
        }
    }
}

// URL runs dispatch via LinkAnnotation.Url → LocalUriHandler (Compose text layer).
// ContentItem.Link items use openInBrowser() below (Activity intent).
private fun runsToAnnotatedString(runs: List<TextRun>, linkColor: Color): AnnotatedString =
    buildAnnotatedString {
        for (run in runs) {
            if (run.url != null) {
                withLink(LinkAnnotation.Url(run.url, TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)))) {
                    append(run.text)
                }
            } else {
                append(run.text)
            }
        }
    }

private fun openInBrowser(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No browser app found", Toast.LENGTH_SHORT).show()
    }
}
