package tw.teddream.dreammusic

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Main Android TV container Activity supporting both:
 * 1. Native Jetpack Compose TV UI (default) powered by Apple Music REST API + hidden MusicKit playback.
 * 2. Full WebView mode (1-click toggle) with native cursor overlay for login / fallback.
 */
class MainActivity : AppCompatActivity() {

    companion object {
        private const val PREFS_NAME = "apple_music_tv_prefs"
        private const val KEY_NATIVE_MODE = "native_mode"
    }

    private lateinit var webViewContainer: FrameLayout
    private lateinit var nativeCursorView: NativeCursorView
    private lateinit var nativeComposeView: ComposeView
    private lateinit var loadingIndicator: ProgressBar
    private lateinit var cursorModeBadge: TextView
    private lateinit var autoSignInOverlay: View

    private val apiClient = AppleMusicApiClient()
    private var playbackService: PlaybackService? = null
    private var serviceBound = false
    private var attachedWebView: BackgroundWebView? = null

    private var isNativeMode = true
    private var waitingForWebLogin = false
    private var isAutoOpeningSignIn = false
    private var cursorModeEnabled = false
    private var cursorAutoEnabledForAuth = false
    private var nativeBackHandler: (() -> Boolean)? = null
    private var fullscreenKeyHandler: ((KeyEvent) -> Boolean)? = null
    private var clearPendingPlayCallback: (() -> Unit)? = null
    private var keepScreenOnJob: Job? = null
    private var mediaProjectionDeclined = false
    private var mediaProjectionRequestInFlight = false

    private val recordAudioPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchMediaProjectionPrompt()
        } else {
            mediaProjectionDeclined = true
        }
    }

    private val mediaProjectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        mediaProjectionRequestInFlight = false
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            playbackService?.startAudioCaptureWithProjection(result.resultCode, data)
        } else {
            mediaProjectionDeclined = true
        }
    }

    private fun requestLiveAudioCapture() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        if (AudioVisualizerEngine.isSessionRunning || mediaProjectionRequestInFlight) return
        mediaProjectionDeclined = false
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            recordAudioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        launchMediaProjectionPrompt()
    }

    private fun stopLiveAudioCapture() {
        playbackService?.stopAudioCapture()
    }

    private fun launchMediaProjectionPrompt() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        if (AudioVisualizerEngine.isSessionRunning || mediaProjectionRequestInFlight) return
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager ?: return
        mediaProjectionRequestInFlight = true
        try {
            mediaProjectionLauncher.launch(mpm.createScreenCaptureIntent())
        } catch (_: Exception) {
            mediaProjectionRequestInFlight = false
            mediaProjectionDeclined = true
        }
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as PlaybackService.LocalBinder
            val svc = binder.getService()
            playbackService = svc
            serviceBound = true
            svc.onServiceShutdown = {
                runOnUiThread { finishAndRemoveTask() }
            }
            svc.onAuthIframeChanged = { authVisible ->
                runOnUiThread { handleAuthIframeChanged(authVisible) }
            }
            svc.onUserJustAuthorized = {
                runOnUiThread {
                    if (!isNativeMode && waitingForWebLogin) {
                        waitingForWebLogin = false
                        Toast.makeText(this@MainActivity, getString(R.string.toast_login_success), Toast.LENGTH_SHORT).show()
                        switchUiMode(native = true)
                        // Reload music.apple.com in background once so MusicKit switches to the user's true storefront (e.g. tw)
                        svc.reloadForStorefrontSync()
                    }
                }
            }
            svc.onPlaybackError = { message ->
                runOnUiThread {
                    clearPendingPlayCallback?.invoke()
                    val localizedMsg = when (message) {
                        "ERR_ENGINE_NOT_READY" -> getString(R.string.error_engine_not_ready)
                        "ERR_REGION_UNAVAILABLE" -> getString(R.string.error_region_unavailable)
                        "ERR_TRACK_UNAVAILABLE" -> getString(R.string.error_track_unavailable)
                        else -> message
                    }
                    Toast.makeText(this@MainActivity, localizedMsg, Toast.LENGTH_SHORT).show()
                }
            }
            keepScreenOnJob?.cancel()
            keepScreenOnJob = lifecycleScope.launch {
                var lastKeepScreenOn: Boolean? = null
                svc.playbackState.collect { state ->
                    if (state.isPlaying != lastKeepScreenOn) {
                        lastKeepScreenOn = state.isPlaying
                        if (state.isPlaying) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    }
                }
            }
            attachWebView(svc)
            bindComposeUi(svc)
            applyUiMode(isNativeMode)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            serviceBound = false
            playbackService = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webViewContainer = findViewById(R.id.webViewContainer)
        nativeCursorView = findViewById(R.id.nativeCursorView)
        nativeComposeView = findViewById(R.id.nativeComposeView)
        loadingIndicator = findViewById(R.id.loadingIndicator)
        cursorModeBadge = findViewById(R.id.cursorModeBadge)
        autoSignInOverlay = findViewById(R.id.autoSignInOverlay)

        // Always launch into Native TV Mode so users never get stuck in WebView on restart
        isNativeMode = true

        // Configure lightweight Coil ImageLoader (RGB_565 + 10% memory cache) for 2GB RAM TV boxes
        Coil.setImageLoader(
            ImageLoader.Builder(applicationContext)
                .allowRgb565(true)
                .memoryCache {
                    MemoryCache.Builder(applicationContext)
                        .maxSizePercent(0.10)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(cacheDir.resolve("image_cache"))
                        .maxSizeBytes(40L * 1024 * 1024)
                        .build()
                }
                .respectCacheHeaders(false)
                .build()
        )

        requestNotificationPermissionIfNeeded()

        val serviceIntent = Intent(this, PlaybackService::class.java)
        ContextCompat.startForegroundService(this, serviceIntent)
        bindService(serviceIntent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    override fun onStop() {
        CookieManager.getInstance().flush()
        super.onStop()
    }

    override fun onDestroy() {
        keepScreenOnJob?.cancel()
        keepScreenOnJob = null
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        detachWebView()
        if (serviceBound) {
            playbackService?.onServiceShutdown = null
            playbackService?.onAuthIframeChanged = null
            playbackService?.onUserJustAuthorized = null
            playbackService?.onPlaybackError = null
            unbindService(serviceConnection)
            serviceBound = false
        }
        super.onDestroy()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    100
                )
            }
        }
    }

    private fun bindComposeUi(service: PlaybackService) {
        nativeComposeView.setContent {
            NativeTvApp(
                playbackStateFlow = service.playbackState,
                playbackTimeSecFlow = service.playbackTimeSec,
                repeatModeFlow = service.repeatMode,
                shuffleEnabledFlow = service.shuffleEnabled,
                autoplayEnabledFlow = service.autoplayEnabled,
                authCredentialsFlow = service.authCredentials,
                apiClient = apiClient,
                onRegisterFullscreenKeyHandler = { handler -> fullscreenKeyHandler = handler },
                onRequestLiveAudioCapture = { requestLiveAudioCapture() },
                onStopLiveAudioCapture = { stopLiveAudioCapture() },
                onPlayItem = { type, id, startIdx ->
                    service.playItem(type, id, startIdx)
                },
                onPlaySongs = { ids, startIdx, fbType, fbColId, fbLibId ->
                    service.playSongs(ids, startIdx, fbType, fbColId, fbLibId)
                },
                onRegisterClearPending = { cb -> clearPendingPlayCallback = cb },
                onTogglePlayPause = { service.togglePlayPause() },
                onNext = { service.nextTrack() },
                onPrevious = { service.previousTrack() },
                onSeekTo = { sec -> service.seekTo(sec) },
                onCycleRepeat = {
                    val next = service.cycleRepeatMode()
                    val msgRes = when (next) {
                        2 -> R.string.toast_repeat_all
                        1 -> R.string.toast_repeat_one
                        else -> R.string.toast_repeat_off
                    }
                    Toast.makeText(this@MainActivity, getString(msgRes), Toast.LENGTH_SHORT).show()
                },
                onToggleShuffle = {
                    val enabled = service.toggleShuffle()
                    val msgRes = if (enabled) R.string.toast_shuffle_on else R.string.toast_shuffle_off
                    Toast.makeText(this@MainActivity, getString(msgRes), Toast.LENGTH_SHORT).show()
                },
                onSetShuffle = { enabled -> service.setShuffleEnabled(enabled) },
                onToggleAutoplay = {
                    val enabled = service.toggleAutoplay()
                    val msgRes = if (enabled) R.string.toast_autoplay_on else R.string.toast_autoplay_off
                    Toast.makeText(this@MainActivity, getString(msgRes), Toast.LENGTH_SHORT).show()
                },
                onRefreshCredentials = { service.refreshCredentials() },
                onSwitchToWebView = {
                    val needLogin = !service.authCredentials.value.isAuthorized
                    if (needLogin) {
                        waitingForWebLogin = true
                    }
                    switchUiMode(native = false)
                    if (needLogin) {
                        cursorAutoEnabledForAuth = true
                        setNativeCursorMode(enabled = true, showToast = false)
                        nativeCursorView.resetToCenter()
                        setAutoSignInLoading(true)
                        attemptNativeTapSignIn(retriesLeft = 8)
                    }
                },
                currentLanguageTag = AppCompatDelegate.getApplicationLocales().toLanguageTags(),
                onSelectLanguage = { tag -> applyLanguageTag(tag) },
                onLogout = {
                    waitingForWebLogin = false
                    service.logout()
                    Toast.makeText(this@MainActivity, getString(R.string.toast_logout_success), Toast.LENGTH_SHORT).show()
                },
                onExitApp = { service.shutdownService() },
                onRegisterBackHandler = { handler -> nativeBackHandler = handler }
            )
        }
    }

    private fun attachWebView(service: PlaybackService) {
        val wv = service.getOrCreateWebView(this)
        (wv.parent as? ViewGroup)?.removeView(wv)
        webViewContainer.removeAllViews()
        webViewContainer.addView(
            wv,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        wv.onPageReady = {
            runOnUiThread {
                loadingIndicator.visibility = View.GONE
                service.refreshCredentials()
            }
        }
        if (wv.progress >= 90) {
            loadingIndicator.visibility = View.GONE
            service.refreshCredentials()
        }
        attachedWebView = wv
    }

    private fun detachWebView() {
        attachedWebView?.let { wv ->
            wv.onPageReady = null
            (wv.parent as? ViewGroup)?.removeView(wv)
        }
        playbackService?.detachActivityContext()
        attachedWebView = null
    }

    private fun switchUiMode(native: Boolean) {
        isNativeMode = native
        applyUiMode(native)
    }

    private fun applyUiMode(native: Boolean) {
        if (native) {
            setAutoSignInLoading(false)
            setNativeCursorMode(enabled = false, showToast = false)
            attachedWebView?.clearFocus()
            attachedWebView?.isFocusable = false
            attachedWebView?.isFocusableInTouchMode = false
            attachedWebView?.settings?.apply {
                blockNetworkImage = true
                loadsImagesAutomatically = false
            }
            // Keep WebView at full size (alpha=0) so Chromium never locks a zoomed-in 1px viewport
            webViewContainer.alpha = 0f
            webViewContainer.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
            loadingIndicator.visibility = View.GONE
            nativeComposeView.visibility = View.VISIBLE
            nativeComposeView.post {
                nativeComposeView.requestFocus()
            }
            playbackService?.refreshCredentials()
        } else {
            nativeComposeView.clearFocus()
            nativeComposeView.visibility = View.GONE
            webViewContainer.alpha = 1f
            webViewContainer.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
            attachedWebView?.settings?.apply {
                blockNetworkImage = false
                loadsImagesAutomatically = true
            }
            attachedWebView?.isFocusable = true
            attachedWebView?.isFocusableInTouchMode = true
            attachedWebView?.post {
                attachedWebView?.requestFocus()
            }
        }
    }

    private fun handleAuthIframeChanged(authVisible: Boolean) {
        if (isNativeMode) return
        if (authVisible) {
            setAutoSignInLoading(false)
            if (!cursorModeEnabled) {
                cursorAutoEnabledForAuth = true
                setNativeCursorMode(enabled = true, showToast = false)
                nativeCursorView.resetToCenter()
                Toast.makeText(this, R.string.auth_detected_cursor_on, Toast.LENGTH_LONG).show()
            }
        } else {
            if (cursorAutoEnabledForAuth) {
                cursorAutoEnabledForAuth = false
                setNativeCursorMode(enabled = false, showToast = false)
            }
            // Immediately check if login succeeded once the Apple ID auth iframe closes
            if (waitingForWebLogin) {
                playbackService?.refreshCredentials()
                webViewContainer.postDelayed({ playbackService?.refreshCredentials() }, 1500L)
                webViewContainer.postDelayed({ playbackService?.refreshCredentials() }, 3500L)
            }
        }
    }

    private fun setNativeCursorMode(enabled: Boolean, showToast: Boolean = true) {
        cursorModeEnabled = enabled
        nativeCursorView.visibility = if (enabled) View.VISIBLE else View.GONE
        cursorModeBadge.visibility = if (enabled) View.VISIBLE else View.GONE
        if (enabled) {
            nativeCursorView.invalidate()
        }
        attachedWebView?.evaluateJavascript(
            "window.__tvBridge && window.__tvBridge.setCursorMode(false);",
            null
        )
        if (showToast) {
            val msg = if (enabled) R.string.cursor_mode_on else R.string.cursor_mode_off
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }
    }

    private fun setAutoSignInLoading(loading: Boolean) {
        isAutoOpeningSignIn = loading
        autoSignInOverlay.visibility = if (loading) View.VISIBLE else View.GONE
    }

    private fun attemptNativeTapSignIn(retriesLeft: Int) {
        if (isNativeMode || !waitingForWebLogin) {
            setAutoSignInLoading(false)
            return
        }
        if (retriesLeft <= 0) {
            setAutoSignInLoading(false)
            return
        }
        val wv = attachedWebView ?: run {
            setAutoSignInLoading(false)
            return
        }
        wv.postDelayed({
            if (isNativeMode || !waitingForWebLogin) {
                setAutoSignInLoading(false)
                return@postDelayed
            }
            wv.evaluateJavascript("window.__tvBridge ? window.__tvBridge.getSignInButtonRatio() : ''") { raw ->
                val cleaned = raw?.trim()?.trim('"').orEmpty()
                val parts = cleaned.split(",")
                val xr = parts.getOrNull(0)?.toFloatOrNull()
                val yr = parts.getOrNull(1)?.toFloatOrNull()
                if (xr != null && yr != null && wv.width > 0 && wv.height > 0) {
                    val px = wv.width * xr
                    val py = wv.height * yr
                    dispatchNativeTap(px, py)
                    nativeCursorView.resetToCenter()
                    // Safety cap: dismiss overlay after 2.5s even if auth iframe callback arrives late
                    wv.postDelayed({ setAutoSignInLoading(false) }, 2500L)
                } else {
                    attemptNativeTapSignIn(retriesLeft - 1)
                }
            }
        }, 650L)
    }

    private fun dispatchNativeTap(x: Float, y: Float) {
        val wv = attachedWebView ?: return
        nativeCursorView.triggerClickFeedback()

        val downTime = SystemClock.uptimeMillis()
        val downEvent = MotionEvent.obtain(
            downTime,
            downTime,
            MotionEvent.ACTION_DOWN,
            x,
            y,
            0
        ).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }
        wv.dispatchTouchEvent(downEvent)
        downEvent.recycle()

        wv.postDelayed({
            val upTime = SystemClock.uptimeMillis()
            val upEvent = MotionEvent.obtain(
                downTime,
                upTime,
                MotionEvent.ACTION_UP,
                x,
                y,
                0
            ).apply {
                source = InputDevice.SOURCE_TOUCHSCREEN
            }
            wv.dispatchTouchEvent(upEvent)
            upEvent.recycle()
        }, 45L)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val keyCode = event.keyCode

        // Media keys & Menu work globally in both Native and WebView modes
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY -> {
                    playbackService?.playPlayback()
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                    playbackService?.pausePlayback()
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                    playbackService?.togglePlayPause()
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_NEXT -> {
                    playbackService?.nextTrack()
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                    playbackService?.previousTrack()
                    return true
                }
                KeyEvent.KEYCODE_MENU,
                KeyEvent.KEYCODE_INFO,
                KeyEvent.KEYCODE_BOOKMARK -> {
                    showTvMenu()
                    return true
                }
            }
        }

        // Long-press Back opens the TV menu in both modes
        if (keyCode == KeyEvent.KEYCODE_BACK && event.isLongPress) {
            showTvMenu()
            return true
        }

        // Fullscreen visualizer mode direct remote control
        if (isNativeMode && fullscreenKeyHandler != null && keyCode != KeyEvent.KEYCODE_BACK) {
            if (fullscreenKeyHandler?.invoke(event) == true) {
                return true
            }
        }

        // Native Compose Mode: let Compose handle all D-pad / Enter natively
        if (isNativeMode) {
            if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
                val handled = nativeBackHandler?.invoke() ?: false
                if (!handled) {
                    moveTaskToBack(true)
                }
                return true
            }
            if (event.action == KeyEvent.ACTION_DOWN && !nativeComposeView.hasFocus()) {
                nativeComposeView.requestFocus()
            }
            return super.dispatchKeyEvent(event)
        }

        // Block accidental D-pad / OK presses while auto-opening the Apple ID sign-in modal
        if (!isNativeMode && isAutoOpeningSignIn) {
            if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
                setAutoSignInLoading(false)
                waitingForWebLogin = false
                switchUiMode(native = true)
            }
            return true
        }

        // WebView Mode: D-pad navigation & Native Cursor Mode
        if (event.action == KeyEvent.ACTION_DOWN) {
            val isDpadDir = keyCode == KeyEvent.KEYCODE_DPAD_UP ||
                keyCode == KeyEvent.KEYCODE_DPAD_DOWN ||
                keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
                keyCode == KeyEvent.KEYCODE_DPAD_RIGHT

            if (isDpadDir) {
                val wv = attachedWebView ?: return super.dispatchKeyEvent(event)
                if (cursorModeEnabled) {
                    val step = (28f + (event.repeatCount.coerceAtMost(10) * 6f))
                    val dx = when (keyCode) {
                        KeyEvent.KEYCODE_DPAD_LEFT -> -step
                        KeyEvent.KEYCODE_DPAD_RIGHT -> step
                        else -> 0f
                    }
                    val dy = when (keyCode) {
                        KeyEvent.KEYCODE_DPAD_UP -> -step
                        KeyEvent.KEYCODE_DPAD_DOWN -> step
                        else -> 0f
                    }
                    val edge = nativeCursorView.moveBy(dx, dy)
                    if (edge == NativeCursorView.EdgeHit.TOP && dy < 0) {
                        wv.scrollBy(0, -140)
                    } else if (edge == NativeCursorView.EdgeHit.BOTTOM && dy > 0) {
                        wv.scrollBy(0, 140)
                    }
                    return true
                } else {
                    val direction = when (keyCode) {
                        KeyEvent.KEYCODE_DPAD_UP -> "up"
                        KeyEvent.KEYCODE_DPAD_DOWN -> "down"
                        KeyEvent.KEYCODE_DPAD_LEFT -> "left"
                        KeyEvent.KEYCODE_DPAD_RIGHT -> "right"
                        else -> return super.dispatchKeyEvent(event)
                    }
                    wv.evaluateJavascript(
                        "if(window.__tvBridge && !window.__tvBridge.isEditingText()) { window.__tvBridge.navigate('$direction'); }",
                        null
                    )
                    return true
                }
            }

            if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
                val wv = attachedWebView ?: return super.dispatchKeyEvent(event)
                if (cursorModeEnabled) {
                    dispatchNativeTap(nativeCursorView.cursorX, nativeCursorView.cursorY)
                    return true
                } else {
                    wv.evaluateJavascript(
                        "(function(){ if(window.__tvBridge && !window.__tvBridge.isEditingText()) { window.__tvBridge.select(); return true; } return false; })()",
                        null
                    )
                    return true
                }
            }
        }

        if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
            if (cursorModeEnabled) {
                cursorAutoEnabledForAuth = false
                setNativeCursorMode(enabled = false)
                return true
            }
            val wv = attachedWebView
            if (wv != null && wv.canGoBack()) {
                wv.goBack()
            } else {
                moveTaskToBack(true)
            }
            return true
        }

        return super.dispatchKeyEvent(event)
    }

    private fun toggleCursorMode() {
        cursorAutoEnabledForAuth = false
        setNativeCursorMode(enabled = !cursorModeEnabled)
    }

    private fun showTvMenu() {
        val switchLabel = if (isNativeMode) {
            getString(R.string.menu_switch_to_webview)
        } else {
            getString(R.string.menu_switch_to_native)
        }

        val items = if (isNativeMode) {
            arrayOf(
                switchLabel,
                getString(R.string.menu_language),
                getString(R.string.menu_play_pause),
                getString(R.string.menu_next_track),
                getString(R.string.menu_prev_track),
                getString(R.string.menu_background),
                getString(R.string.menu_exit)
            )
        } else {
            arrayOf(
                switchLabel,
                getString(R.string.menu_toggle_cursor),
                getString(R.string.menu_language),
                getString(R.string.menu_play_pause),
                getString(R.string.menu_next_track),
                getString(R.string.menu_prev_track),
                getString(R.string.menu_reload),
                getString(R.string.menu_home),
                getString(R.string.menu_background),
                getString(R.string.menu_exit)
            )
        }

        AlertDialog.Builder(this)
            .setTitle(R.string.menu_title)
            .setItems(items) { _, which ->
                if (isNativeMode) {
                    when (which) {
                        0 -> switchUiMode(native = false)
                        1 -> showLanguageDialog()
                        2 -> playbackService?.togglePlayPause()
                        3 -> playbackService?.nextTrack()
                        4 -> playbackService?.previousTrack()
                        5 -> moveTaskToBack(true)
                        6 -> playbackService?.shutdownService()
                    }
                } else {
                    when (which) {
                        0 -> switchUiMode(native = true)
                        1 -> toggleCursorMode()
                        2 -> showLanguageDialog()
                        3 -> playbackService?.togglePlayPause()
                        4 -> playbackService?.nextTrack()
                        5 -> playbackService?.previousTrack()
                        6 -> attachedWebView?.reload()
                        7 -> attachedWebView?.loadUrl(BackgroundWebView.APPLE_MUSIC_URL)
                        8 -> moveTaskToBack(true)
                        9 -> playbackService?.shutdownService()
                    }
                }
            }
            .show()
    }

    private fun applyLanguageTag(tag: String) {
        val locales = if (tag.isBlank()) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(tag)
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }

    private fun showLanguageDialog() {
        val currentTags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        val checkedIndex = when {
            currentTags.startsWith("zh", ignoreCase = true) -> 1
            currentTags.startsWith("en", ignoreCase = true) -> 2
            else -> 0
        }
        val labels = arrayOf(
            getString(R.string.language_system),
            getString(R.string.language_zh_tw),
            getString(R.string.language_en)
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.language_title)
            .setSingleChoiceItems(labels, checkedIndex) { dialog, which ->
                dialog.dismiss()
                val tag = when (which) {
                    1 -> "zh-TW"
                    2 -> "en"
                    else -> ""
                }
                applyLanguageTag(tag)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
