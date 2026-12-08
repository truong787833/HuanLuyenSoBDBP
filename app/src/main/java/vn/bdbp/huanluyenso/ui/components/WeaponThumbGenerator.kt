package vn.bdbp.huanluyenso.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.bdbp.huanluyenso.data.WeaponInfo
import vn.bdbp.huanluyenso.data.WeaponRepository
import java.io.File
import java.io.FileOutputStream

private fun thumbCacheFile(context: Context, weapon: WeaponInfo, linkedName: String?): File {
    val dir = File(context.cacheDir, "weapon_thumbs").apply { mkdirs() }
    val modeKey = when {
        !linkedName.isNullOrBlank() -> "glb_${linkedName.hashCode()}"
        weapon.isCustomModel && !weapon.customGlbFileName.isNullOrBlank() -> "cust_${weapon.customGlbFileName.hashCode()}"
        else -> "proc"
    }
    return File(dir, "${weapon.id}_$modeKey.png")
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun rememberWeaponThumbnails(weapons: List<WeaponInfo>): Map<String, Bitmap> {
    val context = LocalContext.current
    val thumbs = remember { mutableStateMapOf<String, Bitmap>() }
    var pendingWeapons by remember { mutableStateOf<List<Pair<WeaponInfo, String>>>(emptyList()) }
    var pageReady by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    LaunchedEffect(weapons) {
        val toRender = mutableListOf<Pair<WeaponInfo, String>>()
        withContext(Dispatchers.IO) {
            for (w in weapons) {
                val linkedName = WeaponRepository.getLinkedGlbName(context, w.id)
                val cacheFile = thumbCacheFile(context, w, linkedName)
                if (cacheFile.exists() && cacheFile.length() > 0) {
                    val bmp = BitmapFactory.decodeFile(cacheFile.absolutePath)
                    if (bmp != null) {
                        withContext(Dispatchers.Main) {
                            thumbs[w.id] = bmp
                        }
                        continue
                    }
                }
                val glbUrl = when {
                    linkedName != null -> "https://appassets.androidplatform.net/linked_models/${w.id}.glb"
                    w.isCustomModel && !w.customGlbFileName.isNullOrBlank() ->
                        "https://appassets.androidplatform.net/custom_models/${Uri.encode(w.customGlbFileName)}"
                    else -> ""
                }
                toRender.add(w to glbUrl)
            }
        }
        pendingWeapons = toRender
    }

    if (pendingWeapons.isNotEmpty()) {
        val assetLoader = remember(context) {
            WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
                .addPathHandler(
                    "/custom_models/",
                    WebViewAssetLoader.InternalStoragePathHandler(
                        context,
                        WeaponRepository.getCustomModelsDir(context)
                    )
                )
                .addPathHandler("/linked_models/") { path ->
                    val id = path.removeSuffix(".glb")
                    val uri = WeaponRepository.getLinkedGlbUri(context, id)
                    if (uri != null) {
                        runCatching {
                            context.contentResolver.openInputStream(uri)?.let {
                                WebResourceResponse("model/gltf-binary", null, it)
                            }
                        }.getOrNull()
                    } else null
                }
                .build()
        }

        var currentIndex by remember(pendingWeapons) { mutableStateOf(0) }

        LaunchedEffect(pageReady, pendingWeapons, currentIndex) {
            val wv = webViewRef ?: return@LaunchedEffect
            if (!pageReady || currentIndex >= pendingWeapons.size) return@LaunchedEffect
            val (weapon, glbUrl) = pendingWeapons[currentIndex]
            val js = """
                (function() {
                    if (window.WeaponEngine && window.WeaponEngine.renderThumbnail) {
                        window.WeaponEngine.renderThumbnail('${weapon.id}', '$glbUrl', function(url) {
                            window.ThumbBridge.onThumb('${weapon.id}', url || '');
                        });
                    } else {
                        window.ThumbBridge.onThumb('${weapon.id}', '');
                    }
                })();
            """.trimIndent()
            wv.evaluateJavascript(js, null)
        }

        DisposableEffect(Unit) {
            onDispose {
                webViewRef?.destroy()
                webViewRef = null
            }
        }

        AndroidView(
            modifier = Modifier
                .size(1.dp)
                .alpha(0f),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(1, 1)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = true
                    addJavascriptInterface(object {
                        @JavascriptInterface
                        fun onThumb(weaponId: String, dataUrl: String) {
                            if (dataUrl.startsWith("data:image/png;base64,")) {
                                runCatching {
                                    val b64 = dataUrl.substringAfter("base64,")
                                    val bytes = Base64.decode(b64, Base64.DEFAULT)
                                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                    val weapon = pendingWeapons.firstOrNull { it.first.id == weaponId }?.first
                                    if (bmp != null && weapon != null) {
                                        val linkedName = WeaponRepository.getLinkedGlbName(ctx, weapon.id)
                                        val outFile = thumbCacheFile(ctx, weapon, linkedName)
                                        FileOutputStream(outFile).use { fos -> fos.write(bytes) }
                                        post { thumbs[weaponId] = bmp }
                                    }
                                }
                            }
                            post {
                                if (currentIndex + 1 < pendingWeapons.size) {
                                    currentIndex++
                                } else {
                                    pendingWeapons = emptyList()
                                }
                            }
                        }
                    }, "ThumbBridge")

                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest
                        ): WebResourceResponse? = assetLoader.shouldInterceptRequest(request.url)

                        override fun onPageFinished(view: WebView?, url: String?) {
                            pageReady = true
                        }
                    }
                    loadUrl("https://appassets.androidplatform.net/assets/viewer.html")
                    webViewRef = this
                }
            }
        )
    }

    return thumbs
}
