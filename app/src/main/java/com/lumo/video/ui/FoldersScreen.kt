package com.lumo.video.ui

import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.lumo.video.VideoThumb
import com.lumo.video.data.PlaylistStore
import com.lumo.video.data.Video
import com.lumo.video.data.WatchStore
import com.lumo.video.data.formatSize
import com.lumo.video.data.relativeAge
import java.util.Locale

private data class Folder(val name: String, val videos: List<Video>) {
    val size get() = videos.sumOf { it.sizeBytes }
}

private fun folderIcon(name: String): ImageVector {
    val n = name.lowercase(Locale.ROOT)
    return when {
        n.startsWith("download") -> Icons.Filled.Download
        "movie" in n || "film" in n -> Icons.Filled.Movie
        "camera" in n || "dcim" in n -> Icons.Filled.Videocam
        "tv" in n || "show" in n || "anime" in n || "series" in n -> Icons.Filled.Tv
        listOf("whatsapp", "telegram", "instagram", "snapchat", "tiktok").any { it in n } -> Icons.Filled.Share
        else -> Icons.Filled.Folder
    }
}

@Composable
fun FoldersScreen(vm: AppViewModel, onFolder: (String) -> Unit, onPlaylist: (String) -> Unit, onPlay: (List<Video>, Int) -> Unit) {
    val videos by vm.videos.collectAsState()
    val playlists by PlaylistStore.playlists.collectAsState()
    var bySize by rememberSaveable { mutableStateOf(false) }
    val folders = remember(videos, bySize) {
        videos.groupBy { it.folder }.map { Folder(it.key, it.value) }
            .let { list -> if (bySize) list.sortedByDescending { it.size } else list.sortedByDescending { it.videos.size } }
    }
    val byId = remember(videos) { videos.associateBy { it.id } }
    val storage = remember {
        runCatching { StatFs(Environment.getExternalStorageDirectory().path).let { it.totalBytes to it.availableBytes } }.getOrNull()
    }

    LazyColumn(
        Modifier.fillMaxSize().background(Surface),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenHeader("Folders", "${folders.size} folders · ${playlists.size} playlists", inset = 4.dp) }
        item {
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(Icons.Filled.PieChart, tint = OnSurface, size = 44.dp)
                    Column(Modifier.padding(start = 12.dp)) {
                        Text("Device Storage", color = OnSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("${videos.size} videos • ${formatSize(videos.sumOf { it.sizeBytes })}", color = Muted, fontSize = 13.sp)
                    }
                }
                if (storage != null) {
                    val (total, free) = storage
                    val used = total - free
                    Spacer(Modifier.height(14.dp))
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(ContainerHigh)) {
                        Box(Modifier.fillMaxWidth(used.toFloat() / total).height(8.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color(0xFFFFD893)))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row {
                        Text("${formatSize(used)} Used", color = OnSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("${formatSize(free)} Free", color = OnSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item { Text("Playlists", color = OnSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(top = 4.dp)) }
        item {
            if (playlists.isEmpty()) {
                Text("Add videos to a playlist from their ⋮ menu.", color = Muted, fontSize = 13.sp)
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(playlists.entries.toList(), key = { it.key }) { (name, ids) ->
                        val list = ids.mapNotNull(byId::get)
                        PlaylistCard(name, list, onOpen = { onPlaylist(name) }, onPlay = { if (list.isNotEmpty()) onPlay(list, 0) })
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                Text("Directories", color = OnSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.width(8.dp))
                Text(
                    "${folders.size} active",
                    color = OnSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(CircleShape).background(ContainerHigh).padding(horizontal = 8.dp, vertical = 2.dp),
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { bySize = !bySize }) {
                    Icon(Icons.AutoMirrored.Filled.Sort, if (bySize) "Sorted by size" else "Sorted by count", tint = if (bySize) Gold else OnSurface)
                }
            }
        }
        items(folders, key = { it.name }) { folder ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Container)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(22.dp))
                    .softClick(scaleTo = 0.98f) { onFolder(folder.name) }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconTile(folderIcon(folder.name), size = 48.dp)
                Column(Modifier.weight(1f).padding(start = 16.dp)) {
                    Text(folder.name, color = OnSurface, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${folder.videos.size} videos • ${formatSize(folder.size)}", color = Muted, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun PlaylistCard(name: String, videos: List<Video>, onOpen: () -> Unit, onPlay: () -> Unit) {
    Column(
        Modifier
            .width(170.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Container)
            .border(1.dp, Border, RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .padding(10.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(10.dp)).background(Canvas)) {
            videos.firstOrNull()?.let {
                AsyncImage(VideoThumb(it.uri), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            Box(Modifier.align(Alignment.BottomEnd).padding(8.dp)) { GoldPlayButton(false, 36.dp, onPlay) }
        }
        Spacer(Modifier.height(8.dp))
        Text(name, color = OnSurface, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${videos.size} videos", color = Muted, fontSize = 12.sp)
    }
}

/** A folder's or a playlist's videos, in a list. */
@Composable
fun VideoListScreen(vm: AppViewModel, folder: String?, playlist: String?, onBack: () -> Unit, onPlay: (List<Video>, Int) -> Unit) {
    val videos by vm.videos.collectAsState()
    val playlists by PlaylistStore.playlists.collectAsState()
    val progress by WatchStore.progress.collectAsState()
    val list = remember(videos, playlists, folder, playlist) {
        if (playlist != null) {
            val byId = videos.associateBy { it.id }
            playlists[playlist].orEmpty().mapNotNull(byId::get)
        } else {
            videos.filter { it.folder == folder }
        }
    }
    val now = remember { System.currentTimeMillis() }
    Column(Modifier.fillMaxSize().background(Surface)) {
        Row(Modifier.statusBarsPadding().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = OnSurface) }
            Column(Modifier.weight(1f)) {
                Text(playlist ?: folder.orEmpty(), color = OnSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${list.size} videos • ${formatSize(list.sumOf { it.sizeBytes })}", color = Muted, fontSize = 12.sp)
            }
            if (list.isNotEmpty()) {
                IconButton(onClick = { onPlay(list, 0) }) { Icon(Icons.Filled.PlayArrow, "Play all", tint = Gold) }
            }
            if (playlist != null) {
                IconButton(onClick = { PlaylistStore.delete(playlist); onBack() }) { Icon(Icons.Filled.Delete, "Delete playlist", tint = Muted) }
            }
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(list, key = { _, v -> v.id }) { index, video ->
                VideoRow(video, progress[video.id], relativeAge(video.dateAddedMs, now), { onPlay(list, index) }) { VideoMenu(video, playlist) }
            }
        }
    }
}
