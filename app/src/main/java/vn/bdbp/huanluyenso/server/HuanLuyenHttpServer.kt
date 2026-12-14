package vn.bdbp.huanluyenso.server

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.media.MediaMetadataRetriever
import android.os.ParcelFileDescriptor
import fi.iki.elonen.NanoHTTPD
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import vn.bdbp.huanluyenso.R
import vn.bdbp.huanluyenso.chambia.data.ShootingRepository
import vn.bdbp.huanluyenso.chambia.engine.ShootingAnalyzer
import vn.bdbp.huanluyenso.chambia.model.TargetType
import vn.bdbp.huanluyenso.data.WeaponRepository
import vn.bdbp.huanluyenso.network.NetworkUtils
import vn.bdbp.huanluyenso.saban.data.ScenarioRepository
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import java.util.zip.ZipFile

class HuanLuyenHttpServer(
    private val context: Context,
    private val rootDir: File,
    port: Int,
    private val onClientAccess: ((uniqueDevices: Int, totalHits: Long) -> Unit)? = null
) : NanoHTTPD(port) {

    private val rootCanonicalPath: String = rootDir.canonicalPath
    private val uniqueClients = ConcurrentHashMap.newKeySet<String>()
    private val totalHits = AtomicLong(0L)
    private val pdfLock = Any()

    override fun serve(session: IHTTPSession): Response {
        if (session.method != Method.GET && session.method != Method.HEAD) {
            return newFixedLengthResponse(
                Response.Status.METHOD_NOT_ALLOWED,
                MIME_PLAINTEXT,
                "Phương thức không được hỗ trợ."
            )
        }

        val rawUri = session.uri ?: "/"
        when {
            rawUri == "/__logo.png" -> return serveBdbpLogo()
            rawUri == "/__manifest.json" -> return serveWebManifest()
            rawUri == "/__thumb" -> return serveMediaThumb(session)
            rawUri == "/__pdf_page" -> return servePdfPageImage(session)
            rawUri == "/__3d" -> return serveWeb3DPage()
            rawUri == "/__3d_data.json" -> return serveWeb3DDataJson()
            rawUri.startsWith("/__3d_assets/") -> return serveWeb3DAsset(rawUri.removePrefix("/__3d_assets/"))
            rawUri.startsWith("/__3d_linked/") && rawUri.endsWith(".glb") -> {
                val weaponId = rawUri.removePrefix("/__3d_linked/").removeSuffix(".glb")
                return serveLinkedGlb(weaponId)
            }
            rawUri.startsWith("/__3d_custom/") -> {
                val fileName = rawUri.removePrefix("/__3d_custom/")
                return serveCustomGlb(fileName)
            }
            rawUri == "/__saban" -> return serveWebSaBanPage()
            rawUri == "/__saban_data.json" -> return serveWebSaBanDataJson()
            rawUri.startsWith("/__saban_map/") -> {
                val fileName = rawUri.removePrefix("/__saban_map/")
                return serveWebSaBanMap(fileName)
            }
            rawUri == "/__chambia" -> return serveWebChamBiaPage()
            rawUri == "/__chambia_data.json" -> return serveWebChamBiaDataJson()
            rawUri.startsWith("/__chambia_img/") -> {
                val typeName = rawUri.removePrefix("/__chambia_img/")
                return serveWebChamBiaImage(typeName)
            }
            rawUri == "/atgt" || rawUri == "/__atgt" -> return serveAssetFile("web_atgt.html", "text/html; charset=utf-8")
            rawUri == "/data/atgt_questions.json" -> return serveAssetFile("data/atgt_questions.json", "application/json; charset=utf-8")
            rawUri == "/js/atgt_app.js" -> return serveAssetFile("js/atgt_app.js", "application/javascript; charset=utf-8")
            rawUri == "/css/web_ux.css" -> return serveAssetFile("css/web_ux.css", "text/css; charset=utf-8")
        }

        val decodedPath = try {
            URLDecoder.decode(rawUri, StandardCharsets.UTF_8.name())
        } catch (_: Exception) {
            rawUri
        }

        val relativePath = decodedPath.trimStart('/')
        val targetFile = if (relativePath.isEmpty()) {
            rootDir
        } else {
            File(rootDir, relativePath)
        }

        // Chống Path Traversal (không cho phép thoát ra ngoài thư mục gốc học liệu)
        val targetCanonical = try {
            targetFile.canonicalPath
        } catch (_: IOException) {
            return forbiddenResponse()
        }

        if (targetCanonical != rootCanonicalPath &&
            !targetCanonical.startsWith("$rootCanonicalPath${File.separator}")
        ) {
            return forbiddenResponse()
        }

        if (!targetFile.exists()) {
            return notFoundResponse(decodedPath)
        }

        val clientIp = session.remoteIpAddress ?: "unknown"
        if (clientIp != "unknown") {
            uniqueClients.add(clientIp)
        }
        val hits = totalHits.incrementAndGet()
        onClientAccess?.invoke(uniqueClients.size, hits)

        if (targetFile.isDirectory) {
            val indexHtml = File(targetFile, "index.html")
            if (indexHtml.exists() && indexHtml.isFile) {
                return serveFile(session, indexHtml)
            }
            val indexHtm = File(targetFile, "index.htm")
            if (indexHtm.exists() && indexHtm.isFile) {
                return serveFile(session, indexHtm)
            }
            return serveDirectoryHtml(targetFile, relativePath)
        }

        val isRawDownload = session.parameters["raw"]?.firstOrNull() == "1"
        val acceptHeader = session.headers["accept"].orEmpty()
        val wantsHtml = acceptHeader.contains("text/html", ignoreCase = true) || acceptHeader.isEmpty()

        if (!isRawDownload && wantsHtml && session.headers["range"] == null) {
            val ext = targetFile.extension.lowercase(Locale.getDefault())
            when (ext) {
                "pdf" -> return servePdfViewerHtml(targetFile, relativePath)
                "docx" -> return serveDocxViewerHtml(targetFile, relativePath)
                "mp3", "m4a", "wav", "ogg", "aac" -> return serveMediaPlayerHtml(targetFile, relativePath, isVideo = false)
                "mp4", "webm", "mkv", "mov" -> return serveMediaPlayerHtml(targetFile, relativePath, isVideo = true)
                "txt", "md", "csv", "log", "json", "xml", "py", "kt", "java", "js", "css" ->
                    return servePlainTextViewerHtml(targetFile, relativePath)
            }
        }

        return serveFile(session, targetFile)
    }

    private fun serveFile(session: IHTTPSession, file: File): Response {
        val mimeType = getMimeTypeForFileName(file.name)
        val fileLen = file.length()
        val rangeHeader = session.headers["range"]

        if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
            return servePartialContent(file, fileLen, mimeType, rangeHeader)
        }

        return try {
            val fis = FileInputStream(file)
            val response = newFixedLengthResponse(Response.Status.OK, mimeType, fis, fileLen)
            response.addHeader("Accept-Ranges", "bytes")
            response
        } catch (e: Exception) {
            newFixedLengthResponse(
                Response.Status.INTERNAL_ERROR,
                MIME_PLAINTEXT,
                "Lỗi đọc tệp: ${e.message}"
            )
        }
    }

    private fun servePartialContent(
        file: File,
        fileLen: Long,
        mimeType: String,
        rangeHeader: String
    ): Response {
        if (fileLen == 0L) {
            return rangeNotSatisfiable(fileLen)
        }

        val rangeSpec = rangeHeader.substring("bytes=".length).trim().split(",")[0].trim()
        val dashIndex = rangeSpec.indexOf('-')
        if (dashIndex == -1) {
            return rangeNotSatisfiable(fileLen)
        }

        val startPart = rangeSpec.substring(0, dashIndex).trim()
        val endPart = rangeSpec.substring(dashIndex + 1).trim()

        var startFrom: Long
        var endAt: Long

        try {
            if (startPart.isEmpty()) {
                // Dạng bytes=-500 (500 byte cuối)
                val suffixLength = endPart.toLong()
                if (suffixLength <= 0) return rangeNotSatisfiable(fileLen)
                startFrom = (fileLen - suffixLength).coerceAtLeast(0L)
                endAt = fileLen - 1
            } else {
                startFrom = startPart.toLong()
                endAt = if (endPart.isEmpty()) fileLen - 1 else endPart.toLong()
            }
        } catch (_: NumberFormatException) {
            return rangeNotSatisfiable(fileLen)
        }

        if (startFrom < 0 || startFrom >= fileLen || endAt < startFrom) {
            return rangeNotSatisfiable(fileLen)
        }
        if (endAt >= fileLen) {
            endAt = fileLen - 1
        }

        val contentLength = endAt - startFrom + 1

        return try {
            val fis = FileInputStream(file)
            skipFully(fis, startFrom)
            val boundedStream = BoundedInputStream(fis, contentLength)
            val response = newFixedLengthResponse(
                Response.Status.PARTIAL_CONTENT,
                mimeType,
                boundedStream,
                contentLength
            )
            response.addHeader("Accept-Ranges", "bytes")
            response.addHeader("Content-Range", "bytes $startFrom-$endAt/$fileLen")
            response
        } catch (e: Exception) {
            newFixedLengthResponse(
                Response.Status.INTERNAL_ERROR,
                MIME_PLAINTEXT,
                "Lỗi truyền dữ liệu: ${e.message}"
            )
        }
    }

    private fun skipFully(input: InputStream, bytesToSkip: Long) {
        var remaining = bytesToSkip
        while (remaining > 0) {
            val skipped = input.skip(remaining)
            if (skipped > 0) {
                remaining -= skipped
            } else {
                if (input.read() == -1) break
                remaining--
            }
        }
    }

    private fun rangeNotSatisfiable(fileLen: Long): Response {
        val response = newFixedLengthResponse(
            Response.Status.RANGE_NOT_SATISFIABLE,
            MIME_PLAINTEXT,
            "Dải byte yêu cầu không hợp lệ."
        )
        response.addHeader("Content-Range", "bytes */$fileLen")
        return response
    }

    private fun serveDirectoryHtml(dir: File, relativePath: String): Response {
        val children = dir.listFiles()
            ?.filter { !it.name.startsWith(".") }
            ?.sortedWith { a, b ->
                when {
                    a.isDirectory != b.isDirectory -> if (a.isDirectory) -1 else 1
                    else -> naturalCompare(a.name, b.name)
                }
            }
            ?: emptyList()

        val cleanRel = relativePath.trim('/')
        val currentTitle = if (cleanRel.isEmpty()) "Thư mục gốc học liệu" else "/$cleanRel"
        val parentRel = if (cleanRel.contains('/')) cleanRel.substringBeforeLast('/') else ""
        val breadcrumbHtml = buildBreadcrumbHtml(cleanRel)

        val itemsHtml = buildString {
            if (cleanRel.isNotEmpty()) {
                val backHref = if (parentRel.isEmpty()) "/" else NetworkUtils.buildFileUrl("", parentRel, true)
                append(
                    """
                    <a class="item back-item" href="$backHref" data-type="back">
                        <span class="icon icon-back">
                            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="m15 18-6-6 6-6"/></svg>
                        </span>
                        <span class="info">
                            <span class="name">Quay lại thư mục trước</span>
                            <span class="meta">Thư mục cấp trên</span>
                        </span>
                        <span class="arrow">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="m9 18 6-6-6-6"/></svg>
                        </span>
                    </a>
                    """.trimIndent()
                )
            }

            if (children.isEmpty()) {
                append("""<div class="empty">Thư mục này hiện chưa có học liệu nào.</div>""")
            } else {
                for (child in children) {
                    val childRel = if (cleanRel.isEmpty()) child.name else "$cleanRel/${child.name}"
                    val href = NetworkUtils.buildFileUrl("", childRel, child.isDirectory)
                    val ext = child.extension.lowercase(Locale.getDefault())
                    val itemType = when {
                        child.isDirectory -> "folder"
                        ext in setOf("mp4", "mkv", "webm", "mov", "avi") -> "video"
                        else -> "doc"
                    }
                    val iconSvg = getSvgIcon(child, ext)
                    val iconClass = when (itemType) {
                        "folder" -> "icon-folder"
                        "video" -> "icon-video"
                        else -> if (ext == "pdf") "icon-pdf" else "icon-doc"
                    }

                    val displayName = if (child.isDirectory || !child.name.contains('.')) {
                        child.name
                    } else {
                        child.name.substringBeforeLast('.')
                    }
                    val escapedName = escapeHtml(displayName)
                    val escapedFullName = escapeHtml(child.name)

                    val metaHtml = if (child.isDirectory) {
                        val count = child.listFiles()?.count { !it.name.startsWith(".") } ?: 0
                        """<span class="ext-badge ext-dir">THƯ MỤC</span><span class="meta-dot">•</span><span class="meta-size">$count mục</span>"""
                    } else {
                        val extLabel = if (ext.isNotEmpty()) ext.uppercase(Locale.US) else "FILE"
                        val badgeCls = getExtBadgeClass(ext)
                        """<span class="ext-badge $badgeCls">${escapeHtml(extLabel)}</span><span class="meta-dot">•</span><span class="meta-size">${formatFileSize(child.length())}</span>"""
                    }

                    val isThumbable = !child.isDirectory && ext in setOf(
                        "mp4", "mkv", "webm", "mov", "avi",
                        "jpg", "jpeg", "png", "webp", "gif"
                    )
                    val leadingHtml = if (isThumbable) {
                        val encThumbPath = URLEncoder.encode(childRel, StandardCharsets.UTF_8.name()).replace("+", "%20")
                        val playBadge = if (itemType == "video") {
                            """<span class="thumb-play"><svg width="14" height="14" viewBox="0 0 24 24" fill="currentColor" stroke="none"><polygon points="6 4 20 12 6 20 6 4"/></svg></span>"""
                        } else ""
                        """<span class="thumb-wrap $iconClass"><img class="thumb-img" src="/__thumb?path=$encThumbPath" alt="" loading="lazy" onerror="this.parentElement.classList.add('thumb-err');this.remove();" /><span class="thumb-fallback">$iconSvg</span>$playBadge</span>"""
                    } else {
                        """<span class="icon $iconClass">$iconSvg</span>"""
                    }

                    append(
                        """
                        <a class="item" href="$href" data-type="$itemType" data-fullname="$escapedFullName">
                            $leadingHtml
                            <span class="info">
                                <span class="name">$escapedName</span>
                                <span class="meta">$metaHtml</span>
                            </span>
                            <span class="arrow">
                                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="m9 18 6-6-6-6"/></svg>
                            </span>
                        </a>
                        """.trimIndent()
                    )
                }
            }
        }

        val html = """
            <!DOCTYPE html>
            <html lang="vi">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0, viewport-fit=cover">
                <meta name="color-scheme" content="dark light">
                <meta name="theme-color" content="#090E0C">
                <meta name="mobile-web-app-capable" content="yes">
                <meta name="apple-mobile-web-app-capable" content="yes">
                <meta name="apple-mobile-web-app-status-bar-style" content="black-translucent">
                <meta name="apple-mobile-web-app-title" content="Huấn Luyện BĐBP">
                <link rel="manifest" href="/__manifest.json">
                <link rel="apple-touch-icon" href="/__logo.png">
                <link rel="icon" type="image/png" href="/__logo.png">
                <title>Huấn Luyện Số BĐBP - ${escapeHtml(currentTitle)}</title>
                <style>
                    :root {
                        --bg: #090E0C;
                        --surface-1: #111916;
                        --surface-2: #17231E;
                        --glass: rgba(9, 14, 12, 0.84);
                        --text: #F2F7F4;
                        --muted: #8FA398;
                        --primary: #10B981;
                        --primary-glow: rgba(16, 185, 129, 0.16);
                        --gold: #FBC02D;
                        --red: #EF4444;
                        --border: rgba(255, 255, 255, 0.08);
                        --border-hi: rgba(255, 255, 255, 0.14);
                        --border-active: rgba(16, 185, 129, 0.50);
                        --hover: #192620;
                        --grid-dot: rgba(16, 185, 129, 0.045);
                        --font-sans: system-ui, -apple-system, "Segoe UI", Roboto, sans-serif;
                        --font-mono: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
                    }
                    html[data-theme="light"] {
                        --bg: #F4F6F5;
                        --surface-1: #FFFFFF;
                        --surface-2: #EBF0ED;
                        --glass: rgba(244, 246, 245, 0.88);
                        --text: #0F1714;
                        --muted: #4C6055;
                        --primary: #059669;
                        --primary-glow: rgba(5, 150, 105, 0.12);
                        --gold: #B45309;
                        --red: #DC2626;
                        --border: rgba(15, 23, 20, 0.09);
                        --border-hi: rgba(15, 23, 20, 0.15);
                        --border-active: #059669;
                        --hover: #E5EDE9;
                        --grid-dot: rgba(15, 23, 20, 0.04);
                    }
                    * {
                        box-sizing: border-box;
                        margin: 0;
                        padding: 0;
                        -webkit-tap-highlight-color: transparent;
                    }
                    html {
                        scroll-behavior: smooth;
                    }
                    body {
                        font-family: var(--font-sans);
                        background-color: var(--bg);
                        background-image: radial-gradient(var(--grid-dot) 1px, transparent 1px);
                        background-size: 22px 22px;
                        color: var(--text);
                        line-height: 1.45;
                        min-height: 100vh;
                        padding-bottom: 48px;
                        position: relative;
                    }
                    .ambient-glow {
                        position: fixed;
                        top: -140px;
                        left: -100px;
                        width: 460px;
                        height: 460px;
                        background: radial-gradient(circle, rgba(16, 185, 129, 0.14) 0%, transparent 70%);
                        pointer-events: none;
                        z-index: 0;
                    }
                    header {
                        position: sticky;
                        top: 0;
                        z-index: 30;
                        height: 56px;
                        background: var(--glass);
                        backdrop-filter: blur(12px);
                        -webkit-backdrop-filter: blur(12px);
                        border-bottom: 1px solid var(--border);
                    }
                    .header-inner {
                        max-width: 1200px;
                        height: 100%;
                        margin: 0 auto;
                        padding: 0 16px;
                        display: flex;
                        align-items: center;
                        justify-content: space-between;
                        gap: 12px;
                    }
                    .brand-row {
                        display: flex;
                        align-items: center;
                        gap: 10px;
                        min-width: 0;
                        text-decoration: none;
                        color: inherit;
                    }
                    .logo-img {
                        width: 34px;
                        height: 34px;
                        border-radius: 50%;
                        object-fit: cover;
                        border: 1.5px solid var(--gold);
                        box-shadow: 0 0 10px rgba(251, 192, 45, 0.22);
                        flex-shrink: 0;
                        background: #0E3B14;
                    }
                    .brand {
                        font-size: 15px;
                        font-weight: 800;
                        letter-spacing: 0.35px;
                        color: var(--text);
                        white-space: nowrap;
                        overflow: hidden;
                        text-overflow: ellipsis;
                    }
                    .header-actions {
                        display: flex;
                        align-items: center;
                        gap: 10px;
                        flex-shrink: 0;
                    }
                    .status-dot {
                        width: 8px;
                        height: 8px;
                        border-radius: 50%;
                        background: var(--primary);
                        box-shadow: 0 0 0 3px var(--primary-glow);
                        flex-shrink: 0;
                    }
                    .theme-btn {
                        width: 36px;
                        height: 36px;
                        border-radius: 10px;
                        background: var(--surface-1);
                        color: var(--text);
                        border: 1px solid var(--border-hi);
                        display: inline-flex;
                        align-items: center;
                        justify-content: center;
                        cursor: pointer;
                        transition: transform 120ms ease, border-color 120ms ease;
                    }
                    .theme-btn:active { transform: scale(0.95); }
                    .theme-btn:hover { border-color: var(--primary); }

                    .container {
                        position: relative;
                        z-index: 1;
                        max-width: 1200px;
                        margin: 16px auto 0;
                        padding: 0 16px;
                    }
                    .section-label {
                        font-size: 11px;
                        font-weight: 800;
                        letter-spacing: 0.75px;
                        color: var(--primary);
                        text-transform: uppercase;
                        margin-bottom: 10px;
                        display: flex;
                        align-items: center;
                        justify-content: space-between;
                        gap: 10px;
                    }
                    .section-right {
                        display: flex;
                        align-items: center;
                        gap: 8px;
                    }
                    .item-count {
                        font-family: var(--font-mono);
                        font-size: 11px;
                        color: var(--muted);
                        font-variant-numeric: tabular-nums;
                    }
                    .view-toggle {
                        display: inline-flex;
                        background: var(--surface-1);
                        border: 1px solid var(--border);
                        border-radius: 9px;
                        padding: 2px;
                        gap: 2px;
                    }
                    .vbtn {
                        width: 28px;
                        height: 26px;
                        border: none;
                        border-radius: 7px;
                        background: transparent;
                        color: var(--muted);
                        display: inline-flex;
                        align-items: center;
                        justify-content: center;
                        cursor: pointer;
                        transition: background 120ms ease, color 120ms ease;
                    }
                    .vbtn.active {
                        background: var(--primary-glow);
                        color: var(--primary);
                    }

                    /* Bento Grid Desktop (>= 768px) */
                    .bento-grid {
                        display: grid;
                        grid-template-columns: repeat(4, 1fr);
                        gap: 14px;
                        margin-bottom: 22px;
                    }
                    .bento-card {
                        position: relative;
                        overflow: hidden;
                        display: flex;
                        flex-direction: column;
                        justify-content: space-between;
                        gap: 14px;
                        min-height: 158px;
                        background: var(--surface-1);
                        border: 1px solid var(--border);
                        border-radius: 18px;
                        padding: 16px;
                        text-decoration: none;
                        color: inherit;
                        transition: transform 160ms ease, border-color 160ms ease, box-shadow 160ms ease;
                    }
                    .bento-3d {
                        background: linear-gradient(145deg, rgba(16, 185, 129, 0.13) 0%, var(--surface-1) 62%);
                        border-color: rgba(16, 185, 129, 0.25);
                    }
                    .bento-saban {
                        background: linear-gradient(145deg, rgba(251, 192, 45, 0.11) 0%, var(--surface-1) 62%);
                        border-color: rgba(251, 192, 45, 0.25);
                    }
                    .bento-chambia {
                        background: linear-gradient(145deg, rgba(239, 68, 68, 0.12) 0%, var(--surface-1) 62%);
                        border-color: rgba(239, 68, 68, 0.25);
                    }
                    .bento-atgt {
                        background: linear-gradient(145deg, rgba(56, 189, 248, 0.14) 0%, var(--surface-1) 62%);
                        border-color: rgba(56, 189, 248, 0.30);
                    }
                    @media (hover: hover) {
                        .bento-card:hover {
                            transform: translateY(-4px);
                            box-shadow: 0 12px 26px rgba(0, 0, 0, 0.22);
                        }
                        .bento-3d:hover { border-color: rgba(16, 185, 129, 0.65); }
                        .bento-saban:hover { border-color: rgba(251, 192, 45, 0.65); }
                        .bento-chambia:hover { border-color: rgba(239, 68, 68, 0.65); }
                        .bento-atgt:hover { border-color: rgba(56, 189, 248, 0.65); }
                    }
                    .bento-card:active {
                        transform: scale(0.97);
                        transition: transform 120ms ease;
                    }
                    .bento-top {
                        position: relative;
                        z-index: 1;
                        display: flex;
                        align-items: center;
                        justify-content: space-between;
                        gap: 8px;
                    }
                    .bento-icon {
                        width: 38px;
                        height: 38px;
                        border-radius: 11px;
                        display: flex;
                        align-items: center;
                        justify-content: center;
                        flex-shrink: 0;
                    }
                    .bento-tag {
                        font-family: var(--font-mono);
                        font-size: 10.5px;
                        font-weight: 700;
                        padding: 3px 9px;
                        border-radius: 999px;
                        white-space: nowrap;
                    }
                    .bento-body {
                        position: relative;
                        z-index: 1;
                    }
                    .bento-title {
                        font-size: 15.5px;
                        font-weight: 800;
                        color: var(--text);
                    }
                    .bento-desc {
                        font-size: 12.5px;
                        color: var(--muted);
                        line-height: 1.4;
                        margin-top: 3px;
                    }
                    .bento-cta {
                        position: relative;
                        z-index: 1;
                        display: inline-flex;
                        align-items: center;
                        gap: 5px;
                        font-size: 12px;
                        font-weight: 700;
                        margin-top: 2px;
                    }
                    .bento-watermark {
                        position: absolute;
                        right: -10px;
                        bottom: -12px;
                        width: 108px;
                        height: 108px;
                        opacity: 0.06;
                        pointer-events: none;
                        z-index: 0;
                    }

                    /* Breadcrumb */
                    .breadcrumb {
                        display: flex;
                        align-items: center;
                        flex-wrap: wrap;
                        gap: 6px;
                        margin-bottom: 12px;
                        padding: 8px 12px;
                        background: var(--surface-1);
                        border: 1px solid var(--border);
                        border-radius: 12px;
                        font-size: 12.5px;
                    }
                    .bc-link {
                        color: var(--primary);
                        text-decoration: none;
                        font-weight: 700;
                        display: inline-flex;
                        align-items: center;
                        gap: 4px;
                    }
                    .bc-link:hover { text-decoration: underline; }
                    .bc-sep { color: var(--muted); font-size: 12px; }
                    .bc-curr { color: var(--text); font-weight: 700; }

                    /* Sticky Search & Filter */
                    .sticky-controls {
                        position: sticky;
                        top: 56px;
                        z-index: 20;
                        background: var(--glass);
                        backdrop-filter: blur(12px);
                        -webkit-backdrop-filter: blur(12px);
                        margin: 0 -16px 12px;
                        padding: 10px 16px 8px;
                        border-bottom: 1px solid var(--border);
                    }
                    .search-box-wrap {
                        position: relative;
                        margin-bottom: 9px;
                    }
                    .search-icon {
                        position: absolute;
                        left: 14px;
                        top: 50%;
                        transform: translateY(-50%);
                        color: var(--muted);
                        pointer-events: none;
                        display: flex;
                    }
                    #searchBox {
                        width: 100%;
                        padding: 11px 14px 11px 40px;
                        font-family: var(--font-sans);
                        font-size: 14px;
                        border: 1px solid var(--border-hi);
                        border-radius: 12px;
                        background: var(--surface-1);
                        color: var(--text);
                        outline: none;
                        transition: border-color 140ms ease;
                    }
                    #searchBox::placeholder { color: var(--muted); }
                    #searchBox:focus { border-color: var(--primary); }
                    .filter-row {
                        display: flex;
                        flex-wrap: nowrap;
                        gap: 8px;
                        overflow-x: auto;
                        padding-bottom: 2px;
                        scrollbar-width: none;
                    }
                    .filter-row::-webkit-scrollbar { display: none; }
                    .fchip {
                        display: inline-flex;
                        align-items: center;
                        gap: 6px;
                        background: var(--surface-1);
                        color: var(--muted);
                        border: 1px solid var(--border);
                        border-radius: 999px;
                        padding: 6px 13px;
                        font-family: var(--font-sans);
                        font-size: 12.5px;
                        font-weight: 700;
                        cursor: pointer;
                        white-space: nowrap;
                        flex-shrink: 0;
                        transition: transform 120ms ease, border-color 120ms ease, color 120ms ease;
                    }
                    .fchip:active { transform: scale(0.97); }
                    .fchip.active {
                        background: var(--primary-glow);
                        color: var(--primary);
                        border-color: var(--border-active);
                    }

                    /* File List & Grid View */
                    main {
                        display: flex;
                        flex-direction: column;
                        gap: 10px;
                    }
                    main.grid-mode {
                        display: grid;
                        grid-template-columns: repeat(3, 1fr);
                        gap: 12px;
                    }
                    .item {
                        display: flex;
                        align-items: center;
                        gap: 12px;
                        background: var(--surface-1);
                        border: 1px solid var(--border);
                        border-radius: 15px;
                        padding: 12px 14px;
                        text-decoration: none;
                        color: inherit;
                        min-height: 64px;
                        transition: transform 120ms ease, background 120ms ease, border-color 120ms ease;
                    }
                    .item:hover {
                        background: var(--hover);
                        border-color: var(--border-active);
                    }
                    .item:active {
                        transform: scale(0.97);
                        transition: transform 120ms ease;
                    }
                    main.grid-mode .item {
                        flex-direction: column;
                        align-items: flex-start;
                        justify-content: space-between;
                        min-height: 112px;
                        padding: 14px;
                    }
                    main.grid-mode .item .arrow {
                        display: none;
                    }
                    main.grid-mode .back-item {
                        grid-column: 1 / -1;
                        flex-direction: row;
                        align-items: center;
                        min-height: 64px;
                    }
                    .back-item {
                        background: var(--surface-2);
                        border-color: var(--border-hi);
                    }
                    .icon {
                        width: 40px;
                        height: 40px;
                        border-radius: 11px;
                        background: var(--surface-2);
                        border: 1px solid var(--border);
                        display: flex;
                        align-items: center;
                        justify-content: center;
                        flex-shrink: 0;
                        color: var(--primary);
                    }
                    .icon-folder { color: var(--gold); background: rgba(251, 192, 45, 0.10); border-color: rgba(251, 192, 45, 0.24); }
                    .icon-video { color: #38BDF8; background: rgba(56, 189, 248, 0.10); border-color: rgba(56, 189, 248, 0.24); }
                    .icon-pdf { color: #F87171; background: rgba(239, 68, 68, 0.10); border-color: rgba(239, 68, 68, 0.24); }
                    .icon-doc { color: var(--primary); background: var(--primary-glow); border-color: rgba(16, 185, 129, 0.24); }
                    .icon-back { color: var(--text); }
                    .thumb-wrap {
                        position: relative;
                        width: 64px;
                        height: 44px;
                        border-radius: 10px;
                        overflow: hidden;
                        background: var(--surface-2);
                        border: 1px solid var(--border-hi);
                        display: flex;
                        align-items: center;
                        justify-content: center;
                        flex-shrink: 0;
                    }
                    .thumb-img {
                        width: 100%;
                        height: 100%;
                        object-fit: cover;
                        display: block;
                        position: relative;
                        z-index: 2;
                    }
                    .thumb-fallback {
                        position: absolute;
                        inset: 0;
                        display: flex;
                        align-items: center;
                        justify-content: center;
                        z-index: 1;
                    }
                    .thumb-play {
                        position: absolute;
                        right: 4px;
                        bottom: 4px;
                        width: 22px;
                        height: 22px;
                        border-radius: 999px;
                        background: rgba(9, 14, 12, 0.78);
                        color: #F2F7F4;
                        display: flex;
                        align-items: center;
                        justify-content: center;
                        z-index: 3;
                        border: 1px solid rgba(255,255,255,0.22);
                    }
                    .thumb-wrap.thumb-err .thumb-play { display: none; }
                    main.grid-mode .thumb-wrap {
                        width: 100%;
                        height: auto;
                        aspect-ratio: 16 / 9;
                        border-radius: 10px;
                    }
                    main.grid-mode .thumb-play {
                        width: 32px;
                        height: 32px;
                        right: 8px;
                        bottom: 8px;
                    }
                    .info {
                        display: flex;
                        flex-direction: column;
                        flex: 1;
                        min-width: 0;
                        width: 100%;
                    }
                    .name {
                        font-size: 14.5px;
                        font-weight: 700;
                        word-break: break-word;
                        color: var(--text);
                    }
                    .meta {
                        display: flex;
                        align-items: center;
                        flex-wrap: wrap;
                        gap: 6px;
                        font-size: 12px;
                        color: var(--muted);
                        margin-top: 4px;
                    }
                    .meta-size {
                        font-family: var(--font-mono);
                        font-size: 11.5px;
                    }
                    .ext-badge {
                        font-family: var(--font-mono);
                        font-size: 10px;
                        font-weight: 800;
                        padding: 1.5px 6px;
                        border-radius: 5px;
                        letter-spacing: 0.3px;
                    }
                    .ext-dir { background: rgba(251, 192, 45, 0.16); color: var(--gold); }
                    .ext-mp4 { background: rgba(56, 189, 248, 0.16); color: #38BDF8; }
                    .ext-pdf { background: rgba(239, 68, 68, 0.16); color: #F87171; }
                    .ext-doc { background: rgba(96, 165, 250, 0.16); color: #60A5FA; }
                    .ext-ppt { background: rgba(251, 146, 60, 0.16); color: #FB923C; }
                    .ext-img { background: rgba(167, 139, 250, 0.16); color: #A78BFA; }
                    .ext-aud { background: rgba(52, 211, 153, 0.16); color: #34D399; }
                    .ext-other { background: var(--surface-2); color: var(--muted); border: 1px solid var(--border); }
                    .arrow {
                        color: var(--muted);
                        display: flex;
                        align-items: center;
                        flex-shrink: 0;
                    }
                    .empty {
                        grid-column: 1 / -1;
                        text-align: center;
                        padding: 32px 16px;
                        background: var(--surface-1);
                        border: 1px dashed var(--border-hi);
                        border-radius: 16px;
                        color: var(--muted);
                        font-size: 13.5px;
                    }

                    /* Bottom Nav (Mobile Only) */
                    .bottom-nav {
                        display: none;
                    }

                    @media (max-width: 767px) {
                        body {
                            padding-bottom: calc(82px + env(safe-area-inset-bottom));
                        }
                        .bento-grid {
                            display: flex;
                            overflow-x: auto;
                            scroll-snap-type: x mandatory;
                            gap: 12px;
                            margin: 0 -16px 18px;
                            padding: 0 16px 4px;
                            scrollbar-width: none;
                        }
                        .bento-grid::-webkit-scrollbar { display: none; }
                        .bento-card {
                            flex: 0 0 82%;
                            scroll-snap-align: start;
                            min-height: 136px;
                        }
                        main.grid-mode {
                            grid-template-columns: repeat(2, 1fr);
                            gap: 10px;
                        }
                        .bottom-nav {
                            position: fixed;
                            left: 0;
                            right: 0;
                            bottom: 0;
                            z-index: 40;
                            display: grid;
                            grid-template-columns: repeat(5, 1fr);
                            background: var(--glass);
                            backdrop-filter: blur(14px);
                            -webkit-backdrop-filter: blur(14px);
                            border-top: 1px solid var(--border-hi);
                            padding: 6px 6px calc(6px + env(safe-area-inset-bottom));
                        }
                        .bnav-item {
                            display: flex;
                            flex-direction: column;
                            align-items: center;
                            justify-content: center;
                            gap: 3px;
                            text-decoration: none;
                            color: var(--muted);
                            font-size: 10.5px;
                            font-weight: 700;
                            padding: 5px 4px;
                            border-radius: 10px;
                            transition: transform 120ms ease, color 120ms ease;
                        }
                        .bnav-item.active {
                            color: var(--primary);
                        }
                        .bnav-item:active {
                            transform: scale(0.95);
                        }
                    }
                </style>
            </head>
            <body>
                <div class="ambient-glow"></div>
                <header>
                    <div class="header-inner">
                        <a class="brand-row" href="/">
                            <img class="logo-img" src="/__logo.png" alt="Logo BĐBP" />
                            <div class="brand">HUẤN LUYỆN SỐ BĐBP</div>
                        </a>
                        <div class="header-actions">
                            <span class="status-dot" title="Máy chủ nội bộ sẵn sàng"></span>
                            <button class="theme-btn" id="themeBtn" onclick="toggleTheme()" aria-label="Chuyển giao diện Sáng/Tối" title="Chuyển giao diện Sáng/Tối"></button>
                        </div>
                    </div>
                </header>

                <div class="container">
                    <div class="section-label">
                        <span>Phân hệ thực hành trực tuyến</span>
                    </div>
                    <div class="bento-grid">
                        <a class="bento-card bento-3d" href="/__3d">
                            <div class="bento-top">
                                <div class="bento-icon" style="background:rgba(16,185,129,0.16);border:1px solid rgba(16,185,129,0.4);color:#10B981;">
                                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M21 8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16Z"/><path d="m3.3 7 8.7 5 8.7-5"/><path d="M12 22V12"/></svg>
                                </div>
                                <span class="bento-tag" style="background:rgba(16,185,129,0.18);color:#10B981;">15 loại • .glb</span>
                            </div>
                            <div class="bento-body">
                                <div class="bento-title">Vũ khí 3D</div>
                                <div class="bento-desc">Xoay 360°, tách lớp &amp; xem mô hình .glb thật</div>
                            </div>
                            <div class="bento-cta" style="color:#10B981;">
                                <span>Truy cập</span>
                                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12h14"/><path d="m12 5 7 7-7 7"/></svg>
                            </div>
                            <svg class="bento-watermark" viewBox="0 0 24 24" fill="none" stroke="#10B981" stroke-width="1.25"><path d="M21 8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16Z"/><path d="m3.3 7 8.7 5 8.7-5"/><path d="M12 22V12"/></svg>
                        </a>

                        <a class="bento-card bento-saban" href="/__saban">
                            <div class="bento-top">
                                <div class="bento-icon" style="background:rgba(251,192,45,0.16);border:1px solid rgba(251,192,45,0.4);color:#FBC02D;">
                                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><polygon points="3 6 9 3 15 6 21 3 21 18 15 21 9 18 3 21"/><line x1="9" y1="3" x2="9" y2="18"/><line x1="15" y1="6" x2="15" y2="21"/></svg>
                                </div>
                                <span class="bento-tag" style="background:rgba(251,192,45,0.18);color:#FBC02D;">Mô phỏng</span>
                            </div>
                            <div class="bento-body">
                                <div class="bento-title">Sa bàn số</div>
                                <div class="bento-desc">Diễn biến, thuyết minh &amp; thực hành kéo thả</div>
                            </div>
                            <div class="bento-cta" style="color:#FBC02D;">
                                <span>Truy cập</span>
                                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12h14"/><path d="m12 5 7 7-7 7"/></svg>
                            </div>
                            <svg class="bento-watermark" viewBox="0 0 24 24" fill="none" stroke="#FBC02D" stroke-width="1.25"><path d="M3 17c3-4 6-4 9-1s6 3 9-2"/><path d="M3 12c3-4 6-4 9-1s6 3 9-2"/><path d="M3 7c3-4 6-4 9-1s6 3 9-2"/></svg>
                        </a>

                        <a class="bento-card bento-chambia" href="/__chambia">
                            <div class="bento-top">
                                <div class="bento-icon" style="background:rgba(239,68,68,0.16);border:1px solid rgba(239,68,68,0.4);color:#EF4444;">
                                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><circle cx="12" cy="12" r="6"/><circle cx="12" cy="12" r="2"/></svg>
                                </div>
                                <span class="bento-tag" style="background:rgba(239,68,68,0.18);color:#F87171;">7 bia chuẩn</span>
                            </div>
                            <div class="bento-body">
                                <div class="bento-title">Chấm bia &amp; Sửa lỗi xạ thủ</div>
                                <div class="bento-desc">Xem bảng điểm, mặt bia vừa bắn &amp; khắc phục lỗi</div>
                            </div>
                            <div class="bento-cta" style="color:#F87171;">
                                <span>Truy cập</span>
                                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12h14"/><path d="m12 5 7 7-7 7"/></svg>
                            </div>
                            <svg class="bento-watermark" viewBox="0 0 24 24" fill="none" stroke="#EF4444" stroke-width="1.25"><circle cx="12" cy="12" r="10"/><circle cx="12" cy="12" r="6"/><circle cx="12" cy="12" r="2"/><line x1="12" y1="2" x2="12" y2="22"/><line x1="2" y1="12" x2="22" y2="12"/></svg>
                        </a>

                        <a class="bento-card bento-atgt" href="/atgt">
                            <div class="bento-top">
                                <div class="bento-icon" style="background:rgba(56,189,248,0.16);border:1px solid rgba(56,189,248,0.45);color:#38BDF8;">
                                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>
                                </div>
                                <span class="bento-tag" style="background:rgba(56,189,248,0.18);color:#38BDF8;">ATGT</span>
                            </div>
                            <div class="bento-body">
                                <div class="bento-title">Huấn luyện &amp; Kiểm tra ATGT</div>
                                <div class="bento-desc">Thi thử 600 câu, Sa hình SVG &amp; Sổ Phụ lục V</div>
                            </div>
                            <div class="bento-cta" style="color:#38BDF8;">
                                <span>Truy cập</span>
                                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12h14"/><path d="m12 5 7 7-7 7"/></svg>
                            </div>
                            <svg class="bento-watermark" viewBox="0 0 24 24" fill="none" stroke="#38BDF8" stroke-width="1.25"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>
                        </a>
                    </div>

                    <div id="kho-hoc-lieu" class="section-label">
                        <span>Kho học liệu &amp; Tài liệu</span>
                        <div class="section-right">
                            <span id="itemCount" class="item-count"></span>
                            <div class="view-toggle" role="group" aria-label="Chế độ hiển thị">
                                <button class="vbtn active" id="btnListView" onclick="setViewMode('list')" title="Dạng danh sách" aria-label="Dạng danh sách">
                                    <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><line x1="8" y1="6" x2="21" y2="6"/><line x1="8" y1="12" x2="21" y2="12"/><line x1="8" y1="18" x2="21" y2="18"/><line x1="3" y1="6" x2="3.01" y2="6"/><line x1="3" y1="12" x2="3.01" y2="12"/><line x1="3" y1="18" x2="3.01" y2="18"/></svg>
                                </button>
                                <button class="vbtn" id="btnGridView" onclick="setViewMode('grid')" title="Dạng lưới" aria-label="Dạng lưới">
                                    <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><rect width="7" height="7" x="3" y="3" rx="1"/><rect width="7" height="7" x="14" y="3" rx="1"/><rect width="7" height="7" x="14" y="14" rx="1"/><rect width="7" height="7" x="3" y="14" rx="1"/></svg>
                                </button>
                            </div>
                        </div>
                    </div>

                    $breadcrumbHtml

                    <div class="sticky-controls">
                        <div class="search-box-wrap">
                            <span class="search-icon">
                                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><path d="m21 21-4.3-4.3"/></svg>
                            </span>
                            <input id="searchBox" type="search" placeholder="Tìm kiếm bài giảng, video, tài liệu..." autocomplete="off" />
                        </div>
                        <div class="filter-row" id="filterRow">
                            <button class="fchip active" data-type="all" onclick="setTypeFilter('all', this)">Tất cả</button>
                            <button class="fchip" data-type="folder" onclick="setTypeFilter('folder', this)">
                                <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.69-.9L9.6 3.9A2 2 0 0 0 7.93 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z"/></svg>
                                <span>Thư mục</span>
                            </button>
                            <button class="fchip" data-type="video" onclick="setTypeFilter('video', this)">
                                <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><rect width="18" height="18" x="3" y="3" rx="2"/><path d="m10 8 6 4-6 4Z"/></svg>
                                <span>Video</span>
                            </button>
                            <button class="fchip" data-type="doc" onclick="setTypeFilter('doc', this)">
                                <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z"/><path d="M14 2v4a2 2 0 0 0 2 2h4"/></svg>
                                <span>Tài liệu</span>
                            </button>
                        </div>
                    </div>

                    <main id="fileList">
                        $itemsHtml
                    </main>
                </div>

                <nav class="bottom-nav" aria-label="Điều hướng nhanh">
                    <a class="bnav-item active" href="#kho-hoc-lieu">
                        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.69-.9L9.6 3.9A2 2 0 0 0 7.93 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z"/></svg>
                        <span>Học liệu</span>
                    </a>
                    <a class="bnav-item" href="/__3d">
                        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M21 8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16Z"/><path d="m3.3 7 8.7 5 8.7-5"/><path d="M12 22V12"/></svg>
                        <span>Vũ khí 3D</span>
                    </a>
                    <a class="bnav-item" href="/__saban">
                        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><polygon points="3 6 9 3 15 6 21 3 21 18 15 21 9 18 3 21"/><line x1="9" y1="3" x2="9" y2="18"/><line x1="15" y1="6" x2="15" y2="21"/></svg>
                        <span>Sa bàn</span>
                    </a>
                    <a class="bnav-item" href="/__chambia">
                        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><circle cx="12" cy="12" r="6"/><circle cx="12" cy="12" r="2"/></svg>
                        <span>Chấm bia</span>
                    </a>
                    <a class="bnav-item" href="/atgt">
                        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>
                        <span>ATGT</span>
                    </a>
                </nav>

                <script>
                    (function () {
                        var sunSvg = '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="4"/><path d="M12 2v2"/><path d="M12 20v2"/><path d="m4.93 4.93 1.41 1.41"/><path d="m17.66 17.66 1.41 1.41"/><path d="M2 12h2"/><path d="M20 12h2"/><path d="m6.34 17.66-1.41 1.41"/><path d="m19.07 4.93-1.41 1.41"/></svg>';
                        var moonSvg = '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z"/></svg>';

                        function renderThemeIcon(isLight) {
                            var btn = document.getElementById('themeBtn');
                            if (btn) btn.innerHTML = isLight ? moonSvg : sunSvg;
                        }

                        var savedTheme = localStorage.getItem('bdbp_web_theme') || 'dark';
                        if (savedTheme === 'light') {
                            document.documentElement.setAttribute('data-theme', 'light');
                            renderThemeIcon(true);
                        } else {
                            renderThemeIcon(false);
                        }

                        window.toggleTheme = function () {
                            var isLight = document.documentElement.getAttribute('data-theme') === 'light';
                            if (isLight) {
                                document.documentElement.removeAttribute('data-theme');
                                localStorage.setItem('bdbp_web_theme', 'dark');
                                renderThemeIcon(false);
                            } else {
                                document.documentElement.setAttribute('data-theme', 'light');
                                localStorage.setItem('bdbp_web_theme', 'light');
                                renderThemeIcon(true);
                            }
                        };

                        window.setViewMode = function (mode) {
                            var list = document.getElementById('fileList');
                            var bList = document.getElementById('btnListView');
                            var bGrid = document.getElementById('btnGridView');
                            if (!list) return;
                            if (mode === 'grid') {
                                list.classList.add('grid-mode');
                                if (bGrid) bGrid.classList.add('active');
                                if (bList) bList.classList.remove('active');
                            } else {
                                list.classList.remove('grid-mode');
                                if (bList) bList.classList.add('active');
                                if (bGrid) bGrid.classList.remove('active');
                            }
                            localStorage.setItem('bdbp_view_mode', mode);
                        };
                        setViewMode(localStorage.getItem('bdbp_view_mode') || 'list');

                        var currentType = 'all';
                        var box = document.getElementById('searchBox');
                        function norm(s) {
                            return (s || '').toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/đ/g, 'd');
                        }
                        function detectType(el) {
                            var dt = el.getAttribute('data-type');
                            if (dt === 'folder' || dt === 'video' || dt === 'doc') return dt;
                            var name = norm(el.getAttribute('data-fullname') || (el.querySelector('.name') ? el.querySelector('.name').textContent : ''));
                            if (/\.(mp4|mkv|webm|mov|avi)$/.test(name)) return 'video';
                            return 'doc';
                        }
                        function applyFilters() {
                            var q = box ? norm(box.value.trim()) : '';
                            var items = document.querySelectorAll('#fileList .item:not(.back-item)');
                            var shown = 0;
                            items.forEach(function (el) {
                                var full = norm(el.getAttribute('data-fullname') || '');
                                var nameEl = el.querySelector('.name');
                                var name = norm(nameEl ? nameEl.textContent : '');
                                var t = detectType(el);
                                var matchText = (!q || name.indexOf(q) !== -1 || full.indexOf(q) !== -1);
                                var matchType = (currentType === 'all' || t === currentType);
                                var ok = matchText && matchType;
                                el.style.display = ok ? 'flex' : 'none';
                                if (ok) shown++;
                            });
                            var countEl = document.getElementById('itemCount');
                            if (countEl) countEl.textContent = shown + ' mục';
                        }
                        window.setTypeFilter = function (type, btn) {
                            currentType = type;
                            document.querySelectorAll('#filterRow .fchip').forEach(function (c) { c.classList.remove('active'); });
                            if (btn) btn.classList.add('active');
                            applyFilters();
                        };
                        if (box) box.addEventListener('input', applyFilters);
                        applyFilters();
                    })();
                </script>
            </body>
            </html>
        """.trimIndent()

        return newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", html)
    }

    private fun serveAssetFile(assetPath: String, mimeType: String): Response {
        return try {
            val content = context.assets.open(assetPath).bufferedReader().use { it.readText() }
            newFixedLengthResponse(Response.Status.OK, mimeType, content)
        } catch (e: Exception) {
            newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Không tìm thấy tài nguyên: ${e.message}")
        }
    }

    private fun serveWeb3DPage(): Response {
        return try {
            val html = context.assets.open("web_3d.html").bufferedReader().use { it.readText() }
            newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", html)
        } catch (e: Exception) {
            newFixedLengthResponse(Response.Status.INTERNAL_ERROR, MIME_PLAINTEXT, "Lỗi mở trang 3D: ${e.message}")
        }
    }

    private fun serveWebSaBanPage(): Response {
        return try {
            val html = context.assets.open("web_saban.html").bufferedReader().use { it.readText() }
            newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", html)
        } catch (e: Exception) {
            newFixedLengthResponse(Response.Status.INTERNAL_ERROR, MIME_PLAINTEXT, "Lỗi mở trang Sa bàn: ${e.message}")
        }
    }

    private fun serveWebSaBanDataJson(): Response {
        val list = ScenarioRepository.listScenarios(context)
        val arr = JSONArray()
        list.forEach { scn ->
            val obj = JSONObject().apply {
                put("id", scn.id)
                put("name", scn.name)
                put("mapType", scn.mapType.name)
                put("customMapFileName", scn.customMapFileName ?: "")
                put("mapRealWidthMeters", scn.mapRealWidthMeters.toDouble())
                put("phases", JSONArray().apply {
                    scn.phases.forEach { ph ->
                        put(JSONObject().apply {
                            put("id", ph.id)
                            put("title", ph.title)
                            put("narration", ph.narration)
                            put("symbols", JSONArray().apply {
                                ph.symbols.forEach { s ->
                                    put(JSONObject().apply {
                                        put("id", s.id)
                                        put("type", s.type.name)
                                        put("label", s.label)
                                        put("x", s.x.toDouble())
                                        put("y", s.y.toDouble())
                                        put("rotationDeg", s.rotationDeg.toDouble())
                                        put("waypoints", JSONArray().apply {
                                            s.pathWaypoints.forEach { (wx, wy) ->
                                                put(JSONObject().apply {
                                                    put("x", wx.toDouble())
                                                    put("y", wy.toDouble())
                                                })
                                            }
                                        })
                                    })
                                }
                            })
                            put("arrows", JSONArray().apply {
                                ph.arrows.forEach { a ->
                                    put(JSONObject().apply {
                                        put("id", a.id)
                                        put("isFriendly", a.isFriendly)
                                        put("isDashed", a.isDashed)
                                        put("points", JSONArray().apply {
                                            a.points.forEach { (px, py) ->
                                                put(JSONObject().apply {
                                                    put("x", px.toDouble())
                                                    put("y", py.toDouble())
                                                })
                                            }
                                        })
                                    })
                                }
                            })
                            put("circles", JSONArray().apply {
                                ph.circles.forEach { c ->
                                    put(JSONObject().apply {
                                        put("id", c.id)
                                        put("centerX", c.centerX.toDouble())
                                        put("centerY", c.centerY.toDouble())
                                        put("radiusWorld", c.radiusWorld.toDouble())
                                        put("isFriendly", c.isFriendly)
                                    })
                                }
                            })
                        })
                    }
                })
            }
            arr.put(obj)
        }
        val root = JSONObject().put("scenarios", arr)
        return newFixedLengthResponse(Response.Status.OK, "application/json; charset=utf-8", root.toString())
    }

    private fun serveWebSaBanMap(encodedName: String): Response {
        val decoded = try {
            URLDecoder.decode(encodedName, StandardCharsets.UTF_8.name())
        } catch (_: Exception) {
            encodedName
        }
        val safeName = File(decoded).name
        if (safeName.isBlank() || safeName.contains("..")) return forbiddenResponse()
        val file = File(File(context.filesDir, "custom_maps"), safeName)
        if (!file.exists() || !file.isFile) return notFoundResponse(safeName)
        val mime = if (safeName.lowercase(Locale.ROOT).endsWith(".png")) "image/png" else "image/jpeg"
        return newFixedLengthResponse(Response.Status.OK, mime, FileInputStream(file), file.length())
    }

    private fun serveWebChamBiaPage(): Response {
        return try {
            val html = context.assets.open("web_chambia.html").bufferedReader().use { it.readText() }
            newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", html)
        } catch (e: Exception) {
            newFixedLengthResponse(Response.Status.INTERNAL_ERROR, MIME_PLAINTEXT, "Lỗi mở trang Chấm bia: ${e.message}")
        }
    }

    private fun serveWebChamBiaDataJson(): Response {
        val (soldiers, sessions) = ShootingRepository.loadData(context)
        val sArr = JSONArray()
        soldiers.forEach { sol ->
            sArr.put(JSONObject().apply {
                put("id", sol.id)
                put("fullName", sol.fullName)
                put("unitName", sol.unitName)
            })
        }
        val sesArr = JSONArray()
        sessions.forEach { ses ->
            val rect = ShootingAnalyzer.getTargetImageRect(ses.targetType)
            val diag = ShootingAnalyzer.analyzeClusterAndDiagnose(ses.targetType, ses.weaponType, ses.shots)
            sesArr.put(JSONObject().apply {
                put("id", ses.id)
                put("soldierId", ses.soldierId)
                put("soldierName", ses.soldierName)
                put("unitName", ses.unitName)
                put("targetType", ses.targetType.name)
                put("targetShort", ses.targetSummary)
                put("scoringModeLabel", ses.scoringMode.label)
                put("hitCount", ses.totalHitCount)
                put("plannedShots", ses.totalPlannedShotsCount)
                put("weaponLabel", ses.weaponType.label)
                put("totalScore", ses.totalScore)
                put("maxScore", ses.maxScore)
                put("grade", ses.grade.name)
                put("gradeLabel", ses.grade.label)
                put("diagnosisTitle", ses.diagnosisTitle)
                put("clusterDiameterCm", ses.clusterDiameterCm.toDouble())
                put("timestampMillis", ses.timestampMillis)
                put("targets", JSONArray().apply {
                    ses.effectiveTargets.forEach { rec ->
                        val tRect = ShootingAnalyzer.getTargetImageRect(rec.targetType)
                        val tDiag = ShootingAnalyzer.analyzeClusterAndDiagnose(rec.targetType, ses.weaponType, rec.shots)
                        put(JSONObject().apply {
                            put("targetType", rec.targetType.name)
                            put("targetShort", rec.targetType.shortName)
                            put("plannedShots", rec.plannedShots)
                            put("totalScore", rec.totalScore)
                            put("maxScore", rec.maxScore)
                            put("hitCount", rec.hitCount)
                            put("targetRect", JSONObject().apply {
                                put("left", tRect.left.toDouble())
                                put("top", tRect.top.toDouble())
                                put("width", tRect.width.toDouble())
                                put("height", tRect.height.toDouble())
                            })
                            put("shots", JSONArray().apply {
                                rec.shots.forEach { h ->
                                    put(JSONObject().apply {
                                        put("x", h.x.toDouble())
                                        put("y", h.y.toDouble())
                                        put("score", h.score)
                                    })
                                }
                            })
                            if (tDiag != null) {
                                put("diagnosis", JSONObject().apply {
                                    put("title", tDiag.title)
                                    put("directionLabel", tDiag.directionLabel)
                                    put("mpiX", tDiag.mpiX.toDouble())
                                    put("mpiY", tDiag.mpiY.toDouble())
                                    put("clusterRadiusWorld", tDiag.clusterRadiusWorld.toDouble())
                                    put("causes", JSONArray(tDiag.causes))
                                    put("fixes", JSONArray(tDiag.fixes))
                                })
                            }
                        })
                    }
                })
                put("targetRect", JSONObject().apply {
                    put("left", rect.left.toDouble())
                    put("top", rect.top.toDouble())
                    put("width", rect.width.toDouble())
                    put("height", rect.height.toDouble())
                })
                put("shots", JSONArray().apply {
                    ses.shots.forEach { h ->
                        put(JSONObject().apply {
                            put("x", h.x.toDouble())
                            put("y", h.y.toDouble())
                            put("score", h.score)
                        })
                    }
                })
                if (diag != null) {
                    put("diagnosis", JSONObject().apply {
                        put("title", diag.title)
                        put("directionLabel", diag.directionLabel)
                        put("mpiX", diag.mpiX.toDouble())
                        put("mpiY", diag.mpiY.toDouble())
                        put("clusterRadiusWorld", diag.clusterRadiusWorld.toDouble())
                        put("causes", JSONArray(diag.causes))
                        put("fixes", JSONArray(diag.fixes))
                    })
                }
            })
        }
        val root = JSONObject().apply {
            put("soldiers", sArr)
            put("sessions", sesArr)
        }
        return newFixedLengthResponse(Response.Status.OK, "application/json; charset=utf-8", root.toString())
    }

    private fun serveMediaThumb(session: IHTTPSession): Response {
        val relPath = session.parms["path"]?.trim('/') ?: return notFoundResponse("thumb")
        val targetFile = File(rootDir, relPath)
        val canonicalRoot = runCatching { rootDir.canonicalPath }.getOrNull() ?: return notFoundResponse("thumb")
        val canonicalTarget = runCatching { targetFile.canonicalPath }.getOrNull() ?: return notFoundResponse("thumb")
        if (!canonicalTarget.startsWith(canonicalRoot) || !targetFile.exists() || !targetFile.isFile) {
            return notFoundResponse("thumb")
        }

        val ext = targetFile.extension.lowercase(Locale.getDefault())
        val isImage = ext in setOf("jpg", "jpeg", "png", "webp", "gif")
        val isVideo = ext in setOf("mp4", "mkv", "webm", "mov", "avi")
        if (!isImage && !isVideo) return notFoundResponse("thumb")

        val cacheDir = File(context.cacheDir, "thumbs").apply { mkdirs() }
        val keyBytes = MessageDigest.getInstance("MD5")
            .digest("${canonicalTarget}_${targetFile.length()}_${targetFile.lastModified()}".toByteArray())
        val keyHex = keyBytes.joinToString("") { "%02x".format(it) }
        val thumbFile = File(cacheDir, "$keyHex.jpg")

        if (thumbFile.exists() && thumbFile.length() > 0) {
            return newChunkedResponse(Response.Status.OK, "image/jpeg", FileInputStream(thumbFile))
        }

        var bitmap: Bitmap? = null
        try {
            if (isImage) {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(targetFile.absolutePath, opts)
                var sample = 1
                while (opts.outWidth / sample > 800) sample *= 2
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                bitmap = BitmapFactory.decodeFile(targetFile.absolutePath, decodeOpts)
            } else {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(targetFile.absolutePath)
                    bitmap = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.getFrameAtTime(0L)
                } finally {
                    runCatching { retriever.release() }
                }
            }

            val src = bitmap ?: return notFoundResponse("thumb")
            val maxW = 420
            val scaled = if (src.width > maxW && src.height > 0) {
                val targetH = ((src.height.toFloat() / src.width) * maxW).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(src, maxW, targetH, true)
            } else {
                src
            }

            FileOutputStream(thumbFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 76, fos)
            }
            if (scaled !== src) scaled.recycle()
            src.recycle()

            return newChunkedResponse(Response.Status.OK, "image/jpeg", FileInputStream(thumbFile))
        } catch (_: Exception) {
            return notFoundResponse("thumb")
        }
    }

    private fun serveBdbpLogo(): Response {
        return try {
            val stream = context.resources.openRawResource(R.drawable.bdbp_logo)
            newChunkedResponse(Response.Status.OK, "image/png", stream)
        } catch (_: Exception) {
            notFoundResponse("logo")
        }
    }

    private fun serveWebManifest(): Response {
        val manifest = """
            {
              "name": "Huấn Luyện Số BĐBP",
              "short_name": "Huấn Luyện BĐBP",
              "start_url": "/",
              "display": "standalone",
              "background_color": "#070B09",
              "theme_color": "#070B09",
              "icons": [
                {
                  "src": "/__logo.png",
                  "sizes": "192x192",
                  "type": "image/png"
                },
                {
                  "src": "/__logo.png",
                  "sizes": "512x512",
                  "type": "image/png"
                }
              ]
            }
        """.trimIndent()
        return newFixedLengthResponse(
            Response.Status.OK,
            "application/manifest+json; charset=utf-8",
            manifest
        )
    }

    private fun serveWebChamBiaImage(typeName: String): Response {
        val t = runCatching { TargetType.valueOf(typeName) }.getOrNull() ?: return notFoundResponse(typeName)
        val resId = when (t) {
            TargetType.BIA_6 -> R.drawable.bia_6
            TargetType.BIA_7B -> R.drawable.bia_7b
            TargetType.BIA_7C -> R.drawable.bia_7c
            TargetType.BIA_8_DAU -> R.drawable.bia_8_dau
            TargetType.BIA_8C -> R.drawable.bia_8c
            TargetType.BIA_10 -> R.drawable.bia_10
            TargetType.BIA_K54 -> return notFoundResponse(typeName)
        }
        return try {
            val stream = context.resources.openRawResource(resId)
            newChunkedResponse(Response.Status.OK, "image/jpeg", stream)
        } catch (_: Exception) {
            notFoundResponse(typeName)
        }
    }

    private fun serveWeb3DAsset(assetPath: String): Response {
        val clean = assetPath.trimStart('/')
        if (clean.contains("..")) return forbiddenResponse()
        val allowed = setOf("js/three.min.js", "js/OrbitControls.js", "js/GLTFLoader.js", "js/weapon_engine.js")
        if (clean !in allowed) return notFoundResponse(clean)
        return try {
            val stream = context.assets.open(clean)
            newChunkedResponse(Response.Status.OK, "application/javascript; charset=utf-8", stream)
        } catch (e: Exception) {
            notFoundResponse(clean)
        }
    }

    private fun serveWeb3DDataJson(): Response {
        val all = WeaponRepository.getBuiltInWeapons() + WeaponRepository.getCustomWeapons(context)
        val arr = JSONArray()
        for (w in all) {
            val linkedUri = WeaponRepository.getLinkedGlbUri(context, w.id)
            val obj = JSONObject().apply {
                put("id", w.id)
                put("name", w.name)
                put("subtitle", w.subtitle)
                put("category", w.category)
                put("isCustomModel", w.isCustomModel)
                put("hasLinkedGlb", linkedUri != null)
                put("linkedGlbUrl", if (linkedUri != null) "/__3d_linked/${w.id}.glb" else "")
                put(
                    "customGlbUrl",
                    if (w.customGlbFileName != null) "/__3d_custom/${w.customGlbFileName}" else ""
                )
                put("parts", JSONArray().apply {
                    w.parts.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("name", p.name)
                            put("functionDesc", p.functionDesc)
                            put("maintenanceNote", p.maintenanceNote)
                        })
                    }
                })
                put("specs", JSONArray().apply {
                    w.specs.forEach { s ->
                        put(JSONObject().apply {
                            put("label", s.label)
                            put("value", s.value)
                        })
                    }
                })
                put("disassemblySteps", JSONArray(w.disassemblySteps))
                put("safetyNotes", JSONArray(w.safetyNotes))
            }
            arr.put(obj)
        }
        return newFixedLengthResponse(Response.Status.OK, "application/json; charset=utf-8", arr.toString())
    }

    private fun serveLinkedGlb(weaponId: String): Response {
        val uri = WeaponRepository.getLinkedGlbUri(context, weaponId) ?: return notFoundResponse(weaponId)
        return try {
            val stream = context.contentResolver.openInputStream(uri) ?: return notFoundResponse(weaponId)
            val size = try {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            } catch (_: Exception) {
                -1L
            }
            val resp = if (size > 0) {
                newFixedLengthResponse(Response.Status.OK, "model/gltf-binary", stream, size)
            } else {
                newChunkedResponse(Response.Status.OK, "model/gltf-binary", stream)
            }
            resp.addHeader("Cache-Control", "no-store")
            resp
        } catch (e: Exception) {
            newFixedLengthResponse(Response.Status.INTERNAL_ERROR, MIME_PLAINTEXT, "Lỗi đọc .glb: ${e.message}")
        }
    }

    private fun serveCustomGlb(fileName: String): Response {
        if (fileName.contains("..") || fileName.contains("/")) return forbiddenResponse()
        val file = File(WeaponRepository.getCustomModelsDir(context), fileName)
        if (!file.exists() || !file.isFile) return notFoundResponse(fileName)
        return try {
            newFixedLengthResponse(Response.Status.OK, "model/gltf-binary", FileInputStream(file), file.length())
        } catch (e: Exception) {
            newFixedLengthResponse(Response.Status.INTERNAL_ERROR, MIME_PLAINTEXT, "Lỗi đọc .glb: ${e.message}")
        }
    }

    private fun forbiddenResponse(): Response {
        return newFixedLengthResponse(
            Response.Status.FORBIDDEN,
            MIME_PLAINTEXT,
            "Không có quyền truy cập đường dẫn này."
        )
    }

    private fun servePdfViewerHtml(pdfFile: File, relativePath: String): Response {
        val pageCount = try {
            synchronized(pdfLock) {
                ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer -> renderer.pageCount }
                }
            }
        } catch (e: Exception) {
            return newFixedLengthResponse(
                Response.Status.INTERNAL_ERROR,
                "text/html; charset=utf-8",
                "<h3>Không thể mở tệp PDF</h3><p>${escapeHtml(e.message ?: "")}</p>"
            )
        }

        val encodedRel = java.net.URLEncoder.encode(relativePath, StandardCharsets.UTF_8.name())
            .replace("+", "%20")
        val rawUrl = NetworkUtils.buildFileUrl("", relativePath, false) + "?raw=1"
        val title = escapeHtml(pdfFile.name)

        val html = """
            <!DOCTYPE html>
            <html lang="vi">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0, viewport-fit=cover">
                <meta name="color-scheme" content="dark light">
                <title>$title - Huấn Luyện Số BĐBP</title>
                <style>
                    :root {
                        --bg: #090E0C; --surface-1: #111916; --surface-2: #17231E;
                        --glass: rgba(9, 14, 12, 0.86); --text: #F2F7F4; --muted: #8FA398;
                        --primary: #10B981; --primary-glow: rgba(16, 185, 129, 0.16); --gold: #FBC02D;
                        --border: rgba(255, 255, 255, 0.08); --border-hi: rgba(255, 255, 255, 0.14);
                        --grid-dot: rgba(16, 185, 129, 0.045);
                        --font-sans: system-ui, -apple-system, "Segoe UI", Roboto, sans-serif;
                        --font-mono: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
                    }
                    html[data-theme="light"] {
                        --bg: #F4F6F5; --surface-1: #FFFFFF; --surface-2: #EBF0ED;
                        --glass: rgba(244, 246, 245, 0.90); --text: #0F1714; --muted: #4C6055;
                        --primary: #059669; --primary-glow: rgba(5, 150, 105, 0.12); --gold: #B45309;
                        --border: rgba(15, 23, 20, 0.09); --border-hi: rgba(15, 23, 20, 0.15);
                        --grid-dot: rgba(15, 23, 20, 0.04);
                    }
                    * { box-sizing: border-box; margin: 0; padding: 0; -webkit-tap-highlight-color: transparent; }
                    body {
                        font-family: var(--font-sans); background-color: var(--bg);
                        background-image: radial-gradient(var(--grid-dot) 1px, transparent 1px);
                        background-size: 22px 22px; color: var(--text); min-height: 100vh;
                    }
                    header {
                        position: sticky; top: 0; z-index: 30; height: 56px;
                        background: var(--glass); backdrop-filter: blur(12px); -webkit-backdrop-filter: blur(12px);
                        border-bottom: 1px solid var(--border);
                    }
                    .header-inner {
                        max-width: 1200px; height: 100%; margin: 0 auto; padding: 0 14px;
                        display: flex; align-items: center; justify-content: space-between; gap: 10px;
                    }
                    .brand-row { display: flex; align-items: center; gap: 9px; min-width: 0; flex: 1; }
                    .logo-img {
                        width: 32px; height: 32px; border-radius: 50%; object-fit: cover;
                        border: 1.5px solid var(--gold); flex-shrink: 0; background: #0E3B14;
                    }
                    .title { font-size: 14px; font-weight: 800; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
                    .h-actions { display: flex; align-items: center; gap: 8px; flex-shrink: 0; }
                    .theme-btn, .icon-btn, .dl-btn, .back-btn {
                        display: inline-flex; align-items: center; justify-content: center; gap: 5px;
                        height: 36px; border-radius: 10px; font-size: 12.5px; font-weight: 700;
                        text-decoration: none; cursor: pointer; transition: transform 120ms ease;
                    }
                    .theme-btn:active, .icon-btn:active, .dl-btn:active, .back-btn:active { transform: scale(0.96); }
                    .theme-btn, .icon-btn {
                        background: var(--surface-1); color: var(--text);
                        border: 1px solid var(--border-hi); padding: 0 10px;
                    }
                    .icon-btn:disabled { opacity: 0.4; cursor: default; }
                    .back-btn {
                        background: var(--primary-glow); color: var(--primary);
                        border: 1px solid rgba(16, 185, 129, 0.35); padding: 0 11px;
                    }
                    .dl-btn {
                        background: var(--primary); color: #052014; border: none; padding: 0 12px;
                    }
                    .subbar {
                        position: sticky; top: 56px; z-index: 20;
                        background: var(--glass); backdrop-filter: blur(12px); -webkit-backdrop-filter: blur(12px);
                        border-bottom: 1px solid var(--border); padding: 8px 14px;
                    }
                    .subbar-inner {
                        max-width: 1200px; margin: 0 auto; display: flex; align-items: center;
                        justify-content: space-between; gap: 8px; flex-wrap: wrap;
                    }
                    .controls { display: flex; align-items: center; gap: 6px; }
                    .page-info {
                        font-family: var(--font-mono); font-size: 12.5px; font-weight: 700;
                        color: var(--gold); padding: 0 6px;
                    }
                    .viewer { padding: 14px; display: flex; flex-direction: column; align-items: center; gap: 14px; }
                    .page-img {
                        width: 100%; max-width: 960px; background: #ffffff;
                        border-radius: 12px; border: 1px solid var(--border-hi);
                        box-shadow: 0 8px 28px rgba(0,0,0,0.35);
                    }
                </style>
            </head>
            <body>
                <header>
                    <div class="header-inner">
                        <div class="brand-row">
                            <img class="logo-img" src="/__logo.png" alt="Logo BĐBP" />
                            <div class="title">$title</div>
                        </div>
                        <div class="h-actions">
                            <button class="theme-btn" id="themeBtn" onclick="toggleTheme()" aria-label="Chuyển Sáng/Tối"></button>
                            <a class="back-btn" href="javascript:history.back()">
                                <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="m15 18-6-6 6-6"/></svg>
                                <span>Quay lại</span>
                            </a>
                        </div>
                    </div>
                </header>
                <div class="subbar">
                    <div class="subbar-inner">
                        <div class="controls">
                            <button class="icon-btn" id="prevBtn" onclick="goPage(-1)">
                                <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="m15 18-6-6 6-6"/></svg>
                                <span>Trước</span>
                            </button>
                            <span class="page-info" id="pageInfo">1 / $pageCount</span>
                            <button class="icon-btn" id="nextBtn" onclick="goPage(1)">
                                <span>Sau</span>
                                <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="m9 18 6-6-6-6"/></svg>
                            </button>
                        </div>
                        <div class="controls">
                            <button class="icon-btn" onclick="zoom(0.87)" aria-label="Thu nhỏ">
                                <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/><line x1="8" y1="11" x2="14" y2="11"/></svg>
                            </button>
                            <button class="icon-btn" onclick="zoom(1.15)" aria-label="Phóng to">
                                <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/><line x1="11" y1="8" x2="11" y2="14"/><line x1="8" y1="11" x2="14" y2="11"/></svg>
                            </button>
                            <a class="dl-btn" href="$rawUrl" download>
                                <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg>
                                <span>Tải PDF</span>
                            </a>
                        </div>
                    </div>
                </div>
                <div class="viewer">
                    <img id="pdfImg" class="page-img" alt="Trang PDF" />
                </div>
                <script>
                    (function () {
                        var sunSvg = '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="4"/><path d="M12 2v2"/><path d="M12 20v2"/><path d="m4.93 4.93 1.41 1.41"/><path d="m17.66 17.66 1.41 1.41"/><path d="M2 12h2"/><path d="M20 12h2"/><path d="m6.34 17.66-1.41 1.41"/><path d="m19.07 4.93-1.41 1.41"/></svg>';
                        var moonSvg = '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z"/></svg>';
                        function renderTheme(isLight) { var b = document.getElementById('themeBtn'); if (b) b.innerHTML = isLight ? moonSvg : sunSvg; }
                        var saved = localStorage.getItem('bdbp_web_theme') || 'dark';
                        if (saved === 'light') { document.documentElement.setAttribute('data-theme', 'light'); renderTheme(true); } else { renderTheme(false); }
                        window.toggleTheme = function () {
                            var isLight = document.documentElement.getAttribute('data-theme') === 'light';
                            if (isLight) { document.documentElement.removeAttribute('data-theme'); localStorage.setItem('bdbp_web_theme', 'dark'); renderTheme(false); }
                            else { document.documentElement.setAttribute('data-theme', 'light'); localStorage.setItem('bdbp_web_theme', 'light'); renderTheme(true); }
                        };
                    })();

                    var total = $pageCount;
                    var curr = 0;
                    var scalePct = 100;
                    var img = document.getElementById('pdfImg');
                    var info = document.getElementById('pageInfo');
                    var prevBtn = document.getElementById('prevBtn');
                    var nextBtn = document.getElementById('nextBtn');

                    function loadPage() {
                        if (total <= 0) return;
                        img.src = '/__pdf_page?path=$encodedRel&page=' + curr;
                        info.textContent = (curr + 1) + ' / ' + total;
                        prevBtn.disabled = (curr <= 0);
                        nextBtn.disabled = (curr >= total - 1);
                        window.scrollTo(0, 0);
                    }
                    function goPage(delta) {
                        var next = curr + delta;
                        if (next >= 0 && next < total) {
                            curr = next;
                            loadPage();
                        }
                    }
                    function zoom(factor) {
                        scalePct = Math.max(60, Math.min(240, Math.round(scalePct * factor)));
                        img.style.maxWidth = Math.round(960 * scalePct / 100) + 'px';
                    }
                    loadPage();
                </script>
            </body>
            </html>
        """.trimIndent()

        return newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", html)
    }

    private fun servePdfPageImage(session: IHTTPSession): Response {
        val rawPath = session.parameters["path"]?.firstOrNull() ?: return notFoundResponse("pdf")
        val pageIndex = session.parameters["page"]?.firstOrNull()?.toIntOrNull() ?: 0
        val decodedPath = try {
            URLDecoder.decode(rawPath, StandardCharsets.UTF_8.name())
        } catch (_: Exception) {
            rawPath
        }.trimStart('/')

        val pdfFile = File(rootDir, decodedPath)
        val canonical = try {
            pdfFile.canonicalPath
        } catch (_: IOException) {
            return forbiddenResponse()
        }
        if (canonical != rootCanonicalPath && !canonical.startsWith("$rootCanonicalPath${File.separator}")) {
            return forbiddenResponse()
        }
        if (!pdfFile.exists() || !pdfFile.isFile) {
            return notFoundResponse(decodedPath)
        }

        return try {
            val bytes = synchronized(pdfLock) {
                ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val safePage = pageIndex.coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
                        renderer.openPage(safePage).use { page ->
                            val targetWidth = 1400
                            val targetHeight = ((page.height.toFloat() / page.width.toFloat()) * targetWidth).toInt()
                                .coerceAtLeast(100)
                            val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val out = ByteArrayOutputStream()
                            bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
                            bmp.recycle()
                            out.toByteArray()
                        }
                    }
                }
            }
            newFixedLengthResponse(
                Response.Status.OK,
                "image/jpeg",
                ByteArrayInputStream(bytes),
                bytes.size.toLong()
            )
        } catch (e: Exception) {
            newFixedLengthResponse(
                Response.Status.INTERNAL_ERROR,
                MIME_PLAINTEXT,
                "Lỗi hiển thị trang PDF: ${e.message}"
            )
        }
    }

    private fun serveDocxViewerHtml(docxFile: File, relativePath: String): Response {
        val paragraphs = mutableListOf<String>()
        try {
            ZipFile(docxFile).use { zip ->
                val entry = zip.getEntry("word/document.xml")
                if (entry != null) {
                    zip.getInputStream(entry).use { stream ->
                        val factory = XmlPullParserFactory.newInstance()
                        val parser = factory.newPullParser()
                        parser.setInput(stream, "UTF-8")
                        var event = parser.eventType
                        val currentPara = StringBuilder()
                        while (event != XmlPullParser.END_DOCUMENT) {
                            when (event) {
                                XmlPullParser.START_TAG -> {
                                    if (parser.name == "w:t" || parser.name == "t") {
                                        currentPara.append(parser.nextText())
                                    } else if (parser.name == "w:br" || parser.name == "br") {
                                        currentPara.append("\n")
                                    }
                                }
                                XmlPullParser.END_TAG -> {
                                    if (parser.name == "w:p" || parser.name == "p") {
                                        val text = currentPara.toString().trim()
                                        if (text.isNotEmpty()) {
                                            paragraphs.add(text)
                                        }
                                        currentPara.clear()
                                    }
                                }
                            }
                            event = parser.next()
                        }
                    }
                }
            }
        } catch (e: Exception) {
            val rawUrl = NetworkUtils.buildFileUrl("", relativePath, false) + "?raw=1"
            return buildTextDocumentHtml(
                docxFile.name,
                rawUrl,
                "<p>Không thể đọc trực tiếp tệp Word này (${escapeHtml(e.message ?: "")}). Vui lòng bấm nút <strong>Tải tệp gốc</strong> ở góc trên.</p>",
                isPreformatted = false
            )
        }

        val rawUrl = NetworkUtils.buildFileUrl("", relativePath, false) + "?raw=1"
        val bodyHtml = if (paragraphs.isEmpty()) {
            "<p>Không có nội dung văn bản hiển thị. Vui lòng bấm nút Tải tệp gốc ở trên.</p>"
        } else {
            paragraphs.joinToString("\n") { p ->
                "<p>${escapeHtml(p).replace("\n", "<br/>")}</p>"
            }
        }
        return buildTextDocumentHtml(docxFile.name, rawUrl, bodyHtml, isPreformatted = false)
    }

    private fun servePlainTextViewerHtml(textFile: File, relativePath: String): Response {
        val rawUrl = NetworkUtils.buildFileUrl("", relativePath, false) + "?raw=1"
        val maxReadBytes = 1024 * 1024
        val content = try {
            FileInputStream(textFile).use { fis ->
                val buf = ByteArray(minOf(textFile.length(), maxReadBytes.toLong()).toInt())
                val read = fis.read(buf)
                if (read > 0) String(buf, 0, read, StandardCharsets.UTF_8) else ""
            }
        } catch (e: Exception) {
            "Không thể đọc tệp: ${e.message}"
        }
        return buildTextDocumentHtml(
            textFile.name,
            rawUrl,
            "<pre>${escapeHtml(content)}</pre>",
            isPreformatted = true
        )
    }

    private fun buildTextDocumentHtml(
        fileName: String,
        rawUrl: String,
        bodyContent: String,
        isPreformatted: Boolean
    ): Response {
        val title = escapeHtml(fileName)
        val html = """
            <!DOCTYPE html>
            <html lang="vi">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0, viewport-fit=cover">
                <meta name="color-scheme" content="dark light">
                <title>$title - Huấn Luyện Số BĐBP</title>
                <style>
                    :root {
                        --bg: #090E0C; --card: #111916; --surface-2: #17231E;
                        --glass: rgba(9, 14, 12, 0.86); --text: #F2F7F4; --muted: #8FA398;
                        --primary: #10B981; --primary-glow: rgba(16, 185, 129, 0.16); --gold: #FBC02D;
                        --border: rgba(255, 255, 255, 0.08); --border-hi: rgba(255, 255, 255, 0.14);
                        --grid-dot: rgba(16, 185, 129, 0.045);
                    }
                    html[data-theme="light"] {
                        --bg: #F4F6F5; --card: #FFFFFF; --surface-2: #EBF0ED;
                        --glass: rgba(244, 246, 245, 0.90); --text: #0F1714; --muted: #4C6055;
                        --primary: #059669; --primary-glow: rgba(5, 150, 105, 0.12); --gold: #B45309;
                        --border: rgba(15, 23, 20, 0.09); --border-hi: rgba(15, 23, 20, 0.15);
                        --grid-dot: rgba(15, 23, 20, 0.04);
                    }
                    * { box-sizing: border-box; margin: 0; padding: 0; -webkit-tap-highlight-color: transparent; }
                    body {
                        font-family: system-ui, -apple-system, "Segoe UI", Roboto, sans-serif;
                        background-color: var(--bg);
                        background-image: radial-gradient(var(--grid-dot) 1px, transparent 1px);
                        background-size: 22px 22px; color: var(--text); min-height: 100vh; padding-bottom: 32px;
                    }
                    header {
                        position: sticky; top: 0; z-index: 20; height: 56px;
                        background: var(--glass); backdrop-filter: blur(12px); -webkit-backdrop-filter: blur(12px);
                        border-bottom: 1px solid var(--border);
                    }
                    .header-inner {
                        max-width: 1200px; height: 100%; margin: 0 auto; padding: 0 14px;
                        display: flex; align-items: center; justify-content: space-between; gap: 10px;
                    }
                    .brand-row { display: flex; align-items: center; gap: 9px; min-width: 0; flex: 1; }
                    .logo-img {
                        width: 32px; height: 32px; border-radius: 50%; object-fit: cover;
                        border: 1.5px solid var(--gold); flex-shrink: 0; background: #0E3B14;
                    }
                    .title { font-size: 14px; font-weight: 800; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
                    .h-actions { display: flex; align-items: center; gap: 8px; flex-shrink: 0; }
                    .theme-btn, .dl-btn, .back-btn {
                        display: inline-flex; align-items: center; justify-content: center; gap: 5px;
                        height: 36px; border-radius: 10px; font-size: 12.5px; font-weight: 700;
                        text-decoration: none; cursor: pointer; transition: transform 120ms ease;
                    }
                    .theme-btn:active, .dl-btn:active, .back-btn:active { transform: scale(0.96); }
                    .theme-btn { background: var(--card); color: var(--text); border: 1px solid var(--border-hi); padding: 0 10px; }
                    .back-btn { background: var(--primary-glow); color: var(--primary); border: 1px solid rgba(16, 185, 129, 0.35); padding: 0 11px; }
                    .dl-btn { background: var(--primary); color: #052014; padding: 0 12px; }
                    .doc {
                        max-width: 900px; margin: 16px auto; background: var(--card);
                        border: 1px solid var(--border); border-radius: 16px;
                        padding: 20px; line-height: 1.68; font-size: ${if (isPreformatted) "14px" else "16px"};
                    }
                    .doc p { margin-bottom: 12px; }
                    .doc pre { white-space: pre-wrap; word-break: break-word; font-family: ui-monospace, Consolas, monospace; }
                    @media (max-width: 600px) { .doc { margin: 12px; padding: 16px; } }
                </style>
            </head>
            <body>
                <header>
                    <div class="header-inner">
                        <div class="brand-row">
                            <img class="logo-img" src="/__logo.png" alt="Logo BĐBP" />
                            <div class="title">$title</div>
                        </div>
                        <div class="h-actions">
                            <button class="theme-btn" id="themeBtn" onclick="toggleTheme()" aria-label="Chuyển Sáng/Tối"></button>
                            <a class="dl-btn" href="$rawUrl" download>
                                <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg>
                                <span>Tải</span>
                            </a>
                            <a class="back-btn" href="javascript:history.back()">
                                <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="m15 18-6-6 6-6"/></svg>
                            </a>
                        </div>
                    </div>
                </header>
                <article class="doc">$bodyContent</article>
                <script>
                    (function () {
                        var sunSvg = '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="4"/><path d="M12 2v2"/><path d="M12 20v2"/><path d="m4.93 4.93 1.41 1.41"/><path d="m17.66 17.66 1.41 1.41"/><path d="M2 12h2"/><path d="M20 12h2"/><path d="m6.34 17.66-1.41 1.41"/><path d="m19.07 4.93-1.41 1.41"/></svg>';
                        var moonSvg = '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z"/></svg>';
                        function renderTheme(isLight) { var b = document.getElementById('themeBtn'); if (b) b.innerHTML = isLight ? moonSvg : sunSvg; }
                        var saved = localStorage.getItem('bdbp_web_theme') || 'dark';
                        if (saved === 'light') { document.documentElement.setAttribute('data-theme', 'light'); renderTheme(true); } else { renderTheme(false); }
                        window.toggleTheme = function () {
                            var isLight = document.documentElement.getAttribute('data-theme') === 'light';
                            if (isLight) { document.documentElement.removeAttribute('data-theme'); localStorage.setItem('bdbp_web_theme', 'dark'); renderTheme(false); }
                            else { document.documentElement.setAttribute('data-theme', 'light'); localStorage.setItem('bdbp_web_theme', 'light'); renderTheme(true); }
                        };
                    })();
                </script>
            </body>
            </html>
        """.trimIndent()
        return newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", html)
    }

    private fun notFoundResponse(path: String): Response {
        return newFixedLengthResponse(
            Response.Status.NOT_FOUND,
            "text/html; charset=utf-8",
            "<h3>Không tìm thấy học liệu</h3><p>Đường dẫn: ${escapeHtml(path)}</p>"
        )
    }

    private fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }

    private fun naturalCompare(a: String, b: String): Int {
        val s1 = a.lowercase(Locale.getDefault())
        val s2 = b.lowercase(Locale.getDefault())
        var i = 0
        var j = 0
        while (i < s1.length && j < s2.length) {
            val c1 = s1[i]
            val c2 = s2[j]
            if (c1.isDigit() && c2.isDigit()) {
                var num1 = 0L
                while (i < s1.length && s1[i].isDigit()) {
                    num1 = (num1 * 10 + (s1[i] - '0')).coerceAtMost(Long.MAX_VALUE / 10)
                    i++
                }
                var num2 = 0L
                while (j < s2.length && s2[j].isDigit()) {
                    num2 = (num2 * 10 + (s2[j] - '0')).coerceAtMost(Long.MAX_VALUE / 10)
                    j++
                }
                if (num1 != num2) return num1.compareTo(num2)
            } else {
                if (c1 != c2) return c1.compareTo(c2)
                i++
                j++
            }
        }
        return s1.length.compareTo(s2.length)
    }

    private fun buildBreadcrumbHtml(cleanRel: String): String {
        if (cleanRel.isEmpty()) return ""
        val parts = cleanRel.split('/').filter { it.isNotEmpty() }
        val sb = StringBuilder()
        sb.append("""<nav class="breadcrumb" aria-label="Đường dẫn thư mục">""")
        sb.append("""<a class="bc-link" href="/">Thư mục gốc</a>""")
        var acc = ""
        parts.forEachIndexed { index, part ->
            acc = if (acc.isEmpty()) part else "$acc/$part"
            sb.append("""<span class="bc-sep">/</span>""")
            if (index == parts.lastIndex) {
                sb.append("""<span class="bc-curr">${escapeHtml(part)}</span>""")
            } else {
                val href = NetworkUtils.buildFileUrl("", acc, true)
                sb.append("""<a class="bc-link" href="$href">${escapeHtml(part)}</a>""")
            }
        }
        sb.append("</nav>")
        return sb.toString()
    }

    private fun getExtBadgeClass(ext: String): String = when (ext) {
        "mp4", "webm", "mkv", "avi", "mov" -> "ext-mp4"
        "pdf" -> "ext-pdf"
        "doc", "docx", "txt", "rtf" -> "ext-doc"
        "ppt", "pptx" -> "ext-ppt"
        "jpg", "jpeg", "png", "gif", "webp" -> "ext-img"
        "mp3", "wav", "ogg", "m4a" -> "ext-aud"
        else -> "ext-other"
    }

    private fun getSvgIcon(file: File, ext: String): String {
        if (file.isDirectory) {
            return """<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.69-.9L9.6 3.9A2 2 0 0 0 7.93 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z"/></svg>"""
        }
        return when (ext) {
            "mp4", "webm", "mkv", "avi", "mov" ->
                """<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><rect width="18" height="18" x="3" y="3" rx="2"/><path d="m10 8 6 4-6 4Z"/></svg>"""
            "jpg", "jpeg", "png", "gif", "webp" ->
                """<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><rect width="18" height="18" x="3" y="3" rx="2" ry="2"/><circle cx="9" cy="9" r="2"/><path d="m21 15-3.086-3.086a2 2 0 0 0-2.828 0L6 21"/></svg>"""
            "mp3", "wav", "ogg", "m4a" ->
                """<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/></svg>"""
            "html", "htm" ->
                """<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><path d="M12 2a14.5 14.5 0 0 0 0 20 14.5 14.5 0 0 0 0-20"/><path d="M2 12h20"/></svg>"""
            else ->
                """<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z"/><path d="M14 2v4a2 2 0 0 0 2 2h4"/><path d="M10 9H8"/><path d="M16 13H8"/><path d="M16 17H8"/></svg>"""
        }
    }

    private fun formatFileSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }

    private fun serveMediaPlayerHtml(
        mediaFile: File,
        relativePath: String,
        isVideo: Boolean
    ): Response {
        val mediaSrc = NetworkUtils.buildFileUrl("", relativePath, false) + "?raw=1"
        val title = escapeHtml(mediaFile.name)
        val audioSvg = """<svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="#10B981" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/></svg>"""
        val playerTag = if (isVideo) {
            """<video controls autoplay playsinline preload="metadata" src="$mediaSrc"></video>"""
        } else {
            """<audio controls autoplay preload="metadata" src="$mediaSrc"></audio>"""
        }

        val html = """
            <!DOCTYPE html>
            <html lang="vi">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0, viewport-fit=cover">
                <meta name="color-scheme" content="dark light">
                <title>$title - Huấn Luyện Số BĐBP</title>
                <style>
                    :root {
                        --bg: #090E0C; --card: #111916; --surface-2: #17231E;
                        --glass: rgba(9, 14, 12, 0.86); --text: #F2F7F4; --muted: #8FA398;
                        --primary: #10B981; --primary-glow: rgba(16, 185, 129, 0.16); --gold: #FBC02D;
                        --border: rgba(255, 255, 255, 0.08); --border-hi: rgba(255, 255, 255, 0.14);
                        --grid-dot: rgba(16, 185, 129, 0.045);
                    }
                    html[data-theme="light"] {
                        --bg: #F4F6F5; --card: #FFFFFF; --surface-2: #EBF0ED;
                        --glass: rgba(244, 246, 245, 0.90); --text: #0F1714; --muted: #4C6055;
                        --primary: #059669; --primary-glow: rgba(5, 150, 105, 0.12); --gold: #B45309;
                        --border: rgba(15, 23, 20, 0.09); --border-hi: rgba(15, 23, 20, 0.15);
                        --grid-dot: rgba(15, 23, 20, 0.04);
                    }
                    * { box-sizing: border-box; margin: 0; padding: 0; -webkit-tap-highlight-color: transparent; }
                    body {
                        font-family: system-ui, -apple-system, "Segoe UI", Roboto, sans-serif;
                        background-color: var(--bg);
                        background-image: radial-gradient(var(--grid-dot) 1px, transparent 1px);
                        background-size: 22px 22px; color: var(--text); min-height: 100vh;
                        display: flex; flex-direction: column;
                    }
                    header {
                        position: sticky; top: 0; z-index: 20; height: 56px;
                        background: var(--glass); backdrop-filter: blur(12px); -webkit-backdrop-filter: blur(12px);
                        border-bottom: 1px solid var(--border);
                    }
                    .header-inner {
                        max-width: 1200px; height: 100%; margin: 0 auto; padding: 0 14px;
                        display: flex; align-items: center; justify-content: space-between; gap: 10px;
                    }
                    .brand-row { display: flex; align-items: center; gap: 9px; min-width: 0; flex: 1; }
                    .logo-img {
                        width: 32px; height: 32px; border-radius: 50%; object-fit: cover;
                        border: 1.5px solid var(--gold); flex-shrink: 0; background: #0E3B14;
                    }
                    .title { font-size: 14px; font-weight: 800; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
                    .h-actions { display: flex; align-items: center; gap: 8px; flex-shrink: 0; }
                    .theme-btn, .dl-btn, .back-btn {
                        display: inline-flex; align-items: center; justify-content: center; gap: 5px;
                        height: 36px; border-radius: 10px; font-size: 12.5px; font-weight: 700;
                        text-decoration: none; cursor: pointer; transition: transform 120ms ease;
                    }
                    .theme-btn:active, .dl-btn:active, .back-btn:active { transform: scale(0.96); }
                    .theme-btn { background: var(--card); color: var(--text); border: 1px solid var(--border-hi); padding: 0 10px; }
                    .back-btn { background: var(--primary-glow); color: var(--primary); border: 1px solid rgba(16, 185, 129, 0.35); padding: 0 11px; }
                    .dl-btn { background: var(--primary); color: #052014; padding: 0 12px; }
                    .stage {
                        flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center;
                        padding: 16px; gap: 16px; max-width: 1200px; width: 100%; margin: 0 auto;
                    }
                    video {
                        width: 100%; max-width: 980px; max-height: 78vh;
                        border-radius: 16px; background: #000; border: 1px solid var(--border-hi);
                        box-shadow: 0 10px 30px rgba(0,0,0,0.45);
                    }
                    .audio-card {
                        width: 100%; max-width: 520px; background: var(--card);
                        border: 1px solid var(--border-hi); border-radius: 18px; padding: 26px 20px;
                        text-align: center; display: flex; flex-direction: column; align-items: center; gap: 16px;
                    }
                    audio { width: 100%; }
                </style>
            </head>
            <body>
                <header>
                    <div class="header-inner">
                        <div class="brand-row">
                            <img class="logo-img" src="/__logo.png" alt="Logo BĐBP" />
                            <div class="title">$title</div>
                        </div>
                        <div class="h-actions">
                            <button class="theme-btn" id="themeBtn" onclick="toggleTheme()" aria-label="Chuyển Sáng/Tối"></button>
                            <a class="dl-btn" href="$mediaSrc" download>
                                <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg>
                                <span>Tải</span>
                            </a>
                            <a class="back-btn" href="javascript:history.back()">
                                <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="m15 18-6-6 6-6"/></svg>
                            </a>
                        </div>
                    </div>
                </header>
                <div class="stage">
                    ${if (isVideo) playerTag else """<div class="audio-card">$audioSvg<div style="font-weight:800;font-size:15px">$title</div>$playerTag</div>"""}
                </div>
                <script>
                    (function () {
                        var sunSvg = '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="4"/><path d="M12 2v2"/><path d="M12 20v2"/><path d="m4.93 4.93 1.41 1.41"/><path d="m17.66 17.66 1.41 1.41"/><path d="M2 12h2"/><path d="M20 12h2"/><path d="m6.34 17.66-1.41 1.41"/><path d="m19.07 4.93-1.41 1.41"/></svg>';
                        var moonSvg = '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z"/></svg>';
                        function renderTheme(isLight) { var b = document.getElementById('themeBtn'); if (b) b.innerHTML = isLight ? moonSvg : sunSvg; }
                        var saved = localStorage.getItem('bdbp_web_theme') || 'dark';
                        if (saved === 'light') { document.documentElement.setAttribute('data-theme', 'light'); renderTheme(true); } else { renderTheme(false); }
                        window.toggleTheme = function () {
                            var isLight = document.documentElement.getAttribute('data-theme') === 'light';
                            if (isLight) { document.documentElement.removeAttribute('data-theme'); localStorage.setItem('bdbp_web_theme', 'dark'); renderTheme(false); }
                            else { document.documentElement.setAttribute('data-theme', 'light'); localStorage.setItem('bdbp_web_theme', 'light'); renderTheme(true); }
                        };
                    })();
                </script>
            </body>
            </html>
        """.trimIndent()
        return newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", html)
    }

    private fun getMimeTypeForFileName(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.getDefault())
        return when (ext) {
            "mp4" -> "video/mp4"
            "webm" -> "video/webm"
            "mkv" -> "video/x-matroska"
            "mov" -> "video/quicktime"
            "pdf" -> "application/pdf"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "html", "htm" -> "text/html; charset=utf-8"
            "css" -> "text/css; charset=utf-8"
            "js" -> "application/javascript; charset=utf-8"
            "json" -> "application/json; charset=utf-8"
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "wav" -> "audio/wav"
            "ogg" -> "audio/ogg"
            "aac" -> "audio/aac"
            "txt" -> "text/plain; charset=utf-8"
            else -> "application/octet-stream"
        }
    }

    private class BoundedInputStream(
        input: InputStream,
        private var remaining: Long
    ) : FilterInputStream(input) {

        override fun read(): Int {
            if (remaining <= 0) return -1
            val result = super.read()
            if (result != -1) remaining--
            return result
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (remaining <= 0) return -1
            val toRead = minOf(len.toLong(), remaining).toInt()
            val count = super.read(b, off, toRead)
            if (count > 0) remaining -= count
            return count
        }
    }
}

