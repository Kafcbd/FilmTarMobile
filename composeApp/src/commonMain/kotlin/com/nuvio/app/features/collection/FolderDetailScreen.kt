package com.nuvio.app.features.collection

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Surface
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import com.nuvio.app.features.catalog.CatalogTarget
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.FilterChip
import com.nuvio.app.core.ui.NuvioLoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.nuvio.app.core.ui.NuvioPosterCard
import com.nuvio.app.core.ui.posterCardClickable
import com.nuvio.app.core.ui.NuvioPosterShape
import com.nuvio.app.core.ui.NuvioScreenHeader
import com.nuvio.app.core.ui.nuvioSafeBottomPadding
import com.nuvio.app.core.ui.withDuplicateSafeLazyKeys
import com.nuvio.app.features.home.HomeCatalogSection
import com.nuvio.app.features.home.MetaPreview
import com.nuvio.app.features.home.forKidsProfile
import com.nuvio.app.features.profiles.ProfileRepository
import com.nuvio.app.features.library.LocalLibraryMembershipLookup
import com.nuvio.app.features.home.PosterShape
import com.nuvio.app.features.home.canOpenCatalog
import com.nuvio.app.features.home.stableKey
import com.nuvio.app.features.home.components.HomeCatalogRowSection
import com.nuvio.app.features.watched.WatchedRepository
import com.nuvio.app.features.watching.application.WatchingState
import com.nuvio.app.navigation.LocalUseNativeNavigation
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.collections_folder_empty_items
import nuvio.composeapp.generated.resources.collections_folder_not_found
import nuvio.composeapp.generated.resources.collections_tab_all
import org.jetbrains.compose.resources.stringResource

private val FolderCoverHeight = 176.dp

@Composable
fun FolderDetailScreen(
    onBack: () -> Unit,
    onCatalogClick: (HomeCatalogSection) -> Unit,
    onPosterClick: (MetaPreview) -> Unit,
    onPosterLongClick: ((MetaPreview) -> Unit)? = null,
) {
    val uiState by FolderDetailRepository.uiState.collectAsState()
    val watchedUiState by remember {
        WatchedRepository.ensureLoaded()
        WatchedRepository.uiState
    }.collectAsState()
    val folder = uiState.folder
    val useNativeNavigation = LocalUseNativeNavigation.current
    val isStreamingProviderPage = folder?.id?.startsWith("filmtar-streaming-") == true
    val coverImageUrl = folder?.coverImageUrl?.takeIf { it.isNotBlank() }?.takeUnless { isStreamingProviderPage }
    val providerLogoPath = when (folder?.id) {
        "filmtar-streaming-netflix" -> "files/netflix.svg"
        "filmtar-streaming-max" -> "files/hbomax.svg"
        "filmtar-streaming-disney" -> "files/disneyplus.svg"
        "filmtar-streaming-prime" -> "files/primevideo.svg"
        "filmtar-streaming-skyshowtime" -> "files/skyshowtime.svg"
        "filmtar-streaming-appletv" -> "files/appletv.svg"
        else -> null
    }
    var providerLogoUri by remember(folder?.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(providerLogoPath) {
        providerLogoUri = providerLogoPath?.let { Res.getUri(it) }
    }
    val density = LocalDensity.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val maxHeroHeightPx = with(density) { FolderCoverHeight.toPx() }
    var heroHeightPx by remember(coverImageUrl, maxHeroHeightPx) {
        mutableFloatStateOf(if (coverImageUrl != null) maxHeroHeightPx else 0f)
    }

    val heroScrollConnection = remember(coverImageUrl, maxHeroHeightPx) {
        object : NestedScrollConnection {
            fun consumeHeroDelta(deltaY: Float): Float {
                if (coverImageUrl == null || deltaY == 0f) return 0f
                val previousHeight = heroHeightPx
                val nextHeight = (previousHeight + deltaY).coerceIn(0f, maxHeroHeightPx)
                heroHeightPx = nextHeight
                return nextHeight - previousHeight
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y >= 0f) return Offset.Zero
                return Offset(x = 0f, y = consumeHeroDelta(available.y))
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y <= 0f) return Offset.Zero
                return Offset(x = 0f, y = consumeHeroDelta(available.y))
            }
        }
    }

    val heroHeight = with(density) { heroHeightPx.toDp() }
    val heroCollapseFraction = if (coverImageUrl == null || maxHeroHeightPx == 0f) {
        1f
    } else {
        1f - (heroHeightPx / maxHeroHeightPx)
    }
    val contentModifier = if (coverImageUrl != null) Modifier.nestedScroll(heroScrollConnection) else Modifier
    val pageBackground = if (isStreamingProviderPage) Color(0xFF0B0B0D) else {
        if (folder?.coverBackgroundColorHex.equals("#000000", ignoreCase = true)) Color.Black
        else MaterialTheme.colorScheme.background
    }

    Column(
        modifier = Modifier.fillMaxSize().background(pageBackground),
    ) {
        if (isStreamingProviderPage) {
            Spacer(Modifier.height(statusBarTop))
            StreamingProviderTopBar(
                title = folder?.title ?: uiState.collectionTitle,
                logoUri = providerLogoUri,
                onBack = onBack,
            )
        } else {
            if (coverImageUrl != null && heroHeight > 0.dp) {
                FolderCoverImage(
                    imageUrl = coverImageUrl,
                    title = folder?.title.orEmpty(),
                    blackBackground = folder?.coverBackgroundColorHex.equals("#000000", ignoreCase = true),
                    modifier = Modifier.height(heroHeight),
                )
            }
            if (!useNativeNavigation) {
                NuvioScreenHeader(
                    title = folder?.title ?: uiState.collectionTitle,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    includeStatusBarPadding = coverImageUrl == null,
                    topPadding = if (coverImageUrl != null) statusBarTop * heroCollapseFraction else null,
                    onBack = onBack,
                )
            }
        }

        if (folder == null && !uiState.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(Res.string.collections_folder_not_found),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Column
        }

        when (uiState.viewMode) {
            FolderViewMode.TABBED_GRID -> TabbedGridContent(
                uiState = uiState,
                watchedKeys = watchedUiState.watchedKeys,
                modifier = Modifier.weight(1f).then(contentModifier),
                onTabSelected = { FolderDetailRepository.selectTab(it) },
                onPosterClick = onPosterClick,
                onPosterLongClick = onPosterLongClick,
            )
            FolderViewMode.ROWS, FolderViewMode.FOLLOW_LAYOUT -> RowsContent(
                uiState = uiState,
                watchedKeys = watchedUiState.watchedKeys,
                modifier = Modifier.weight(1f).then(contentModifier),
                onCatalogClick = onCatalogClick,
                onPosterClick = onPosterClick,
                onPosterLongClick = onPosterLongClick,
            )
        }
    }
}

@Composable
private fun StreamingProviderTopBar(
    title: String,
    logoUri: String?,
    onBack: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth().height(56.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "←",
                color = Color.White,
                fontSize = 30.sp,
                modifier = Modifier.clickable(onClick = onBack),
            )
        }
        if (logoUri != null) {
            AsyncImage(
                model = logoUri,
                contentDescription = "$title logó",
                modifier = Modifier.height(32.dp).widthIn(max = 112.dp),
                contentScale = ContentScale.Fit,
            )
        } else {
            Text(
                text = title,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        Text(
            text = "ⓘ",
            color = Color(0xFFBDBDC4),
            fontSize = 21.sp,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 18.dp),
        )
    }
}

@Composable
private fun FolderCoverImage(
    imageUrl: String,
    title: String,
    blackBackground: Boolean = false,
    modifier: Modifier = Modifier,
) {
    AsyncImage(
        model = imageUrl,
        contentDescription = title,
        modifier = modifier
            .fillMaxWidth()
            .height(FolderCoverHeight)
            .background(if (blackBackground) Color.Black else Color.Transparent),
        contentScale = if (blackBackground) ContentScale.Fit else ContentScale.Crop,
    )
}

@Composable
private fun TabbedGridContent(
    uiState: FolderDetailUiState,
    watchedKeys: Set<String>,
    modifier: Modifier = Modifier,
    onTabSelected: (Int) -> Unit,
    onPosterClick: (MetaPreview) -> Unit,
    onPosterLongClick: ((MetaPreview) -> Unit)?,
) {
    val gridState = rememberLazyGridState()

    LaunchedEffect(gridState, uiState.selectedTabIndex, uiState.selectedTabCanLoadMore, uiState.selectedTabIsLoadingMore) {
        snapshotFlow { gridState.layoutInfo }
            .map { layoutInfo ->
                val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                lastVisible >= layoutInfo.totalItemsCount - 6
            }
            .distinctUntilChanged()
            .filter { it && uiState.selectedTabCanLoadMore && !uiState.selectedTabIsLoadingMore }
            .collect {
                FolderDetailRepository.loadMoreSelectedTab()
            }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (uiState.tabs.size > 1) {
            CompositionLocalProvider(LocalRippleConfiguration provides null) {
                ScrollableTabRow(
                    selectedTabIndex = uiState.selectedTabIndex,
                    modifier = Modifier.fillMaxWidth(),
                    edgePadding = 16.dp,
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    divider = {},
                ) {
                    uiState.tabs.forEachIndexed { index, tab ->
                        Tab(
                            selected = index == uiState.selectedTabIndex,
                            onClick = { onTabSelected(index) },
                            text = {
                                Text(
                                    text = if (tab.isAllTab) {
                                        stringResource(Res.string.collections_tab_all)
                                    } else {
                                        tab.label
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val selectedTab = uiState.tabs.getOrNull(uiState.selectedTabIndex)
        if (selectedTab == null) return

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val columns = remember(maxWidth) { folderDetailGridColumnsForWidth(maxWidth) }

            when {
                selectedTab.isLoading && selectedTab.items.isEmpty() -> LoadingIndicator()
                selectedTab.error != null && selectedTab.items.isEmpty() -> ErrorMessage(selectedTab.error)
                selectedTab.items.isEmpty() -> EmptyMessage()
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = nuvioSafeBottomPadding(18.dp),
                        ),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(
                            items = selectedTab.items.withDuplicateSafeLazyKeys { item -> item.stableKey() },
                            key = { item -> item.lazyKey },
                        ) { keyedItem ->
                            val item = keyedItem.value
                            NuvioPosterCard(
                                title = item.name,
                                imageUrl = item.poster,
                                fallbackImageUrl = item.rawPosterUrl,
                                shape = NuvioPosterShape.Poster,
                                detailLine = item.releaseInfo,
                                isWatched = WatchingState.isPosterWatched(
                                    watchedKeys = watchedKeys,
                                    item = item,
                                ),
                                isInLibrary = LocalLibraryMembershipLookup.current.contains(item.id, item.type),
                                onClick = { onPosterClick(item) },
                                onLongClick = onPosterLongClick?.let { { it(item) } },
                            )
                        }

                        if (uiState.selectedTabIsLoadingMore) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                PaginationLoadingFooter()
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
private fun RowsContent(
    uiState: FolderDetailUiState,
    watchedKeys: Set<String>,
    modifier: Modifier = Modifier,
    onCatalogClick: (HomeCatalogSection) -> Unit,
    onPosterClick: (MetaPreview) -> Unit,
    onPosterLongClick: ((MetaPreview) -> Unit)?,
) {
    val allSections = FolderDetailRepository.getCatalogSectionsForRows()
    val activeProfile by ProfileRepository.state.collectAsState()
    val isKidsProfile = activeProfile.activeProfile?.isKidsProfile == true
    val isStreamingProviderPage = uiState.folder?.id?.startsWith("filmtar-streaming-") == true
    if (!isStreamingProviderPage) {
        LegacyFolderRows(
            uiState = uiState,
            watchedKeys = watchedKeys,
            modifier = modifier,
            onCatalogClick = onCatalogClick,
            onPosterClick = onPosterClick,
            onPosterLongClick = onPosterLongClick,
        )
        return
    }

    var mediaFilter by remember(uiState.folder?.id) { mutableStateOf("all") }
    var selectedGenre by remember(uiState.folder?.id) { mutableStateOf<String?>(null) }
    var showGenreSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val safeSections = if (isKidsProfile) {
        allSections.mapNotNull { section ->
            val catalogId = (section.target as? CatalogTarget.Addon)?.catalogId
            val safeItems = section.items.forKidsProfile(catalogId)
            section.copy(items = safeItems, availableItemCount = safeItems.size)
                .takeIf { safeItems.isNotEmpty() }
        }
    } else allSections
    val typedSections = safeSections.filter { section ->
        when (mediaFilter) {
            "movie" -> section.target.contentType == "movie"
            "series" -> section.target.contentType == "series"
            else -> true
        }
    }
    val visibleSections = typedSections.filter { section ->
        selectedGenre == null || streamingCatalogId(section).contains("-${selectedGenre}-")
    }

    if (uiState.isLoading && allSections.isEmpty()) {
        LoadingIndicator()
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StreamingFilterCapsule("Mind", mediaFilter == "all") { mediaFilter = "all"; selectedGenre = null }
            StreamingFilterCapsule("Filmek", mediaFilter == "movie") { mediaFilter = "movie" }
            StreamingFilterCapsule("Sorozatok", mediaFilter == "series") { mediaFilter = "series" }
            StreamingFilterCapsule("Kategóriák  ▾", false) { showGenreSheet = true }
            selectedGenre?.let { slug ->
                val label = streamingGenres.firstOrNull { it.first == slug }?.second ?: slug
                StreamingFilterCapsule("× $label", true) { selectedGenre = null }
            }
        }

        if (visibleSections.isEmpty() && !uiState.isLoading) {
            EmptyMessage()
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = nuvioSafeBottomPadding(20.dp)),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                if (selectedGenre != null) {
                    items(visibleSections, key = { it.key }) { section ->
                        StreamingShelf(
                            title = section.title,
                            section = section,
                            entries = section.items,
                            mode = StreamingShelfMode.Popular,
                            onViewAll = { onCatalogClick(section) },
                            onPosterClick = onPosterClick,
                            onPosterLongClick = onPosterLongClick,
                        )
                    }
                } else {
                    val topMovies = typedSections.firstOrNull { streamingCatalogId(it).endsWith("top-movies") }
                    val topSeries = typedSections.firstOrNull { streamingCatalogId(it).endsWith("top-series") }
                    val newMovies = typedSections.firstOrNull { streamingCatalogId(it).endsWith("new-movies") }
                    val newSeries = typedSections.firstOrNull { streamingCatalogId(it).endsWith("new-series") }
                    val popularMovies = typedSections.firstOrNull { streamingCatalogId(it).endsWith("popular-movies") }
                    val popularSeries = typedSections.firstOrNull { streamingCatalogId(it).endsWith("popular-series") }
                    if (mediaFilter != "series" && topMovies != null) item { StreamingShelf("Top 10 film", topMovies, topMovies.items.take(10), StreamingShelfMode.TopTen, { onCatalogClick(topMovies) }, onPosterClick, onPosterLongClick) }
                    if (mediaFilter != "movie" && topSeries != null) item { StreamingShelf("Top 10 sorozat", topSeries, topSeries.items.take(10), StreamingShelfMode.TopTen, { onCatalogClick(topSeries) }, onPosterClick, onPosterLongClick) }
                    if (mediaFilter != "series" && newMovies != null) item { StreamingShelf("Új filmek", newMovies, newMovies.items, StreamingShelfMode.New, { onCatalogClick(newMovies) }, onPosterClick, onPosterLongClick) }
                    if (mediaFilter != "movie" && newSeries != null) item { StreamingShelf("Új sorozatok", newSeries, newSeries.items, StreamingShelfMode.New, { onCatalogClick(newSeries) }, onPosterClick, onPosterLongClick) }
                    if (mediaFilter != "series" && popularMovies != null) item { StreamingShelf("Népszerű filmek", popularMovies, popularMovies.items, StreamingShelfMode.Popular, { onCatalogClick(popularMovies) }, onPosterClick, onPosterLongClick) }
                    if (mediaFilter != "movie" && popularSeries != null) item { StreamingShelf("Népszerű sorozatok", popularSeries, popularSeries.items, StreamingShelfMode.Popular, { onCatalogClick(popularSeries) }, onPosterClick, onPosterLongClick) }
                    item {
                        StreamingGenreTiles(
                            onGenreClick = { slug ->
                                val match = typedSections.firstOrNull { streamingCatalogId(it).contains("-${slug}-") }
                                if (match != null) onCatalogClick(match) else selectedGenre = slug
                            },
                        )
                    }
                }
            }
        }
    }

    if (showGenreSheet) {
        ModalBottomSheet(
            onDismissRequest = { showGenreSheet = false },
            sheetState = sheetState,
            containerColor = Color(0xFF17171B),
            contentColor = Color.White,
            dragHandle = { androidx.compose.material3.BottomSheetDefaults.DragHandle(color = Color(0xFF777780)) },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Kategóriák", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                streamingGenres.forEach { (slug, label) ->
                    Surface(
                        onClick = {
                            selectedGenre = slug
                            showGenreSheet = false
                        },
                        color = if (selectedGenre == slug) Color(0xFF303038) else Color(0xFF222228),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(label, color = Color.White, modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LegacyFolderRows(
    uiState: FolderDetailUiState,
    watchedKeys: Set<String>,
    modifier: Modifier,
    onCatalogClick: (HomeCatalogSection) -> Unit,
    onPosterClick: (MetaPreview) -> Unit,
    onPosterLongClick: ((MetaPreview) -> Unit)?,
) {
    val sections = FolderDetailRepository.getCatalogSectionsForRows()
    if (uiState.isLoading && sections.isEmpty()) {
        LoadingIndicator()
        return
    }
    if (sections.isEmpty()) {
        EmptyMessage()
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = nuvioSafeBottomPadding(18.dp)),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(sections.withDuplicateSafeLazyKeys { it.key }, key = { it.lazyKey }) { keyed ->
            val section = keyed.value
            HomeCatalogRowSection(
                section = section,
                entries = section.items.take(18),
                onViewAllClick = if (section.canOpenCatalog(18)) ({ onCatalogClick(section) }) else null,
                watchedKeys = watchedKeys,
                onPosterClick = onPosterClick,
                onPosterLongClick = onPosterLongClick,
            )
        }
    }
}

private enum class StreamingShelfMode { TopTen, New, Popular }

private val streamingGenres = listOf(
    "action" to "Akció",
    "comedy" to "Vígjáték",
    "drama" to "Dráma",
    "scifi" to "Sci-fi",
    "thriller" to "Thriller",
    "horror" to "Horror",
    "fantasy" to "Fantasy",
    "family" to "Családi",
    "animation" to "Animáció",
)

private fun streamingCatalogId(section: HomeCatalogSection): String =
    (section.target as? CatalogTarget.Addon)?.catalogId.orEmpty()

@Composable
private fun StreamingFilterCapsule(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) Color.White else Color(0xFF1E1E22),
        border = if (selected) null else BorderStroke(1.dp, Color(0xFF33333A),
        ),
    ) {
        Box(
            modifier = Modifier.height(36.dp).defaultMinSize(minWidth = 56.dp).padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                color = if (selected) Color.Black else Color(0xFFE7E7EB),
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun StreamingShelf(
    title: String,
    section: HomeCatalogSection,
    entries: List<MetaPreview>,
    mode: StreamingShelfMode,
    onViewAll: () -> Unit,
    onPosterClick: (MetaPreview) -> Unit,
    onPosterLongClick: ((MetaPreview) -> Unit)?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text("›", color = Color(0xFFBDBDC4), fontSize = 28.sp, modifier = Modifier.clickable(onClick = onViewAll))
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(entries.withDuplicateSafeLazyKeys { it.stableKey() }, key = { it.lazyKey }) { keyed ->
                val item = keyed.value
                StreamingPosterTile(
                    item = item,
                    mode = mode,
                    rank = if (mode == StreamingShelfMode.TopTen) entries.indexOf(item) + 1 else null,
                    onClick = { onPosterClick(item) },
                    onLongClick = onPosterLongClick?.let { { it(item) } },
                )
            }
        }
    }
}

@Composable
private fun StreamingPosterTile(
    item: MetaPreview,
    mode: StreamingShelfMode,
    rank: Int?,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    val width = 112.dp
    Column(
        modifier = Modifier.width(width),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f)) {
            AsyncImage(
                model = item.poster ?: item.rawPosterUrl,
                contentDescription = item.name,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(if (mode == StreamingShelfMode.TopTen) 12.dp else 10.dp))
                    .posterCardClickable(onClick = onClick, onLongClick = onLongClick),
                contentScale = ContentScale.Crop,
            )
            if (mode == StreamingShelfMode.New) {
                Surface(
                    color = Color(0xFFE50914),
                    shape = RoundedCornerShape(5.dp),
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                ) {
                    Text("ÚJ", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                }
            }
            if (mode == StreamingShelfMode.TopTen && rank != null) {
                Text(
                    text = rank.toString(),
                    modifier = Modifier.align(Alignment.BottomStart).offset(x = (-7).dp, y = 9.dp),
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 78.sp,
                        fontWeight = FontWeight.Thin,
                        drawStyle = Stroke(width = 2.2f),
                    ),
                )
            }
        }
        if (mode == StreamingShelfMode.Popular) {
            Text(
                item.name,
                color = Color.White,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StreamingGenreTiles(
    onGenreClick: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Kategóriák", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 16.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(streamingGenres, key = { it.first }) { (slug, label) ->
                Surface(
                    onClick = { onGenreClick(slug) },
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1C1C21),
                    border = BorderStroke(1.dp, Color(0xFF2E2E35)),
                    modifier = Modifier.width(128.dp).height(56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(label.uppercase(), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun PaginationLoadingFooter() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        NuvioLoadingIndicator(
            modifier = Modifier.size(28.dp),
        )
    }
}

private fun folderDetailGridColumnsForWidth(screenWidth: Dp): Int =
    when {
        screenWidth >= 1400.dp -> 7
        screenWidth >= 1200.dp -> 6
        screenWidth >= 1000.dp -> 5
        screenWidth >= 840.dp -> 4
        else -> 3
    }

@Composable
private fun LoadingIndicator() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        NuvioLoadingIndicator(
            modifier = Modifier.size(32.dp),
        )
    }
}

@Composable
private fun ErrorMessage(error: String) {
    Box(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = error,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun EmptyMessage() {
    Box(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(Res.string.collections_folder_empty_items),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

private fun PosterShape.toNuvioPosterShape(): NuvioPosterShape =
    when (this) {
        PosterShape.Poster -> NuvioPosterShape.Poster
        PosterShape.Square -> NuvioPosterShape.Square
        PosterShape.Landscape -> NuvioPosterShape.Landscape
    }
