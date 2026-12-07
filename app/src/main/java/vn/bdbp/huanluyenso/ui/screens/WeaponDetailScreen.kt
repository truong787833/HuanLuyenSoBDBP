package vn.bdbp.huanluyenso.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.util.Log
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import vn.bdbp.huanluyenso.data.WeaponInfo
import vn.bdbp.huanluyenso.data.WeaponPart
import vn.bdbp.huanluyenso.data.WeaponRepository
import vn.bdbp.huanluyenso.ui.theme.MilitaryGreenDark
import vn.bdbp.huanluyenso.ui.theme.StarYellow
import vn.bdbp.huanluyenso.ui.theme.ViewerBgDark

@Composable
fun WeaponDetailScreen(
    weapon: WeaponInfo,
    isFullscreen: Boolean,
    onToggleFullscreen: (Boolean) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            if (!isFullscreen) {
                NavigationBar {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.ViewInAr, contentDescription = null) },
                        label = { Text("Mô hình 3D") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.Tune, contentDescription = null) },
                        label = { Text("Thông số & Tháo lắp") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.Quiz, contentDescription = null) },
                        label = { Text("Tự kiểm tra") }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> Weapon3DTab(
                    weapon = weapon,
                    isFullscreen = isFullscreen,
                    onToggleFullscreen = onToggleFullscreen
                )

                1 -> SpecsAndDisassemblyTab(weapon = weapon)
                2 -> QuizTab(weapon = weapon)
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun Weapon3DTab(
    weapon: WeaponInfo,
    isFullscreen: Boolean,
    onToggleFullscreen: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var explodePercent by remember(weapon.id) { mutableFloatStateOf(0f) }
    var autoRotate by remember(weapon.id) { mutableStateOf(false) }
    var wireframe by remember(weapon.id) { mutableStateOf(false) }
    var selectedPart by remember(weapon.id) { mutableStateOf<WeaponPart?>(null) }
    var selectedPartTitle by remember(weapon.id) { mutableStateOf("") }

    // Chế độ Đố vui 3D (chạm đúng bộ phận)
    var touchQuizActive by remember(weapon.id) { mutableStateOf(false) }
    var touchQuizIndex by remember(weapon.id) { mutableIntStateOf(0) }
    var touchQuizFeedback by remember(weapon.id) { mutableStateOf<Pair<Boolean, String>?>(null) }
    val targetQuizPart = if (touchQuizActive && weapon.parts.isNotEmpty()) {
        weapon.parts[touchQuizIndex % weapon.parts.size]
    } else {
        null
    }

    // Nạp .glb thật theo nhu cầu trực tiếp từ thư mục tải về (không copy đúp)
    var linkedGlbName by remember(weapon.id) {
        mutableStateOf(WeaponRepository.getLinkedGlbName(context, weapon.id))
    }
    var useRealGlbMode by remember(weapon.id) { mutableStateOf(weapon.isCustomModel) }

    val glbLinkerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            WeaponRepository.linkExternalGlbUri(context, weapon.id, uri).onSuccess { name ->
                linkedGlbName = name
                useRealGlbMode = true
                explodePercent = 0f
                val url = "https://appassets.androidplatform.net/linked_models/${weapon.id}.glb?t=${System.currentTimeMillis()}"
                webViewRef?.evaluateJavascript(
                    "window.WeaponEngine && window.WeaponEngine.loadWeapon('${weapon.id}', '$url');",
                    null
                )
            }
        }
    }

    val assetLoader = remember(context, weapon.id) {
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
                val uri = WeaponRepository.getLinkedGlbUri(context, weapon.id)
                if (uri != null && path.endsWith(".glb", ignoreCase = true)) {
                    try {
                        val stream = context.contentResolver.openInputStream(uri)
                        if (stream != null) {
                            WebResourceResponse("model/gltf-binary", null, stream)
                        } else {
                            null
                        }
                    } catch (_: Exception) {
                        null
                    }
                } else {
                    null
                }
            }
            .build()
    }

    // Tự động giải phóng 100% RAM/VRAM của mô hình 3D khi thoát màn hình
    DisposableEffect(weapon.id) {
        onDispose {
            webViewRef?.let { wv ->
                wv.evaluateJavascript("window.WeaponEngine && window.WeaponEngine.disposeAll();", null)
                wv.loadUrl("about:blank")
                wv.destroy()
            }
            webViewRef = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ViewerBgDark)
    ) {
        // Khung hiển thị 3D chiếm phần lớn màn hình
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (isFullscreen) 1f else 0.72f)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        setBackgroundColor(android.graphics.Color.parseColor("#121814"))
                        webChromeClient = object : WebChromeClient() {
                            override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
                                Log.d("Weapon3D", "${consoleMessage.messageLevel()}: ${consoleMessage.message()} (${consoleMessage.lineNumber()})")
                                return true
                            }
                        }

                        addJavascriptInterface(
                            object {
                                @JavascriptInterface
                                fun onPartSelected(partId: String, partName: String) {
                                    post {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        if (touchQuizActive && targetQuizPart != null) {
                                            val isCorrect = partId == targetQuizPart.id
                                            touchQuizFeedback = if (isCorrect) {
                                                true to "Chính xác! Đó là $partName."
                                            } else {
                                                false to "Chưa đúng (bạn vừa chạm: $partName). Hãy thử lại!"
                                            }
                                        } else {
                                            selectedPart = weapon.parts.firstOrNull { it.id == partId }
                                            selectedPartTitle = partName
                                        }
                                    }
                                }
                            },
                            "AndroidBridge"
                        )

                        webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(
                                view: WebView?,
                                request: WebResourceRequest
                            ): WebResourceResponse? {
                                return assetLoader.shouldInterceptRequest(request.url)
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val glbArg = if (weapon.isCustomModel) weapon.assetGlbPath else ""
                                view?.evaluateJavascript(
                                    "window.WeaponEngine && window.WeaponEngine.loadWeapon('${weapon.id}', '$glbArg');",
                                    null
                                )
                            }
                        }

                        loadUrl("https://appassets.androidplatform.net/assets/viewer.html")
                        webViewRef = this
                    }
                }
            )

            // Nút Toàn màn hình / Đố vui 3D ở góc trên phải
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (weapon.parts.isNotEmpty() && !isFullscreen) {
                    FilterChip(
                        selected = touchQuizActive,
                        onClick = {
                            touchQuizActive = !touchQuizActive
                            touchQuizFeedback = null
                            selectedPart = null
                            selectedPartTitle = ""
                            webViewRef?.evaluateJavascript(
                                "window.WeaponEngine && window.WeaponEngine.setShowLabels(${!touchQuizActive});",
                                null
                            )
                        },
                        label = {
                            Text(if (touchQuizActive) "Thoát đố 3D" else "Đố vui 3D", color = Color.White)
                        }
                    )
                }

                IconButton(
                    onClick = { onToggleFullscreen(!isFullscreen) },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                ) {
                    Icon(
                        imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                        contentDescription = "Toàn màn hình",
                        tint = StarYellow
                    )
                }
            }

            // Banner Đố vui 3D (chạm đúng bộ phận)
            if (touchQuizActive && targetQuizPart != null) {
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(12.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MilitaryGreenDark.copy(alpha = 0.94f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "CÂU HỎI 3D (${touchQuizIndex % weapon.parts.size + 1}/${weapon.parts.size}):",
                            style = MaterialTheme.typography.labelSmall,
                            color = StarYellow,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Hãy chạm đúng vào bộ phận: ${targetQuizPart.name}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        touchQuizFeedback?.let { (ok, msg) ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (ok) Color(0xFFA5D6A7) else Color(0xFFFFAB91),
                                fontWeight = FontWeight.SemiBold
                            )
                            if (ok) {
                                Button(
                                    onClick = {
                                        touchQuizIndex++
                                        touchQuizFeedback = null
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text("Bộ phận tiếp theo")
                                }
                            }
                        }
                    }
                }
            }

            // Thẻ chú thích bộ phận nổi khi chạm
            androidx.compose.animation.AnimatedVisibility(
                visible = !touchQuizActive && (selectedPart != null || selectedPartTitle.isNotBlank()),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(10.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = selectedPart?.name ?: selectedPartTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    selectedPart = null
                                    selectedPartTitle = ""
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Đóng")
                            }
                        }
                        selectedPart?.let { part ->
                            Text(
                                text = "Tác dụng: ${part.functionDesc}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Bảo quản: ${part.maintenanceNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Bảng điều khiển nổi phía dưới
        if (!isFullscreen) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tách rời chi tiết (Exploded View)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${explodePercent.toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Slider(
                        value = explodePercent,
                        onValueChange = { value ->
                            explodePercent = value
                            webViewRef?.evaluateJavascript(
                                "window.WeaponEngine && window.WeaponEngine.setExplode($value);",
                                null
                            )
                        },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                explodePercent = 0f
                                autoRotate = false
                                wireframe = false
                                selectedPart = null
                                selectedPartTitle = ""
                                webViewRef?.evaluateJavascript(
                                    "window.WeaponEngine && (window.WeaponEngine.setExplode(0), window.WeaponEngine.setAutoRotate(false), window.WeaponEngine.setWireframe(false), window.WeaponEngine.resetView());",
                                    null
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Đặt lại", maxLines = 1)
                        }

                        if (!weapon.isCustomModel) {
                            FilterChip(
                                selected = useRealGlbMode,
                                onClick = {
                                    if (!useRealGlbMode) {
                                        val linked = WeaponRepository.getLinkedGlbUri(context, weapon.id)
                                        if (linked != null) {
                                            useRealGlbMode = true
                                            explodePercent = 0f
                                            val url = "https://appassets.androidplatform.net/linked_models/${weapon.id}.glb?t=${System.currentTimeMillis()}"
                                            webViewRef?.evaluateJavascript(
                                                "window.WeaponEngine && window.WeaponEngine.loadWeapon('${weapon.id}', '$url');",
                                                null
                                            )
                                        } else {
                                            glbLinkerLauncher.launch(arrayOf("*/*"))
                                        }
                                    } else {
                                        useRealGlbMode = false
                                        explodePercent = 0f
                                        webViewRef?.evaluateJavascript(
                                            "window.WeaponEngine && window.WeaponEngine.loadWeapon('${weapon.id}', '');",
                                            null
                                        )
                                    }
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.ViewInAr, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = {
                                    Text(if (useRealGlbMode) "Đang xem .glb thật" else "Nạp .glb thật")
                                }
                            )

                            if (linkedGlbName != null) {
                                IconButton(
                                    onClick = { glbLinkerLauncher.launch(arrayOf("*/*")) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FolderOpen,
                                        contentDescription = "Chọn file .glb khác"
                                    )
                                }
                            }
                        }

                        FilterChip(
                            selected = autoRotate,
                            onClick = {
                                autoRotate = !autoRotate
                                webViewRef?.evaluateJavascript(
                                    "window.WeaponEngine && window.WeaponEngine.setAutoRotate($autoRotate);",
                                    null
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Autorenew, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Tự xoay") }
                        )

                        FilterChip(
                            selected = wireframe,
                            onClick = {
                                wireframe = !wireframe
                                webViewRef?.evaluateJavascript(
                                    "window.WeaponEngine && window.WeaponEngine.setWireframe($wireframe);",
                                    null
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Khung dây") }
                        )
                    }
                }
            }
        } else {
            // Thanh kéo tách rời chi tiết ngay trong chế độ Toàn màn hình
            Surface(
                color = Color(0xE6121814),
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Tách rời chi tiết",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            if (useRealGlbMode) {
                                Surface(
                                    color = StarYellow.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = ".glb thật",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StarYellow,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${explodePercent.toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = StarYellow
                            )
                            OutlinedButton(
                                onClick = {
                                    explodePercent = 0f
                                    webViewRef?.evaluateJavascript(
                                        "window.WeaponEngine && (window.WeaponEngine.setExplode(0), window.WeaponEngine.resetView());",
                                        null
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("Đặt lại", fontSize = 11.sp, color = Color.White)
                            }
                        }
                    }

                    Slider(
                        value = explodePercent,
                        onValueChange = { value ->
                            explodePercent = value
                            webViewRef?.evaluateJavascript(
                                "window.WeaponEngine && window.WeaponEngine.setExplode($value);",
                                null
                            )
                        },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = StarYellow,
                            activeTrackColor = StarYellow,
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecsAndDisassemblyTab(weapon: WeaponInfo) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "TÍNH NĂNG KỸ CHIẾN THUẬT",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                weapon.specs.forEachIndexed { idx, spec ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = spec.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = spec.value,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (idx < weapon.specs.lastIndex) HorizontalDivider()
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "THỨ TỰ THÁO THÔNG THƯỜNG",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                weapon.disassemblySteps.forEach { step ->
                    Text(text = step, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "THỨ TỰ LẮP THÔNG THƯỜNG",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                weapon.assemblySteps.forEach { step ->
                    Text(text = step, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "LƯU Ý ĐẢM BẢO AN TOÀN",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                weapon.safetyNotes.forEach { note ->
                    Text(
                        text = "• $note",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun QuizTab(weapon: WeaponInfo) {
    if (weapon.quizQuestions.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Mô hình nhập ngoài chưa có bộ câu hỏi trắc nghiệm.",
                style = MaterialTheme.typography.bodyLarge
            )
        }
        return
    }

    val selectedAnswers = remember(weapon.id) { mutableStateMapOf<Int, Int>() }
    val answeredCount = selectedAnswers.size
    val correctCount = selectedAnswers.count { (qIdx, optIdx) ->
        weapon.quizQuestions[qIdx].correctIndex == optIdx
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        weapon.quizQuestions.forEachIndexed { qIdx, q ->
            val chosen = selectedAnswers[qIdx]
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Câu ${qIdx + 1}: ${q.question}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    q.options.forEachIndexed { optIdx, optText ->
                        val isChosen = chosen == optIdx
                        val isCorrect = optIdx == q.correctIndex
                        val bgColor = when {
                            chosen == null -> MaterialTheme.colorScheme.surfaceVariant
                            isCorrect -> Color(0xFFC8E6C9)
                            isChosen -> Color(0xFFFFCDD2)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val textColor = if (chosen != null && (isCorrect || isChosen)) {
                            Color.Black
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(bgColor)
                                .border(
                                    width = if (isChosen) 2.dp else 1.dp,
                                    color = if (isChosen) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable(enabled = chosen == null) {
                                    selectedAnswers[qIdx] = optIdx
                                }
                                .padding(12.dp)
                        ) {
                            Text(text = optText, color = textColor, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    if (chosen != null) {
                        Text(
                            text = "Giải thích: ${q.explanation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (answeredCount == weapon.quizQuestions.size) {
            val total = weapon.quizQuestions.size
            val rating = when {
                correctCount == total -> "Giỏi"
                correctCount >= 4 -> "Khá"
                correctCount >= 3 -> "Đạt"
                else -> "Chưa đạt"
            }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MilitaryGreenDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "KẾT QUẢ KIỂM TRA: $correctCount / $total CÂU ĐÚNG",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = StarYellow
                    )
                    Text(
                        text = "Xếp loại: $rating",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Button(
                        onClick = { selectedAnswers.clear() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StarYellow,
                            contentColor = Color.Black
                        )
                    ) {
                        Text("Làm lại bài kiểm tra", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

