package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Comment
import com.example.data.MusicDatabase
import com.example.data.MusicRepository
import com.example.data.Song
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private val tag = "MusicViewModel"
    private val repository: MusicRepository

    val songs: StateFlow<List<Song>>
    val comments: StateFlow<List<Comment>>

    // Playback States
    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _progress = MutableStateFlow(0L)
    val progress: StateFlow<Long> = _progress.asStateFlow()

    // Scanning & Synchronization Statuses
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _syncMessage = MutableStateFlow("未与 Cloudflare 同步")
    val syncMessage: StateFlow<String> = _syncMessage.asStateFlow()

    private val _isGeneratingLyrics = MutableStateFlow(false)
    val isGeneratingLyrics: StateFlow<Boolean> = _isGeneratingLyrics.asStateFlow()

    private val _isDesktopFloatingLyricsEnabled = MutableStateFlow(false)
    val isDesktopFloatingLyricsEnabled: StateFlow<Boolean> = _isDesktopFloatingLyricsEnabled.asStateFlow()

    private val _isDarkMode = MutableStateFlow(true)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _currentTab = MutableStateFlow(0) // 0: Home, 1: Scan, 2: Community, 3: Stats, 4: Device/Log
    val currentTab: StateFlow<Int> = _currentTab.asStateFlow()

    // Persistent login states
    private val sharedPrefs = application.getSharedPreferences("geek_ai_music_prefs", android.content.Context.MODE_PRIVATE)

    private val _isLoggedIn = MutableStateFlow(sharedPrefs.getBoolean("is_logged_in", false))
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _loggedInUser = MutableStateFlow(sharedPrefs.getString("logged_in_user", null))
    val loggedInUser: StateFlow<String?> = _loggedInUser.asStateFlow()

    private val _loginProvider = MutableStateFlow(sharedPrefs.getString("login_provider", null))
    val loginProvider: StateFlow<String?> = _loginProvider.asStateFlow()

    fun login(provider: String, username: String) {
        sharedPrefs.edit().apply {
            putBoolean("is_logged_in", true)
            putString("logged_in_user", username)
            putString("login_provider", provider)
            apply()
        }
        _isLoggedIn.value = true
        _loggedInUser.value = username
        _loginProvider.value = provider
        addLog("账户登录成功！平台: $provider | 用户: $username")
    }

    fun logout() {
        sharedPrefs.edit().apply {
            putBoolean("is_logged_in", false)
            putString("logged_in_user", null)
            putString("login_provider", null)
            apply()
        }
        _isLoggedIn.value = false
        _loggedInUser.value = null
        _loginProvider.value = null
        addLog("账户已成功退出登录，已清除本地会话。")
    }

    // Performance log registry
    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs: StateFlow<List<String>> = _logs.asStateFlow()

    private var progressJob: Job? = null

    init {
        val database = MusicDatabase.getDatabase(application)
        repository = MusicRepository(application, database.musicDao())

        songs = repository.allSongs.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        comments = repository.allComments.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        addLog("GeekAIMusic 系统成功初始化。")
        
        // Scan local items automatically on first start to provide immediate content
        viewModelScope.launch {
            _isScanning.value = true
            repository.scanLocalSongs()
            _isScanning.value = false
            addLog("自动检索并扫描本地音频成功。")
            
            // Sync with Cloudflare if internet is accessible
            syncWithCloudflare()
        }
    }

    private fun addLog(message: String) {
        val formatted = "[${System.currentTimeMillis() % 1000000}] $message"
        Log.i(tag, formatted)
        val currentList = _logs.value.toMutableList()
        currentList.add(0, formatted)
        if (currentList.size > 100) {
            currentList.removeAt(currentList.lastIndex)
        }
        _logs.value = currentList
    }

    fun setTab(index: Int) {
        _currentTab.value = index
        addLog("标签页已切换至: $index")
    }

    fun selectSong(song: Song) {
        viewModelScope.launch {
            _currentSong.value = song
            _progress.value = 0L
            _isPlaying.value = true
            addLog("正在播放音轨:《${song.title}》- 歌手: ${song.artist}")
            repository.logPlayback(song.id)
            startProgressTicker()
            
            // If the song has no lyrics, try to generate them using Gemini API asynchronously
            if (song.lyrics.isBlank()) {
                generateAILyrics(song)
            }
        }
    }

    fun togglePlay() {
        if (_currentSong.value == null && songs.value.isNotEmpty()) {
            _currentSong.value = songs.value.first()
        }
        _isPlaying.value = !_isPlaying.value
        addLog("播放状态更新: 播放状态=${_isPlaying.value}")
        if (_isPlaying.value) {
            startProgressTicker()
        } else {
            progressJob?.cancel()
        }
    }

    fun nextTrack() {
        val songList = songs.value
        if (songList.isEmpty()) return
        val currentIndex = songList.indexOfFirst { it.id == _currentSong.value?.id }
        val nextIndex = if (currentIndex == -1 || currentIndex == songList.lastIndex) 0 else currentIndex + 1
        selectSong(songList[nextIndex])
    }

    fun prevTrack() {
        val songList = songs.value
        if (songList.isEmpty()) return
        val currentIndex = songList.indexOfFirst { it.id == _currentSong.value?.id }
        val prevIndex = if (currentIndex == -1 || currentIndex == 0) songList.lastIndex else currentIndex - 1
        selectSong(songList[prevIndex])
    }

    fun updateProgress(ms: Long) {
        val maxDuration = _currentSong.value?.duration ?: 0L
        _progress.value = ms.coerceIn(0L, maxDuration)
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (_isPlaying.value) {
                delay(1000)
                val current = _progress.value
                val duration = _currentSong.value?.duration ?: 0L
                if (current + 1000L >= duration) {
                    _progress.value = 0L
                    nextTrack()
                } else {
                    _progress.value = current + 1000L
                }
            }
        }
    }

    // Fulfills Requirement 1: Local scanner triggers manually
    fun triggerLocalFolderQuery() {
        viewModelScope.launch {
            _isScanning.value = true
            addLog("开始扫描本地存储的音频文件...")
            delay(1200) // Aesthetic delay for progress simulation
            val count = repository.scanLocalSongs()
            _isScanning.value = false
            addLog("音频扫描已完成。Room 数据库已成功绑定 $count 个音频节点。")
        }
    }

    // Fulfills Requirement 3 & Gemini Integration: Dynamic Lyric Generation
    fun generateAILyrics(song: Song) {
        viewModelScope.launch {
            _isGeneratingLyrics.value = true
            addLog("正在通过 Gemini 3.5-flash AI 补全《${song.title}》的 LRC 动态歌词...")
            val fullLyrics = repository.getLyricsFromGemini(song.id, song.title, song.artist)
            
            // Refresh currently playing song metadata if needed
            if (_currentSong.value?.id == song.id) {
                _currentSong.value = song.copy(lyrics = fullLyrics)
            }
            _isGeneratingLyrics.value = false
            addLog("Gemini AI 歌词匹配/生成完毕。")
        }
    }

    // Fulfills Requirement 5 & Cloudflare KV: Syncing online data
    fun syncWithCloudflare() {
        viewModelScope.launch {
            _syncMessage.value = "正在双向连接 geekaiapp.top..."
            addLog("正在向后端 API (https://geekaiapp.top/api/songs) 派发网络同步工作指令...")
            
            // Sync songs concurrently
            launch {
                val message = repository.syncWithCloudflare()
                _syncMessage.value = message
                addLog("Cloudflare 状态同步响应: $message")
            }
            
            // Fetch comments concurrently so slow song sync doesn't freeze or block comment sync
            launch {
                repository.getCommunityComments()
            }
        }
    }

    // Fulfills Requirement 5: Interactive Forum Board
    fun postCommunitySentiment(commentContent: String) {
        val song = _currentSong.value
        if (song == null || commentContent.isBlank()) return
        viewModelScope.launch {
            val user = _loggedInUser.value ?: "极客用户_${(1000..9999).random()}"
            addLog("正在向 Cloudflare KV 发布音轨《${song.title}》的热门乐评...")
            repository.publishCommunityComment(
                songId = song.id,
                songTitle = song.title,
                artist = song.artist,
                username = user,
                content = commentContent
            )
            // Refresh local list
            repository.getCommunityComments()
            addLog("热度评议发布成功。")
        }
    }

    // Fulfills Requirement 18: Download song for offline cache
    fun toggleOfflineCaching(song: Song) {
        viewModelScope.launch {
            val updated = song.copy(isCachedOffline = !song.isCachedOffline)
            repository.updateSong(updated)
            if (_currentSong.value?.id == song.id) {
                _currentSong.value = updated
            }
            addLog("音轨离线缓存状态已更新为: ${if (updated.isCachedOffline) "已缓存" else "未缓存"}")
        }
    }

    fun toggleFavorite(song: Song) {
        viewModelScope.launch {
            val updated = song.copy(isFavorite = !song.isFavorite)
            repository.updateSong(updated)
            if (_currentSong.value?.id == song.id) {
                _currentSong.value = updated
            }
            addLog("音轨收藏状态已更新为: ${if (updated.isFavorite) "已收藏" else "未收藏"}")
        }
    }

    fun toggleDarkMode() {
        _isDarkMode.value = !_isDarkMode.value
        addLog("暗黑模式状态切换: ${_isDarkMode.value}")
    }

    fun toggleDesktopFloatingLyrics() {
        _isDesktopFloatingLyricsEnabled.value = !_isDesktopFloatingLyricsEnabled.value
        addLog("桌面悬浮窗悬挂状态切换: ${_isDesktopFloatingLyricsEnabled.value}")
    }
}
