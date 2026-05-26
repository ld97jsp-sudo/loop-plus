package com.example.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.local.IptvFavoriteEntity
import com.example.data.model.*
import com.example.ui.viewmodel.IptvViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: IptvViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentTab by viewModel.currentTab.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    
    val liveCategories by viewModel.liveCategories.collectAsState()
    val vodCategories by viewModel.vodCategories.collectAsState()
    val seriesCategories by viewModel.seriesCategories.collectAsState()
    
    val selectedLiveCategory by viewModel.selectedLiveCategory.collectAsState()
    val selectedVodCategory by viewModel.selectedVodCategory.collectAsState()
    val selectedSeriesCategory by viewModel.selectedSeriesCategory.collectAsState()

    val filteredList by viewModel.filteredStreamsAndSeries.collectAsState()
    val loadingStreams by viewModel.loadingStreams.collectAsState()
    val errorStreams by viewModel.errorStreams.collectAsState()

    val seriesDetails by viewModel.activeSeriesDetails.collectAsState()
    val currentPlayingUrl by viewModel.currentPlayingUrl.collectAsState()
    val currentPlayingTitle by viewModel.currentPlayingTitle.collectAsState()
    val favorites by viewModel.favorites.collectAsState()

    var showSeriesSheet by remember { mutableStateOf(false) }
    var clickedSeriesName by remember { mutableStateOf("") }
    var showMovieDetailDialog by remember { mutableStateOf<XtreamStream?>(null) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        if (currentPlayingUrl != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                VideoPlayerView(
                    url = currentPlayingUrl!!,
                    title = currentPlayingTitle ?: "بث مباشر",
                    onClose = { viewModel.closePlayer() }
                )
            }
        } else {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_loop_logo),
                                    contentDescription = "Logo",
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, Color(0xFFFF5722).copy(alpha = 0.8f), CircleShape)
                                )
                                Column {
                                    Text(
                                        "Loop Live",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White
                                    )
                                    Text(
                                        "منصة البث الذكي المتكاملة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        },
                        actions = {
                            // Telegram channels info link
                            IconButton(
                                onClick = {
                                    try {
                                        val telegramIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/jdj_q"))
                                        context.startActivity(telegramIntent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "لم نتمكن من فتح تيليجرام!", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Send,
                                    contentDescription = "قناة تلغرام الدعم",
                                    tint = Color(0xFF29B6F6)
                                )
                            }

                            // Refreshes channels data
                            IconButton(onClick = { viewModel.loadDashboardData() }) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "تحديث البيانات",
                                    tint = Color.White
                                )
                            }

                            // Secure application logout configuration
                            IconButton(onClick = { viewModel.logout() }) {
                                Icon(
                                    imageVector = Icons.Default.Logout,
                                    contentDescription = "تسجيل الخروج",
                                    tint = Color(0xFFFF5252)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color(0xFF0C0A14),
                            titleContentColor = Color.White
                        ),
                        modifier = Modifier.statusBarsPadding()
                    )
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = Color(0xFF0C0A14),
                        tonalElevation = 8.dp,
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(20.dp))
                    ) {
                        listOf(
                            Triple(0, Icons.Default.Tv, "قنوات بث"),
                            Triple(1, Icons.Default.Movie, "أفلام ومقاطع"),
                            Triple(2, Icons.Default.VideoLibrary, "مسلسلات ومواسم"),
                            Triple(3, Icons.Default.Settings, "إعدادات")
                        ).forEach { (tabId, icon, label) ->
                            val selected = currentTab == tabId
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.setTab(tabId) },
                                icon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.sp
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = Color(0xFFFF5722),
                                    indicatorColor = Color(0xFFFF5722),
                                    unselectedIconColor = Color.White.copy(alpha = 0.35f),
                                    unselectedTextColor = Color.White.copy(alpha = 0.35f)
                                )
                            )
                        }
                    }
                },
                containerColor = Color(0xFF08060D)
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        // Gradient atmospheric behind background layout
                        .drawBehind {
                            drawRect(
                                Brush.radialGradient(
                                    colors = listOf(Color(0xFF1E142F).copy(alpha = 0.45f), Color(0xFF08060D)),
                                    radius = size.minDimension * 0.85f
                                )
                            )
                        }
                ) {
                    if (currentTab == 3) {
                        SettingsScreen(viewModel = viewModel)
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            
                            // 1. HORIZONTAL PREMIUM DESIGN CATEGORIES PILLS SLIDER
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF0C0A14))
                            ) {
                                val itemsList = when (currentTab) {
                                    0 -> liveCategories
                                    1 -> vodCategories
                                    else -> seriesCategories
                                }
                                
                                val activeSelection = when (currentTab) {
                                    0 -> selectedLiveCategory
                                    1 -> selectedVodCategory
                                    else -> selectedSeriesCategory
                                }

                                items(itemsList) { cat ->
                                    val isSelected = activeSelection?.categoryId == cat.categoryId
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isSelected) Brush.horizontalGradient(listOf(Color(0xFFFF5722), Color(0xFFE040FB)))
                                                else Brush.linearGradient(listOf(Color(0xFF1C1A29), Color(0xFF151320)))
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (isSelected) Color.White.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.05f),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                when (currentTab) {
                                                    0 -> viewModel.selectLiveCategory(cat)
                                                    1 -> viewModel.selectVodCategory(cat)
                                                    2 -> viewModel.selectSeriesCategory(cat)
                                                }
                                            }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = cat.categoryName,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.65f)
                                        )
                                    }
                                }
                            }

                            // 2. SEARCH BAR OUTLINED GLOW FIELD
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { viewModel.search(it) },
                                placeholder = { Text("ابحث عن أي قناة، فيلم، أو مسلسل...", color = Color.White.copy(alpha = 0.35f), fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.Default.Search, "Search", tint = Color.White.copy(alpha = 0.4f), modifier = Modifier.size(20.dp)) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.search("") }) {
                                            Icon(Icons.Default.Clear, "Clear", tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFFFF5722),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.08f),
                                    focusedContainerColor = Color(0xFF0F0E17),
                                    unfocusedContainerColor = Color(0xFF0C0A14),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            )

                            // 3. CONTENTS FEED CONTAINER
                            if (loadingStreams) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = Color(0xFFFF5722))
                                }
                            } else if (errorStreams != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .weight(1f)
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF161423)),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.WifiOff,
                                                contentDescription = null,
                                                tint = Color.Red.copy(alpha = 0.7f),
                                                modifier = Modifier.size(48.dp)
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(
                                                text = errorStreams ?: "",
                                                color = Color.White,
                                                textAlign = TextAlign.Center,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            Spacer(modifier = Modifier.height(14.dp))
                                            Button(
                                                onClick = { viewModel.loadDashboardData() },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5722))
                                            ) {
                                                Text("إعادة المحاولة", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            } else if (filteredList.isEmpty()) {
                                // NO FAKE CHANNELS SHOWED - BEAUTIFULLY STYLED REAL EMPTY ILLUSTRATION
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(24.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(90.dp)
                                                .background(Color(0xFF161423), shape = CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.VideoLibrary,
                                                contentDescription = "Empty",
                                                tint = Color.White.copy(alpha = 0.15f),
                                                modifier = Modifier.size(44.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Text(
                                            "لا يوجد محتوى في هذه القائمة الفعالة",
                                            color = Color.White,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        )
                                        Text(
                                            "لم يُدرج مزود IPTV محتوى حقيقي متوفر لهذا التصنيف حالياً. لا ندرج أي قنوات وهمية لضمان مصداقية الأداء والاستقرار.",
                                            color = Color.White.copy(alpha = 0.45f),
                                            style = MaterialTheme.typography.bodySmall,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .padding(top = 8.dp)
                                                .widthIn(max = 280.dp)
                                        )
                                    }
                                }
                            } else {
                                // GRIDS LIST RESPONSIVE STYLING
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(if (currentTab == 0) 3 else 2),
                                    contentPadding = PaddingValues(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .weight(1f)
                                ) {
                                    items(filteredList) { item ->
                                        if (item is XtreamStream) {
                                            val isLive = viewModel.isStreamLive(item)
                                            StreamGridCard(
                                                stream = item,
                                                isFav = favorites.any { it.streamId == item.getSafeStreamId().toString() && it.type == if (isLive) "live" else "movie" },
                                                isLive = isLive,
                                                onToggleFav = {
                                                    val type = if (isLive) "live" else "movie"
                                                    viewModel.toggleFavorite(
                                                        type = type,
                                                        streamId = item.getSafeStreamId().toString(),
                                                        name = item.name ?: "",
                                                        icon = item.streamIcon ?: "",
                                                        categoryId = item.categoryId ?: ""
                                                    )
                                                },
                                                onClick = {
                                                    if (isLive) {
                                                        viewModel.playLiveChannel(item)
                                                    } else {
                                                        showMovieDetailDialog = item
                                                    }
                                                }
                                            )
                                        } else if (item is XtreamSeries) {
                                            SeriesGridCard(
                                                series = item,
                                                isFav = favorites.any { it.streamId == item.getSafeSeriesId().toString() && it.type == "series" },
                                                onToggleFav = {
                                                    viewModel.toggleFavorite(
                                                        type = "series",
                                                        streamId = item.getSafeSeriesId().toString(),
                                                        name = item.name ?: "",
                                                        icon = item.cover ?: "",
                                                        categoryId = item.categoryId ?: ""
                                                    )
                                                },
                                                onClick = {
                                                    clickedSeriesName = item.name ?: "مسلسل"
                                                    viewModel.selectSeriesAndLoadDetails(item)
                                                    showSeriesSheet = true
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. SEASONS / EPISODES SHEET DETAIL DESIGN (LOCK TO RETRIVED DATA)
                if (showSeriesSheet && seriesDetails != null) {
                    SeriesDetailBottomSheet(
                        seriesName = clickedSeriesName,
                        details = seriesDetails!!,
                        onEpisodeClick = { episode ->
                            viewModel.playSeriesEpisode(episode)
                        },
                        onClose = {
                            showSeriesSheet = false
                        }
                    )
                }

                // 5. MOVIES DETAIL DIALOG (LOCK TO RETRIVED DATA)
                if (showMovieDetailDialog != null) {
                    val m = showMovieDetailDialog!!
                    val isFav = favorites.any { it.streamId == m.getSafeStreamId().toString() && it.type == "movie" }
                    MovieDetailDialog(
                        movie = m,
                        isFav = isFav,
                        onToggleFav = {
                            viewModel.toggleFavorite(
                                type = "movie",
                                streamId = m.getSafeStreamId().toString(),
                                name = m.name ?: "",
                                icon = m.streamIcon ?: "",
                                categoryId = m.categoryId ?: ""
                            )
                        },
                        onPlayClick = {
                            viewModel.playMovie(m)
                        },
                        onClose = {
                            showMovieDetailDialog = null
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun StreamGridCard(
    stream: XtreamStream,
    isFav: Boolean,
    isLive: Boolean,
    onToggleFav: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF13111B)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(14.dp))
            .clickable { onClick() }
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            // Async Image Poster Loading
            if (!stream.streamIcon.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(stream.streamIcon)
                        .crossfade(true)
                        .build(),
                    placeholder = painterResource(id = R.drawable.ic_loop_logo),
                    error = painterResource(id = R.drawable.ic_loop_logo),
                    contentDescription = stream.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF2C1E4A), Color(0xFF13111B))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isLive) Icons.Default.Tv else Icons.Default.Movie,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.15f),
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            // Favorites Top Start Button Badge Overlay
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp)
                    .background(Color.Black.copy(alpha = 0.65f), shape = RoundedCornerShape(8.dp))
                    .clickable { onToggleFav() }
                    .padding(6.dp)
            ) {
                Icon(
                    imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Fav",
                    tint = if (isFav) Color.Red else Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }

            // High Contrast overlay label top end
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .background(
                        if (isLive) Color(0xFF4CAF50).copy(alpha = 0.9f)
                        else Color(0xFF0288D1).copy(alpha = 0.9f),
                        shape = RoundedCornerShape(6.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (isLive) "مباشر" else "فيلم",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    fontSize = 9.sp
                )
            }
        }

        Text(
            text = stream.name ?: "بث مباشر",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun SeriesGridCard(
    series: XtreamSeries,
    isFav: Boolean,
    onToggleFav: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF13111B)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(14.dp))
            .clickable { onClick() }
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(0.72f)) {
            if (!series.cover.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(series.cover)
                        .crossfade(true)
                        .build(),
                    placeholder = painterResource(id = R.drawable.ic_loop_logo),
                    error = painterResource(id = R.drawable.ic_loop_logo),
                    contentDescription = series.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF3B1E4A), Color(0xFF13111B))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.VideoLibrary,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.15f),
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            // Bookmarks Favorites icon Button Badge Overlay
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp)
                    .background(Color.Black.copy(alpha = 0.65f), shape = RoundedCornerShape(8.dp))
                    .clickable { onToggleFav() }
                    .padding(6.dp)
            ) {
                Icon(
                    imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Fav",
                    tint = if (isFav) Color.Red else Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .background(
                        Color(0xFF8E24AA).copy(alpha = 0.9f),
                        shape = RoundedCornerShape(6.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "مسلسل",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    fontSize = 9.sp
                )
            }
        }

        Text(
            text = series.name ?: "مسلسل",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun SeriesDetailBottomSheet(
    seriesName: String,
    details: XtreamSeriesInfoResponse,
    onEpisodeClick: (XtreamEpisode) -> Unit,
    onClose: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onClose) {
                Text("إغلاق النافذة", color = Color(0xFFFF5722), fontWeight = FontWeight.Bold)
            }
        },
        title = {
            Text(
                seriesName,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Right
            )
        },
        text = {
            var selectedSeasonNum by remember { mutableIntStateOf(1) }
            
            val mappedKey = remember(details, selectedSeasonNum) {
                details.episodes?.keys?.find { it == selectedSeasonNum.toString() || it.toIntOrNull() == selectedSeasonNum }
            }
            val listEpisodes = if (mappedKey != null) details.episodes?.get(mappedKey) ?: emptyList() 
                               else details.episodes?.values?.firstOrNull() ?: emptyList()

            Column(modifier = Modifier.fillMaxWidth().height(420.dp)) {
                val seasonsList = remember(details) {
                    if (!details.seasons.isNullOrEmpty()) {
                        details.seasons
                    } else if (!details.episodes.isNullOrEmpty()) {
                        details.episodes.keys.mapNotNull { k ->
                            k.toIntOrNull()?.let { num ->
                                XtreamSeason(name = "الموسم $num", seasonNumber = num)
                            }
                        }.sortedBy { it.seasonNumber }
                    } else {
                        listOf(XtreamSeason(name = "الموسم 1", seasonNumber = 1))
                    }
                }
                
                // Show Season selectors
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(seasonsList) { s ->
                        val num = s.seasonNumber ?: 1
                        val isSelected = selectedSeasonNum == num
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) Color(0xFFFF5722) else Color(0xFF1C1A29))
                                .clickable { selectedSeasonNum = num }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = s.name ?: "الموسم $num",
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                Divider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(bottom = 12.dp))

                if (listEpisodes.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("عفواً، لا توجد حلقات متاحة لهذا الموسم!", color = Color.White.copy(alpha = 0.5f))
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(listEpisodes) { ep ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF1C1A29))
                                    .clickable {
                                        onEpisodeClick(ep)
                                        onClose()
                                    }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayCircle,
                                    contentDescription = "Play",
                                    tint = Color(0xFFFF5722),
                                    modifier = Modifier.size(34.dp)
                                )
                                Column {
                                    Text(
                                        text = "الحلقة ${ep.getSafeEpisodeNum()}: ${ep.title ?: "بدون عنوان"}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    val dur = ep.info?.duration
                                    if (!dur.isNullOrBlank()) {
                                        Text(
                                            text = "المدة الزمنية: $dur دقيقة ⏱️",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.5f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        containerColor = Color(0xFF0F0E17),
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
fun MovieDetailDialog(
    movie: XtreamStream,
    isFav: Boolean,
    onToggleFav: () -> Unit,
    onPlayClick: () -> Unit,
    onClose: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onClose) {
                Text("رجوع", color = Color(0xFFFF5722), fontWeight = FontWeight.Bold)
            }
        },
        title = {
            Text(
                movie.name ?: "تفاصيل الفيلم",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Right
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .size(150.dp, 210.dp)
                        .padding(bottom = 16.dp)
                ) {
                    if (!movie.streamIcon.isNullOrBlank()) {
                        AsyncImage(
// Large Poster Cover view
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(movie.streamIcon)
                                .crossfade(true)
                                .build(),
                            placeholder = painterResource(id = R.drawable.ic_loop_logo),
                            error = painterResource(id = R.drawable.ic_loop_logo),
                            contentDescription = movie.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF2C1E4A), Color(0xFF13111B))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Movie,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.15f),
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onPlayClick()
                            onClose()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5722)),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Play", modifier = Modifier.padding(end = 4.dp))
                        Text("تشغيل الفيلم المباشر", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }

                    OutlinedButton(
                        onClick = onToggleFav,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Fav",
                            tint = if (isFav) Color.Red else Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1C1A29), shape = RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("النوع البنيوي:", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.5f))
                        Text("فيلم سينمائي 🎬", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("امتداد التشغيل:", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.5f))
                        Text(if (movie.containerExtension.isNullOrBlank()) "mp4" else movie.containerExtension, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("رمز المعرّف السيرفر:", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.5f))
                        Text(movie.getSafeStreamId().toString(), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    }
                }
            }
        },
        containerColor = Color(0xFF0F0E17),
        shape = RoundedCornerShape(24.dp)
    )
}
