# Keep JavascriptInterface methods for WebView bridge
-keepclassmembers class tw.teddream.dreammusic.PlaybackService$WebAppBridge {
    @android.webkit.JavascriptInterface <methods>;
}
