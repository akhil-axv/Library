package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.BookDetailScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.theme.FolioTheme
import com.example.ui.theme.isAppDarkTheme
import com.example.ui.viewmodel.BookDetailViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ReaderViewModel

object FolioRoutes {
    const val LIBRARY = "library"
    const val NOTES = "notes"
    const val DETAIL = "detail/{bookId}"
    const val READER = "reader/{bookId}?chapter={chapter}&paragraph={paragraph}"

    fun detail(bookId: String) = "detail/$bookId"

    fun reader(bookId: String, chapterIndex: Int? = null, paragraphIndex: Int? = null): String {
        val ch = chapterIndex ?: -1
        val p = paragraphIndex ?: -1
        return "reader/$bookId?chapter=$ch&paragraph=$p"
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FolioRootApp()
        }
    }
}

@Composable
fun FolioRootApp() {
    val context = LocalContext.current
    val app = context.applicationContext as FolioApplication
    val mainViewModel: MainViewModel = viewModel(
        factory = MainViewModel.Factory(app.libraryRepository, app.preferencesRepository)
    )

    val preferences by mainViewModel.preferences.collectAsStateWithLifecycle()
    val libraryState by mainViewModel.libraryUiState.collectAsStateWithLifecycle()
    val notesState by mainViewModel.notesUiState.collectAsStateWithLifecycle()

    val isDark = isAppDarkTheme(preferences.appThemeMode)
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute == FolioRoutes.LIBRARY || currentRoute == FolioRoutes.NOTES

    FolioTheme(themeMode = preferences.appThemeMode) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = if (showBottomBar) {
                WindowInsets(0, 0, 0, 0)
            } else {
                WindowInsets(0, 0, 0, 0)
            },
            bottomBar = {
                if (showBottomBar) {
                    Column {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            val librarySelected = currentRoute == FolioRoutes.LIBRARY
                            NavigationBarItem(
                                selected = librarySelected,
                                onClick = {
                                    navController.navigate(FolioRoutes.LIBRARY) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (librarySelected) {
                                            Icons.Filled.MenuBook
                                        } else {
                                            Icons.Outlined.MenuBook
                                        },
                                        contentDescription = stringResource(R.string.tab_library)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.tab_library),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_library_tab")
                            )

                            val notesSelected = currentRoute == FolioRoutes.NOTES
                            NavigationBarItem(
                                selected = notesSelected,
                                onClick = {
                                    navController.navigate(FolioRoutes.NOTES) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (notesSelected) {
                                            Icons.Filled.Bookmarks
                                        } else {
                                            Icons.Outlined.Bookmarks
                                        },
                                        contentDescription = stringResource(R.string.tab_notes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.tab_notes),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_notes_tab")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = FolioRoutes.LIBRARY,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(FolioRoutes.LIBRARY) {
                    LibraryScreen(
                        uiState = libraryState,
                        isDarkTheme = isDark,
                        offlineModeEnabled = preferences.offlineModeEnabled,
                        onSearchQueryChange = mainViewModel::onSearchQueryChange,
                        onGenreSelected = mainViewModel::onGenreSelected,
                        onToggleTheme = { mainViewModel.toggleLightDarkMode(isDark) },
                        onSetOfflineMode = mainViewModel::setOfflineMode,
                        onToggleBookOfflineCached = mainViewModel::toggleBookOfflineCached,
                        onCacheAllOffline = mainViewModel::cacheAllBooksOffline,
                        onOpenBookDetail = { bookId ->
                            navController.navigate(FolioRoutes.detail(bookId))
                        },
                        onOpenReader = { bookId, ch, p ->
                            navController.navigate(FolioRoutes.reader(bookId, ch, p))
                        },
                        modifier = Modifier
                            .padding(innerPadding)
                            .statusBarsPadding()
                    )
                }

                composable(FolioRoutes.NOTES) {
                    NotesScreen(
                        uiState = notesState,
                        isDarkTheme = isDark,
                        onToggleTheme = { mainViewModel.toggleLightDarkMode(isDark) },
                        onSearchQueryChange = mainViewModel::onNotesSearchQueryChange,
                        onFilterSelected = mainViewModel::onNotesFilterSelected,
                        onOpenReader = { bookId, ch, p ->
                            navController.navigate(FolioRoutes.reader(bookId, ch, p))
                        },
                        onDeleteBookmark = mainViewModel::deleteBookmark,
                        onDeleteAnnotation = mainViewModel::deleteAnnotation,
                        onUpdateNote = mainViewModel::updateAnnotationNote,
                        modifier = Modifier
                            .padding(innerPadding)
                            .statusBarsPadding()
                    )
                }

                composable(
                    route = FolioRoutes.DETAIL,
                    arguments = listOf(navArgument("bookId") { type = NavType.StringType })
                ) { entry ->
                    val bookId = entry.arguments?.getString("bookId") ?: return@composable
                    val detailViewModel: BookDetailViewModel = viewModel(
                        key = "detail_$bookId",
                        factory = BookDetailViewModel.Factory(bookId, app.libraryRepository)
                    )
                    val detailState by detailViewModel.uiState.collectAsStateWithLifecycle()

                    BookDetailScreen(
                        uiState = detailState,
                        onBack = { navController.popBackStack() },
                        onToggleOfflineCached = detailViewModel::setOfflineCached,
                        onOpenReader = { ch, p ->
                            navController.navigate(FolioRoutes.reader(bookId, ch, p))
                        }
                    )
                }

                composable(
                    route = FolioRoutes.READER,
                    arguments = listOf(
                        navArgument("bookId") { type = NavType.StringType },
                        navArgument("chapter") {
                            type = NavType.IntType
                            defaultValue = -1
                        },
                        navArgument("paragraph") {
                            type = NavType.IntType
                            defaultValue = -1
                        }
                    )
                ) { entry ->
                    val bookId = entry.arguments?.getString("bookId") ?: return@composable
                    val chArg = entry.arguments?.getInt("chapter")?.takeIf { it >= 0 }
                    val pArg = entry.arguments?.getInt("paragraph")?.takeIf { it >= 0 }
                    val readerViewModel: ReaderViewModel = viewModel(
                        key = "reader_${bookId}_${chArg}_${pArg}",
                        factory = ReaderViewModel.Factory(
                            bookId = bookId,
                            initialChapterIndex = chArg,
                            initialParagraphIndex = pArg,
                            libraryRepository = app.libraryRepository,
                            preferencesRepository = app.preferencesRepository
                        )
                    )
                    val readerState by readerViewModel.uiState.collectAsStateWithLifecycle()

                    ReaderScreen(
                        uiState = readerState,
                        appIsDark = isDark,
                        onBack = { navController.popBackStack() },
                        onToggleChrome = readerViewModel::toggleChrome,
                        onSelectChapter = { idx -> readerViewModel.selectChapter(idx, 0) },
                        onVisibleParagraphChanged = readerViewModel::onVisibleParagraphChanged,
                        onConsumeScrollTarget = readerViewModel::consumeScrollTarget,
                        onInBookSearchChange = readerViewModel::onInBookSearchChange,
                        onClearHighlightQuery = readerViewModel::clearActiveHighlightQuery,
                        onJumpToMatch = readerViewModel::jumpToSearchMatch,
                        onToggleBookmark = readerViewModel::toggleBookmark,
                        onToggleHighlight = readerViewModel::toggleHighlight,
                        onSaveNote = readerViewModel::saveNote,
                        onSetSurfaceMode = readerViewModel::setReaderSurface,
                        onSetFontFamily = readerViewModel::setFontFamily,
                        onSetFontSize = readerViewModel::setFontSize,
                        onSetLineHeight = readerViewModel::setLineHeight,
                        onRestoreOfflineCopy = { readerViewModel.setOfflineCached(true) }
                    )
                }
            }
        }
    }
}
