package vn.bdbp.huanluyenso.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.bdbp.huanluyenso.data.FileItem
import vn.bdbp.huanluyenso.data.FileType
import vn.bdbp.huanluyenso.ui.MainUiState
import vn.bdbp.huanluyenso.util.StorageUtils
import java.io.File

private enum class FileFilterCategory(val label: String) {
    ALL("Tất cả"),
    FOLDER("Thư mục"),
    VIDEO("Video"),
    PDF("PDF"),
    IMAGE("Ảnh")
}

@Composable
fun FileBrowserScreen(
    uiState: MainUiState,
    onOpenFolder: (FileItem) -> Unit,
    onNavigateUp: () -> Unit,
    onRefresh: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onShowItemQr: (FileItem) -> Unit,
    onPickFolder: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var selectedCategory by remember { mutableStateOf(FileFilterCategory.ALL) }

    if (uiState.rootFolderPath.isBlank()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Chưa chọn thư mục gốc học liệu",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Hãy chọn thư mục chứa tài liệu, video huấn luyện để duyệt và tạo mã QR.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onPickFolder, shape = RoundedCornerShape(12.dp)) {
                    Text("Chọn thư mục học liệu")
                }
            }
        }
        return
    }

    val isInsideSubfolder = try {
        File(uiState.currentBrowsePath).canonicalPath != File(uiState.rootFolderPath).canonicalPath
    } catch (_: Exception) {
        false
    }

    val relativeHeader = try {
        val rootC = File(uiState.rootFolderPath).canonicalPath
        val currC = File(uiState.currentBrowsePath).canonicalPath
        val rel = currC.removePrefix(rootC).trimStart(File.separatorChar)
        if (rel.isEmpty()) "Thư mục gốc" else "/${rel.replace(File.separatorChar, '/')}"
    } catch (_: Exception) {
        "Thư mục gốc"
    }

    val displayedItems = remember(uiState.filteredFileItems, selectedCategory) {
        when (selectedCategory) {
            FileFilterCategory.ALL -> uiState.filteredFileItems
            FileFilterCategory.FOLDER -> uiState.filteredFileItems.filter { it.type == FileType.FOLDER }
            FileFilterCategory.VIDEO -> uiState.filteredFileItems.filter { it.type == FileType.VIDEO }
            FileFilterCategory.PDF -> uiState.filteredFileItems.filter { it.type == FileType.PDF }
            FileFilterCategory.IMAGE -> uiState.filteredFileItems.filter { it.type == FileType.IMAGE }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isInsideSubfolder) {
                    IconButton(onClick = onNavigateUp) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quay lại thư mục trước"
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = relativeHeader,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${displayedItems.size} mục hiển thị",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Làm mới danh sách"
                    )
                }
            }
        }

        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Tìm kiếm tài liệu, video...") },
            leadingIcon = {
                Icon(imageVector = Icons.Default.Search, contentDescription = null)
            },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Xóa tìm kiếm")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FileFilterCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.label) }
                )
            }
        }

        if (displayedItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (uiState.searchQuery.isNotBlank() || selectedCategory != FileFilterCategory.ALL) {
                        "Không tìm thấy học liệu phù hợp."
                    } else {
                        "Thư mục này hiện đang trống."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = displayedItems,
                    key = { it.file.absolutePath }
                ) { item ->
                    FileBrowserRow(
                        item = item,
                        modifier = Modifier.animateItem(),
                        onClick = { if (item.isDirectory) onOpenFolder(item) },
                        onQrClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onShowItemQr(item)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FileBrowserRow(
    item: FileItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onQrClick: () -> Unit
) {
    val (icon, tint) = iconAndColorForType(item.type)
    val subtitle = if (item.isDirectory) {
        "Thư mục học liệu"
    } else {
        StorageUtils.formatSize(item.sizeBytes)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(if (item.isDirectory) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onQrClick,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.QrCode2,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Mã QR")
            }
        }
    }
}

private fun iconAndColorForType(type: FileType): Pair<ImageVector, Color> {
    return when (type) {
        FileType.FOLDER -> Icons.Default.Folder to Color(0xFFF9A825)
        FileType.VIDEO -> Icons.Default.Videocam to Color(0xFF1B5E20)
        FileType.PDF -> Icons.Default.PictureAsPdf to Color(0xFFC62828)
        FileType.IMAGE -> Icons.Default.Image to Color(0xFF0277BD)
        FileType.WEB -> Icons.Default.Language to Color(0xFF6A1B9A)
        FileType.AUDIO -> Icons.Default.AudioFile to Color(0xFFEF6C00)
        FileType.OTHER -> Icons.AutoMirrored.Filled.InsertDriveFile to Color(0xFF546E7A)
    }
}

