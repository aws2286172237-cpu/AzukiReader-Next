package io.legado.app.feature.reader.sharecard

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import kotlin.coroutines.resume
import kotlin.math.roundToInt

private const val HTML_DESIGN_WIDTH_PX = 375
private const val HTML_RENDER_SCALE = 3f
private const val HTML_OUTPUT_WIDTH_PX = (HTML_DESIGN_WIDTH_PX * HTML_RENDER_SCALE).toInt() // 1125px
private const val HTML_MIN_HEIGHT_CSS = 220
private const val HTML_MAX_HEIGHT_CSS = 3200

/**
 * Renders a user-imported HTML/ZIP excerpt template into a high-DPI PNG-ready Bitmap.
 */
@SuppressLint("SetJavaScriptEnabled")
suspend fun renderExcerptHtmlBitmap(
    context: Context,
    payload: ExcerptSharePayload,
    template: ExcerptShareTemplate,
    palette: ExcerptCardPalette,
): Bitmap? = withContext(Dispatchers.Main) {
    runCatching {
        WebView.enableSlowWholeDocumentDraw()
        val html = template.renderHtml(payload, palette)
        val baseUrl = template.assetDir
            ?.takeIf { it.isNotBlank() }
            ?.let { dir ->
                val normalized = File(dir).absolutePath.trimEnd('/')
                "file://$normalized/"
            }
            ?: "https://local.azuki/"

        val webView = WebView(context.applicationContext).apply {
            setBackgroundColor(Color.TRANSPARENT)
            setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = true
                @Suppress("DEPRECATION")
                allowFileAccessFromFileURLs = true
                @Suppress("DEPRECATION")
                allowUniversalAccessFromFileURLs = false
                useWideViewPort = false
                loadWithOverviewMode = false
                textZoom = 100
                loadsImagesAutomatically = true
                blockNetworkImage = false
            }
            setInitialScale((HTML_RENDER_SCALE * 100).roundToInt())
        }

        try {
            val widthSpec = View.MeasureSpec.makeMeasureSpec(HTML_OUTPUT_WIDTH_PX, View.MeasureSpec.EXACTLY)
            val initialHeightSpec = View.MeasureSpec.makeMeasureSpec(1600, View.MeasureSpec.EXACTLY)
            webView.measure(widthSpec, initialHeightSpec)
            webView.layout(0, 0, HTML_OUTPUT_WIDTH_PX, 1600)

            val loaded = withTimeoutOrNull(6_000L) {
                suspendCancellableCoroutine<Boolean> { cont ->
                    var resumed = false
                    webView.webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!resumed && cont.isActive) {
                                resumed = true
                                cont.resume(true)
                            }
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?,
                        ) {
                            if (request?.isForMainFrame == true && !resumed && cont.isActive) {
                                resumed = true
                                cont.resume(false)
                            }
                        }
                    }
                    webView.loadDataWithBaseURL(baseUrl, html, "text/html", "UTF-8", null)
                }
            } ?: false

            if (!loaded) return@withContext null

            // Allow web fonts, local images, and layout scripts to settle.
            delay(220)

            val cssHeight = withTimeoutOrNull(1_500L) {
                suspendCancellableCoroutine<Int> { cont ->
                    webView.evaluateJavascript(
                        """
                        (function() {
                            var b = document.body;
                            var d = document.documentElement;
                            var h = Math.max(
                                b ? b.scrollHeight : 0,
                                b ? b.offsetHeight : 0,
                                d ? d.scrollHeight : 0,
                                d ? d.offsetHeight : 0
                            );
                            return Math.ceil(h);
                        })();
                        """.trimIndent(),
                    ) { raw ->
                        val parsed = raw?.trim()?.trim('"')?.toFloatOrNull()?.roundToInt()
                            ?: webView.contentHeight
                        if (cont.isActive) cont.resume(parsed)
                    }
                }
            } ?: webView.contentHeight

            val clampedCssHeight = cssHeight.coerceIn(HTML_MIN_HEIGHT_CSS, HTML_MAX_HEIGHT_CSS)
            val outputHeightPx = (clampedCssHeight * HTML_RENDER_SCALE).roundToInt()
                .coerceIn(480, 9600)

            val finalHeightSpec = View.MeasureSpec.makeMeasureSpec(outputHeightPx, View.MeasureSpec.EXACTLY)
            webView.measure(widthSpec, finalHeightSpec)
            webView.layout(0, 0, HTML_OUTPUT_WIDTH_PX, outputHeightPx)
            delay(80)

            val bitmap = Bitmap.createBitmap(
                HTML_OUTPUT_WIDTH_PX,
                outputHeightPx,
                Bitmap.Config.ARGB_8888,
            )
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            webView.draw(canvas)
            bitmap
        } finally {
            webView.stopLoading()
            webView.destroy()
        }
    }.getOrNull()
}
