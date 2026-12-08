package vn.bdbp.huanluyenso.server

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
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
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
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
            ?.sortedWith(
                compareBy<File> { !it.isDirectory }
                    .thenBy { it.name.lowercase(Locale.getDefault()) }
            )
            ?: emptyList()

        val cleanRel = relativePath.trim('/')
        val currentTitle = if (cleanRel.isEmpty()) "Thư mục gốc học liệu" else "/$cleanRel"
        val parentRel = if (cleanRel.contains('/')) cleanRel.substringBeforeLast('/') else ""

        val itemsHtml = buildString {
            if (cleanRel.isNotEmpty()) {
                val backHref = if (parentRel.isEmpty()) "/" else NetworkUtils.buildFileUrl("", parentRel, true)
                append(
                    """
                    <a class="item back-item" href="$backHref">
                        <span class="icon">⬅️</span>
                        <span class="info">
                            <span class="name">Quay lại thư mục trước</span>
                            <span class="meta">Thư mục cấp trên</span>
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
                    val icon = getEmojiIcon(child)
                    val meta = if (child.isDirectory) {
                        val count = child.listFiles()?.count { !it.name.startsWith(".") } ?: 0
                        "Thư mục • $count mục"
                    } else {
                        formatFileSize(child.length())
                    }
                    val escapedName = escapeHtml(child.name)
                    append(
                        """
                        <a class="item" href="$href">
                            <span class="icon">$icon</span>
                            <span class="info">
                                <span class="name">$escapedName</span>
                                <span class="meta">$meta</span>
                            </span>
                            <span class="arrow">›</span>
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
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <meta name="color-scheme" content="dark light">
                <meta name="theme-color" content="#070B09">
                <meta name="apple-mobile-web-app-capable" content="yes">
                <meta name="apple-mobile-web-app-status-bar-style" content="black-translucent">
                <meta name="apple-mobile-web-app-title" content="Huấn Luyện BĐBP">
                <link rel="manifest" href="/__manifest.json">
                <link rel="apple-touch-icon" href="/__logo.png">
                <link rel="icon" type="image/png" href="/__logo.png">
                <title>Huấn Luyện Số BĐBP - ${escapeHtml(currentTitle)}</title>
                <style>
                    :root {
                        --bg: #070B09;
                        --surface-1: #101915;
                        --surface-2: #17241E;
                        --glass: rgba(11, 18, 14, 0.88);
                        --text: #F4F7F5;
                        --muted: #98A99F;
                        --primary: #10B981;
                        --primary-glow: rgba(16, 185, 129, 0.18);
                        --gold: #FBC02D;
                        --red: #EF4444;
                        --border: rgba(255, 255, 255, 0.10);
                        --border-hi: rgba(255, 255, 255, 0.20);
                        --border-active: rgba(16, 185, 129, 0.55);
                        --hover: #1D2D25;
                    }
                    html[data-theme="light"] {
                        --bg: #F2F6F3;
                        --surface-1: #FFFFFF;
                        --surface-2: #E8F0EB;
                        --glass: rgba(255, 255, 255, 0.92);
                        --text: #0F1712;
                        --muted: #495B50;
                        --primary: #059669;
                        --primary-glow: rgba(5, 150, 105, 0.12);
                        --gold: #B8860B;
                        --red: #C62828;
                        --border: #D5E0D9;
                        --border-hi: #B8C9BF;
                        --border-active: #059669;
                        --hover: #E3EDE7;
                    }
                    * { box-sizing: border-box; margin: 0; padding: 0; }
                    body {
                        font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                        background: var(--bg);
                        color: var(--text);
                        line-height: 1.45;
                        padding-bottom: 40px;
                        min-height: 100vh;
                        position: relative;
                    }
                    .ambient-glow {
                        position: fixed;
                        top: -120px;
                        left: -80px;
                        width: 440px;
                        height: 440px;
                        background: radial-gradient(circle, rgba(16, 185, 129, 0.20) 0%, transparent 70%);
                        pointer-events: none;
                        z-index: 0;
                    }
                    header {
                        background: var(--glass);
                        backdrop-filter: blur(18px);
                        -webkit-backdrop-filter: blur(18px);
                        border-bottom: 1px solid var(--border-hi);
                        position: sticky;
                        top: 0;
                        z-index: 20;
                    }
                    .header-inner {
                        max-width: 860px;
                        margin: 0 auto;
                        padding: 12px 16px;
                        display: flex;
                        align-items: center;
                        justify-content: space-between;
                        gap: 12px;
                    }
                    .brand-row {
                        display: flex;
                        align-items: center;
                        gap: 11px;
                        min-width: 0;
                    }
                    .logo-img {
                        width: 40px;
                        height: 40px;
                        border-radius: 50%;
                        object-fit: cover;
                        border: 2px solid var(--gold);
                        box-shadow: 0 0 12px rgba(251, 192, 45, 0.28);
                        flex-shrink: 0;
                        background: #0E3B14;
                    }
                    .brand {
                        font-size: 15.5px;
                        font-weight: 800;
                        letter-spacing: 0.3px;
                        color: var(--text);
                    }
                    .sub {
                        font-size: 11.5px;
                        color: var(--gold);
                        font-weight: 600;
                        margin-top: 1px;
                        white-space: nowrap;
                        overflow: hidden;
                        text-overflow: ellipsis;
                    }
                    .theme-btn {
                        background: var(--surface-2);
                        color: var(--text);
                        border: 1px solid var(--border-hi);
                        border-radius: 999px;
                        padding: 7px 12px;
                        font-size: 12px;
                        font-weight: 700;
                        cursor: pointer;
                        flex-shrink: 0;
                    }
                    .container {
                        position: relative;
                        z-index: 1;
                        max-width: 860px;
                        margin: 16px auto 0;
                        padding: 0 16px;
                    }
                    .section-label {
                        font-size: 11px;
                        font-weight: 800;
                        letter-spacing: 0.7px;
                        color: var(--primary);
                        text-transform: uppercase;
                        margin-bottom: 10px;
                        display: flex;
                        align-items: center;
                        justify-content: space-between;
                    }
                    .bento-grid {
                        display: grid;
                        grid-template-columns: repeat(3, 1fr);
                        gap: 11px;
                        margin-bottom: 20px;
                    }
                    @media (max-width: 600px) {
                        .bento-grid {
                            grid-template-columns: repeat(2, 1fr);
                        }
                        .bento-card.bento-wide {
                            grid-column: span 2;
                        }
                    }
                    .bento-card {
                        display: flex;
                        flex-direction: column;
                        justify-content: space-between;
                        gap: 10px;
                        background: var(--surface-1);
                        border: 1px solid var(--border-hi);
                        border-radius: 20px;
                        padding: 15px;
                        text-decoration: none;
                        color: inherit;
                        transition: transform 0.14s ease, border-color 0.14s ease, box-shadow 0.14s ease;
                    }
                    .bento-3d {
                        background: linear-gradient(145deg, rgba(16, 185, 129, 0.16) 0%, var(--surface-1) 68%);
                        border-color: rgba(16, 185, 129, 0.35);
                    }
                    .bento-saban {
                        background: linear-gradient(145deg, rgba(251, 192, 45, 0.14) 0%, var(--surface-1) 68%);
                        border-color: rgba(251, 192, 45, 0.35);
                    }
                    .bento-chambia {
                        background: linear-gradient(135deg, rgba(239, 68, 68, 0.14) 0%, rgba(251, 192, 45, 0.06) 50%, var(--surface-1) 85%);
                        border-color: rgba(239, 68, 68, 0.35);
                    }
                    .bento-card:hover, .bento-card:active {
                        transform: scale(0.975);
                        box-shadow: 0 6px 20px rgba(0, 0, 0, 0.25);
                    }
                    .bento-top {
                        display: flex;
                        align-items: center;
                        justify-content: space-between;
                    }
                    .bento-icon {
                        width: 38px;
                        height: 38px;
                        border-radius: 12px;
                        display: flex;
                        align-items: center;
                        justify-content: center;
                    }
                    .bento-tag {
                        font-size: 10px;
                        font-weight: 800;
                        padding: 3px 9px;
                        border-radius: 999px;
                    }
                    .bento-title {
                        font-size: 14.5px;
                        font-weight: 800;
                        color: var(--text);
                    }
                    .bento-desc {
                        font-size: 11.5px;
                        color: var(--muted);
                        line-height: 1.38;
                        margin-top: 2px;
                    }
                    .search-box-wrap {
                        position: relative;
                        margin-bottom: 10px;
                    }
                    #searchBox {
                        width: 100%;
                        padding: 13px 16px;
                        font-size: 14.5px;
                        border: 1px solid var(--border-hi);
                        border-radius: 14px;
                        background: var(--surface-2);
                        color: var(--text);
                        outline: none;
                        transition: border-color 0.15s ease;
                    }
                    #searchBox::placeholder { color: var(--muted); }
                    #searchBox:focus {
                        border-color: var(--primary);
                    }
                    .filter-row {
                        display: flex;
                        gap: 8px;
                        overflow-x: auto;
                        padding-bottom: 12px;
                        scrollbar-width: none;
                    }
                    .filter-row::-webkit-scrollbar { display: none; }
                    .fchip {
                        background: var(--surface-2);
                        color: var(--muted);
                        border: 1px solid var(--border);
                        border-radius: 999px;
                        padding: 6px 13px;
                        font-size: 12px;
                        font-weight: 700;
                        cursor: pointer;
                        white-space: nowrap;
                    }
                    .fchip.active {
                        background: var(--primary-glow);
                        color: var(--primary);
                        border-color: var(--border-active);
                    }
                    main {
                        display: flex;
                        flex-direction: column;
                        gap: 10px;
                    }
                    .item {
                        display: flex;
                        align-items: center;
                        gap: 12px;
                        background: var(--surface-1);
                        border: 1px solid var(--border);
                        border-radius: 16px;
                        padding: 12px 14px;
                        text-decoration: none;
                        color: inherit;
                        min-height: 62px;
                        transition: transform 0.14s ease, background 0.14s ease, border-color 0.14s ease;
                    }
                    .item:active, .item:hover {
                        background: var(--hover);
                        border-color: var(--border-active);
                        transform: scale(0.99);
                    }
                    .back-item {
                        background: var(--surface-2);
                        border-color: var(--border-hi);
                    }
                    .icon {
                        width: 42px;
                        height: 42px;
                        border-radius: 12px;
                        background: var(--surface-2);
                        border: 1px solid var(--border-hi);
                        display: flex;
                        align-items: center;
                        justify-content: center;
                        font-size: 20px;
                        flex-shrink: 0;
                    }
                    .info {
                        display: flex;
                        flex-direction: column;
                        flex: 1;
                        min-width: 0;
                    }
                    .name {
                        font-size: 14.5px;
                        font-weight: 700;
                        word-break: break-word;
                    }
                    .meta {
                        font-size: 12px;
                        color: var(--muted);
                        margin-top: 2px;
                    }
                    .arrow {
                        font-size: 20px;
                        color: var(--primary);
                        font-weight: 800;
                        padding-left: 4px;
                    }
                    .empty {
                        text-align: center;
                        padding: 32px 16px;
                        background: var(--surface-1);
                        border: 1px dashed var(--border-hi);
                        border-radius: 16px;
                        color: var(--muted);
                        font-size: 13.5px;
                    }
                </style>
            </head>
            <body>
                <div class="ambient-glow"></div>
                <header>
                    <div class="header-inner">
                        <div class="brand-row">
                            <img class="logo-img" src="/__logo.png" alt="Logo BĐBP" />
                            <div style="min-width:0">
                                <div class="brand">HUẤN LUYỆN SỐ BĐBP</div>
                                <div class="sub">Đang xem: ${escapeHtml(currentTitle)}</div>
                            </div>
                        </div>
                        <button class="theme-btn" id="themeBtn" onclick="toggleTheme()">☀ Sáng</button>
                    </div>
                </header>

                <div class="container">
                    <div class="section-label">
                        <span>Phân hệ thực hành trực tuyến</span>
                    </div>
                    <div class="bento-grid">
                        <a class="bento-card bento-3d" href="/__3d">
                            <div class="bento-top">
                                <div class="bento-icon" style="background:rgba(16,185,129,0.18);border:1px solid rgba(16,185,129,0.45);color:#10B981;">
                                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 2L2 7l10 5 10-5-10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/></svg>
                                </div>
                                <span class="bento-tag" style="background:rgba(16,185,129,0.20);color:#10B981;">15 loại • .glb</span>
                            </div>
                            <div>
                                <div class="bento-title">Vũ khí 3D</div>
                                <div class="bento-desc">Xoay 360°, tách lớp &amp; xem .glb thật</div>
                            </div>
                        </a>

                        <a class="bento-card bento-saban" href="/__saban">
                            <div class="bento-top">
                                <div class="bento-icon" style="background:rgba(251,192,45,0.18);border:1px solid rgba(251,192,45,0.45);color:#FBC02D;">
                                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="1 6 1 22 8 18 16 22 23 18 23 2 16 6 8 2 1 6"/><line x1="8" y1="2" x2="8" y2="18"/><line x1="16" y1="6" x2="16" y2="22"/></svg>
                                </div>
                                <span class="bento-tag" style="background:rgba(251,192,45,0.20);color:#FBC02D;">Mô phỏng</span>
                            </div>
                            <div>
                                <div class="bento-title">Sa bàn số</div>
                                <div class="bento-desc">Diễn biến, thuyết minh &amp; kéo thả</div>
                            </div>
                        </a>

                        <a class="bento-card bento-chambia bento-wide" href="/__chambia">
                            <div class="bento-top">
                                <div class="bento-icon" style="background:rgba(239,68,68,0.18);border:1px solid rgba(239,68,68,0.45);color:#EF4444;">
                                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><circle cx="12" cy="12" r="6"/><circle cx="12" cy="12" r="2"/></svg>
                                </div>
                                <span class="bento-tag" style="background:rgba(239,68,68,0.20);color:#F87171;">7 bia chuẩn • Mở ngay →</span>
                            </div>
                            <div>
                                <div class="bento-title">Chấm bia &amp; Sửa lỗi xạ thủ</div>
                                <div class="bento-desc">Xem bảng điểm trực tuyến, mặt bia vừa bắn &amp; cách khắc phục lỗi</div>
                            </div>
                        </a>
                    </div>

                    <div class="section-label">
                        <span>Kho học liệu &amp; Tài liệu</span>
                        <span id="itemCount" style="color:var(--muted);font-variant-numeric:tabular-nums;"></span>
                    </div>
                    <div class="search-box-wrap">
                        <input id="searchBox" type="search" placeholder="🔍 Tìm kiếm bài giảng, video, tài liệu..." autocomplete="off" />
                    </div>
                    <div class="filter-row" id="filterRow">
                        <button class="fchip active" data-type="all" onclick="setTypeFilter('all', this)">Tất cả</button>
                        <button class="fchip" data-type="folder" onclick="setTypeFilter('folder', this)">📁 Thư mục</button>
                        <button class="fchip" data-type="video" onclick="setTypeFilter('video', this)">🎬 Video</button>
                        <button class="fchip" data-type="doc" onclick="setTypeFilter('doc', this)">📄 Tài liệu</button>
                    </div>

                    <main id="fileList">
                        $itemsHtml
                    </main>
                </div>

                <script>
                    (function () {
                        var savedTheme = localStorage.getItem('bdbp_web_theme') || 'dark';
                        if (savedTheme === 'light') {
                            document.documentElement.setAttribute('data-theme', 'light');
                            document.getElementById('themeBtn').textContent = '🌙 Tối';
                        }
                        window.toggleTheme = function () {
                            var isLight = document.documentElement.getAttribute('data-theme') === 'light';
                            if (isLight) {
                                document.documentElement.removeAttribute('data-theme');
                                localStorage.setItem('bdbp_web_theme', 'dark');
                                document.getElementById('themeBtn').textContent = '☀ Sáng';
                            } else {
                                document.documentElement.setAttribute('data-theme', 'light');
                                localStorage.setItem('bdbp_web_theme', 'light');
                                document.getElementById('themeBtn').textContent = '🌙 Tối';
                            }
                        };

                        var currentType = 'all';
                        var box = document.getElementById('searchBox');
                        function norm(s) {
                            return (s || '').toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/đ/g, 'd');
                        }
                        function detectType(el) {
                            var meta = norm(el.querySelector('.meta') ? el.querySelector('.meta').textContent : '');
                            var name = norm(el.querySelector('.name') ? el.querySelector('.name').textContent : '');
                            if (meta.indexOf('thu muc') !== -1) return 'folder';
                            if (/\.(mp4|mkv|webm|mov|avi)$/.test(name)) return 'video';
                            return 'doc';
                        }
                        function applyFilters() {
                            var q = box ? norm(box.value.trim()) : '';
                            var items = document.querySelectorAll('#fileList .item:not(.back-item)');
                            var shown = 0;
                            items.forEach(function (el) {
                                var nameEl = el.querySelector('.name');
                                var name = norm(nameEl ? nameEl.textContent : '');
                                var t = detectType(el);
                                var matchText = (!q || name.indexOf(q) !== -1);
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
                put("targetShort", ses.targetType.shortName)
                put("weaponLabel", ses.weaponType.label)
                put("totalScore", ses.totalScore)
                put("maxScore", ses.maxScore)
                put("grade", ses.grade.name)
                put("gradeLabel", ses.grade.label)
                put("diagnosisTitle", ses.diagnosisTitle)
                put("clusterDiameterCm", ses.clusterDiameterCm.toDouble())
                put("timestampMillis", ses.timestampMillis)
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
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>$title - Học Liệu Số BĐBP</title>
                <style>
                    * { box-sizing: border-box; margin: 0; padding: 0; }
                    body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; background: #141b15; color: #f1f5f1; }
                    .toolbar {
                        position: sticky; top: 0; z-index: 20;
                        background: #124116; border-bottom: 3px solid #FBC02D;
                        padding: 10px 12px; display: flex; flex-wrap: wrap; align-items: center; gap: 8px; justify-content: space-between;
                    }
                    .title { font-size: 14px; font-weight: 700; flex: 1; min-width: 140px; word-break: break-word; }
                    .controls { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
                    button, .dl-btn {
                        background: #2E7D32; color: #fff; border: 1px solid #FBC02D;
                        border-radius: 8px; padding: 8px 12px; font-size: 13px; font-weight: 700;
                        text-decoration: none; cursor: pointer;
                    }
                    button:disabled { opacity: 0.45; cursor: default; }
                    .dl-btn { background: #FBC02D; color: #123d15; border-color: #FBC02D; }
                    .page-info { font-size: 13px; font-weight: 700; color: #FBC02D; padding: 0 4px; }
                    .viewer { padding: 12px; display: flex; flex-direction: column; align-items: center; gap: 14px; }
                    .page-img {
                        width: 100%; max-width: 960px; background: #ffffff;
                        border-radius: 8px; box-shadow: 0 4px 18px rgba(0,0,0,0.45);
                    }
                    .loading { padding: 30px; color: #a6b8a8; font-size: 14px; }
                </style>
            </head>
            <body>
                <div class="toolbar">
                    <div class="title">📕 $title</div>
                    <div class="controls">
                        <button id="prevBtn" onclick="goPage(-1)">◀ Trước</button>
                        <span class="page-info" id="pageInfo">1 / $pageCount</span>
                        <button id="nextBtn" onclick="goPage(1)">Sau ▶</button>
                        <button onclick="zoom(1.15)">＋</button>
                        <button onclick="zoom(0.87)">－</button>
                        <a class="dl-btn" href="$rawUrl" download>⬇ Tải PDF</a>
                    </div>
                </div>
                <div class="viewer">
                    <img id="pdfImg" class="page-img" alt="Trang PDF" />
                </div>
                <script>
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
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>$title - Học Liệu Số BĐBP</title>
                <style>
                    :root { --bg: #f4f6f4; --card: #ffffff; --text: #141d15; --border: #d5dfd6; }
                    @media (prefers-color-scheme: dark) {
                        :root { --bg: #0f1610; --card: #18221a; --text: #eef4ee; --border: #2c3d2f; }
                    }
                    * { box-sizing: border-box; margin: 0; padding: 0; }
                    body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; background: var(--bg); color: var(--text); }
                    .toolbar {
                        position: sticky; top: 0; z-index: 10;
                        background: #124116; color: #fff; border-bottom: 3px solid #FBC02D;
                        padding: 12px 14px; display: flex; align-items: center; justify-content: space-between; gap: 10px;
                    }
                    .title { font-size: 14px; font-weight: 700; word-break: break-word; }
                    .dl-btn {
                        background: #FBC02D; color: #123d15; border-radius: 8px;
                        padding: 8px 12px; font-size: 13px; font-weight: 700; text-decoration: none; white-space: nowrap;
                    }
                    .doc {
                        max-width: 860px; margin: 16px auto; background: var(--card);
                        border: 1px solid var(--border); border-radius: 12px;
                        padding: 20px; line-height: 1.65; font-size: ${if (isPreformatted) "14px" else "16px"};
                    }
                    .doc p { margin-bottom: 12px; }
                    .doc pre { white-space: pre-wrap; word-break: break-word; font-family: ui-monospace, Consolas, monospace; }
                </style>
            </head>
            <body>
                <div class="toolbar">
                    <div class="title">📄 $title</div>
                    <a class="dl-btn" href="$rawUrl" download>⬇ Tải tệp gốc</a>
                </div>
                <article class="doc">$bodyContent</article>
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

    private fun getEmojiIcon(file: File): String {
        if (file.isDirectory) return "📁"
        val ext = file.extension.lowercase(Locale.getDefault())
        return when (ext) {
            "mp4", "webm", "mkv", "avi", "mov" -> "🎬"
            "pdf" -> "📕"
            "jpg", "jpeg", "png", "gif", "webp" -> "🖼️"
            "html", "htm" -> "🌐"
            "mp3", "wav", "ogg", "m4a" -> "🎵"
            else -> "📄"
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
        val icon = if (isVideo) "🎬" else "🎵"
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
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>$title - Học Liệu Số BĐBP</title>
                <style>
                    * { box-sizing: border-box; margin: 0; padding: 0; }
                    body {
                        font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                        background: #0f1610; color: #f1f5f1; min-height: 100vh;
                        display: flex; flex-direction: column;
                    }
                    .toolbar {
                        background: #124116; border-bottom: 3px solid #FBC02D;
                        padding: 12px 14px; display: flex; align-items: center; justify-content: space-between; gap: 10px;
                    }
                    .title { font-size: 14px; font-weight: 700; word-break: break-word; }
                    .dl-btn {
                        background: #FBC02D; color: #123d15; border-radius: 8px;
                        padding: 8px 12px; font-size: 13px; font-weight: 700; text-decoration: none; white-space: nowrap;
                    }
                    .stage {
                        flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center;
                        padding: 16px; gap: 16px;
                    }
                    video {
                        width: 100%; max-width: 960px; max-height: 78vh;
                        border-radius: 12px; background: #000; box-shadow: 0 8px 28px rgba(0,0,0,0.5);
                    }
                    .audio-card {
                        width: 100%; max-width: 520px; background: #18221a;
                        border: 2px solid #2E7D32; border-radius: 16px; padding: 24px 20px;
                        text-align: center; display: flex; flex-direction: column; gap: 16px;
                    }
                    .audio-icon { font-size: 56px; }
                    audio { width: 100%; }
                </style>
            </head>
            <body>
                <div class="toolbar">
                    <div class="title">$icon $title</div>
                    <a class="dl-btn" href="$mediaSrc" download>⬇ Tải về</a>
                </div>
                <div class="stage">
                    ${if (isVideo) playerTag else """<div class="audio-card"><div class="audio-icon">🎵</div><div style="font-weight:700">$title</div>$playerTag</div>"""}
                </div>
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

