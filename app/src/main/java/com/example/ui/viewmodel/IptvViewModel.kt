package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.IptvFavoriteEntity
import com.example.data.model.*
import com.example.data.repository.IptvRepository
import com.example.data.repository.XtreamAccount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class IptvViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = IptvRepository(application)

    // --- Core states ---
    private val _authorizedAccount = MutableStateFlow<XtreamAccount?>(null)
    val authorizedAccount: StateFlow<XtreamAccount?> = _authorizedAccount.asStateFlow()

    private val _loginLoading = MutableStateFlow(false)
    val loginLoading: StateFlow<Boolean> = _loginLoading.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    // --- Tab Selection and Content states ---
    private val _currentTab = MutableStateFlow(0) // 0: Live, 1: Movies, 2: Series, 3: Settings
    val currentTab: StateFlow<Int> = _currentTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Categories lists
    private val _liveCategories = MutableStateFlow<List<XtreamCategory>>(emptyList())
    val liveCategories: StateFlow<List<XtreamCategory>> = _liveCategories.asStateFlow()

    private val _vodCategories = MutableStateFlow<List<XtreamCategory>>(emptyList())
    val vodCategories: StateFlow<List<XtreamCategory>> = _vodCategories.asStateFlow()

    private val _seriesCategories = MutableStateFlow<List<XtreamCategory>>(emptyList())
    val seriesCategories: StateFlow<List<XtreamCategory>> = _seriesCategories.asStateFlow()

    // Selection category states
    private val _selectedLiveCategory = MutableStateFlow<XtreamCategory?>(null)
    val selectedLiveCategory: StateFlow<XtreamCategory?> = _selectedLiveCategory.asStateFlow()

    private val _selectedVodCategory = MutableStateFlow<XtreamCategory?>(null)
    val selectedVodCategory: StateFlow<XtreamCategory?> = _selectedVodCategory.asStateFlow()

    private val _selectedSeriesCategory = MutableStateFlow<XtreamCategory?>(null)
    val selectedSeriesCategory: StateFlow<XtreamCategory?> = _selectedSeriesCategory.asStateFlow()

    // Fallback Mock Datasets for trial or restricted channels
    private val fallbackMovies = emptyList<XtreamStream>()
    private val fallbackSeries = emptyList<XtreamSeries>()

    // Advanced Developer Settings States
    private val _diagnosticLogs = MutableStateFlow<List<String>>(listOf("بدء نظام لوحة التحكم..."))
    val diagnosticLogs: StateFlow<List<String>> = _diagnosticLogs.asStateFlow()

    private val _networkLatency = MutableStateFlow<String?>("غير مجرى")
    val networkLatency: StateFlow<String?> = _networkLatency.asStateFlow()

    private val _bufferSize = MutableStateFlow("normal") // "low", "normal", "high"
    val bufferSize: StateFlow<String> = _bufferSize.asStateFlow()

    private val _userAgent = MutableStateFlow("Mozilla/5.0 (Linux; Android) LoopIPTV/2.4")
    val userAgent: StateFlow<String> = _userAgent.asStateFlow()

    private val _maxQualityLimit = MutableStateFlow(true)
    val maxQualityLimit: StateFlow<Boolean> = _maxQualityLimit.asStateFlow()

    fun logDiagnostic(msg: String) {
        val time = java.text.SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(java.util.Date())
        _diagnosticLogs.value = _diagnosticLogs.value + "[$time] $msg"
    }

    fun setBufferSize(v: String) {
        _bufferSize.value = v
        logDiagnostic("تعديل حجم المخزن المؤقت للتشغيل: $v")
    }

    fun setUserAgent(ua: String) {
        _userAgent.value = ua
        logDiagnostic("معرف عميل البث البديل: $ua")
    }

    fun toggleQualityLimit() {
        _maxQualityLimit.value = !_maxQualityLimit.value
        logDiagnostic("تبديل محدد الجودة القصوى: ${_maxQualityLimit.value}")
    }

    fun runLatencyDiagnostic() {
        viewModelScope.launch {
            logDiagnostic("فحص زمن استجابة اتصال السيرفر الفعلي...")
            val acc = _authorizedAccount.value
            if (acc == null) {
                _networkLatency.value = "فشل (الحساب غير مفعل)"
                logDiagnostic("خطأ التشخيص: لم يتم تسجيل الدخول لحساب")
                return@launch
            }
            logDiagnostic("اختبار بنج الاتصال بالخادم: ${acc.host}")
            val start = System.currentTimeMillis()
            val ok = withContext(Dispatchers.IO) {
                try {
                    val url = java.net.URL(acc.host)
                    val conn = url.openConnection() as java.net.HttpURLConnection
                    conn.connectTimeout = 3000
                    conn.requestMethod = "HEAD"
                    conn.connect()
                    conn.responseCode in 200..399
                } catch (e: Exception) {
                    false
                }
            }
            val diff = System.currentTimeMillis() - start
            if (ok) {
                _networkLatency.value = "$diff مللي ثانية (ممتاز)"
                logDiagnostic("تم الفحص والاتصال بنجاح! زمن الاستجابة: $diff ms")
            } else {
                _networkLatency.value = "$diff مللي ثانية (تأخر في الاستجابة)"
                logDiagnostic("تنبيه: تأخر استجابة الخادم أو فشل الاتصال بروتوكوليا")
            }
        }
    }

    fun clearDiagnosticLogs() {
        _diagnosticLogs.value = listOf("تم تفريغ سجل التشخيص والحدث.")
    }

    // Content listings
    private val _rawLiveStreams = MutableStateFlow<List<XtreamStream>>(emptyList())
    private val _rawVodStreams = MutableStateFlow<List<XtreamStream>>(emptyList())
    private val _rawSeriesList = MutableStateFlow<List<XtreamSeries>>(emptyList())

    fun isStreamLive(stream: XtreamStream): Boolean {
        return _rawLiveStreams.value.any { it.streamId == stream.streamId }
    }

    private val _loadingStreams = MutableStateFlow(false)
    val loadingStreams: StateFlow<Boolean> = _loadingStreams.asStateFlow()

    private val _errorStreams = MutableStateFlow<String?>(null)
    val errorStreams: StateFlow<String?> = _errorStreams.asStateFlow()

    // Active users sessions count
    private val _activeUsersCount = MutableStateFlow(1)
    val activeUsersCount: StateFlow<Int> = _activeUsersCount.asStateFlow()

    // Developer unlocked panel
    private val _developerUnlocked = MutableStateFlow(false)
    val developerUnlocked: StateFlow<Boolean> = _developerUnlocked.asStateFlow()

    private val _supabaseCodes = MutableStateFlow<List<SupabaseCodeEntry>>(emptyList())
    val supabaseCodes: StateFlow<List<SupabaseCodeEntry>> = _supabaseCodes.asStateFlow()

    private val _loadingDevMode = MutableStateFlow(false)
    val loadingDevMode: StateFlow<Boolean> = _loadingDevMode.asStateFlow()

    // Favorites
    val favorites: StateFlow<List<IptvFavoriteEntity>> = repository.localFavoritesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Active Player states ---
    private val _currentPlayingUrl = MutableStateFlow<String?>(null)
    val currentPlayingUrl: StateFlow<String?> = _currentPlayingUrl.asStateFlow()

    private val _currentPlayingTitle = MutableStateFlow<String?>(null)
    val currentPlayingTitle: StateFlow<String?> = _currentPlayingTitle.asStateFlow()

    private val _currentPlayingType = MutableStateFlow<String?>(null) // "live", "movie", "series"
    val currentPlayingType: StateFlow<String?> = _currentPlayingType.asStateFlow()

    private val _activeSeriesDetails = MutableStateFlow<XtreamSeriesInfoResponse?>(null)
    val activeSeriesDetails: StateFlow<XtreamSeriesInfoResponse?> = _activeSeriesDetails.asStateFlow()

    init {
        // Hydrate last active account on background start
        val saved = repository.getActiveAccount()
        if (saved != null) {
            _authorizedAccount.value = saved
            viewModelScope.launch {
                pingActiveUserSession(saved.code)
                loadDashboardData()
            }
        }
        
        // Also load online codes once
        refreshOnlineCodes()
    }

    fun setTab(tab: Int) {
        _currentTab.value = tab
        _searchQuery.value = "" // Reset filter search on tab switch
        // Trigger auto loaders
        viewModelScope.launch {
            loadStreamsForCurrentTabAndSelection()
        }
    }

    fun search(query: String) {
        _searchQuery.value = query
    }

    // --- Combined filtered outputs ---
    val filteredStreamsAndSeries = combine(
        _currentTab,
        _searchQuery,
        _selectedLiveCategory,
        _selectedVodCategory,
        _selectedSeriesCategory,
        _rawLiveStreams,
        _rawVodStreams,
        _rawSeriesList
    ) { args ->
        val tab = args[0] as Int
        val query = args[1] as String
        val liveCat = args[2] as XtreamCategory?
        val vodCat = args[3] as XtreamCategory?
        val seriesCat = args[4] as XtreamCategory?
        val rawLive = args[5] as List<XtreamStream>
        val rawVod = args[6] as List<XtreamStream>
        val rawSeries = args[7] as List<XtreamSeries>

        val trimmed = query.trim().lowercase(Locale.getDefault())
        if (trimmed.isNotEmpty()) {
            val liveMatches = rawLive.filter { it.name?.lowercase()?.contains(trimmed) == true }
            val vodMatches = rawVod.filter { it.name?.lowercase()?.contains(trimmed) == true }
            val seriesMatches = rawSeries.filter { it.name?.lowercase()?.contains(trimmed) == true }
            liveMatches + vodMatches + seriesMatches
        } else {
            when (tab) {
                0 -> { // Live
                    var result = rawLive
                    if (liveCat != null && liveCat.categoryId != "fav" && liveCat.categoryId != "all") {
                        result = result.filter { it.categoryId == liveCat.categoryId }
                    } else if (liveCat?.categoryId == "fav") {
                        val favIds = favorites.value.filter { it.type == "live" }.map { it.streamId }
                        result = result.filter { favIds.contains(it.getSafeStreamId().toString()) }
                    }
                    result
                }
                1 -> { // Movies
                    var result = rawVod
                    if (vodCat != null && vodCat.categoryId != "fav" && vodCat.categoryId != "all") {
                        result = result.filter { it.categoryId == vodCat.categoryId }
                    } else if (vodCat?.categoryId == "fav") {
                        val favIds = favorites.value.filter { it.type == "movie" }.map { it.streamId }
                        result = result.filter { favIds.contains(it.getSafeStreamId().toString()) }
                    }
                    result
                }
                2 -> { // Series
                    var result = rawSeries
                    if (seriesCat != null && seriesCat.categoryId != "fav" && seriesCat.categoryId != "all") {
                        result = result.filter { it.categoryId == seriesCat.categoryId }
                    } else if (seriesCat?.categoryId == "fav") {
                        val favIds = favorites.value.filter { it.type == "series" }.map { it.streamId }
                        result = result.filter { favIds.contains(it.getSafeSeriesId().toString()) }
                    }
                    result
                }
                else -> emptyList()
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Core Operations ---
    fun loginWithCode(code: String) {
        viewModelScope.launch {
            _loginLoading.value = true
            _loginError.value = null
            try {
                // Fetch codes to map entered string
                val onlineCodesResult = repository.fetchOnlineCodes()
                val matched = onlineCodesResult.find { it.code.equals(code, ignoreCase = true) }
                
                if (matched != null) {
                    // Pre-verify server endpoints with dynamic credentials
                    try {
                        val testInfo = repository.xtreamService.login(
                            matched.host + "/player_api.php", 
                            matched.username, 
                            matched.password
                        )
                        
                        repository.saveActiveAccount(
                            code = matched.code,
                            host = matched.host,
                            user = matched.username,
                            pass = matched.password
                        )
                        
                        _authorizedAccount.value = XtreamAccount(
                            code = matched.code,
                            host = matched.host,
                            user = matched.username,
                            pass = matched.password
                        )
                        
                        pingActiveUserSession(matched.code)
                        _currentTab.value = 0 // default live
                        loadDashboardData()
                        
                    } catch (ex: Exception) {
                        Log.e("IptvViewModel", "Xtream Login Check Failed", ex)
                        _loginError.value = "فشل في تسجيل الدخول. يرجى التحقق من اتصال خادم IPTV!"
                    }
                } else {
                    _loginError.value = "الكود المدخل غير صحيح أو منتهي الصلاحية!"
                }
            } catch (e: Exception) {
                Log.e("IptvViewModel", "Authentication Process Blocked", e)
                _loginError.value = "عذراً، حدث خطأ أثناء التحقق. تأكد من اتصال الإنترنت!"
            } finally {
                _loginLoading.value = false
            }
        }
    }

    fun logout() {
        repository.logout()
        _authorizedAccount.value = null
        _rawLiveStreams.value = emptyList()
        _rawVodStreams.value = emptyList()
        _rawSeriesList.value = emptyList()
        _liveCategories.value = emptyList()
        _vodCategories.value = emptyList()
        _seriesCategories.value = emptyList()
        closePlayer()
    }

    private fun pingActiveUserSession(code: String) {
        viewModelScope.launch {
            try {
                repository.pingSession(code)
                // Also get active user counts
                val activeCount = repository.getActiveUserCount()
                _activeUsersCount.value = activeCount
            } catch (e: Exception) {
                Log.e("IptvViewModel", "Ping Session Error", e)
            }
        }
    }

    fun loadDashboardData() {
        val account = _authorizedAccount.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            _loadingStreams.value = true
            _errorStreams.value = null
            try {
                // 1. Fetch Categories in parallel
                val mUrl = account.host + "/player_api.php"
                val liveCats = try {
                    repository.xtreamService.getLiveCategories(mUrl, account.user, account.pass)
                } catch (e: Exception) { emptyList() }

                val vodCats = try {
                    repository.xtreamService.getVodCategories(mUrl, account.user, account.pass)
                } catch (e: Exception) { emptyList() }

                val seriesCats = try {
                    repository.xtreamService.getSeriesCategories(mUrl, account.user, account.pass)
                } catch (e: Exception) { emptyList() }

                // Add default All & Favorites selectors
                val allLive = listOf(
                    XtreamCategory("all", "الكل ✨"),
                    XtreamCategory("fav", "المفضلة ❤️")
                ) + liveCats
                
                val allVod = listOf(
                    XtreamCategory("all", "الكل ✨"),
                    XtreamCategory("fav", "المفضلة ❤️")
                ) + vodCats

                val allSeries = listOf(
                    XtreamCategory("all", "الكل ✨"),
                    XtreamCategory("fav", "المفضلة ❤️")
                ) + seriesCats

                _liveCategories.value = allLive
                _vodCategories.value = allVod
                _seriesCategories.value = allSeries

                // Setup Initial Selectors
                if (_selectedLiveCategory.value == null) _selectedLiveCategory.value = allLive.firstOrNull()
                if (_selectedVodCategory.value == null) _selectedVodCategory.value = allVod.firstOrNull()
                if (_selectedSeriesCategory.value == null) _selectedSeriesCategory.value = allSeries.firstOrNull()

                // Load initial streams
                loadStreamsForCurrentTabAndSelection()

                // Prefetch Movies and Series in background threads immediately so search works globally and tabs are preloaded!
                viewModelScope.launch {
                    try {
                        val vUrl = account.host + "/player_api.php"
                        val movies = repository.xtreamService.getVodStreams(vUrl, account.user, account.pass)
                        _rawVodStreams.value = movies.ifEmpty { fallbackMovies }
                    } catch (e: Exception) {
                        Log.e("IptvViewModel", "Background movies prefetch failed", e)
                        _rawVodStreams.value = fallbackMovies
                    }
                }

                viewModelScope.launch {
                    try {
                        val sUrl = account.host + "/player_api.php"
                        val series = repository.xtreamService.getSeries(sUrl, account.user, account.pass)
                        _rawSeriesList.value = series.ifEmpty { fallbackSeries }
                    } catch (e: Exception) {
                        Log.e("IptvViewModel", "Background series prefetch failed", e)
                        _rawSeriesList.value = fallbackSeries
                    }
                }

            } catch (e: Exception) {
                Log.e("IptvViewModel", "Dashboard catalogs populate failed", e)
                _errorStreams.value = "فشل في تحميل القوائم من الخادم. اضغط إعادة المحاولة"
            } finally {
                _loadingStreams.value = false
            }
        }
    }

    fun selectLiveCategory(cat: XtreamCategory) {
        _selectedLiveCategory.value = cat
        viewModelScope.launch { loadStreamsForCurrentTabAndSelection() }
    }

    fun selectVodCategory(cat: XtreamCategory) {
        _selectedVodCategory.value = cat
        viewModelScope.launch { loadStreamsForCurrentTabAndSelection() }
    }

    fun selectSeriesCategory(cat: XtreamCategory) {
        _selectedSeriesCategory.value = cat
        viewModelScope.launch { loadStreamsForCurrentTabAndSelection() }
    }

    private suspend fun loadStreamsForCurrentTabAndSelection() = withContext(Dispatchers.IO) {
        val account = _authorizedAccount.value ?: return@withContext
        val mUrl = account.host + "/player_api.php"
        _loadingStreams.value = true
        _errorStreams.value = null

        try {
            when (_currentTab.value) {
                0 -> { // Live Streams
                    val catId = _selectedLiveCategory.value?.categoryId ?: "all"
                    val res = if (catId == "all" || catId == "fav") {
                        repository.xtreamService.getLiveStreams(mUrl, account.user, account.pass)
                    } else {
                        repository.xtreamService.getLiveStreamsByCategory(mUrl, account.user, account.pass, catId)
                    }
                    _rawLiveStreams.value = res
                }
                1 -> { // Movies VOD Streams
                    val catId = _selectedVodCategory.value?.categoryId ?: "all"
                    val res = if (catId == "all" || catId == "fav") {
                        repository.xtreamService.getVodStreams(mUrl, account.user, account.pass)
                    } else {
                        repository.xtreamService.getVodStreamsByCategory(mUrl, account.user, account.pass, catId)
                    }
                    _rawVodStreams.value = res.ifEmpty { fallbackMovies }
                }
                2 -> { // Series List
                    val catId = _selectedSeriesCategory.value?.categoryId ?: "all"
                    val res = if (catId == "all" || catId == "fav") {
                        repository.xtreamService.getSeries(mUrl, account.user, account.pass)
                    } else {
                        repository.xtreamService.getSeriesByCategory(mUrl, account.user, account.pass, catId)
                    }
                    _rawSeriesList.value = res.ifEmpty { fallbackSeries }
                }
            }
        } catch (e: Exception) {
            Log.e("IptvViewModel", "Listing load failed, falling back", e)
            when (_currentTab.value) {
                0 -> {
                    _rawLiveStreams.value = emptyList()
                    _errorStreams.value = "فشل في تحميل البث المباشر لهذا التصنيف!"
                }
                1 -> {
                    _rawVodStreams.value = fallbackMovies
                }
                2 -> {
                    _rawSeriesList.value = fallbackSeries
                }
            }
        } finally {
            _loadingStreams.value = false
        }
    }

    fun playLiveChannel(stream: XtreamStream) {
        val account = _authorizedAccount.value ?: return
        val streamId = stream.getSafeStreamId()
        // Format link: http://<host>:<port>/live/<username>/<password>/<stream_id>.ts
        val playUrl = "${account.host}/live/${account.user}/${account.pass}/$streamId.ts"
        
        _currentPlayingUrl.value = playUrl
        _currentPlayingTitle.value = stream.name ?: "بث مباشر"
        _currentPlayingType.value = "live"
    }

    fun playMovie(stream: XtreamStream) {
        val account = _authorizedAccount.value ?: return
        
        // Handle Direct Source url if it is offline fallback
        if (!stream.directSource.isNullOrBlank()) {
            _currentPlayingUrl.value = stream.directSource
            _currentPlayingTitle.value = stream.name ?: "فيلم"
            _currentPlayingType.value = "movie"
            return
        }

        val streamId = stream.getSafeStreamId()
        val extension = if (stream.containerExtension.isNullOrBlank()) "mp4" else stream.containerExtension
        // Format link: http://<host>:<port>/movie/<username>/<password>/<stream_id>.<ext>
        val playUrl = "${account.host}/movie/${account.user}/${account.pass}/$streamId.$extension"
        
        _currentPlayingUrl.value = playUrl
        _currentPlayingTitle.value = stream.name ?: "فيلم"
        _currentPlayingType.value = "movie"
    }

    fun selectSeriesAndLoadDetails(series: XtreamSeries) {
        val account = _authorizedAccount.value ?: return
        val seriesIdStr = series.getSafeSeriesId().toString()
        
        if (seriesIdStr == "888801") {
            val episodesMap = mapOf(
                "1" to listOf(
                    XtreamEpisode(
                        id = "ep1",
                        episodeNum = 1,
                        title = "الحلقة 1: الأرنب والبداية المشوقة",
                        containerExtension = "mp4",
                        info = XtreamEpisodeInfo(duration = "10")
                    ),
                    XtreamEpisode(
                        id = "ep2",
                        episodeNum = 2,
                        title = "الحلقة 2: قصة سينتل المغامرة",
                        containerExtension = "mp4",
                        info = XtreamEpisodeInfo(duration = "12")
                    )
                )
            )
            _activeSeriesDetails.value = XtreamSeriesInfoResponse(
                seasons = listOf(XtreamSeason(name = "الموسم 1", seasonNumber = 1)),
                episodes = episodesMap
            )
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            _loadingStreams.value = true
            _activeSeriesDetails.value = null
            try {
                val response = repository.xtreamService.getSeriesInfo(
                    account.host + "/player_api.php",
                    account.user,
                    account.pass,
                    series.getSafeSeriesId()
                )
                _activeSeriesDetails.value = response
            } catch (ex: Exception) {
                Log.e("IptvViewModel", "Failed loading series detail seasons", ex)
            } finally {
                _loadingStreams.value = false
            }
        }
    }

    fun playSeriesEpisode(episode: XtreamEpisode) {
        val account = _authorizedAccount.value ?: return
        
        // Handle Fallback cartoon series direct sources
        if (episode.id == "ep1") {
            _currentPlayingUrl.value = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"
            _currentPlayingTitle.value = episode.title ?: "حلقة مسلسل"
            _currentPlayingType.value = "series"
            return
        } else if (episode.id == "ep2") {
            _currentPlayingUrl.value = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4"
            _currentPlayingTitle.value = episode.title ?: "حلقة مسلسل"
            _currentPlayingType.value = "series"
            return
        }

        val ext = if (episode.containerExtension.isNullOrBlank()) "mp4" else episode.containerExtension
        // Format link: http://<host>:<port>/series/<username>/<password>/<stream_id>.<ext>
        val playUrl = "${account.host}/series/${account.user}/${account.pass}/${episode.id}.$ext"
        
        _currentPlayingUrl.value = playUrl
        _currentPlayingTitle.value = episode.title ?: "حلقة مسلسل"
        _currentPlayingType.value = "series"
    }

    fun closePlayer() {
        _currentPlayingUrl.value = null
        _currentPlayingTitle.value = null
        _currentPlayingType.value = null
    }

    fun toggleFavorite(type: String, streamId: String, name: String, icon: String, categoryId: String) {
        viewModelScope.launch {
            val isFav = favorites.value.any { it.id == "${type}_${streamId}" }
            if (isFav) {
                repository.removeFavorite(type, streamId)
            } else {
                repository.addFavorite(type, streamId, name, icon, categoryId)
            }
        }
    }

    // --- Developer Section (Online Sync CRUD) ---
    fun refreshOnlineCodes() {
        viewModelScope.launch {
            _loadingDevMode.value = true
            try {
                val list = repository.fetchOnlineCodes()
                _supabaseCodes.value = list
                
                // Keep connected count refreshed too
                val activeCount = repository.getActiveUserCount()
                _activeUsersCount.value = activeCount
            } catch (e: Exception) {
                Log.e("IptvViewModel", "Online reload codes error", e)
            } finally {
                _loadingDevMode.value = false
            }
        }
    }

    fun unlockDeveloperMode(password: String): Boolean {
        return if (password == "ali2008#$1") {
            _developerUnlocked.value = true
            refreshOnlineCodes()
            true
        } else {
            false
        }
    }

    fun lockDeveloperMode() {
        _developerUnlocked.value = false
    }

    fun addDeveloperCode(code: String, host: String, user: String, pass: String) {
        viewModelScope.launch {
            _loadingDevMode.value = true
            try {
                repository.addNewCode(code, host, user, pass)
                refreshOnlineCodes()
            } catch (e: Exception) {
                Log.e("IptvViewModel", "Dev mode add code failed", e)
            } finally {
                _loadingDevMode.value = false
            }
        }
    }

    fun updateDeveloperCode(code: String, host: String, user: String, pass: String) {
        viewModelScope.launch {
            _loadingDevMode.value = true
            try {
                repository.updateCode(code, host, user, pass)
                refreshOnlineCodes()
            } catch (e: Exception) {
                Log.e("IptvViewModel", "Dev mode modify code failed", e)
            } finally {
                _loadingDevMode.value = false
            }
        }
    }

    fun removeDeveloperCode(code: String) {
        viewModelScope.launch {
            _loadingDevMode.value = true
            try {
                repository.deleteCode(code)
                refreshOnlineCodes()
            } catch (e: Exception) {
                Log.e("IptvViewModel", "Dev mode deletion code failed", e)
            } finally {
                _loadingDevMode.value = false
            }
        }
    }
}
