package com.r3ap3redit.anisurgex.player

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Headless WebView stream resolver for dynamic/encrypted embed pages.
 * Captures final .m3u8 master playlist links while keeping background video decoding paused
 * to free hardware video decoders for the main player.
 */
@SuppressLint("StaticFieldLeak")
object FlixcloudBridge {
    private const val TAG = "FlixcloudBridge"

    private val main = Handler(Looper.getMainLooper())
    private val counter = AtomicLong(0)
    private val mutex = Mutex()
    private val pending = ConcurrentHashMap<String, CompletableDeferred<String?>>()

    @Volatile private var webView: WebView? = null
    @Volatile private var activeId: String? = null

    @SuppressLint("SetJavaScriptEnabled")
    fun attach(wv: WebView) {
        webView = wv
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true)
        with(wv.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            allowFileAccess = false
            allowContentAccess = false
            setSupportMultipleWindows(false)
            userAgentString = userAgentString.replace("; wv", "")
        }
        wv.addJavascriptInterface(Bridge, "AndroidFlixcloud")
        wv.webChromeClient = object : WebChromeClient() {
            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: android.os.Message?,
            ): Boolean {
                return false
            }
        }
        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                return false
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                val id = activeId ?: return
                view?.evaluateJavascript(captureScript(id), null)
            }

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?,
            ): WebResourceResponse? {
                val url = request?.url?.toString().orEmpty()
                if (url.contains(".m3u8", ignoreCase = true)) {
                    val id = activeId
                    main.postDelayed({ complete(id, url) }, 250)
                }
                return null
            }

            override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                complete(activeId, null)
                if (webView === view) webView = null
                return true
            }
        }
    }

    fun detach(wv: WebView) {
        if (webView !== wv) return
        webView = null
        activeId = null
        pending.entries.toList().forEach { (id, deferred) ->
            if (pending.remove(id, deferred)) deferred.complete(null)
        }
        wv.removeJavascriptInterface("AndroidFlixcloud")
    }

    suspend fun resolve(
        embedUrl: String,
        referer: String?,
        timeoutMs: Long = 10_000,
    ): String? = mutex.withLock {
        val id = counter.incrementAndGet().toString()
        val deferred = CompletableDeferred<String?>()
        pending[id] = deferred
        activeId = id
        loadWhenAttached(id, embedUrl, referer, SystemClock.elapsedRealtime() + timeoutMs)
        val result = withTimeoutOrNull(timeoutMs) { deferred.await() }
        if (!deferred.isCompleted) {
            pending.remove(id)
            main.post { if (activeId == id) webView?.loadUrl("about:blank") }
        }
        if (activeId == id) activeId = null
        result?.takeIf { it.contains(".m3u8", ignoreCase = true) }
    }

    private fun loadWhenAttached(id: String, target: String, referer: String?, deadlineMs: Long) {
        main.post(object : Runnable {
            override fun run() {
                if (activeId != id || !pending.containsKey(id)) return
                val wv = webView
                if (wv != null) {
                    wv.stopLoading()
                    wv.loadUrl(target, referer?.let { mapOf("Referer" to it) } ?: emptyMap())
                    return
                }
                if (SystemClock.elapsedRealtime() >= deadlineMs) {
                    complete(id, null)
                    return
                }
                main.postDelayed(this, 50)
            }
        })
    }

    object Bridge {
        @JavascriptInterface
        fun onResolved(id: String, url: String) {
            if (url.contains(".m3u8", ignoreCase = true)) complete(id, url)
        }
    }

    private fun complete(id: String?, url: String?) {
        val actualId = id ?: return
        pending.remove(actualId)?.complete(url)
        if (url != null) {
            main.post { if (activeId == actualId) webView?.loadUrl("about:blank") }
        }
    }

    private fun captureScript(id: String): String = """
        (function() {
          if (window.__aniliFlixHooked) return;
          window.__aniliFlixHooked = true;
          function report(value) {
            try {
              var url = String(value || '');
              if (url.indexOf('.m3u8') >= 0) {
                AndroidFlixcloud.onResolved('$id', url);
              }
            } catch (e) {}
          }
          function quietVideos() {
            try {
              var videos = document.querySelectorAll('video');
              for (var i = 0; i < videos.length; i++) {
                var video = videos[i];
                video.muted = true;
                video.autoplay = false;
                if (!video.paused) video.pause();
              }
            } catch (e) {}
          }
          function hookHls() {
            try {
              if (window.Hls && window.Hls.prototype && !window.Hls.prototype.__aniliFlixHooked) {
                var original = window.Hls.prototype.loadSource;
                window.Hls.prototype.__aniliFlixHooked = true;
                window.Hls.prototype.loadSource = function(source) {
                  report(source);
                  return original.apply(this, arguments);
                };
              }
            } catch (e) {}
          }
          try {
            var originalFetch = window.fetch;
            if (originalFetch && !originalFetch.__aniliFlixHooked) {
              var wrappedFetch = function(input, init) {
                report(typeof input === 'string' ? input : input && input.url);
                return originalFetch.apply(this, arguments).then(function(response) {
                  report(response && response.url);
                  return response;
                });
              };
              wrappedFetch.__aniliFlixHooked = true;
              window.fetch = wrappedFetch;
            }
          } catch (e) {}
          try {
            var originalOpen = XMLHttpRequest.prototype.open;
            if (originalOpen && !originalOpen.__aniliFlixHooked) {
              XMLHttpRequest.prototype.open = function(method, url) {
                report(url);
                return originalOpen.apply(this, arguments);
              };
              XMLHttpRequest.prototype.open.__aniliFlixHooked = true;
            }
          } catch (e) {}
          hookHls();
          quietVideos();
          setInterval(function() { hookHls(); quietVideos(); }, 100);
        })();
    """.trimIndent()
}
