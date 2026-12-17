package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FormatColorText
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AnnotationEntity
import com.example.data.local.ChapterEntity
import com.example.data.repository.ReaderFontFamily
import com.example.data.repository.ReaderSurfaceMode
import com.example.ui.components.HairlineDivider
import com.example.ui.components.buildHighlightedAnnotatedString
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.ReaderSurfacePalette
import com.example.ui.theme.resolveReaderPalette
import com.example.ui.theme.toComposeFontFamily
import com.example.ui.viewmodel.InBookSearchMatch
import com.example.ui.viewmodel.ReaderUiState
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.roundToInt

@Composable
fun ReaderScreen(
    uiState: ReaderUiState,
    appIsDark: Boolean,
    onBack: () -> Unit,
    onToggleChrome: () -> Unit,
    onSelectChapter: (Int) -> Unit,
    onVisibleParagraphChanged: (Int) -> Unit,
    onConsumeScrollTarget: () -> Unit,
    onInBookSearchChange: (String) -> Unit,
    onClearHighlightQuery: () -> Unit,
    onJumpToMatch: (InBookSearchMatch) -> Unit,
    onToggleBookmark: (paragraphIndex: Int, snippet: String) -> Unit,
    onToggleHighlight: (paragraphIndex: Int, quotedText: String) -> Unit,
    onSaveNote: (paragraphIndex: Int, quotedText: String, noteText: String) -> Unit,
    onSetSurfaceMode: (ReaderSurfaceMode) -> Unit,
    onSetFontFamily: (ReaderFontFamily) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetLineHeight: (Float) -> Unit,
    onRestoreOfflineCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = resolveReaderPalette(uiState.preferences.readerSurfaceMode, appIsDark)
    val book = uiState.book
    val currentChapter = uiState.currentChapter

    var showChapterSheet by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var showTypographySheet by remember { mutableStateOf(false) }
    var activeParagraphAction by remember { mutableStateOf<Pair<Int, String>?>(null) }

    val listState = rememberLazyListState()

    // Scroll to target paragraph when jumping from bookmark, search match, or chapter switch
    LaunchedEffect(uiState.scrollTarget?.nonce, uiState.currentChapterIndex) {
        val target = uiState.scrollTarget
        if (target != null && uiState.currentParagraphs.isNotEmpty()) {
            // +1 for the chapter header item at index 0
            val itemIndex = (target.paragraphIndex + 1).coerceIn(0, uiState.currentParagraphs.size)
            listState.scrollToItem(itemIndex)
            onConsumeScrollTarget()
        }
    }

    // Track scroll position to auto-save reading progress
    LaunchedEffect(listState, uiState.currentChapterIndex) {
        @Suppress("OPT_IN_USAGE")
        snapshotFlow { (listState.firstVisibleItemIndex - 1).coerceAtLeast(0) }
            .distinctUntilChanged()
            .debounce(350L)
            .collect { paragraphIdx ->
                onVisibleParagraphChanged(paragraphIdx)
            }
    }

    val topVisibleParagraphIndex by remember {
        derivedStateOf {
            (listState.firstVisibleItemIndex - 1).coerceAtLeast(0)
        }
    }

    val isTopParagraphBookmarked by remember(
        uiState.bookmarks,
        uiState.currentChapterIndex,
        topVisibleParagraphIndex
    ) {
        derivedStateOf {
            uiState.bookmarks.any {
                it.chapterIndex == uiState.currentChapterIndex &&
                    it.paragraphIndex == topVisibleParagraphIndex
            }
        }
    }

    val annotationsByParagraph = remember(uiState.annotations, uiState.currentChapterIndex) {
        uiState.annotations
            .filter { it.chapterIndex == uiState.currentChapterIndex }
            .associateBy { it.paragraphIndex }
    }

    val bookmarkedParagraphs = remember(uiState.bookmarks, uiState.currentChapterIndex) {
        uiState.bookmarks
            .filter { it.chapterIndex == uiState.currentChapterIndex }
            .map { it.paragraphIndex }
            .toSet()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        if (book != null && uiState.preferences.offlineModeEnabled && !book.isOfflineCached) {
            // Offline guard state if user disabled offline cache for this book
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudOff,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Volume removed from offline cache",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Offline Mode is active. Restore this classic from the bundled archive to continue reading.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(onClick = onRestoreOfflineCopy) {
                    Text("Restore Offline Copy")
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onBack) {
                    Text("Back to Library")
                }
            }
            return@Box
        }

        // Main Distraction-Free Reading Canvas
        val readingFontFamily = uiState.preferences.fontFamily.toComposeFontFamily()
        val fontSizeSp = uiState.preferences.fontSizeSp.sp
        val lineHeightSp = (uiState.preferences.fontSizeSp * uiState.preferences.lineHeightMultiplier).sp

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggleChrome
                ),
            contentPadding = PaddingValues(
                start = 24.dp,
                end = 24.dp,
                top = 92.dp,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Chapter Header
            item(key = "chapter_header_${uiState.currentChapterIndex}") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "${book?.title?.uppercase() ?: ""} · CH. ${uiState.currentChapterIndex + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = currentChapter?.title ?: "",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = NewsreaderFontFamily
                        ),
                        color = palette.textPrimary
                    )
                    if (uiState.activeHighlightQuery.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            onClick = onClearHighlightQuery,
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.divider),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Search: “${uiState.activeHighlightQuery}”",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textPrimary
                                )
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search highlight",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(palette.divider)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            // Chapter Paragraphs
            itemsIndexed(
                items = uiState.currentParagraphs,
                key = { idx, _ -> "p_${uiState.currentChapterIndex}_$idx" }
            ) { index, paragraph ->
                val annotation = annotationsByParagraph[index]
                val isBookmarked = index in bookmarkedParagraphs
                val isHighlighted = annotation?.isHighlighted == true
                val hasNote = !annotation?.noteText.isNullOrBlank()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isHighlighted) palette.highlightBackground else Color.Transparent
                        )
                        .clickable { activeParagraphAction = index to paragraph }
                        .padding(
                            horizontal = if (isHighlighted) 10.dp else 0.dp,
                            vertical = if (isHighlighted) 8.dp else 2.dp
                        )
                        .testTag("reader_paragraph_$index")
                ) {
                    val formattedText = buildHighlightedAnnotatedString(
                        fullText = paragraph,
                        query = uiState.activeHighlightQuery,
                        highlightBackground = palette.searchMatchBackground,
                        highlightTextColor = palette.textPrimary
                    )
                    Text(
                        text = formattedText,
                        fontFamily = readingFontFamily,
                        fontSize = fontSizeSp,
                        lineHeight = lineHeightSp,
                        color = palette.textPrimary
                    )

                    if (isBookmarked || hasNote) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isBookmarked) {
                                Icon(
                                    imageVector = Icons.Filled.Bookmark,
                                    contentDescription = "Bookmarked paragraph",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            if (hasNote) {
                                Text(
                                    text = "Note: ${annotation?.noteText}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontStyle = FontStyle.Italic
                                    ),
                                    color = palette.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Chapter Navigation Footer
            if (uiState.chapters.isNotEmpty()) {
                item(key = "chapter_footer_${uiState.currentChapterIndex}") {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(palette.divider)
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (uiState.currentChapterIndex > 0) {
                            OutlinedButton(
                                onClick = { onSelectChapter(uiState.currentChapterIndex - 1) },
                                border = BorderStroke(1.dp, palette.divider),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("reader_prev_chapter_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Previous",
                                    color = palette.textPrimary,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        if (uiState.currentChapterIndex < uiState.chapters.lastIndex) {
                            Button(
                                onClick = { onSelectChapter(uiState.currentChapterIndex + 1) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.textPrimary,
                                    contentColor = palette.background
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("reader_next_chapter_button")
                            ) {
                                Text(
                                    text = "Next Chapter",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Floating Reader Toolbar
        AnimatedVisibility(
            visible = uiState.isChromeVisible,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = palette.surface.copy(alpha = 0.96f),
                border = BorderStroke(0.5.dp, palette.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("reader_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Exit reader",
                            tint = palette.textPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = book?.title ?: "",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentChapter?.title ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { showSearchSheet = true },
                        modifier = Modifier.testTag("reader_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search inside book",
                            tint = palette.textPrimary
                        )
                    }
                    IconButton(
                        onClick = {
                            val snippet = uiState.currentParagraphs
                                .getOrNull(topVisibleParagraphIndex)
                                ?: currentChapter?.title
                                ?: ""
                            onToggleBookmark(topVisibleParagraphIndex, snippet)
                        },
                        modifier = Modifier.testTag("reader_bookmark_button")
                    ) {
                        Icon(
                            imageVector = if (isTopParagraphBookmarked) {
                                Icons.Filled.Bookmark
                            } else {
                                Icons.Outlined.BookmarkBorder
                            },
                            contentDescription = if (isTopParagraphBookmarked) "Remove bookmark" else "Bookmark chapter",
                            tint = palette.textPrimary
                        )
                    }
                }
            }
        }

        // Bottom Floating Reader Toolbar
        AnimatedVisibility(
            visible = uiState.isChromeVisible,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val totalCh = uiState.chapters.size.coerceAtLeast(1)
            val progressPct = ((book?.progressPercent ?: 0f) * 100f).roundToInt()

            Surface(
                color = palette.surface.copy(alpha = 0.96f),
                border = BorderStroke(0.5.dp, palette.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { (book?.progressPercent ?: 0f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        color = palette.textPrimary,
                        trackColor = palette.divider
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { showChapterSheet = true },
                            modifier = Modifier.testTag("reader_chapters_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.List,
                                contentDescription = "Chapter index",
                                tint = palette.textPrimary
                            )
                        }

                        Text(
                            text = "CH ${uiState.currentChapterIndex + 1}/$totalCh · $progressPct% · ${uiState.preferences.fontSizeSp.roundToInt()}PT",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )

                        IconButton(
                            onClick = { showTypographySheet = true },
                            modifier = Modifier.testTag("reader_typography_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FormatColorText,
                                contentDescription = "Typography and theme settings",
                                tint = palette.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    // 1. Chapter Index Sheet
    if (showChapterSheet) {
        ChapterIndexSheet(
            chapters = uiState.chapters,
            currentChapterIndex = uiState.currentChapterIndex,
            onSelectChapter = { idx ->
                showChapterSheet = false
                onSelectChapter(idx)
            },
            onDismiss = { showChapterSheet = false }
        )
    }

    // 2. In-Book Full-Text Search Sheet
    if (showSearchSheet) {
        InBookSearchSheet(
            query = uiState.inBookSearchQuery,
            matches = uiState.inBookSearchMatches,
            onQueryChange = onInBookSearchChange,
            onSelectMatch = { match ->
                showSearchSheet = false
                onJumpToMatch(match)
            },
            onDismiss = { showSearchSheet = false }
        )
    }

    // 3. Typography & Theme Sheet (Light / Dark / Sepia + Font Family + Size + Spacing)
    if (showTypographySheet) {
        TypographySettingsSheet(
            surfaceMode = uiState.preferences.readerSurfaceMode,
            fontFamily = uiState.preferences.fontFamily,
            fontSizeSp = uiState.preferences.fontSizeSp,
            lineHeightMultiplier = uiState.preferences.lineHeightMultiplier,
            onSetSurfaceMode = onSetSurfaceMode,
            onSetFontFamily = onSetFontFamily,
            onSetFontSize = onSetFontSize,
            onSetLineHeight = onSetLineHeight,
            onDismiss = { showTypographySheet = false }
        )
    }

    // 4. Paragraph Highlight / Note / Bookmark Action Sheet
    activeParagraphAction?.let { (pIndex, pText) ->
        val existingAnnotation = annotationsByParagraph[pIndex]
        val isBookmarked = pIndex in bookmarkedParagraphs
        ParagraphAnnotationSheet(
            paragraphText = pText,
            isBookmarked = isBookmarked,
            existingAnnotation = existingAnnotation,
            onToggleBookmark = { onToggleBookmark(pIndex, pText) },
            onToggleHighlight = { onToggleHighlight(pIndex, pText) },
            onSaveNote = { note ->
                onSaveNote(pIndex, pText, note)
                activeParagraphAction = null
            },
            onDismiss = { activeParagraphAction = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChapterIndexSheet(
    chapters: List<ChapterEntity>,
    currentChapterIndex: Int,
    onSelectChapter: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "CHAPTER INDEX",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(chapters, key = { it.id }) { chapter ->
                    val isCurrent = chapter.chapterIndex == currentChapterIndex
                    Surface(
                        onClick = { onSelectChapter(chapter.chapterIndex) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sheet_chapter_${chapter.chapterIndex}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CHAPTER ${chapter.chapterIndex + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCurrent) {
                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Text(
                                    text = chapter.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCurrent) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                            if (isCurrent) {
                                Text(
                                    text = "READING",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InBookSearchSheet(
    query: String,
    matches: List<InBookSearchMatch>,
    onQueryChange: (String) -> Unit,
    onSelectMatch: (InBookSearchMatch) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "IN-BOOK SEARCH",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_book_hint),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("in_book_search_input")
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (query.trim().length < 2) {
                Text(
                    text = "Type at least 2 characters to search across all chapters.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else if (matches.isEmpty()) {
                Text(
                    text = "No matching passages found in this book.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                Text(
                    text = "${matches.size} PASSAGES FOUND",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = matches,
                        key = { "${it.chapterIndex}_${it.paragraphIndex}" }
                    ) { match ->
                        Surface(
                            onClick = { onSelectMatch(match) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = match.chapterTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = buildHighlightedAnnotatedString(
                                        fullText = match.snippet,
                                        query = query,
                                        highlightBackground = MaterialTheme.colorScheme.primaryContainer,
                                        highlightTextColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypographySettingsSheet(
    surfaceMode: ReaderSurfaceMode,
    fontFamily: ReaderFontFamily,
    fontSizeSp: Float,
    lineHeightMultiplier: Float,
    onSetSurfaceMode: (ReaderSurfaceMode) -> Unit,
    onSetFontFamily: (ReaderFontFamily) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetLineHeight: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "TYPOGRAPHY & SURFACE",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Surface Theme (Auto / Light / Dark / Sepia)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Reading Theme", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReaderSurfaceMode.entries.forEach { mode ->
                        val selected = surfaceMode == mode
                        val swatchColor = when (mode) {
                            ReaderSurfaceMode.MATCH_APP -> MaterialTheme.colorScheme.surfaceVariant
                            ReaderSurfaceMode.LIGHT -> Color(0xFFFFFFFF)
                            ReaderSurfaceMode.DARK -> Color(0xFF141416)
                            ReaderSurfaceMode.SEPIA -> Color(0xFFF5EFE6)
                        }
                        val swatchText = when (mode) {
                            ReaderSurfaceMode.MATCH_APP -> MaterialTheme.colorScheme.onSurface
                            ReaderSurfaceMode.LIGHT -> Color(0xFF141414)
                            ReaderSurfaceMode.DARK -> Color(0xFFF4F4F5)
                            ReaderSurfaceMode.SEPIA -> Color(0xFF2C221E)
                        }
                        Surface(
                            onClick = { onSetSurfaceMode(mode) },
                            shape = RoundedCornerShape(10.dp),
                            color = swatchColor,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("reader_theme_${mode.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = swatchText
                                )
                            }
                        }
                    }
                }
            }

            HairlineDivider()

            // Font Family
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Typeface", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReaderFontFamily.entries.forEach { family ->
                        val selected = fontFamily == family
                        Surface(
                            onClick = { onSetFontFamily(family) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("reader_font_${family.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = family.label,
                                    fontFamily = family.toComposeFontFamily(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Font Size
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Font Size", style = MaterialTheme.typography.titleSmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onSetFontSize((fontSizeSp - 1f).coerceAtLeast(14f)) },
                            modifier = Modifier.testTag("font_size_decrease")
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = "Decrease font size")
                        }
                        Text(
                            text = "${fontSizeSp.roundToInt()} sp",
                            style = MaterialTheme.typography.labelMedium
                        )
                        IconButton(
                            onClick = { onSetFontSize((fontSizeSp + 1f).coerceAtMost(26f)) },
                            modifier = Modifier.testTag("font_size_increase")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Increase font size")
                        }
                    }
                }
                Slider(
                    value = fontSizeSp,
                    onValueChange = onSetFontSize,
                    valueRange = 14f..26f
                )
            }

            // Line Spacing
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Line Spacing", style = MaterialTheme.typography.titleSmall)
                val presets = listOf(1.35f to "Tight", 1.60f to "Balanced", 1.85f to "Airy")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { (value, label) ->
                        val selected = kotlin.math.abs(lineHeightMultiplier - value) < 0.1f
                        Surface(
                            onClick = { onSetLineHeight(value) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("line_spacing_${label.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ParagraphAnnotationSheet(
    paragraphText: String,
    isBookmarked: Boolean,
    existingAnnotation: AnnotationEntity?,
    onToggleBookmark: () -> Unit,
    onToggleHighlight: () -> Unit,
    onSaveNote: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var noteDraft by remember(existingAnnotation) {
        mutableStateOf(existingAnnotation?.noteText ?: "")
    }
    val isHighlighted = existingAnnotation?.isHighlighted == true

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "PASSAGE TOOLS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "“$paragraphText”",
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleHighlight,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("paragraph_highlight_button")
                ) {
                    Text(if (isHighlighted) "Unhighlight" else "Highlight")
                }
                OutlinedButton(
                    onClick = onToggleBookmark,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("paragraph_bookmark_button")
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBookmarked) "Bookmarked" else "Bookmark")
                }
            }

            OutlinedTextField(
                value = noteDraft,
                onValueChange = { noteDraft = it },
                label = { Text("Reading Note") },
                placeholder = { Text("Write a reflection on this passage…") },
                leadingIcon = {
                    Icon(Icons.Outlined.EditNote, contentDescription = null)
                },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("paragraph_note_input")
            )

            Button(
                onClick = { onSaveNote(noteDraft) },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("paragraph_save_note_button")
            ) {
                Text("Save Note", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
