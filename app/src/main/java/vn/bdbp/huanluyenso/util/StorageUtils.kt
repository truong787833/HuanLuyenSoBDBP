package vn.bdbp.huanluyenso.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import androidx.core.content.ContextCompat
import vn.bdbp.huanluyenso.data.FileItem
import vn.bdbp.huanluyenso.data.FileType
import java.io.File
import java.util.Locale

object StorageUtils {

    fun hasStoragePermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            val readGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            val writeGranted = if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
            readGranted && writeGranted
        }
    }

    /**
     * Chuyển đổi Tree URI từ trình chọn thư mục hệ thống (ACTION_OPEN_DOCUMENT_TREE)
     * sang đường dẫn java.io.File thực tế để đọc và stream video ổn định.
     */
    fun resolveTreeUriToFilePath(uri: Uri): String? {
        return try {
            val docId = DocumentsContract.getTreeDocumentId(uri) ?: return null
            if (docId.startsWith("raw:")) {
                return docId.removePrefix("raw:")
            }
            val split = docId.split(":")
            val volume = split.getOrNull(0) ?: return null
            val relative = split.getOrNull(1).orEmpty()

            if (volume.equals("primary", ignoreCase = true)) {
                val base = Environment.getExternalStorageDirectory().absolutePath
                if (relative.isEmpty()) base else "$base/$relative"
            } else {
                val base = "/storage/$volume"
                if (relative.isEmpty()) base else "$base/$relative"
            }
        } catch (_: Exception) {
            null
        }
    }

    fun getDefaultSuggestedFolder(): String {
        return Environment.getExternalStorageDirectory().absolutePath
    }

    /**
     * Đếm số tệp và thư mục con trực tiếp bên trong thư mục gốc.
     */
    fun countDirectChildren(dirPath: String): Pair<Int, Int> {
        if (dirPath.isBlank()) return 0 to 0
        val dir = File(dirPath)
        if (!dir.exists() || !dir.isDirectory) return 0 to 0
        val children = dir.listFiles()?.filter { !it.name.startsWith(".") } ?: return 0 to 0
        val folderCount = children.count { it.isDirectory }
        val fileCount = children.count { !it.isDirectory }
        return folderCount to fileCount
    }

    fun listDirectoryItems(rootDir: File, currentDir: File): List<FileItem> {
        if (!currentDir.exists() || !currentDir.isDirectory) return emptyList()
        val rootCanonical = rootDir.canonicalPath
        val files = currentDir.listFiles()?.filter { !it.name.startsWith(".") } ?: return emptyList()

        return files
            .sortedWith(
                compareBy<File> { !it.isDirectory }
                    .thenBy { it.name.lowercase(Locale.getDefault()) }
            )
            .map { file ->
                val relPath = file.canonicalPath
                    .removePrefix(rootCanonical)
                    .trimStart(File.separatorChar)
                    .replace(File.separatorChar, '/')
                FileItem(
                    file = file,
                    name = file.name,
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isDirectory) 0L else file.length(),
                    type = detectFileType(file),
                    relativePath = relPath
                )
            }
    }

    fun detectFileType(file: File): FileType {
        if (file.isDirectory) return FileType.FOLDER
        return when (file.extension.lowercase(Locale.getDefault())) {
            "mp4", "webm", "mkv", "avi", "mov" -> FileType.VIDEO
            "pdf" -> FileType.PDF
            "jpg", "jpeg", "png", "gif", "webp", "bmp" -> FileType.IMAGE
            "html", "htm" -> FileType.WEB
            "mp3", "wav", "ogg", "m4a" -> FileType.AUDIO
            else -> FileType.OTHER
        }
    }

    fun formatSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }
}

