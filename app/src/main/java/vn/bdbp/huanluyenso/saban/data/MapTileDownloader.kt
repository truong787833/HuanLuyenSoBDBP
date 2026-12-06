package vn.bdbp.huanluyenso.saban.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

enum class OnlineMapLayer(val label: String, val subtitle: String) {
    TOPO("Địa hình (Đường bình độ)", "OpenTopoMap — rõ đỉnh núi, khe suối, đường mòn, biên giới"),
    SATELLITE("Ảnh Vệ tinh thực tế", "Esri World Imagery — rõ đồn trạm, cảng biển, đảo, nhà cửa"),
    STREET("Bản đồ Hành chính / Đường", "OpenStreetMap — rõ tên địa danh, đường xá, ranh giới")
}

data class PlaceSearchResult(
    val displayName: String,
    val lat: Double,
    val lon: Double
)

data class RenderedMapPatch(
    val bitmap: Bitmap,
    val realWidthMeters: Float
)

object MapTileDownloader {

    private const val TILE_SIZE = 256
    private const val PATCH_WIDTH = 1024
    private const val PATCH_HEIGHT = 640 // Tỷ lệ chuẩn 16:10 khớp với Sa bàn 1600x1000
    private const val USER_AGENT = "SaBanChienThuatBDBP/1.1 (Android; training-app)"

    val presetPlaces = listOf(
        PlaceSearchResult("Cửa khẩu Hữu Nghị (Lạng Sơn)", 21.9708, 106.7128),
        PlaceSearchResult("Móng Cái (Quảng Ninh)", 21.5247, 107.9662),
        PlaceSearchResult("Cửa khẩu Lào Cai", 22.5072, 103.9636),
        PlaceSearchResult("Cửa khẩu Mộc Bài (Tây Ninh)", 11.0764, 106.1706),
        PlaceSearchResult("Đảo Phú Quốc (Kiên Giang)", 10.2171, 103.9592),
        PlaceSearchResult("Đảo Lý Sơn (Quảng Ngãi)", 15.3775, 109.1156)
    )

    fun computeRealWidthMeters(centerLat: Double, zoom: Int): Float {
        val latRad = Math.toRadians(centerLat.coerceIn(-85.0, 85.0))
        val metersPerTilePixel = 156543.03392 * cos(latRad) / 2.0.pow(zoom.toDouble())
        return (PATCH_WIDTH * metersPerTilePixel).toFloat().coerceIn(100f, 100000f)
    }

    suspend fun searchPlace(query: String): Result<List<PlaceSearchResult>> = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = URL("https://nominatim.openstreetmap.org/search?q=$encoded&format=json&limit=6&accept-language=vi")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000
                readTimeout = 10000
                setRequestProperty("User-Agent", USER_AGENT)
            }
            val code = conn.responseCode
            if (code != 200) {
                return@withContext Result.failure(IllegalStateException("Máy chủ tìm kiếm trả về HTTP $code"))
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val arr = JSONArray(body)
            val list = mutableListOf<PlaceSearchResult>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val name = obj.optString("display_name")
                val lat = obj.optString("lat").toDoubleOrNull()
                val lon = obj.optString("lon").toDoubleOrNull()
                if (name.isNotBlank() && lat != null && lon != null) {
                    list.add(PlaceSearchResult(name, lat, lon))
                }
            }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchMapPatch(
        centerLat: Double,
        centerLon: Double,
        zoom: Int,
        layer: OnlineMapLayer
    ): Result<RenderedMapPatch> = withContext(Dispatchers.IO) {
        try {
            val z = zoom.coerceIn(8, 18)
            val lat = centerLat.coerceIn(-85.0, 85.0)
            val lon = centerLon.coerceIn(-180.0, 180.0)

            val n = 2.0.pow(z.toDouble())
            val xTileFloat = (lon + 180.0) / 360.0 * n
            val latRad = Math.toRadians(lat)
            val yTileFloat = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / Math.PI) / 2.0 * n

            val centerPx = xTileFloat * TILE_SIZE
            val centerPy = yTileFloat * TILE_SIZE

            val leftPx = centerPx - PATCH_WIDTH / 2.0
            val topPx = centerPy - PATCH_HEIGHT / 2.0
            val rightPx = leftPx + PATCH_WIDTH
            val bottomPx = topPx + PATCH_HEIGHT

            val minTileX = floor(leftPx / TILE_SIZE).toInt()
            val maxTileX = floor((rightPx - 1) / TILE_SIZE).toInt()
            val minTileY = floor(topPx / TILE_SIZE).toInt()
            val maxTileY = floor((bottomPx - 1) / TILE_SIZE).toInt()

            val maxIndex = (1 shl z)
            val tileCoords = mutableListOf<Pair<Int, Int>>()
            for (ty in minTileY..maxTileY) {
                if (ty < 0 || ty >= maxIndex) continue
                for (tx in minTileX..maxTileX) {
                    val wrappedX = ((tx % maxIndex) + maxIndex) % maxIndex
                    tileCoords.add(tx to ty)
                    // wrappedX handled in downloadTile
                    val _unused = wrappedX
                }
            }

            val downloadedTiles = coroutineScope {
                tileCoords.map { (tx, ty) ->
                    async(Dispatchers.IO) {
                        val wrappedX = ((tx % maxIndex) + maxIndex) % maxIndex
                        val bmp = downloadTile(z, wrappedX, ty, layer)
                        (tx to ty) to bmp
                    }
                }.awaitAll()
            }

            val successCount = downloadedTiles.count { it.second != null }
            if (successCount == 0) {
                return@withContext Result.failure(
                    IllegalStateException("Không tải được ô bản đồ nào. Vui lòng kiểm tra kết nối mạng.")
                )
            }

            val outBitmap = Bitmap.createBitmap(PATCH_WIDTH, PATCH_HEIGHT, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outBitmap)
            canvas.drawColor(android.graphics.Color.rgb(20, 35, 24))

            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            downloadedTiles.forEach { (coord, tileBmp) ->
                val (tx, ty) = coord
                if (tileBmp != null) {
                    val drawX = (tx * TILE_SIZE - leftPx).toFloat()
                    val drawY = (ty * TILE_SIZE - topPx).toFloat()
                    canvas.drawBitmap(tileBmp, drawX, drawY, paint)
                    tileBmp.recycle()
                }
            }

            val realWidthMeters = computeRealWidthMeters(lat, z)
            Result.success(RenderedMapPatch(outBitmap, realWidthMeters))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun savePatchToCustomMaps(context: Context, patchBitmap: Bitmap): Result<String> {
        return try {
            val mapsDir = File(context.filesDir, "custom_maps")
            if (!mapsDir.exists()) mapsDir.mkdirs()
            val fileName = "offline_map_${System.currentTimeMillis()}.png"
            val outFile = File(mapsDir, fileName)

            val scaled = Bitmap.createScaledBitmap(
                patchBitmap,
                SaBanConfig.WORLD_WIDTH.toInt(),
                SaBanConfig.WORLD_HEIGHT.toInt(),
                true
            )
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            if (scaled !== patchBitmap) scaled.recycle()
            Result.success(fileName)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun downloadTile(z: Int, x: Int, y: Int, layer: OnlineMapLayer): Bitmap? {
        val urlStr = when (layer) {
            OnlineMapLayer.TOPO -> {
                val sub = listOf("a", "b", "c")[(x + y) % 3]
                "https://$sub.tile.opentopomap.org/$z/$x/$y.png"
            }
            OnlineMapLayer.SATELLITE -> {
                "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$x"
            }
            OnlineMapLayer.STREET -> {
                "https://tile.openstreetmap.org/$z/$x/$y.png"
            }
        }
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000
                readTimeout = 10000
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (conn.responseCode == 200) {
                conn.inputStream.use { BitmapFactory.decodeStream(it) }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
