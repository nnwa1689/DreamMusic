package tw.teddream.dreammusic

import android.annotation.SuppressLint
import android.content.Context
import android.os.Message
import android.util.AttributeSet
import android.util.Log
import android.view.View
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient

/**
 * Custom WebView engineered for uninterrupted background audio playback on Android TV.
 *
 * Key behaviors:
 * - Overrides window/view visibility callbacks so Chromium does not suspend media or throttle JS
 *   when the user presses Home or switches to another TV app.
 * - Grants Widevine DRM (RESOURCE_PROTECTED_MEDIA_ID) required by Apple Music Web Player.
 * - Spoofs a desktop Chrome User-Agent so music.apple.com serves the full web player.
 */
class BackgroundWebView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : WebView(context, attrs, defStyleAttr) {

    companion object {
        private const val TAG = "BackgroundWebView"
        const val APPLE_MUSIC_URL = "https://music.apple.com/"

        // Desktop Chrome UA ensures Apple Music serves the full web player with Widevine EME
        // instead of redirecting to a mobile "Open in App" prompt.
        private const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/131.0.0.0 Safari/537.36"
    }

    var onPageReady: (() -> Unit)? = null
    private var bridgeScriptCache: String? = null

    @SuppressLint("SetJavaScriptEnabled")
    fun configure(bridge: Any) {
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = false
            displayZoomControls = false
            setSupportMultipleWindows(true)
            javaScriptCanOpenWindowsAutomatically = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            userAgentString = DESKTOP_USER_AGENT
            cacheMode = WebSettings.LOAD_DEFAULT
            // In Native TV mode, block hidden web page images to save 100+ MB of WebView renderer RAM
            blockNetworkImage = true
            loadsImagesAutomatically = false
        }

        // Apple ID sign-in and MusicKit require third-party cookies across apple.com subdomains
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(this, true)

        setLayerType(View.LAYER_TYPE_HARDWARE, null)
        isFocusable = true
        isFocusableInTouchMode = true

        addJavascriptInterface(bridge, "AndroidBridge")

        webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest?) {
                request ?: return
                val protectedMedia = request.resources.filter {
                    it == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
                }
                if (protectedMedia.isNotEmpty()) {
                    Log.d(TAG, "Granting Widevine DRM permission to ${request.origin}")
                    request.grant(protectedMedia.toTypedArray())
                } else {
                    request.deny()
                }
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                // Handle Apple ID Sign-In popups by loading the target URL in the main WebView
                val transport = resultMsg?.obj as? WebViewTransport ?: return false
                val tempWebView = WebView(context)
                tempWebView.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        v: WebView?,
                        req: WebResourceRequest?
                    ): Boolean {
                        val targetUrl = req?.url?.toString()
                        if (!targetUrl.isNullOrBlank()) {
                            this@BackgroundWebView.loadUrl(targetUrl)
                        }
                        tempWebView.destroy()
                        return true
                    }
                }
                transport.webView = tempWebView
                resultMsg.sendToTarget()
                return true
            }
        }

        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                // Keep all Apple Music & Apple ID auth navigations inside this WebView
                return false
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                Log.d(TAG, "Page finished: $url")
                CookieManager.getInstance().flush()
                injectTvBridge()
                onPageReady?.invoke()
            }
        }
    }

    fun injectTvBridge() {
        val script = bridgeScriptCache ?: run {
            try {
                context.assets.open("tv_bridge.js").bufferedReader().use { it.readText() }
                    .also { bridgeScriptCache = it }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to read tv_bridge.js", e)
                return
            }
        }
        evaluateJavascript(script, null)
    }

    /**
     * Critical for background playback: always report View.VISIBLE to Chromium so
     * pressing Home or switching apps does not suspend audio playback.
     */
    override fun onWindowVisibilityChanged(visibility: Int) {
        if (visibility != View.GONE && visibility != View.INVISIBLE) {
            super.onWindowVisibilityChanged(visibility)
        } else {
            super.onWindowVisibilityChanged(View.VISIBLE)
        }
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, View.VISIBLE)
    }
}
