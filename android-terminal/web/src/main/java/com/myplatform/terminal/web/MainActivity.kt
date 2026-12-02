package com.myplatform.terminal.web

import android.annotation.SuppressLint
import android.content.Intent
import android.net.http.SslError
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import com.myplatform.terminal.web.data.AndroidDeviceInfo
import com.myplatform.terminal.web.data.AndroidNetworkMonitor
import com.myplatform.terminal.web.data.AppSettings
import com.myplatform.terminal.web.data.DeviceInfo
import com.myplatform.terminal.web.data.NetworkMonitor
import com.myplatform.terminal.web.data.PreferencesSettings
import com.myplatform.terminal.web.data.TerminalIdentity
import com.myplatform.terminal.web.page.PageProblem
import com.myplatform.terminal.web.page.PageProblems
import com.myplatform.terminal.web.page.TerminalPage
import com.myplatform.terminal.web.page.WebViewVersion
import com.myplatform.terminal.web.ui.Cover
import com.myplatform.terminal.web.ui.PageOverlay
import com.myplatform.terminal.web.ui.TerminalWebTheme

/** Asks the page first: true when it handled the back button, false on its first screen, null when it can't tell. */
private const val BACK_SCRIPT =
    "(function(){var p=window.terminalPage;return p&&typeof p.back==='function'?p.back()===true:null})()"

/** True once the terminal page runs. */
private const val PAGE_SCRIPT = "(function(){var p=window.terminalPage;return !!(p&&typeof p.back==='function')})()"

/** The terminal page starts after the load ends, once its code is downloaded: a slow network needs time. */
private const val PAGE_START_TIMEOUT_MS = 20_000L
private const val PAGE_CHECK_INTERVAL_MS = 1_000L

/**
 * Shows the terminal page of the web app for the ID of this terminal. A native screen covers the page while it opens,
 * and when it can't open.
 */
class MainActivity : ComponentActivity() {
    private lateinit var appSettings: AppSettings
    private lateinit var device: DeviceInfo
    private lateinit var network: NetworkMonitor
    private lateinit var root: FrameLayout
    private lateinit var overlay: ComposeView
    private var webView: WebView? = null
    private val cover = mutableStateOf<Cover>(Cover.Loading)
    private val handler = Handler(Looper.getMainLooper())

    /** Waits for the terminal page to start in the page that loaded. */
    private var pageCheck: Runnable? = null

    /** The address the page was last opened at. */
    private var pageUrl = ""
    private var clearHistory = false
    private var backPending = false
    private var settingsOpen = false
    private var oldWebViewAccepted = false

    private val settingsLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        settingsOpen = false
        if (it.resultCode == RESULT_OK) open()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appSettings = PreferencesSettings(this, BuildConfig.WEB_APP_URL, BuildConfig.BACKEND_URL)
        device = AndroidDeviceInfo(this)
        network = AndroidNetworkMonitor(this)

        overlay = ComposeView(this).apply {
            setContent {
                TerminalWebTheme {
                    PageOverlay(
                        cover = cover.value,
                        onRetry = ::open,
                        onSettings = ::openSettings,
                        onOpenAnyway = {
                            oldWebViewAccepted = true
                            open()
                        },
                    )
                }
            }
        }
        root = FrameLayout(this)
        root.addView(overlay, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        setContentView(root)
        onBackPressedDispatcher.addCallback(this) { back() }
        open()
    }

    override fun onResume() {
        super.onResume()
        webView?.onResume()
    }

    override fun onPause() {
        // The page sees it's hidden, e.g. behind the payment screen, and refreshes its list when it shows again.
        webView?.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        stopPageCheck()
        webView?.let {
            root.removeView(it)
            it.destroy()
        }
        webView = null
        super.onDestroy()
    }

    /** Opens the page with the settings, from scratch: at start, after the settings changed, or to try again. */
    private fun open() {
        backPending = false
        stopPageCheck()
        val version = runCatching { WebView.getCurrentWebViewPackage()?.versionName }.getOrNull()
        if (!oldWebViewAccepted && !WebViewVersion.isSupported(version)) {
            show(Cover.Problem(PageProblems.oldWebView(version.orEmpty(), WebViewVersion.MINIMUM_MAJOR)))
            return
        }
        val view = webView ?: try {
            createWebView().also { webView = it }
        } catch (e: RuntimeException) {
            // No WebView is installed, or it doesn't load.
            show(Cover.Problem(PageProblems.noWebView()))
            return
        }
        val webAppUrl = appSettings.webAppUrl
        val backendUrl = appSettings.backendUrl
        val terminalId = TerminalIdentity.resolve(appSettings.terminalIdOverride, device.deviceName())
        pageUrl = TerminalPage.url(webAppUrl, terminalId, backendUrl)
        view.settings.mixedContentMode = if (TerminalPage.needsMixedContent(webAppUrl, backendUrl)) {
            WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        } else {
            WebSettings.MIXED_CONTENT_NEVER_ALLOW
        }
        clearHistory = true
        show(Cover.Loading)
        view.loadUrl(pageUrl)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(): WebView {
        WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
        return WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.setSupportZoom(false)
            webViewClient = PageClient()
            root.addView(this, 0, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        }
    }

    private fun show(next: Cover) {
        cover.value = next
        overlay.isVisible = next != Cover.None
        // The error page of the WebView stays out of sight, and out of reach of screen readers.
        webView?.isInvisible = next is Cover.Problem
    }

    private fun fail(problem: PageProblem) {
        // The first error of a load says the most.
        if (cover.value !is Cover.Problem) show(Cover.Problem(problem))
    }

    /**
     * Shows a problem when the terminal page doesn't start: another page of the site, or a version of the web app
     * without the terminal page, would leave no way to the settings.
     */
    private fun checkPage(view: WebView) {
        stopPageCheck()
        val deadline = SystemClock.uptimeMillis() + PAGE_START_TIMEOUT_MS
        val check = object : Runnable {
            override fun run() {
                view.evaluateJavascript(PAGE_SCRIPT) { result ->
                    if (pageCheck !== this) return@evaluateJavascript
                    when {
                        result == "true" -> pageCheck = null
                        SystemClock.uptimeMillis() >= deadline -> {
                            pageCheck = null
                            fail(PageProblems.notTerminalPage(pageUrl))
                        }
                        else -> handler.postDelayed(this, PAGE_CHECK_INTERVAL_MS)
                    }
                }
            }
        }
        pageCheck = check
        handler.post(check)
    }

    private fun stopPageCheck() {
        pageCheck?.let(handler::removeCallbacks)
        pageCheck = null
    }

    private fun openSettings() {
        if (settingsOpen) return
        settingsOpen = true
        settingsLauncher.launch(Intent(this, SettingsActivity::class.java))
    }

    private fun back() {
        val view = webView
        if (cover.value != Cover.None || view == null) {
            finish()
            return
        }
        if (backPending) return
        backPending = true
        view.evaluateJavascript(BACK_SCRIPT) { result ->
            backPending = false
            when (result) {
                "true" -> Unit
                "false" -> finish()
                // Not the terminal page, or it isn't running.
                else -> if (view.canGoBack()) view.goBack() else finish()
            }
        }
    }

    private inner class PageClient : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val url = request.url.toString()
            if (TerminalPage.isSettingsLink(url)) {
                openSettings()
                return true
            }
            // The app only shows the web app: other sites and schemes stay closed.
            return !TerminalPage.isInWebApp(appSettings.webAppUrl, url)
        }

        override fun onPageFinished(view: WebView, url: String?) {
            if (clearHistory) {
                // Back doesn't return to the page as the previous settings opened it.
                view.clearHistory()
                clearHistory = false
            }
            if (cover.value == Cover.Loading) show(Cover.None)
            if (cover.value == Cover.None) checkPage(view)
        }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            if (request.isForMainFrame) {
                val problem = PageProblems.loadError(
                    error.errorCode, error.description?.toString(), network.isOnline(), pageUrl,
                )
                fail(problem)
            }
        }

        override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
            if (request.isForMainFrame && response.statusCode >= 400) {
                fail(PageProblems.httpError(response.statusCode, pageUrl))
            }
        }

        override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
            handler.cancel()
            if (cover.value == Cover.Loading && TerminalPage.isInWebApp(appSettings.webAppUrl, error.url)) {
                fail(PageProblems.sslError(pageUrl))
            }
        }

        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            // This WebView can't be used anymore: Try again opens the page in a new one.
            stopPageCheck()
            root.removeView(view)
            view.destroy()
            if (webView === view) webView = null
            show(Cover.Problem(PageProblems.crashed(pageUrl)))
            return true
        }
    }
}
