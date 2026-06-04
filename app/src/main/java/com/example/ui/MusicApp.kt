package com.example.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Comment
import com.example.data.Song
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.CyberPink
import com.example.ui.theme.CyberPurple
import kotlin.math.roundToInt
import kotlin.math.sin

// LRC Lyrics Parser
fun parseLrcLines(lrcText: String): List<Pair<Long, String>> {
    if (lrcText.isBlank()) return emptyList()
    val lines = lrcText.lines()
    val list = mutableListOf<Pair<Long, String>>()
    val regex = Regex("\\[(\\d{2}):(\\d{2})](.*)")
    for (line in lines) {
        val match = regex.find(line)
        if (match != null) {
            val min = match.groupValues[1].toLongOrNull() ?: 0L
            val sec = match.groupValues[2].toLongOrNull() ?: 0L
            val text = match.groupValues[3].trim()
            val timeMs = (min * 60 + sec) * 1000L
            list.add(timeMs to text)
        }
    }
    return list.sortedBy { it.first }
}

@Composable
fun MusicApp(viewModel: MusicViewModel) {
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val context = LocalContext.current
    var displayFullScreenPlayer by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_root"),
        color = MaterialTheme.colorScheme.background
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTabletOrExpanded = maxWidth > 720.dp
            
            // Overall page scaffold with top-level responsive layout
            Row(modifier = Modifier.fillMaxSize()) {
                // Expanded Sidebar Layout (Desktop/Tablet)
                if (isTabletOrExpanded) {
                    SidebarMenu(viewModel = viewModel)
                    VerticalDivider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f))
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Scaffold(
                        bottomBar = {
                            if (!isTabletOrExpanded) {
                                BottomMobileTabs(viewModel = viewModel)
                            }
                        }
                    ) { pad ->
                        val currentTab by viewModel.currentTab.collectAsState()
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(pad)
                        ) {
                            // Unified top header with title and toggles
                            HeaderBar(viewModel = viewModel)

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                // Left main content area
                                Box(
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .fillMaxHeight()
                                ) {
                                    when (currentTab) {
                                        0 -> HomeScreen(viewModel = viewModel)
                                        1 -> ScannerScreen(viewModel = viewModel)
                                        2 -> CommunityScreen(viewModel = viewModel)
                                        3 -> PerformanceStatsScreen(viewModel = viewModel)
                                        4 -> SystemDashboard(viewModel = viewModel)
                                    }
                                }

                                // Right-side integrated lyrics column when screen has ample space
                                if (isTabletOrExpanded) {
                                    Box(
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .fillMaxHeight()
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.4f))
                                            .border(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f)
                                            )
                                    ) {
                                        RightSidebarPlayer(viewModel = viewModel)
                                    }
                                }
                            }

                            // Horizontal playback status pill for mobile layout at the bottom
                            if (!isTabletOrExpanded) {
                                BottomPlayerBar(
                                    viewModel = viewModel,
                                    onOpenFullPlayer = { displayFullScreenPlayer = true }
                                )
                            }
                        }
                    }

                    // Floating desktop lyric window simulator overlay
                    FloatingLyricsOverlay(viewModel = viewModel)
                }
            }

            // Beautiful sliding full-screen player page for mobile layout
            AnimatedVisibility(
                visible = displayFullScreenPlayer,
                enter = slideInVertically(
                    initialOffsetY = { fullHeight -> fullHeight },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ),
                exit = slideOutVertically(
                    targetOffsetY = { fullHeight -> fullHeight },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                )
            ) {
                FullPagePlayerScreen(
                    viewModel = viewModel,
                    onClose = { displayFullScreenPlayer = false }
                )
            }
        }
    }
}

@Composable
fun HeaderBar(viewModel: MusicViewModel) {
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val syncMessage by viewModel.syncMessage.collectAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .statusBarsPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = stringResource(id = R.string.app_name),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = syncMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { viewModel.syncWithCloudflare() },
                modifier = Modifier.testTag("sync_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.CloudSync,
                    contentDescription = "Sync Online",
                    tint = CyberBlue
                )
            }

            IconButton(
                onClick = { viewModel.toggleDarkMode() },
                modifier = Modifier.testTag("theme_btn")
            ) {
                Icon(
                    imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentDescription = "Toggle Theme"
                )
            }
        }
    }
}

// Side selection menu for expanded devices
@Composable
fun SidebarMenu(viewModel: MusicViewModel) {
    val currentTab by viewModel.currentTab.collectAsState()
    val menuItems = listOf(
        Triple(0, Icons.Default.Home, R.string.recommendations),
        Triple(1, Icons.Default.Storage, R.string.local_files),
        Triple(2, Icons.Default.Chat, R.string.community),
        Triple(3, Icons.Default.BarChart, R.string.stats),
        Triple(4, Icons.Default.Settings, R.string.offline_caching)
    )

    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.width(90.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        AsyncImage(
            model = R.drawable.geek_music_logo,
            contentDescription = "App Logo",
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .border(1.5.dp, CyberBlue, CircleShape)
        )
        Spacer(modifier = Modifier.weight(1f))

        menuItems.forEach { (index, icon, labelResId) ->
            NavigationRailItem(
                selected = currentTab == index,
                onClick = { viewModel.setTab(index) },
                icon = { Icon(imageVector = icon, contentDescription = null) },
                label = {
                    Text(
                        text = stringResource(id = labelResId),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier.testTag("side_tab_$index")
            )
        }
        Spacer(modifier = Modifier.weight(1f))
    }
}

// Bottom mobile tabs
@Composable
fun BottomMobileTabs(viewModel: MusicViewModel) {
    val currentTab by viewModel.currentTab.collectAsState()
    val tabs = listOf(
        Triple(0, Icons.Default.Home, R.string.recommendations),
        Triple(1, Icons.Default.Storage, R.string.local_files),
        Triple(2, Icons.Default.Chat, R.string.community),
        Triple(3, Icons.Default.BarChart, R.string.stats),
        Triple(4, Icons.Default.Settings, R.string.offline_caching)
    )

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.navigationBarsPadding()
    ) {
        tabs.forEach { (index, icon, labelId) ->
            NavigationBarItem(
                selected = currentTab == index,
                onClick = { viewModel.setTab(index) },
                icon = { Icon(imageVector = icon, contentDescription = null) },
                label = { Text(stringResource(id = labelId), fontSize = 11.sp) },
                modifier = Modifier.testTag("bottom_tab_$index")
            )
        }
    }
}

@Composable
fun HomeScreen(viewModel: MusicViewModel) {
    val songList by viewModel.songs.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        item {
            // Personalized welcome card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = CyberPurple.copy(alpha = 0.2f)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "GeekAIMusic 智能工作室",
                        style = MaterialTheme.typography.titleMedium,
                        color = CyberBlue,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "专为您打造的赛博朋克极客音乐播放器，搭载 Cloudflare 数据同步并支持实时 LRC 歌词滚动播报。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                }
            }
        }

        item {
            Text(
                text = stringResource(id = R.string.recommendations),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        // Daily recommendation flow
        item {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val recommended = songList.filter { !it.isLocal }
                if (recommended.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .width(220.dp)
                                .height(120.dp)
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("点击云端图标同步最新推荐歌曲", fontSize = 12.sp)
                        }
                    }
                } else {
                    items(items = recommended, key = { it.id }) { song ->
                        Card(
                            modifier = Modifier
                                .width(200.dp)
                                .clickable { viewModel.selectSong(song) }
                                .testTag("recommend_song_${song.id}"),
                            colors = CardDefaults.cardColors(
                                containerColor = if (currentSong?.id == song.id) {
                                    CyberBlue.copy(alpha = 0.15f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                }
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(100.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(CyberPurple, CyberPink)
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = song.title,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = song.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "系统精选曲库",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        if (songList.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("未找到任何歌曲，请点击上方按钮触发扫描本地，或云端同步。", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                }
            }
        } else {
            items(items = songList, key = { it.id }) { song ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (currentSong?.id == song.id) {
                                CyberPurple.copy(alpha = 0.15f)
                            } else {
                                Color.Transparent
                            }
                        )
                        .clickable { viewModel.selectSong(song) }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Small thumbnail
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (song.isLocal) CyberBlue else CyberPink),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (song.isLocal) Icons.Default.Storage else Icons.Default.Cloud,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            fontWeight = FontWeight.SemiBold,
                            color = if (currentSong?.id == song.id) CyberBlue else Color.Unspecified
                        )
                        Text(
                            text = "${song.artist} • ${song.album}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Favorite element
                    IconButton(
                        onClick = { viewModel.toggleFavorite(song) }
                    ) {
                        Icon(
                            imageVector = if (song.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (song.isFavorite) CyberPink else Color.Gray
                        )
                    }

                    // Caching element
                    IconButton(
                        onClick = { viewModel.toggleOfflineCaching(song) }
                    ) {
                        Icon(
                            imageVector = if (song.isCachedOffline) Icons.Default.DownloadDone else Icons.Default.Download,
                            contentDescription = "Offline Download",
                            tint = if (song.isCachedOffline) CyberBlue else Color.Gray
                        )
                    }
                }
            }
        }
    }
}

// Media scanner view
@Composable
fun ScannerScreen(viewModel: MusicViewModel) {
    val isScanning by viewModel.isScanning.collectAsState()
    val songs by viewModel.songs.collectAsState()
    val localCount = songs.count { it.isLocal }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.SettingsVoice,
            contentDescription = null,
            tint = CyberPurple,
            modifier = Modifier.size(80.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "GeekAIMusic 本地媒体扫描器",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "扫描设备物理存储空间，并将您的音频文件与 AI 动态歌词进行智能适配与高精度时间绑定。",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth(0.85f),
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(30.dp))

        if (isScanning) {
            CircularProgressIndicator(color = CyberBlue)
            Spacer(modifier = Modifier.height(8.dp))
            Text("正在扫描手机媒体库节点...", color = CyberBlue, fontSize = 13.sp)
        } else {
            Button(
                onClick = { viewModel.triggerLocalFolderQuery() },
                colors = ButtonDefaults.buttonColors(containerColor = CyberBlue),
                modifier = Modifier.testTag("scan_btn_trigger")
            ) {
                Icon(imageVector = Icons.Default.Search, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(id = R.string.local_scan))
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "媒体扫描器状态统计",
                    fontWeight = FontWeight.Bold,
                    color = CyberBlue
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("已扫描歌曲总数")
                    Text("$localCount 首歌曲", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("媒体检索主目录")
                    Text("/storage/emulated/0/Music", fontSize = 12.sp, color = Color.Gray)
                }
            }
        }
    }
}

// Community view synchronized via Cloudflare KV
@Composable
fun CommunityScreen(viewModel: MusicViewModel) {
    val comments by viewModel.comments.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    var commentInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "GeekAIMusic 全球社区互助板块",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = CyberBlue
        )
        Text(
            text = "在此发表您的听歌感想，所有内容将通过 Cloudflare KV 存储后端进行全球实时同步。",
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Comment Input Form
        if (currentSong == null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberPink.copy(alpha = 0.1f))
            ) {
                Text(
                    text = "请在“每日推荐”中选择一首正在播放的歌，以发布对它的听歌评论。",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = CyberPink
                )
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "关于《${currentSong!!.title}》- ${currentSong!!.artist} 的热评：",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = CyberBlue
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = commentInput,
                        onValueChange = { commentInput = it },
                        placeholder = { Text(stringResource(id = R.string.music_thoughts)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("opinion_input"),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    if (commentInput.isNotBlank()) {
                                        viewModel.postCommunitySentiment(commentInput)
                                        commentInput = ""
                                    }
                                },
                                modifier = Modifier.testTag("submit_opinion_btn")
                            ) {
                                Icon(imageVector = Icons.Default.Send, contentDescription = "发送")
                            }
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (comments.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = CyberPurple)
                    }
                }
            } else {
                items(items = comments) { comment ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("comment_${comment.id}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(CyberPurple),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = comment.username.firstOrNull()?.toString() ?: "G",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = comment.username,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                                Text(
                                    text = "刚刚",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = comment.content,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "关联歌曲: ${comment.songTitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CyberBlue,
                                    fontSize = 11.sp
                                )

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.ThumbUp,
                                        contentDescription = "点赞",
                                        tint = CyberBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = "12", fontSize = 11.sp, color = Color.Gray)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Stats & Visualizer chart elements
@Composable
fun PerformanceStatsScreen(viewModel: MusicViewModel) {
    val songs by viewModel.songs.collectAsState()
    val favoritesCount = songs.count { it.isFavorite }
    val offlineCacheCount = songs.count { it.isCachedOffline }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()) // standard Compose vertical view scrolling
    ) {
        Text(
            text = "GeekAIMusic 听歌数据分析",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = CyberBlue
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Bar Chart drawn directly in Canvas
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "周度听歌活跃指数 (每日滚动 LRC 歌词行数)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    val days = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
                    val heights = listOf(0.4f, 0.7f, 0.3f, 0.9f, 0.85f, 0.5f, 0.2f)

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val barWidth = size.width / (days.size * 2)
                        for (i in days.indices) {
                            val barHeight = size.height * heights[i]
                            val x = i * (barWidth * 2) + barWidth / 2
                            val y = size.height - barHeight

                            // Draw rounded column bar
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(CyberBlue, CyberPurple)
                                ),
                                topLeft = Offset(x, y),
                                size = androidx.compose.ui.geometry.Size(barWidth, barHeight)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日").forEach { day ->
                        Text(day, fontSize = 11.sp, color = Color.Gray, modifier = Modifier.width(36.dp), textAlign = TextAlign.Center)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = CyberBlue.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("极客收藏夹", fontSize = 12.sp, color = Color.Gray)
                    Text("$favoritesCount 首歌曲", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CyberBlue)
                }
            }
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = CyberPink.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("离线缓存库", fontSize = 12.sp, color = Color.Gray)
                    Text("$offlineCacheCount 首歌曲", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CyberPink)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Fulfills Requirement 19: Privacy Compliance validation status checklist
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "数据安全防线与用户隐私合规",
                    fontWeight = FontWeight.Bold,
                    color = CyberBlue,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                ComplianceCheckItem(title = "本地存储检索严格遵守 Android MediaStore API 系统规范", checked = true)
                ComplianceCheckItem(title = "与 Cloudflare 进行云端同步时仅传输单向混淆哈希特征", checked = true)
                ComplianceCheckItem(title = "不获取、不追踪后台 GPS 定位或任何敏感照相机/麦克风权限", checked = true)
                ComplianceCheckItem(title = "支持符合 GDPR 严苛规范的本地 SQLite 一键数据清空擦除技术", checked = true)
            }
        }
    }
}

@Composable
fun ComplianceCheckItem(title: String, checked: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (checked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (checked) CyberBlue else Color.Gray,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = title, fontSize = 12.sp)
    }
}

// System logging, performance debugging, account simulation
@Composable
fun SystemDashboard(viewModel: MusicViewModel) {
    val logs by viewModel.logs.collectAsState()
    val isLoggedIn by viewModel.isLoggedIn.collectAsState()
    val loggedInUser by viewModel.loggedInUser.collectAsState()
    val loginProvider by viewModel.loginProvider.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "GeekAIMusic 系统调测与账户中心",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = CyberBlue
        )
        Text(
            text = "实时系统底层日志回显、极客性能流监控以及第三方授权登录模拟。",
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Auth Simulation Row
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(id = R.string.login_with_social),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (isLoggedIn) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = CyberBlue)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "当前登录身份: ${loggedInUser ?: "GeekAIMaster"} (${loginProvider ?: "未知"})",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Button(
                            onClick = { viewModel.logout() },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("logout_btn")
                        ) {
                            Text("退出登录", fontSize = 11.sp, color = Color.White)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.login("GitHub", "GeekAIMaster") },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberBlue),
                            modifier = Modifier.weight(1f).testTag("github_login_btn")
                        ) {
                            Text("GitHub 极客登录", fontSize = 12.sp)
                        }
                        Button(
                            onClick = { viewModel.login("Google", "G_Dev_Master") },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberPurple),
                            modifier = Modifier.weight(1f).testTag("google_login_btn")
                        ) {
                            Text("Google 账户登录", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // System Event Log
        Text(
            text = "系统底层活跃运行日志 (Active Logs)",
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            ) {
                items(items = logs) { log ->
                    Text(
                        text = log,
                        fontSize = 11.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        color = CyberBlue,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }
    }
}

// Right hand integrated full player card for desktop/tablet layout
@Composable
fun RightSidebarPlayer(viewModel: MusicViewModel) {
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val isGeneratingLyric by viewModel.isGeneratingLyrics.collectAsState()
    val floatingEnabled by viewModel.isDesktopFloatingLyricsEnabled.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "正在播放",
            fontWeight = FontWeight.Bold,
            color = CyberBlue
        )

        if (currentSong == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "从左侧面板或下方标签页中选择一首歌曲，开启赛博光影与 AI 动态歌词的极客音乐探索之旅。",
                    textAlign = TextAlign.Center,
                    color = Color.Gray,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            // Rotating disk visualizer effect
            val infiniteTransition = rememberInfiniteTransition()
            val angle by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(8000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                )
            )

            // Dynamic volume bars simulator
            val soundBarHeight1 by infiniteTransition.animateFloat(
                initialValue = 20f,
                targetValue = 100f,
                animationSpec = infiniteRepeatable(
                    animation = tween(400, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                )
            )
            val soundBarHeight2 by infiniteTransition.animateFloat(
                initialValue = 10f,
                targetValue = 90f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600, easing = EaseInOutCirc),
                    repeatMode = RepeatMode.Reverse
                )
            )

            Box(
                modifier = Modifier
                    .size(160.dp)
                    .graphicsLayer { rotationZ = if (isPlaying) angle else 0f }
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(CyberBlue, CyberPurple)
                        )
                    )
                    .border(4.dp, MaterialTheme.colorScheme.background, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(54.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = currentSong!!.title,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = currentSong!!.artist,
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )

            // Animated Visualizer panel
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val waveFactor = if (isPlaying) 1f else 0f
                repeat(8) { index ->
                    val factorHeight = if (index % 2 == 0) soundBarHeight1 else soundBarHeight2
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .width(4.dp)
                            .height((factorHeight * waveFactor).coerceAtLeast(4f).dp)
                            .background(CyberBlue)
                    )
                }
            }

            // Sync slide progressing
            Slider(
                value = progress.toFloat(),
                onValueChange = { viewModel.updateProgress(it.toLong()) },
                valueRange = 0f..(currentSong!!.duration.toFloat()),
                modifier = Modifier.fillMaxWidth()
            )

            // Integrated Lyrics Screen Column
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                if (isGeneratingLyric) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = CyberBlue)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(stringResource(id = R.string.gemini_generating), fontSize = 11.sp, textAlign = TextAlign.Center)
                    }
                } else {
                    LyricsColumn(lyricText = currentSong!!.lyrics, currentProgress = progress)
                }
            }

            // Controls triggers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.prevTrack() }) {
                    Icon(imageVector = Icons.Default.SkipPrevious, contentDescription = "Previous")
                }
                FilledIconButton(
                    onClick = { viewModel.togglePlay() },
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = CyberBlue)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Toggle Play",
                        tint = Color.Black
                    )
                }
                IconButton(onClick = { viewModel.nextTrack() }) {
                    Icon(imageVector = Icons.Default.SkipNext, contentDescription = "Next")
                }
            }

            // Floating lyrics slider toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(id = R.string.floating_lyrics), fontSize = 12.sp)
                Switch(
                    checked = floatingEnabled,
                    onCheckedChange = { viewModel.toggleDesktopFloatingLyrics() }
                )
            }
        }
    }
}

// Full interactive lyrics column with scroll sync
@Composable
fun LyricsColumn(lyricText: String, currentProgress: Long) {
    val parsedLyrics = remember(lyricText) { parseLrcLines(lyricText) }
    val lazyListState = rememberLazyListState()

    // Find the highlighted active line
    val activeIndex = remember(parsedLyrics, currentProgress) {
        var index = -1
        for (i in parsedLyrics.indices) {
            if (currentProgress >= parsedLyrics[i].first) {
                index = i
            } else {
                break
            }
        }
        index
    }

    // Scroll to the active line index dynamically
    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0 && parsedLyrics.isNotEmpty()) {
            lazyListState.animateScrollToItem(activeIndex)
        }
    }

    if (parsedLyrics.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("暂无 LRC 动感歌词。", color = Color.Gray, fontSize = 12.sp)
        }
    } else {
        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 40.dp)
        ) {
            items(items = parsedLyrics.mapIndexed { index, pair -> Triple(index, pair.first, pair.second) }) { (idx, time, text) ->
                val isHighlighted = idx == activeIndex
                Text(
                    text = text,
                    fontSize = if (isHighlighted) 15.sp else 12.sp,
                    fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal,
                    color = if (isHighlighted) CyberBlue else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                    lineHeight = 18.sp
                )
            }
        }
    }
}

// Bottom compact bar for active playing song (Mobile viewport layout)
@Composable
fun BottomPlayerBar(viewModel: MusicViewModel, onOpenFullPlayer: () -> Unit) {
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()

    if (currentSong != null) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CyberPurple.copy(alpha = 0.2f))
                .border(width = 1.dp, color = CyberBlue.copy(alpha = 0.3f), shape = RoundedCornerShape(12.dp))
                .clickable { onOpenFullPlayer() }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.GraphicEq,
                contentDescription = null,
                tint = CyberBlue,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = currentSong!!.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = currentSong!!.artist,
                    fontSize = 11.sp,
                    color = Color.Gray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = { viewModel.togglePlay() }) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = CyberBlue
                )
            }
        }
    }
}

// Repositionable Floating Lyric Overlay Simulator (DRAGGABLE CAPSULE BUBBLE WITH GESTURES)
@Composable
fun FloatingLyricsOverlay(viewModel: MusicViewModel) {
    val isEnabled by viewModel.isDesktopFloatingLyricsEnabled.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    val progress by viewModel.progress.collectAsState()

    if (isEnabled && currentSong != null) {
        val parsed = remember(currentSong!!.lyrics) { parseLrcLines(currentSong!!.lyrics) }
        val activeText = remember(parsed, progress) {
            var txt = "正在欣赏:《${currentSong!!.title}》"
            for (line in parsed) {
                if (progress >= line.first) {
                    txt = line.second
                } else {
                    break
                }
            }
            txt
        }

        // Keep track of the coordinate offset of the repositionable capsule bubble
        var offsetX by remember { mutableStateOf(20f) }
        var offsetY by remember { mutableStateOf(100f) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {} // consume touch events if needed, or simply non-blocking
        ) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            offsetX += dragAmount.x
                            offsetY += dragAmount.y
                        }
                    }
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.Black.copy(alpha = 0.85f))
                    .border(width = 1.dp, color = CyberBlue, shape = RoundedCornerShape(24.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .widthIn(max = 300.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = "Floating Symbol",
                        tint = CyberPink,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = activeText,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun rememberScrollState(): androidx.compose.foundation.ScrollState {
    return androidx.compose.foundation.rememberScrollState()
}

// FORMAT TIME (mm:ss)
private fun formatDuration(ms: Long): String {
    val totalSecs = ms / 1000
    val mins = totalSecs / 60
    val secs = totalSecs % 60
    return String.format("%02d:%02d", mins, secs)
}

// TURNTABLE (黑胶唱片旋转 CD 盘)
@Composable
fun TurntableCDDisc(
    isPlaying: Boolean,
    songTitle: String,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition()
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Outer Vinyl Matte Plate with Grooves
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = if (isPlaying) angle else 0f }
                .clip(CircleShape)
                .background(Color(0xFF151821))
                .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                .border(6.dp, Color(0xFF10121A), CircleShape)
                .border(24.dp, Color(0xFF1C1E26), CircleShape)
        ) {
            // Draw subtle sound grooves inside
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 1f
                // Grooves circles
                drawCircle(
                    color = Color.White.copy(alpha = 0.05f),
                    radius = size.width * 0.42f,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.04f),
                    radius = size.width * 0.35f,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.04f),
                    radius = size.width * 0.28f,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth)
                )
            }
        }

        // Central Color Art cover
        Box(
            modifier = Modifier
                .fillMaxSize(0.48f)
                .graphicsLayer { rotationZ = if (isPlaying) angle else 0f }
                .clip(CircleShape)
                .background(
                    Brush.sweepGradient(
                        colors = listOf(CyberBlue, CyberPurple, CyberPink, CyberBlue)
                    )
                )
                .border(2.dp, Color(0xFF07080D), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.fillMaxSize(0.4f)
            )
        }

        // Vinyl center hole pinning highlight
        Box(
            modifier = Modifier
                .fillMaxSize(0.08f)
                .clip(CircleShape)
                .background(Color(0xFF07080D))
                .border(2.dp, Color.White.copy(alpha = 0.2f), CircleShape)
        )
    }
}

// LYRICS LOADING SCREEN
@Composable
fun LoadingLyricsSnippet() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(color = CyberBlue)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Gemini 正在全网检索并生成高精度同步歌词...",
            color = CyberBlue,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
    }
}

// LYRIC TEASER IN COMPACT DISK VIEW
@Composable
fun SimpleTeaserLyricsLine(
    lyricText: String,
    currentProgress: Long
) {
    val parsed = remember(lyricText) { parseLrcLines(lyricText) }
    val activeText = remember(parsed, currentProgress) {
        var currentLine = ""
        var nextLine = ""
        for (i in parsed.indices) {
            if (currentProgress >= parsed[i].first) {
                currentLine = parsed[i].second
                nextLine = if (i + 1 < parsed.size) parsed[i + 1].second else ""
            } else {
                break
            }
        }
        if (currentLine.isBlank() && parsed.isNotEmpty()) {
            currentLine = parsed.first().second
            nextLine = if (parsed.size > 1) parsed[1].second else ""
        }
        currentLine to nextLine
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = activeText.first,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = CyberBlue,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        if (activeText.second.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = activeText.second,
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.5f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// HIGH-FIDELITY AUTOMATED LYRICS COLUMN
@Composable
fun DynamicLrcLyricsColumn(
    lyricText: String,
    currentProgress: Long,
    activeColor: Color = CyberBlue,
    inactiveColor: Color = Color.White.copy(alpha = 0.4f),
    fontSizeCenter: androidx.compose.ui.unit.TextUnit = 18.sp,
    fontSizeSide: androidx.compose.ui.unit.TextUnit = 14.sp
) {
    val parsedLyrics = remember(lyricText) { parseLrcLines(lyricText) }
    val lazyListState = rememberLazyListState()

    val activeIndex = remember(parsedLyrics, currentProgress) {
        var index = -1
        for (i in parsedLyrics.indices) {
            if (currentProgress >= parsedLyrics[i].first) {
                index = i
            } else {
                break
            }
        }
        index
    }

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0 && parsedLyrics.isNotEmpty()) {
            lazyListState.animateScrollToItem(activeIndex)
        }
    }

    if (parsedLyrics.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "暂无可支持的 LRC 动感歌词文件。\n点击右上角 ✨ 星星使用 Gemini AI 自动补全！",
                color = Color.LightGray.copy(alpha = 0.5f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )
        }
    } else {
        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 120.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items(
                items = parsedLyrics.mapIndexed { index, pair -> Triple(index, pair.first, pair.second) },
                key = { it.first }
            ) { (idx, time, text) ->
                val isHighlighted = idx == activeIndex
                Text(
                    text = text,
                    fontSize = if (isHighlighted) fontSizeCenter else fontSizeSide,
                    fontWeight = if (isHighlighted) FontWeight.ExtraBold else FontWeight.Medium,
                    color = if (isHighlighted) activeColor else inactiveColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = if (isHighlighted) 1.0f else {
                                val dist = kotlin.math.abs(idx - activeIndex)
                                (1.0f - (dist * 0.15f)).coerceAtLeast(0.15f)
                            }
                        },
                    lineHeight = 26.sp
                )
            }
        }
    }
}

// FULL-PAGE DETAILED MAINSTREAM PLAYER SCREEN
@Composable
fun FullPagePlayerScreen(
    viewModel: MusicViewModel,
    onClose: () -> Unit
) {
    val songs by viewModel.songs.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val isGeneratingLyric by viewModel.isGeneratingLyrics.collectAsState()
    val floatingEnabled by viewModel.isDesktopFloatingLyricsEnabled.collectAsState()
    val context = LocalContext.current
    
    var showOnlyLyricsOnCompact by remember { mutableStateOf(false) }

    if (currentSong == null) {
        onClose()
        return
    }

    val initialPage = remember(currentSong, songs) {
        val idx = songs.indexOfFirst { it.id == currentSong?.id }
        if (idx != -1) idx else 0
    }

    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { songs.size }
    )

    // Sync from ViewModel updates (Click next/prev, or track play finish)
    LaunchedEffect(currentSong, songs) {
        val targetIdx = songs.indexOfFirst { it.id == currentSong?.id }
        if (targetIdx != -1 && targetIdx != pagerState.currentPage) {
            pagerState.animateScrollToPage(targetIdx)
        }
    }

    // Sync from user manual slides
    LaunchedEffect(pagerState.currentPage, pagerState.isScrollInProgress) {
        if (!pagerState.isScrollInProgress) {
            if (songs.isNotEmpty() && pagerState.currentPage < songs.size) {
                val targetSong = songs[pagerState.currentPage]
                if (targetSong.id != currentSong?.id) {
                    viewModel.selectSong(targetSong)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF08090E))
    ) {
        // Immersive Blur atmosphere
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val brush = Brush.radialGradient(
                        colors = listOf(
                            CyberPurple.copy(alpha = 0.35f),
                            CyberBlue.copy(alpha = 0.3f),
                            CyberPink.copy(alpha = 0.15f),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, size.height / 3f),
                        radius = size.width * 1.3f
                    )
                    drawRect(brush = brush)
                }
        )
        
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // HEADER BAR
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "收起",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
                
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "极致音乐体验展",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.LightGray.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = currentSong!!.album,
                        style = MaterialTheme.typography.titleSmall,
                        color = CyberBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = { viewModel.generateAILyrics(currentSong!!) }) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Gemini 歌词补全",
                        tint = CyberPink
                    )
                }
            }

            // ADAPTIVE ROTATION CD OR MULTICOLUMN LYRICS USING SMOOTH HORIZONTALPAGER HANDLER
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val isLandscape = maxWidth > maxHeight
                
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val song = songs.getOrNull(page)
                    if (song != null) {
                        val pageOffset = kotlin.math.abs((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                        val isCurr = song.id == currentSong?.id
                        val rotating = isCurr && isPlaying
                        val activeProg = if (isCurr) progress else 0L
                        val activeGenerating = isCurr && isGeneratingLyric

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    // Elegant parallax, scale & alpha transitions
                                    alpha = (1f - pageOffset * 1.5f).coerceIn(0f, 1f)
                                    val scale = 0.88f + (1f - 0.88f) * (1f - pageOffset).coerceIn(0f, 1f)
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = pageOffset * size.width * 0.15f * if (page > pagerState.currentPage) 1f else -1f
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isLandscape) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        TurntableCDDisc(
                                            isPlaying = rotating,
                                            songTitle = song.title,
                                            modifier = Modifier.size((this@BoxWithConstraints.maxHeight * 0.82f).coerceAtMost(280.dp))
                                        )
                                    }
                                    
                                    Box(
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color.Black.copy(alpha = 0.35f))
                                            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
                                    ) {
                                        if (activeGenerating) {
                                            LoadingLyricsSnippet()
                                        } else {
                                            DynamicLrcLyricsColumn(
                                                lyricText = song.lyrics,
                                                currentProgress = activeProg,
                                                activeColor = CyberBlue,
                                                inactiveColor = Color.White.copy(alpha = 0.4f),
                                                fontSizeCenter = 18.sp,
                                                fontSizeSide = 14.sp
                                            )
                                        }
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clickable { showOnlyLyricsOnCompact = !showOnlyLyricsOnCompact },
                                    contentAlignment = Alignment.Center
                                ) {
                                    androidx.compose.animation.Crossfade(targetState = showOnlyLyricsOnCompact) { onlyLyrics ->
                                        if (onlyLyrics) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(Color.Black.copy(alpha = 0.4f))
                                                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(18.dp))
                                            ) {
                                                if (activeGenerating) {
                                                    LoadingLyricsSnippet()
                                                } else {
                                                    DynamicLrcLyricsColumn(
                                                        lyricText = song.lyrics,
                                                        currentProgress = activeProg,
                                                        activeColor = CyberBlue,
                                                        inactiveColor = Color.White.copy(alpha = 0.4f),
                                                        fontSizeCenter = 20.sp,
                                                        fontSizeSide = 15.sp
                                                    )
                                                }
                                            }
                                        } else {
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                TurntableCDDisc(
                                                    isPlaying = rotating,
                                                    songTitle = song.title,
                                                    modifier = Modifier.size(240.dp)
                                                )
                                                
                                                Spacer(modifier = Modifier.height(30.dp))
                                                
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(84.dp)
                                                        .padding(horizontal = 16.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    SimpleTeaserLyricsLine(
                                                        lyricText = song.lyrics,
                                                        currentProgress = activeProg
                                                    )
                                                }
                                                
                                                Spacer(modifier = Modifier.height(10.dp))
                                                Text(
                                                    text = "点击盘片切换至全屏同步歌词",
                                                    fontSize = 11.sp,
                                                    color = Color.LightGray.copy(alpha = 0.5f),
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // TITLE AND ARTIST
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = currentSong!!.title,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = currentSong!!.artist,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = CyberBlue,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // PROGRESS SLIDER WITH DYNAMIC TRACK INDICATOR
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Slider(
                    value = progress.toFloat(),
                    onValueChange = { viewModel.updateProgress(it.toLong()) },
                    valueRange = 0f..(currentSong!!.duration.toFloat()),
                    colors = SliderDefaults.colors(
                        thumbColor = CyberBlue,
                        activeTrackColor = CyberBlue,
                        inactiveTrackColor = Color.White.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatDuration(progress),
                        fontSize = 11.sp,
                        color = Color.LightGray.copy(alpha = 0.6f)
                    )
                    Text(
                        text = formatDuration(currentSong!!.duration),
                        fontSize = 11.sp,
                        color = Color.LightGray.copy(alpha = 0.6f)
                    )
                }
            }

            // CONTROLS BAR (FAVORITES, CONTROLS, OFFLINE CACHING)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.toggleFavorite(currentSong!!) }) {
                    Icon(
                        imageVector = if (currentSong!!.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "收藏专辑",
                        tint = if (currentSong!!.isFavorite) CyberPink else Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                IconButton(
                    onClick = { viewModel.prevTrack() },
                    modifier = Modifier.testTag("prev_song_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "上一首",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(CyberBlue, CyberPurple)
                            )
                        )
                        .clickable { viewModel.togglePlay() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "暂停播放按钮",
                        tint = Color.Black,
                        modifier = Modifier.size(38.dp)
                    )
                }

                IconButton(
                    onClick = { viewModel.nextTrack() },
                    modifier = Modifier.testTag("next_song_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "下一首",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }

                IconButton(onClick = { viewModel.toggleOfflineCaching(currentSong!!) }) {
                    Icon(
                        imageVector = if (currentSong!!.isCachedOffline) Icons.Default.CloudDone else Icons.Default.CloudDownload,
                        contentDescription = "离线缓存状态",
                        tint = if (currentSong!!.isCachedOffline) CyberBlue else Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            // DESKTOP OVERLAY SETTING
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Monitor,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.5f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("桌面悬浮歌词窗", fontSize = 11.sp, color = Color.White.copy(alpha = 0.6f))
                }
                Switch(
                    checked = floatingEnabled,
                    onCheckedChange = { viewModel.toggleDesktopFloatingLyrics() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = CyberBlue,
                        checkedTrackColor = CyberBlue.copy(alpha = 0.4f)
                    )
                )
            }
        }
    }
}
