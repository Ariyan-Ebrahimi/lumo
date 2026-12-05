package com.lumo.video.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.lumo.video.VideoThumb
import com.lumo.video.data.Category
import com.lumo.video.data.Progress
import com.lumo.video.data.Video
import com.lumo.video.data.WatchStore
import com.lumo.video.data.formatSize
import com.lumo.video.data.formatTime
import com.lumo.video.data.relativeAge

enum class SortBy(val label: String) { Date("Newest"), Name("Name"), Size("Size"), Length("Length") }

fun List<Video>.sortedBy(sort: SortBy): List<Video> = when (sort) {
    SortBy.Date -> sortedByDescending { it.dateAddedMs }
    SortBy.Name -> sortedBy { it.title.lowercase() }
    SortBy.Size -> sortedByDescending { it.sizeBytes }
    SortBy.Length -> sortedByDescending { it.durationMs }
}

private const val NEW_FOR_MS = 3 * 86_400_000L

private fun Progress?.inProgress() = this != null && !finished && fraction > 0.01f

@Composable
fun LibraryScreen(vm: AppViewModel, onPlay: (List<Video>, Int) -> Unit, onProfile: () -> Unit) {
    val videos by vm.videos.collectAsState()
    val query by vm.query.collectAsState()
    val progress by WatchStore.progress.collectAsState()
    var category by rememberSaveable { mutableStateOf<Category?>(null) }
    var sort by rememberSaveable { mutableStateOf(SortBy.Date) }
    var grid by rememberSaveable { mutableStateOf(true) }
    val now = remember { System.currentTimeMillis() }
    val searching = query.isNotBlank()

    val shown = remember(videos, query, category, sort) {
        videos
            .filter { category == null || it.category == category }
            .filter { !searching || it.title.contains(query.trim(), ignoreCase = true) }
            .sortedBy(sort)
    }
    // Unfinished videos, most recently watched first.
    val unfinished = remember(videos, progress) {
        val byId = videos.associateBy { it.id }
        progress.entries
            .filter { it.value.inProgress() && it.key in byId }
            .sortedByDescending { it.value.updatedAt }
            .map { byId.getValue(it.key) }
    }
    val hero = unfinished.firstOrNull() ?: videos.maxByOrNull { it.dateAddedMs }

    fun info(video: Video): String {
        val p = progress[video.id]
        return when {
            p.inProgress() -> "${(p!!.fraction * 100).toInt()}% watched"
            p?.finished == true -> "Watched · ${formatSize(video.sizeBytes)}"
            else -> "${relativeAge(video.dateAddedMs, now)} · ${formatSize(video.sizeBytes)}"
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(if (grid) 2 else 1),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 120.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize().background(Surface),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { HomeHeader(videos.size, onProfile) }
        item(span = { GridItemSpan(maxLineSpan) }) { SearchPill(query) { vm.query.value = it } }
        if (!searching && hero != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Hero(hero, progress[hero.id]?.takeIf { it.inProgress() }) { onPlay(videos, videos.indexOf(hero)) }
            }
        }
        val more = unfinished.drop(1).take(10)
        if (!searching && more.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    SectionHeader("Continue watching", null)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 10.dp)) {
                        items(more, key = { it.id }) { video ->
                            val p = progress.getValue(video.id)
                            Column(Modifier.width(200.dp).clip(RoundedCornerShape(12.dp)).clickable { onPlay(more, more.indexOf(video)) }) {
                                VideoThumbnail(video, p, Modifier.border(1.dp, Border, RoundedCornerShape(12.dp)), corner = 12.dp)
                                Text(video.title, color = OnSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp, start = 2.dp))
                                Text("${formatTime(p.durationMs - p.positionMs)} left", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(start = 2.dp))
                            }
                        }
                    }
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionHeader(if (searching) "Results" else "Your videos", "${shown.size}", Modifier.weight(1f))
                    SortButton(sort) { sort = it }
                    IconButton(onClick = { grid = !grid }) {
                        Icon(if (grid) Icons.Filled.ViewList else Icons.Filled.GridView, if (grid) "Show as list" else "Show as grid", tint = OnSurface)
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    item { LumoChip("All", category == null, { category = null }) }
                    items(listOf(Category.Movies, Category.Shows, Category.Downloads)) { c ->
                        LumoChip(c.label, category == c, { category = c })
                    }
                }
            }
        }
        if (shown.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) { EmptyLibrary(videos.isEmpty()) }
        }
        itemsIndexed(shown, key = { _, v -> v.id }) { index, video ->
            val p = progress[video.id]
            if (grid) {
                val isNew = (p == null || p.fraction < 0.01f) && now - video.dateAddedMs < NEW_FOR_MS
                VideoCard(video, p, info(video), { onPlay(shown, index) }, badge = if (isNew) "NEW" else null) { VideoMenu(video) }
            } else {
                VideoRow(video, p, "${relativeAge(video.dateAddedMs, now)} • ${video.folder}", { onPlay(shown, index) }) { VideoMenu(video) }
            }
        }
    }
}

@Composable
private fun HomeHeader(count: Int, onProfile: () -> Unit) {
    val hour = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
    val greeting = when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Good night"
    }
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(greeting, color = Muted, fontSize = 15.sp)
            Text(if (count == 0) "Your library" else "$count videos ready", color = OnSurface, fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
        }
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Container, ContainerHigh)))
                .border(1.5.dp, Gold.copy(alpha = 0.6f), CircleShape)
                .softClick(scaleTo = 0.9f, onClick = onProfile),
            contentAlignment = Alignment.Center,
        ) { LumoMark(Modifier.size(30.dp)) }
    }
}

@Composable
private fun SearchPill(query: String, onQuery: (String) -> Unit) {
    TextField(
        value = query,
        onValueChange = onQuery,
        placeholder = { Text("Search your videos", color = Muted) },
        leadingIcon = { Icon(Icons.Filled.Search, null, tint = Muted) },
        trailingIcon = { if (query.isNotEmpty()) Icon(Icons.Filled.Close, "Clear search", tint = Muted, modifier = Modifier.softClick { onQuery("") }) },
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Container, unfocusedContainerColor = Container,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, cursorColor = Gold,
        ),
        modifier = Modifier.fillMaxWidth().border(1.dp, BorderSubtle, CircleShape),
    )
}

@Composable
private fun SectionHeader(title: String, count: String?, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = OnSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        if (count != null) {
            Spacer(Modifier.width(8.dp))
            Text(count, color = Muted, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Big featured card: the video in progress, or the newest one when nothing is. */
@Composable
private fun Hero(video: Video, progress: Progress?, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .shadow(18.dp, RoundedCornerShape(28.dp), ambientColor = Gold.copy(alpha = 0.25f), spotColor = Gold.copy(alpha = 0.25f))
            .clip(RoundedCornerShape(28.dp))
            .border(1.dp, Border, RoundedCornerShape(28.dp))
            .softClick(scaleTo = 0.98f, onClick = onClick),
    ) {
        AsyncImage(VideoThumb(video.uri), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Canvas.copy(alpha = 0.95f))))
        Column(Modifier.align(Alignment.BottomStart).padding(start = 18.dp, end = 96.dp, bottom = 18.dp)) {
            Text(
                if (progress != null) "CONTINUE WATCHING" else "NEWEST",
                color = Gold,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(video.title, color = OnSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 26.sp)
            Text(
                if (progress != null) "${formatTime(progress.durationMs - progress.positionMs)} left · ${video.folder}" else "${formatTime(video.durationMs)} · ${video.folder}",
                color = OnSurface.copy(alpha = 0.75f),
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 2.dp),
            )
            if (progress != null) {
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f))) {
                    Box(Modifier.fillMaxWidth(progress.fraction).height(4.dp).clip(CircleShape).background(Gold))
                }
            }
        }
        Box(Modifier.align(Alignment.BottomEnd).padding(18.dp)) { GoldPlayButton(playing = false, size = 58.dp, onClick = onClick) }
    }
}

@Composable
private fun SortButton(sort: SortBy, onSort: (SortBy) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.AutoMirrored.Filled.Sort, "Sort: ${sort.label}", tint = OnSurface) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = Container) {
            SortBy.entries.forEach { s ->
                DropdownMenuItem(
                    text = { Text(s.label, color = if (s == sort) Gold else OnSurface, fontWeight = if (s == sort) FontWeight.Bold else FontWeight.Normal) },
                    onClick = { onSort(s); open = false },
                )
            }
        }
    }
}

@Composable
private fun EmptyLibrary(noVideos: Boolean) {
    Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Outlined.VideoLibrary, null, tint = Muted, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(12.dp))
        Text(
            if (noVideos) "No videos on this phone yet" else "Nothing matches",
            color = Muted,
            textAlign = TextAlign.Center,
        )
    }
}
