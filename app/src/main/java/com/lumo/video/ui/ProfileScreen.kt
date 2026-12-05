package com.lumo.video.ui

import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumo.video.data.Downloader
import com.lumo.video.data.Video
import com.lumo.video.data.WatchStore
import com.lumo.video.data.formatSize
import com.lumo.video.data.formatTime

@Composable
fun ProfileScreen(vm: AppViewModel, onBack: () -> Unit, onSettings: () -> Unit, onVault: () -> Unit, onPlay: (List<Video>, Int) -> Unit) {
    val videos by vm.videos.collectAsState()
    val progress by WatchStore.progress.collectAsState()
    val watchMs by WatchStore.watchTimeMs.collectAsState()
    val igLoggedIn by Downloader.instagramLoggedIn.collectAsState()
    val storage = remember {
        runCatching { StatFs(Environment.getExternalStorageDirectory().path).let { it.totalBytes to it.availableBytes } }.getOrNull()
    }
    val byId = remember(videos) { videos.associateBy { it.id } }
    val recent = remember(progress, byId) {
        progress.entries.filter { it.key in byId && it.value.fraction > 0.01f }.sortedByDescending { it.value.updatedAt }.take(10).map { byId.getValue(it.key) to it.value }
    }
    val downloaded = remember(videos) { videos.count { it.folder == "Lumo" } }
    val watched = progress.count { it.value.finished }

    Column(Modifier.fillMaxSize().background(Surface).verticalScroll(rememberScrollState())) {
        SubPageHeader("Profile", onBack)
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // Hero: logo avatar on a warm gold glow.
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(32.dp))
                    .background(Brush.verticalGradient(listOf(Gold.copy(alpha = 0.22f), Container)))
                    .border(1.dp, Border, RoundedCornerShape(32.dp))
                    .padding(vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(104.dp).clip(CircleShape).background(Canvas).border(3.dp, GoldGradient, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { LumoMark(Modifier.size(64.dp)) }
                Spacer(Modifier.height(14.dp))
                Text("Your Lumo", color = OnSurface, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("${formatWatch(watchMs)} of watching so far", color = Muted, fontSize = 14.sp)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(Icons.Filled.VideoLibrary, "${videos.size}", "Videos", Modifier.weight(1f))
                StatTile(Icons.Filled.PlayCircle, "$watched", "Finished", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(Icons.Filled.Schedule, formatWatch(watchMs), "Watch time", Modifier.weight(1f))
                StatTile(Icons.Filled.Download, "$downloaded", "Downloaded", Modifier.weight(1f))
            }

            if (recent.isNotEmpty()) {
                GroupLabel("Recently watched")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recent, key = { it.first.id }) { (video, p) ->
                        Column(Modifier.width(170.dp).clip(RoundedCornerShape(18.dp)).softClick(scaleTo = 0.97f) { onPlay(listOf(video), 0) }) {
                            VideoThumbnail(video, p, corner = 16.dp)
                            Text(video.title, color = OnSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp, start = 2.dp))
                            Text(if (p.finished) "Finished" else "${formatTime(p.durationMs - p.positionMs)} left", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(start = 2.dp))
                        }
                    }
                }
            }

            if (storage != null) {
                val (total, free) = storage
                val used = (total - free).toFloat() / total
                GroupLabel("Storage")
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Container).border(1.dp, BorderSubtle, RoundedCornerShape(24.dp)).padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            val stroke = 9.dp.toPx()
                            val inset = stroke / 2
                            val arc = Size(size.width - stroke, size.height - stroke)
                            drawArc(ContainerHigh, -90f, 360f, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
                            drawArc(Gold, -90f, 360f * used, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
                        }
                        Text("${(used * 100).toInt()}%", color = OnSurface, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.padding(start = 18.dp)) {
                        Text("${formatSize(free)} free", color = OnSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("of ${formatSize(total)} · videos use ${formatSize(videos.sumOf { it.sizeBytes })}", color = Muted, fontSize = 13.sp)
                    }
                }
            }

            SoftGroup {
                SoftLinkRow(Icons.Filled.Lock, "Private vault", "Hidden videos, PIN or fingerprint", onClick = onVault)
                SoftLinkRow(Icons.Filled.PhotoCamera, "Instagram", if (igLoggedIn) "Signed in for downloads" else "Not signed in", showArrow = false) {}
                SoftLinkRow(Icons.Filled.Settings, "Settings", "Sound, playback, subtitles", onClick = onSettings)
            }
        }
    }
}

private fun formatWatch(ms: Long): String {
    val minutes = ms / 60_000
    return if (minutes < 60) "${minutes}m" else "${minutes / 60}h ${minutes % 60}m"
}

@Composable
private fun StatTile(icon: ImageVector, value: String, label: String, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(24.dp)).background(Container).border(1.dp, BorderSubtle, RoundedCornerShape(24.dp)).padding(16.dp),
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Gold.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Gold, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(value, color = OnSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Muted, fontSize = 13.sp)
    }
}
