package com.r3ap3redit.anisurgex.player

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.os.Message
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayInputStream

private const val TAG = "WebViewPlayer"

private val MEGA_ALLOWED_HOSTS = setOf(
    "meg.anisurge.lol",
    "megaplay.buzz",
    "megacloud.blog",
    "megacloud.tv",
    "megacloud.store",
    "megacloud.club",
    "vidtube.site",
    "anikototv.to",
)

private val MEGA_BLOCKED_HOSTS = listOf(
    "doubleclick.net",
    "googlesyndication.com",
    "googleadservices.com",
    "adnxs.com",
    "propellerads.com",
    "popads.net",
    "popcash.net",
    "go2cloud.org",
    "onclickads.net",
    "exoclick.com",
    "trafficjunky.net",
    "taboola.com",
    "outbrain.com",
)

private val MEGA_BLOCKED_KEYWORDS = listOf(
    "/ads",
    "/ad/",
    "advert",
    "banner",
    "popup",
    "popunder",
    "tracking",
    "analytics",
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun hostMatches(host: String, allowedHost: String): Boolean =
    host == allowedHost || host.endsWith(".$allowedHost")

private fun emptyWebResponse(): WebResourceResponse = WebResourceResponse(
    "text/plain",
    "utf-8",
    ByteArrayInputStream(ByteArray(0)),
)

private fun htmlAttrEscape(value: String): String = value
    .replace("&", "&amp;")
    .replace("\"", "&quot;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")

/** JS injected for flix-if (iframe-based player using postMessage protocol).
 *  Acts as a bridge: sends commands via postMessage into the iframe,
 *  listens for time/status events from the iframe, and forwards them to Kotlin. */
private val FLIX_IF_BRIDGE_JS = """
(function() {
  var MAX_TRIES = 100;
  var tries = 0;
  var pollInterval = null;
  var statusInterval = null;
  var connectionDelay = 100;

  function postCommand(cmd, val) {
    var iframe = document.querySelector('iframe');
    if (!iframe || !iframe.contentWindow) return;
    try {
      iframe.contentWindow.postMessage({ command: cmd, value: val }, '*');
    } catch(e) {}
  }

  function findPlayer() {
    var iframe = document.querySelector('iframe,#flix-player,video');
    if (!iframe) {
      if (++tries < MAX_TRIES) setTimeout(findPlayer, connectionDelay);
      else {
        Android.onReady();
        Android.onError('FlixIf player not found');
      }
      return;
    }
    Android.onReady();

    // Poll for time every 1s
    if (!pollInterval) {
      pollInterval = setInterval(function() { postCommand('getTime'); }, 1000);
    }
    // Poll for status every 3s
    if (!statusInterval) {
      statusInterval = setInterval(function() { postCommand('getStatus'); }, 3000);
    }

    // Start retry loop (exponential backoff) until first message received
    function retryConnect(delay) {
      if (window.__anisurgePlayer) return;
      postCommand('getStatus');
      postCommand('getTime');
      var next = Math.min(delay * 2, 5000);
      setTimeout(function() { retryConnect(next); }, delay);
    }
    retryConnect(connectionDelay);

    // Listen for messages from the iframe (several host payload shapes)
    window.addEventListener('message', function(event) {
      var data = event.data;
      if (!data) return;
      if (typeof data === 'string') {
        try { data = JSON.parse(data); } catch (e) { return; }
      }
      if (typeof data !== 'object') return;

      var status = data.playerStatus || data.status || (data.data && data.data.status);
      var time = data.currentTime;
      var dur = data.duration;
      if (typeof time !== 'number' && data.time != null) time = Number(data.time);
      if (typeof time !== 'number' && data.data && data.data.position != null) time = Number(data.data.position);
      if (typeof time !== 'number' && data.data && data.data.currentTime != null) time = Number(data.data.currentTime);
      if (typeof dur !== 'number' && data.data && data.data.duration != null) dur = Number(data.data.duration);

      // Some embeds report ms; normalize to seconds when clearly ms-scale.
      if (typeof time === 'number' && isFinite(time) && time > 36000) time = time / 1000;
      if (typeof dur === 'number' && isFinite(dur) && dur > 36000) dur = dur / 1000;

      if (status === 'Playing' || status === 'playing' || status === 'play') { Android.onPlay(); }
      else if (status === 'Paused' || status === 'paused' || status === 'pause') { Android.onPause(); }
      else if (status === 'Ended' || status === 'ended' || status === 'complete' || status === 'finished') { Android.onEnded(); }
      else if (status === 'Ready' || status === 'ready') { Android.onReady(); }

      if (typeof time === 'number' && isFinite(time) && time >= 0) {
        Android.onTimeUpdate(time);
      }
      if (typeof dur === 'number' && isFinite(dur) && dur > 0) {
        Android.onDuration(dur);
      }
    });
  }

  // Expose player controls for Kotlin bridge
  window.__anisurgePlayer = {
    play:    function() { postCommand('play'); },
    pause:   function() { postCommand('pause'); },
    seek:    function(t) { postCommand('seek', t); },
    speed:   function(s) { postCommand('speed', s); },
    mute:    function(m) { postCommand(m ? 'mute' : 'unmute'); },
    volume:  function(v) { postCommand('volume', v); },
  };

  setTimeout(findPlayer, 500);
})();
""".trimIndent()

private val FLIX_IF_HOSTS = setOf(
    "flixcloud.cc",
    "fetch.flixcloud",
)

private fun iframeShellHtml(embedUrl: String): String {
    val escapedUrl = htmlAttrEscape(embedUrl)
    return """
        <!doctype html>
        <html>
        <head>
          <meta charset="utf-8">
          <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
          <style>
            html, body { margin:0; padding:0; width:100%; height:100%; background:#000; overflow:hidden; }
            iframe { display:block; width:100%; height:100%; border:0; background:#000; }
          </style>
        </head>
        <body>
          <iframe id="megaplay-player" src="$escapedUrl" width="100%" height="100%" frameborder="0" scrolling="no" allow="autoplay; fullscreen" allowfullscreen></iframe>
          <script>
            (function() {
              var iframe = document.getElementById('megaplay-player');
              function parseMessage(raw) {
                try { return typeof raw === 'string' ? JSON.parse(raw) : raw; } catch (e) { return null; }
              }
              function seekTo(seconds) {
                seconds = Number(seconds || 0);
                if (!iframe || !iframe.contentWindow || !isFinite(seconds) || seconds <= 0) return;
                iframe.contentWindow.postMessage(JSON.stringify({ cmd: 'SEEK', value: seconds }), '*');
              }
              window.__anisurgeMegaplaySeek = seekTo;
              iframe.onload = function() {
                var start = Number(Android.getStartPositionSeconds ? Android.getStartPositionSeconds() : 0);
                if (isFinite(start) && start > 0) {
                  setTimeout(function() { seekTo(start); }, 1000);
                  setTimeout(function() { seekTo(start); }, 2500);
                }
                Android.onReady();
              };
              window.addEventListener('message', function(event) {
                if (event.origin && event.origin !== 'https://megaplay.buzz' && event.origin !== 'https://meg.anisurge.lol') return;
                var data = parseMessage(event.data);
                if (!data) return;
                var position = NaN;
                var duration = NaN;
                if (data.type === 'progress') {
                  position = Number(data.currentTime || 0);
                  duration = Number(data.duration || 0);
                } else if (data.type === 'complete') {
                  Android.onEnded();
                  return;
                } else if (data.channel === 'megacloud' && data.event === 'time') {
                  position = Number(data.time || 0);
                  duration = Number(data.duration || 0);
                } else if (data.event === 'PLAY_TIMING' && data.data) {
                  position = Number(data.data.position || 0);
                  duration = Number(data.data.duration || 0);
                } else {
                  return;
                }
                if (isFinite(position) && position >= 0) Android.onTimeUpdate(position);
                if (isFinite(duration) && duration > 0) Android.onDuration(duration);
                Android.onBuffering(false);
              });
            })();
          </script>
        </body>
        </html>
    """.trimIndent()
}

/**
 * JS injected after every page load.
 * Finds the <video> element (retrying up to ~5s), then:
 *  - Forwards play/pause/timeupdate/durationchange/waiting/playing/ended/error events to Kotlin.
 *  - Exposes window.__anisurgePlayer for imperative control (play/pause/seek/speed/mute/volume).
 */
private val PLAYER_JS = """
(function() {
  var MAX_TRIES = 50;
  var tries = 0;
  function findAndBind() {
    var video = document.querySelector('video');
    if (!video) {
      if (++tries < MAX_TRIES) { setTimeout(findAndBind, 100); }
      else {
        // Cross-origin iframe players (Megaplay, etc.) hide their internal video
        // element from the host page. That is expected; mark the iframe ready and
        // let the provider's player controls handle playback.
        Android.onReady();
      }
      return;
    }

    // Hide native HTML5 chrome so only Anisurge Compose PlayerControls show.
    // (Uncontrolled embeds show eye/logo + browser bars — image #121 style.)
    try {
      video.controls = false;
      video.removeAttribute('controls');
      video.setAttribute('controlsList', 'nodownload nofullscreen noremoteplayback');
      video.setAttribute('disablePictureInPicture', 'true');
      video.setAttribute('playsinline', 'true');
      video.setAttribute('webkit-playsinline', 'true');
    } catch (e) {}

    // Control API
    window.__anisurgePlayer = {
      play:    function() { video.play().catch(function(){}); },
      pause:   function() { video.pause(); },
      seek:    function(t) { video.currentTime = t; },
      speed:   function(s) { video.playbackRate = s; },
      mute:    function(m) { video.muted = !!m; },
      volume:  function(v) { video.volume = Math.max(0, Math.min(1, v)); },
    };

    // Autoplay policies often leave embeds muted; default to audible unless host says mute.
    try {
      video.muted = false;
      video.defaultMuted = false;
      video.volume = 1.0;
      video.removeAttribute('muted');
    } catch (e) {}

    // Events → Kotlin bridge
    video.addEventListener('play',           function() { Android.onPlay(); });
    video.addEventListener('pause',          function() { Android.onPause(); });
    video.addEventListener('ended',          function() { Android.onEnded(); });
    video.addEventListener('waiting',        function() { Android.onBuffering(true); });
    video.addEventListener('playing',        function() { Android.onBuffering(false); });
    video.addEventListener('durationchange', function() {
      if (video.duration && isFinite(video.duration)) {
        Android.onDuration(video.duration);
      }
    });
    video.addEventListener('timeupdate', function() {
      Android.onTimeUpdate(video.currentTime);
    });
    video.addEventListener('error', function(e) {
      var msg = video.error ? ('code=' + video.error.code + ' ' + (video.error.message || '')) : 'unknown';
      Android.onError(msg);
    });

    // If video already has metadata (e.g. resumed page) push it immediately
    if (video.duration && isFinite(video.duration)) {
      Android.onDuration(video.duration);
    }
    if (video.currentTime > 0) {
      Android.onTimeUpdate(video.currentTime);
    }
    Android.onReady();
  }
  findAndBind();
})();
""".trimIndent()

/** CSS injected to strip native video chrome inside embeds. */
private val HIDE_NATIVE_CONTROLS_CSS = """
(function() {
  try {
    var style = document.getElementById('anisurge-hide-controls');
    if (!style) {
      style = document.createElement('style');
      style.id = 'anisurge-hide-controls';
      style.textContent = [
        'video::-webkit-media-controls { display:none !important; -webkit-appearance:none !important; }',
        'video::-webkit-media-controls-enclosure { display:none !important; }',
        'video::-webkit-media-controls-panel { display:none !important; }',
        'video::-webkit-media-controls-play-button { display:none !important; }',
        'video::-webkit-media-controls-start-playback-button { display:none !important; }',
        'video { outline:none !important; }',
        'video::-webkit-media-controls-overlay-play-button { display:none !important; }',
      ].join('\\n');
      (document.head || document.documentElement).appendChild(style);
    }
    document.querySelectorAll('video').forEach(function(v) {
      v.controls = false;
      v.removeAttribute('controls');
    });
  } catch (e) {}
})();
""".trimIndent()

/** Kotlin-side JS interface injected as "Android" into the WebView. */
private class PlayerBridge(
    private val state: VideoPlayerState,
    private val onFinishedCallback: (() -> Unit)?,
) {
    private var lastLoggedPosition = -1
    @JavascriptInterface fun getStartPositionSeconds(): Double = state.config.startPosition.coerceAtLeast(0.0)
    @JavascriptInterface fun onReady()                { state.hasLoadedMedia = true; state.error = null }
    @JavascriptInterface fun onPlay()                 { state.isPlaying = true; state.isPaused = false; state.isBuffering = false }
    @JavascriptInterface fun onPause()                { state.isPaused = true; state.isPlaying = false }
    @JavascriptInterface fun onEnded()                { state.isPlaying = false; onFinishedCallback?.invoke() }
    @JavascriptInterface fun onBuffering(buffering: Boolean) { state.isBuffering = buffering }
    /** Normalize ms→seconds if the embed reports millisecond timestamps. */
    private fun normalizePlaybackSeconds(value: Double): Double {
        // > 10h as seconds is unrealistic for episode embeds; treat as ms.
        return if (value > 36_000.0) value / 1000.0 else value
    }

    @JavascriptInterface fun onDuration(dur: Double) {
        val seconds = normalizePlaybackSeconds(dur)
        state.duration = seconds
        if (seconds > state.peakPlaybackDuration) state.peakPlaybackDuration = seconds
    }
    @JavascriptInterface fun onTimeUpdate(pos: Double) {
        val seconds = normalizePlaybackSeconds(pos)
        state.position = seconds
        if (seconds > state.peakPlaybackPosition) state.peakPlaybackPosition = seconds
        val whole = seconds.toInt()
        if (whole >= 0 && whole / 5 != lastLoggedPosition / 5) {
            lastLoggedPosition = whole
            Log.d(TAG, "webview progress position=$seconds duration=${state.duration}")
        }
    }
    @JavascriptInterface fun onError(msg: String) {
        Log.e(TAG, "JS error: $msg")
        state.error = "Stream error: $msg"
        state.isBuffering = false
    }

    @JavascriptInterface fun postMessage(message: String) {
        try {
            val json = JSONObject(message)
            when (json.optString("type")) {
                "progress" -> {
                    val position = json.optDouble("currentTime", 0.0)
                    val duration = json.optDouble("duration", 0.0)
                    if (position >= 0.0) onTimeUpdate(position)
                    if (duration > 0.0) onDuration(duration)
                    onBuffering(false)
                }
                "complete" -> onEnded()
            }
        } catch (_: Exception) {
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun WebViewVideoPlayerSurface(
    embedUrl: String,
    state: VideoPlayerState,
    modifier: Modifier,
    headers: Map<String, String>?,
    onFinished: (() -> Unit)?,
) {
    val context = LocalContext.current
    val currentOnFinished by rememberUpdatedState(onFinished)
    val directWebViewHost = remember(embedUrl) {
        embedUrl.substringAfter("://", embedUrl).substringBefore("/")
            .removePrefix("www.")
            .lowercase()
    }
    val shouldLoadDirectly = directWebViewHost == "meg.anisurge.lol" || directWebViewHost == "vidtube.site"
    val shouldUseMegaGuards = directWebViewHost == "meg.anisurge.lol" || directWebViewHost == "vidtube.site"
    val isFlixIf = FLIX_IF_HOSTS.any { directWebViewHost.contains(it, ignoreCase = true) }

    // Build the WebView once per URL; a new URL means a new video session.
    val webView = remember(embedUrl) {
        val activity = context.findActivity()
        var fullscreenView: View? = null
        var fullscreenCallback: WebChromeClient.CustomViewCallback? = null
        var previousSystemBars: Pair<Boolean, Boolean>? = null
        var previousBarsBehavior: Int? = null
        var previousRequestedOrientation: Int? = null

        fun hideFullscreenView() {
            val view = fullscreenView ?: return
            val decor = activity?.window?.decorView as? ViewGroup
            runCatching { view.clearFocus() }
            runCatching { decor?.removeView(view) }
            previousSystemBars?.let { (statusVisible, navVisible) ->
                activity?.let { host ->
                    val controller = androidx.core.view.WindowInsetsControllerCompat(host.window, host.window.decorView)
                    val status = androidx.core.view.WindowInsetsCompat.Type.statusBars()
                    val nav = androidx.core.view.WindowInsetsCompat.Type.navigationBars()
                    if (statusVisible) controller.show(status) else controller.hide(status)
                    if (navVisible) controller.show(nav) else controller.hide(nav)
                    previousBarsBehavior?.let { controller.systemBarsBehavior = it }
                }
            }
            previousRequestedOrientation?.let { runCatching { activity?.requestedOrientation = it } }
            fullscreenCallback?.onCustomViewHidden()
            fullscreenView = null
            fullscreenCallback = null
            previousSystemBars = null
            previousBarsBehavior = null
            previousRequestedOrientation = null
        }

        @SuppressLint("SetJavaScriptEnabled")
        WebView(context).apply {
            WebView.setWebContentsDebuggingEnabled(true)
            setBackgroundColor(AndroidColor.BLACK)
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            overScrollMode = WebView.OVER_SCROLL_NEVER
            // WebView is focusable by default — focus recovery on AndroidView remove crashes
            // Compose ("pending composition has not been applied"). Video embeds need no IME.
            isFocusable = false
            isFocusableInTouchMode = false
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                                allowFileAccess = false
                allowContentAccess = false
                mediaPlaybackRequiresUserGesture = false
                javaScriptCanOpenWindowsAutomatically = false
                setSupportMultipleWindows(false)
                loadsImagesAutomatically = true
                // Desktop UA — many embed players block mobile UA or show a different player
                userAgentString = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
                    "AppleWebKit/537.36 (KHTML, like Gecko) " +
                    "Chrome/124.0.0.0 Safari/537.36"
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                cacheMode = android.webkit.WebSettings.LOAD_DEFAULT
                builtInZoomControls = false
                displayZoomControls = false
            }
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

            addJavascriptInterface(
                PlayerBridge(state, { currentOnFinished?.invoke() }),
                "Android",
            )
            addJavascriptInterface(
                PlayerBridge(state, { currentOnFinished?.invoke() }),
                "ReactNativeWebView",
            )

            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                    state.isBuffering = true
                    state.hasLoadedMedia = false
                }

                override fun onPageFinished(view: WebView, url: String) {
                    state.isBuffering = false
                    // Strip native HTML5 chrome first, then bind control bridge.
                    view.evaluateJavascript(HIDE_NATIVE_CONTROLS_CSS, null)
                    if (isFlixIf) {
                        view.evaluateJavascript(FLIX_IF_BRIDGE_JS, null)
                    } else {
                        view.evaluateJavascript(PLAYER_JS, null)
                    }
                    // Re-apply hide after embed JS may re-enable controls.
                    view.postDelayed({
                        view.evaluateJavascript(HIDE_NATIVE_CONTROLS_CSS, null)
                        view.evaluateJavascript(PLAYER_JS, null)
                    }, 600)
                    view.postDelayed({
                        view.evaluateJavascript(HIDE_NATIVE_CONTROLS_CSS, null)
                    }, 2000)
                    // If autoPlay is set, try pressing play after a short delay to let the
                    // embed's own JS initialise its player first.
                    if (state.config.autoPlay) {
                        view.postDelayed({
                            view.evaluateJavascript(
                                "if(window.__anisurgePlayer) window.__anisurgePlayer.play();",
                                null,
                            )
                        }, 800)
                    }
                }

                override fun onReceivedError(
                    view: WebView,
                    request: WebResourceRequest,
                    error: WebResourceError,
                ) {
                    if (request.isForMainFrame) {
                        state.error = "Failed to load embed page"
                        state.isBuffering = false
                    }
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest,
                ): Boolean {
                    if (!shouldUseMegaGuards) return false
                    val host = request.url.host?.removePrefix("www.") ?: return true
                    val allowed = MEGA_ALLOWED_HOSTS.any { hostMatches(host, it) }
                    return !allowed
                }

                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest,
                ): WebResourceResponse? {
                    if (!shouldUseMegaGuards) return null
                    val host = request.url.host?.removePrefix("www.") ?: return null
                    val url = request.url.toString()
                    val shouldBlock = MEGA_BLOCKED_HOSTS.any { blocked -> hostMatches(host, blocked) } ||
                        MEGA_BLOCKED_KEYWORDS.any { keyword -> url.contains(keyword, ignoreCase = true) }
                    if (shouldBlock) {
                        Log.d(TAG, "blocked mega ad request: $url")
                        return emptyWebResponse()
                    }
                    return null
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?,
                ): Boolean {
                    return false
                }

                override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                    val decor = activity?.window?.decorView as? ViewGroup
                    if (decor == null) {
                        callback.onCustomViewHidden()
                        return
                    }
                    if (fullscreenView != null) hideFullscreenView()
                    fullscreenView = view
                    fullscreenCallback = callback
                    val insets = androidx.core.view.ViewCompat.getRootWindowInsets(decor)
                    previousSystemBars = (insets?.isVisible(androidx.core.view.WindowInsetsCompat.Type.statusBars()) ?: true) to
                        (insets?.isVisible(androidx.core.view.WindowInsetsCompat.Type.navigationBars()) ?: true)
                    val controller = androidx.core.view.WindowInsetsControllerCompat(activity.window, decor)
                    previousBarsBehavior = controller.systemBarsBehavior
                    previousRequestedOrientation = activity.requestedOrientation
                    if (!com.r3ap3redit.anisurgex.platform.isQuestBuild) {
                        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    }
                    view.setBackgroundColor(AndroidColor.BLACK)
                    decor.addView(
                        view,
                        ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        ),
                    )
                    controller.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                }

                override fun onHideCustomView() {
                    hideFullscreenView()
                }

                override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
                    Log.d(TAG, "[JS] ${consoleMessage.message()} (${consoleMessage.sourceId()}:${consoleMessage.lineNumber()})")
                    return true
                }

                override fun onProgressChanged(view: WebView, newProgress: Int) {
                    if (newProgress < 100) state.isBuffering = true
                }
            }

            Log.d(TAG, "loading webview url=$embedUrl")
            loadUrl(embedUrl)
        }
    }

    // ── React to app-side control commands ──────────────────────────────────

    LaunchedEffect(state.pauseRequested) {
        val js = if (state.pauseRequested) "pause" else "play"
        withContext(Dispatchers.Main) {
            webView.evaluateJavascript(
                "if(window.__anisurgePlayer) window.__anisurgePlayer.$js();",
                null,
            )
        }
        state.isPaused = state.pauseRequested
    }

    LaunchedEffect(state.seekTarget) {
        val target = state.seekTarget ?: return@LaunchedEffect
        state.seekTarget = null
        state.lastUserSeekAtMs = kotlin.time.Clock.System.now().toEpochMilliseconds()
        withContext(Dispatchers.Main) {
            webView.evaluateJavascript(
                "if(window.__anisurgeMegaplaySeek) window.__anisurgeMegaplaySeek(${target}); else if(window.__anisurgePlayer) window.__anisurgePlayer.seek(${target});",
                null,
            )
        }
        state.position = target
    }

    LaunchedEffect(state.playbackSpeed) {
        withContext(Dispatchers.Main) {
            webView.evaluateJavascript(
                "if(window.__anisurgePlayer) window.__anisurgePlayer.speed(${state.playbackSpeed});",
                null,
            )
        }
    }

    // Re-apply mute/volume when the embed binds (hasLoadedMedia) AND when user changes them.
    // First LaunchedEffect often runs before __anisurgePlayer exists → silent streams.
    LaunchedEffect(state.isMuted, state.volume, state.hasLoadedMedia) {
        if (!state.hasLoadedMedia) return@LaunchedEffect
        val m = if (state.isMuted) "true" else "false"
        val v = (state.volume / 100.0).coerceIn(0.0, 1.0)
        withContext(Dispatchers.Main) {
            webView.evaluateJavascript(
                """
                (function(){
                  var p = window.__anisurgePlayer;
                  if (!p) return;
                  p.mute($m);
                  p.volume($v);
                  try {
                    var v = document.querySelector('video');
                    if (v) {
                      v.muted = $m;
                      v.volume = $v;
                      if (!$m) v.removeAttribute('muted');
                    }
                  } catch(e) {}
                })();
                """.trimIndent(),
                null,
            )
        }
    }

    // Screenshot is not supported for iframe servers
    LaunchedEffect(state.screenshotRequestCount) {
        if (state.screenshotRequestCount > 0) {
            state.screenshotResult = "Screenshot not supported for iframe servers"
        }
    }

    // Keep screen on while playing
    LaunchedEffect(state.isPlaying, state.isPaused, state.isBuffering) {
        webView.keepScreenOn = (state.isPlaying || state.isBuffering) && !state.isPaused
    }

    // Dispose: stop the WebView when leaving composition
    DisposableEffect(embedUrl) {
        onDispose {
            runCatching { webView.clearFocus() }
            runCatching {
                webView.evaluateJavascript(
                    "if(window.__anisurgePlayer) window.__anisurgePlayer.pause();",
                    null,
                )
            }
            runCatching { webView.stopLoading() }
        }
    }

    val webHost = remember(webView) {
        com.r3ap3redit.anisurgex.ui.wrapNonFocusableForCompose(context, webView)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { webHost },
            modifier = Modifier.fillMaxSize(),
            onRelease = { host ->
                com.r3ap3redit.anisurgex.ui.clearFocusQuietly(view = host)
            },
        )
    }
}
