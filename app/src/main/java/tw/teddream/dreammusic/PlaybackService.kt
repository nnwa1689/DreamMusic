package tw.teddream.dreammusic

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.MutableContextWrapper
import android.content.pm.ServiceInfo
import android.media.projection.MediaProjectionManager
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.util.Log
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebStorage
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat.MediaStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class PlaybackUiState(
    val songId: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artworkUrl: String = "",
    val isPlaying: Boolean = false,
    val currentTimeSec: Double = 0.0,
    val durationSec: Double = 0.0
)

data class AuthCredentials(
    val developerToken: String = "",
    val musicUserToken: String = "",
    val storefront: String = "us",
    val isAuthorized: Boolean = false
)

/**
 * Lightweight foreground media playback service that owns the persistent BackgroundWebView,
 * MediaSessionCompat, and WakeLock so Apple Music keeps playing seamlessly in the background.
 */
class PlaybackService : Service() {

    companion object {
        private const val TAG = "PlaybackService"
        private const val CHANNEL_ID = "apple_music_tv_playback"
        private const val NOTIFICATION_ID = 1001

        const val ACTION_PLAY_PAUSE = "tw.teddream.dreammusic.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "tw.teddream.dreammusic.ACTION_NEXT"
        const val ACTION_PREVIOUS = "tw.teddream.dreammusic.ACTION_PREVIOUS"
        const val ACTION_STOP_AND_EXIT = "tw.teddream.dreammusic.ACTION_STOP_AND_EXIT"
    }

    inner class LocalBinder : Binder() {
        fun getService(): PlaybackService = this@PlaybackService
    }

    private val binder = LocalBinder()
    private val mainHandler = Handler(Looper.getMainLooper())

    private var webViewContextWrapper: MutableContextWrapper? = null
    private var webView: BackgroundWebView? = null

    private lateinit var mediaSession: MediaSessionCompat
    private var wakeLock: PowerManager.WakeLock? = null

    private var currentTitle: String = ""
    private var currentArtist: String = ""
    private var currentAlbum: String = ""
    private var isPlaying: Boolean = false

    private val _playbackState = MutableStateFlow(PlaybackUiState())
    val playbackState: StateFlow<PlaybackUiState> = _playbackState.asStateFlow()

    // Separate high-frequency playback clock so ticking seconds never recomposes the whole TV UI
    private val _playbackTimeSec = MutableStateFlow(0.0)
    val playbackTimeSec: StateFlow<Double> = _playbackTimeSec.asStateFlow()

    // 0 = Off, 1 = Repeat One, 2 = Repeat All (infinite playlist playback)
    private val _repeatMode = MutableStateFlow(0)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    private val _shuffleEnabled = MutableStateFlow(false)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    private val _autoplayEnabled = MutableStateFlow(false)
    val autoplayEnabled: StateFlow<Boolean> = _autoplayEnabled.asStateFlow()

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val autoplayApiClient = AppleMusicApiClient()
    private val recentAutoplayIds = ArrayDeque<String>()
    private var lastNonEmptySongId: String = ""
    private var lastNonEmptyArtist: String = ""
    private var isFetchingAutoplay: Boolean = false
    private var hasActivePlaybackSession: Boolean = false
    private var lastSavedTrackKey: String = ""

    private val _authCredentials = MutableStateFlow(AuthCredentials())
    val authCredentials: StateFlow<AuthCredentials> = _authCredentials.asStateFlow()

    var onServiceShutdown: (() -> Unit)? = null
    var onAuthIframeChanged: ((Boolean) -> Unit)? = null
    var onUserJustAuthorized: (() -> Unit)? = null
    var onPlaybackError: ((String) -> Unit)? = null

    override fun onCreate() {
        super.onCreate()
        val prefs = getSharedPreferences("dreammusic_tv_prefs", Context.MODE_PRIVATE)
        _repeatMode.value = prefs.getInt("repeat_mode", 0).coerceIn(0, 2)
        _shuffleEnabled.value = prefs.getBoolean("shuffle_enabled", false)
        _autoplayEnabled.value = prefs.getBoolean("autoplay_enabled", false)

        // Restore last played song so MiniPlayer, Now Playing & backdrop are ready immediately on launch
        val savedSongId = prefs.getString("last_song_id", "").orEmpty()
        val savedTitle = prefs.getString("last_song_title", "").orEmpty()
        val savedArtist = prefs.getString("last_song_artist", "").orEmpty()
        val savedAlbum = prefs.getString("last_song_album", "").orEmpty()
        val savedArtwork = prefs.getString("last_song_artwork", "").orEmpty()
        val savedDuration = prefs.getFloat("last_song_duration", 0f).toDouble()
        if (savedTitle.isNotBlank()) {
            currentTitle = savedTitle
            currentArtist = savedArtist
            currentAlbum = savedAlbum
            lastNonEmptySongId = savedSongId
            lastNonEmptyArtist = savedArtist
            lastSavedTrackKey = "$savedSongId|$savedTitle|$savedArtwork|${savedDuration.toInt()}"
            _playbackState.value = PlaybackUiState(
                songId = savedSongId,
                title = savedTitle,
                artist = savedArtist,
                album = savedAlbum,
                artworkUrl = savedArtwork,
                isPlaying = false,
                currentTimeSec = 0.0,
                durationSec = savedDuration
            )
        } else {
            currentTitle = getString(R.string.notification_default_title)
            currentArtist = getString(R.string.notification_default_artist)
        }

        createNotificationChannel()
        initMediaSession()
        initWakeLock()
        initWebView()
        startForegroundCompat()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> togglePlayPause()
            ACTION_NEXT -> nextTrack()
            ACTION_PREVIOUS -> previousTrack()
            ACTION_STOP_AND_EXIT -> shutdownService()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        Log.d(TAG, "PlaybackService destroying")
        AudioVisualizerEngine.stop()
        serviceScope.cancel()
        CookieManager.getInstance().flush()
        releaseWakeLock()
        mediaSession.isActive = false
        mediaSession.release()
        webView?.let { wv ->
            wv.stopLoading()
            wv.destroy()
        }
        webView = null
        super.onDestroy()
    }

    fun getOrCreateWebView(activityContext: Context): BackgroundWebView {
        webViewContextWrapper?.baseContext = activityContext
        return webView ?: initWebView().also {
            webViewContextWrapper?.baseContext = activityContext
        }
    }

    fun detachActivityContext() {
        webViewContextWrapper?.baseContext = applicationContext
    }

    private fun initWebView(): BackgroundWebView {
        val wrapper = MutableContextWrapper(applicationContext)
        webViewContextWrapper = wrapper
        val wv = BackgroundWebView(wrapper).apply {
            configure(WebAppBridge())
            loadUrl(BackgroundWebView.APPLE_MUSIC_URL)
        }
        webView = wv
        return wv
    }

    private fun initMediaSession() {
        mediaSession = MediaSessionCompat(this, TAG).apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() {
                    playPlayback()
                }

                override fun onPause() {
                    pausePlayback()
                }

                override fun onSkipToNext() {
                    nextTrack()
                }

                override fun onSkipToPrevious() {
                    previousTrack()
                }

                override fun onStop() {
                    pausePlayback()
                }
            })
            isActive = true
        }
        updateMediaSessionState()
    }

    private fun initWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AppleMusicTV::PlaybackWakeLock")
            .apply { setReferenceCounted(false) }
    }

    private fun acquireWakeLock() {
        wakeLock?.let {
            if (!it.isHeld) {
                it.acquire(6 * 60 * 60 * 1000L) // 6 hours safety cap
            }
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let {
            if (it.isHeld) {
                it.release()
            }
        }
    }

    fun playPlayback() {
        if (!hasActivePlaybackSession) {
            val restoredId = _playbackState.value.songId
            if (restoredId.isNotBlank()) {
                playItem("song", restoredId, 0)
                return
            }
        }
        mainHandler.post {
            webView?.evaluateJavascript("window.__tvBridge && window.__tvBridge.play();", null)
        }
    }

    fun pausePlayback() {
        mainHandler.post {
            webView?.evaluateJavascript("window.__tvBridge && window.__tvBridge.pause();", null)
        }
    }

    fun togglePlayPause() {
        if (!hasActivePlaybackSession) {
            val restoredId = _playbackState.value.songId
            if (restoredId.isNotBlank()) {
                playItem("song", restoredId, 0)
                return
            }
        }
        mainHandler.post {
            webView?.evaluateJavascript("window.__tvBridge && window.__tvBridge.togglePlayPause();", null)
        }
    }

    fun nextTrack() {
        mainHandler.post {
            webView?.evaluateJavascript("window.__tvBridge && window.__tvBridge.next();", null)
        }
    }

    fun previousTrack() {
        mainHandler.post {
            webView?.evaluateJavascript("window.__tvBridge && window.__tvBridge.previous();", null)
        }
    }

    fun playItem(type: String, id: String, startIndex: Int = 0) {
        hasActivePlaybackSession = true
        val safeType = JSONObject.quote(type)
        val safeId = JSONObject.quote(id)
        mainHandler.post {
            webView?.evaluateJavascript(
                "window.__tvBridge && window.__tvBridge.playItem($safeType, $safeId, $startIndex);",
                null
            )
        }
    }

    fun playSongs(
        ids: List<String>,
        startIndex: Int = 0,
        fallbackType: String = "",
        fallbackCollectionId: String = "",
        fallbackLibId: String = ""
    ) {
        hasActivePlaybackSession = true
        val jsonArrayStr = JSONObject.quote(JSONArray(ids).toString())
        val safeType = JSONObject.quote(fallbackType)
        val safeColId = JSONObject.quote(fallbackCollectionId)
        val safeLibId = JSONObject.quote(fallbackLibId)
        mainHandler.post {
            webView?.evaluateJavascript(
                "window.__tvBridge && window.__tvBridge.playSongs($jsonArrayStr, $startIndex, $safeType, $safeColId, $safeLibId);",
                null
            )
        }
    }

    fun reloadForStorefrontSync() {
        mainHandler.post {
            webView?.loadUrl(BackgroundWebView.APPLE_MUSIC_URL)
        }
    }

    fun seekTo(seconds: Double) {
        mainHandler.post {
            webView?.evaluateJavascript("window.__tvBridge && window.__tvBridge.seekTo($seconds);", null)
        }
    }

    fun cycleRepeatMode(): Int {
        // Cycle: Off (0) -> Repeat All / Infinite (2) -> Repeat One (1) -> Off (0)
        val next = when (_repeatMode.value) {
            0 -> 2
            2 -> 1
            else -> 0
        }
        setRepeatMode(next)
        return next
    }

    fun setRepeatMode(mode: Int) {
        val clamped = mode.coerceIn(0, 2)
        _repeatMode.value = clamped
        getSharedPreferences("dreammusic_tv_prefs", Context.MODE_PRIVATE)
            .edit().putInt("repeat_mode", clamped).apply()
        mainHandler.post {
            webView?.evaluateJavascript("window.__tvBridge && window.__tvBridge.setRepeatMode($clamped);", null)
        }
    }

    fun toggleShuffle(): Boolean {
        val next = !_shuffleEnabled.value
        setShuffleEnabled(next)
        return next
    }

    fun setShuffleEnabled(enabled: Boolean) {
        _shuffleEnabled.value = enabled
        getSharedPreferences("dreammusic_tv_prefs", Context.MODE_PRIVATE)
            .edit().putBoolean("shuffle_enabled", enabled).apply()
        mainHandler.post {
            webView?.evaluateJavascript("window.__tvBridge && window.__tvBridge.setShuffleMode($enabled);", null)
        }
    }

    fun toggleAutoplay(): Boolean {
        val next = !_autoplayEnabled.value
        setAutoplayEnabled(next)
        return next
    }

    fun setAutoplayEnabled(enabled: Boolean) {
        _autoplayEnabled.value = enabled
        getSharedPreferences("dreammusic_tv_prefs", Context.MODE_PRIVATE)
            .edit().putBoolean("autoplay_enabled", enabled).apply()
        mainHandler.post {
            webView?.evaluateJavascript("window.__tvBridge && window.__tvBridge.setAutoplay($enabled);", null)
        }
    }

    fun syncPlaybackModes() {
        val r = _repeatMode.value
        val s = _shuffleEnabled.value
        val a = _autoplayEnabled.value
        mainHandler.post {
            webView?.evaluateJavascript(
                "window.__tvBridge && (window.__tvBridge.setRepeatMode($r), window.__tvBridge.setShuffleMode($s), window.__tvBridge.setAutoplay($a));",
                null
            )
        }
    }

    fun refreshCredentials() {
        syncPlaybackModes()
        mainHandler.post {
            webView?.evaluateJavascript("window.__tvBridge && window.__tvBridge.refreshCredentials();", null)
        }
    }

    fun logout() {
        mainHandler.post {
            webView?.evaluateJavascript("window.__tvBridge && window.__tvBridge.signOut();", null)
            releaseWakeLock()
            currentTitle = getString(R.string.notification_default_title)
            currentArtist = getString(R.string.notification_default_artist)
            currentAlbum = ""
            isPlaying = false
            hasActivePlaybackSession = false
            lastSavedTrackKey = ""
            getSharedPreferences("dreammusic_tv_prefs", Context.MODE_PRIVATE).edit()
                .remove("last_song_id")
                .remove("last_song_title")
                .remove("last_song_artist")
                .remove("last_song_album")
                .remove("last_song_artwork")
                .remove("last_song_duration")
                .apply()
            _playbackState.value = PlaybackUiState()
            _playbackTimeSec.value = 0.0
            _authCredentials.value = AuthCredentials()
            updateMediaSessionState()
            updateNotification()

            val cookieManager = CookieManager.getInstance()
            cookieManager.removeAllCookies {
                cookieManager.flush()
                WebStorage.getInstance().deleteAllData()
                webView?.clearCache(true)
                webView?.loadUrl(BackgroundWebView.APPLE_MUSIC_URL)
            }
        }
    }

    fun shutdownService() {
        CookieManager.getInstance().flush()
        pausePlayback()
        onServiceShutdown?.invoke()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_desc)
            setShowBadge(false)
        }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(channel)
    }

    fun startAudioCaptureWithProjection(resultCode: Int, data: Intent) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        try {
            val notification = buildNotification()
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
            val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
            val projection = mpm?.getMediaProjection(resultCode, data)
            if (projection != null) {
                AudioVisualizerEngine.startWithProjection(this, projection)
            } else {
                Log.w(TAG, "getMediaProjection returned null")
                startForegroundCompat()
            }
        } catch (e: Exception) {
            Log.e(TAG, "startAudioCaptureWithProjection failed: ${e.message}", e)
            startForegroundCompat()
        }
    }

    fun stopAudioCapture() {
        AudioVisualizerEngine.stop()
        // Downgrade foreground service back to mediaPlayback only so the system recording badge clears immediately
        startForegroundCompat()
    }

    private fun startForegroundCompat() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevPendingIntent = serviceActionIntent(ACTION_PREVIOUS, 1)
        val playPausePendingIntent = serviceActionIntent(ACTION_PLAY_PAUSE, 2)
        val nextPendingIntent = serviceActionIntent(ACTION_NEXT, 3)

        val playPauseIcon = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
        val playPauseLabel = if (isPlaying) getString(R.string.cd_pause) else getString(R.string.cd_play)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_music_note)
            .setContentTitle(currentTitle.ifBlank { getString(R.string.notification_default_title) })
            .setContentText(currentArtist.ifBlank { getString(R.string.notification_default_artist) })
            .setContentIntent(contentPendingIntent)
            .setOngoing(isPlaying)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(R.drawable.ic_skip_previous, getString(R.string.cd_previous), prevPendingIntent)
            .addAction(playPauseIcon, playPauseLabel, playPausePendingIntent)
            .addAction(R.drawable.ic_skip_next, getString(R.string.cd_next), nextPendingIntent)
            .setStyle(
                MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .build()
    }

    private fun serviceActionIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, PlaybackService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun updateMediaSessionState() {
        val state = if (isPlaying) {
            PlaybackStateCompat.STATE_PLAYING
        } else {
            PlaybackStateCompat.STATE_PAUSED
        }
        val playbackState = PlaybackStateCompat.Builder()
            .setActions(
                PlaybackStateCompat.ACTION_PLAY or
                    PlaybackStateCompat.ACTION_PAUSE or
                    PlaybackStateCompat.ACTION_PLAY_PAUSE or
                    PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                    PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                    PlaybackStateCompat.ACTION_STOP
            )
            .setState(state, PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN, 1.0f)
            .build()
        mediaSession.setPlaybackState(playbackState)

        val metadata = MediaMetadataCompat.Builder()
            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, currentTitle)
            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, currentArtist)
            .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, currentAlbum)
            .build()
        mediaSession.setMetadata(metadata)
    }

    /**
     * Bridge exposed to tv_bridge.js inside music.apple.com as `window.AndroidBridge`.
     */
    inner class WebAppBridge {
        @JavascriptInterface
        fun onPlaybackStateChanged(title: String, artist: String, album: String, playing: Boolean) {
            mainHandler.post {
                val changed = title != currentTitle ||
                    artist != currentArtist ||
                    album != currentAlbum ||
                    playing != isPlaying

                currentTitle = title.ifBlank { getString(R.string.notification_default_title) }
                currentArtist = artist.ifBlank { getString(R.string.notification_default_artist) }
                currentAlbum = album
                isPlaying = playing

                if (playing) {
                    acquireWakeLock()
                } else {
                    releaseWakeLock()
                }

                if (changed) {
                    updateMediaSessionState()
                    updateNotification()
                }
            }
        }

        @JavascriptInterface
        fun onPlaybackDetailsUpdated(
            songId: String,
            title: String,
            artist: String,
            album: String,
            artworkUrl: String,
            playing: Boolean,
            currentTimeSec: Double,
            durationSec: Double
        ) {
            mainHandler.post {
                val prev = _playbackState.value
                val resolvedTitle = title.ifBlank { prev.title }
                val resolvedArtist = if (title.isNotBlank()) artist else prev.artist
                val resolvedAlbum = if (title.isNotBlank()) album else prev.album
                val resolvedArtwork = artworkUrl.ifBlank { if (title.isBlank()) prev.artworkUrl else "" }
                val resolvedSongId = songId.ifBlank { if (title.isBlank()) prev.songId else "" }

                _playbackTimeSec.value = currentTimeSec

                val metaChanged = resolvedSongId != prev.songId ||
                    resolvedTitle != prev.title ||
                    resolvedArtist != prev.artist ||
                    resolvedAlbum != prev.album ||
                    resolvedArtwork != prev.artworkUrl ||
                    playing != prev.isPlaying ||
                    kotlin.math.abs(durationSec - prev.durationSec) > 0.5

                if (resolvedSongId.isNotBlank()) {
                    lastNonEmptySongId = resolvedSongId
                    if (recentAutoplayIds.lastOrNull() != resolvedSongId) {
                        recentAutoplayIds.addLast(resolvedSongId)
                        while (recentAutoplayIds.size > 40) recentAutoplayIds.removeFirst()
                    }
                }
                if (resolvedArtist.isNotBlank()) {
                    lastNonEmptyArtist = resolvedArtist
                }

                if (playing) {
                    hasActivePlaybackSession = true
                }

                if (resolvedTitle.isNotBlank() && resolvedSongId.isNotBlank()) {
                    val saveKey = "$resolvedSongId|$resolvedTitle|$resolvedArtwork|${durationSec.toInt()}"
                    if (saveKey != lastSavedTrackKey) {
                        lastSavedTrackKey = saveKey
                        getSharedPreferences("dreammusic_tv_prefs", Context.MODE_PRIVATE).edit()
                            .putString("last_song_id", resolvedSongId)
                            .putString("last_song_title", resolvedTitle)
                            .putString("last_song_artist", resolvedArtist)
                            .putString("last_song_album", resolvedAlbum)
                            .putString("last_song_artwork", resolvedArtwork)
                            .putFloat("last_song_duration", durationSec.toFloat())
                            .apply()
                    }
                }

                if (metaChanged) {
                    _playbackState.value = PlaybackUiState(
                        songId = resolvedSongId,
                        title = resolvedTitle,
                        artist = resolvedArtist,
                        album = resolvedAlbum,
                        artworkUrl = resolvedArtwork,
                        isPlaying = playing,
                        currentTimeSec = currentTimeSec,
                        durationSec = durationSec
                    )
                }
            }
        }

        @JavascriptInterface
        fun onAuthCredentialsUpdated(
            developerToken: String,
            musicUserToken: String,
            storefront: String,
            isAuthorized: Boolean
        ) {
            mainHandler.post {
                val wasAuthorized = _authCredentials.value.isAuthorized
                _authCredentials.value = AuthCredentials(
                    developerToken = developerToken,
                    musicUserToken = musicUserToken,
                    storefront = storefront.ifBlank { "us" },
                    isAuthorized = isAuthorized
                )
                if (isAuthorized) {
                    CookieManager.getInstance().flush()
                    if (!wasAuthorized) {
                        onUserJustAuthorized?.invoke()
                    }
                }
            }
        }

        @JavascriptInterface
        fun onAuthIframeChanged(visible: Boolean) {
            mainHandler.post {
                if (!visible) {
                    CookieManager.getInstance().flush()
                }
                onAuthIframeChanged?.invoke(visible)
            }
        }

        @JavascriptInterface
        fun onPlaybackError(message: String) {
            mainHandler.post {
                onPlaybackError?.invoke(message)
            }
        }

        @JavascriptInterface
        fun onPlaybackEnded() {
            mainHandler.post {
                // Ignore spurious ended events emitted during MusicKit cold startup before anything played
                if (!hasActivePlaybackSession) {
                    return@post
                }
                // If Autoplay (infinite playback) is enabled and Repeat is Off, automatically queue related tracks
                if (_autoplayEnabled.value && _repeatMode.value == 0 && _authCredentials.value.isAuthorized && !isFetchingAutoplay) {
                    isFetchingAutoplay = true
                    val seedSongId = lastNonEmptySongId
                    val seedArtist = lastNonEmptyArtist
                    val exclude = recentAutoplayIds.toSet()
                    val creds = _authCredentials.value
                    serviceScope.launch {
                        val nextIds = autoplayApiClient.getAutoplayNextTracks(
                            lastSongId = seedSongId,
                            lastArtist = seedArtist,
                            excludeIds = exclude,
                            creds = creds
                        )
                        isFetchingAutoplay = false
                        if (nextIds.isNotEmpty()) {
                            playSongs(nextIds, startIndex = 0)
                        } else {
                            clearEndedPlaybackState()
                        }
                    }
                    return@post
                }
                clearEndedPlaybackState()
            }
        }
    }

    private fun clearEndedPlaybackState() {
        mainHandler.post {
            releaseWakeLock()
            currentTitle = getString(R.string.notification_default_title)
            currentArtist = getString(R.string.notification_default_artist)
            currentAlbum = ""
            isPlaying = false
            _playbackState.value = PlaybackUiState()
            _playbackTimeSec.value = 0.0
            updateMediaSessionState()
            updateNotification()
        }
    }
}
