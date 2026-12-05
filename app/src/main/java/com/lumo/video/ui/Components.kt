package com.lumo.video.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import android.app.Activity
import android.content.IntentSender
import com.lumo.video.data.MediaActions
import com.lumo.video.data.AudioExport
import com.lumo.video.data.VaultStore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.lumo.video.VideoThumb
import com.lumo.video.data.PlaylistStore
import com.lumo.video.data.Progress
import com.lumo.video.data.Video
import com.lumo.video.data.formatTime

val TimecodeStyle = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum", letterSpacing = 0.5.sp)
val GoldGradient = Brush.linearGradient(listOf(Gold, GoldLight))

// Same paths as res/drawable/ic_launcher_foreground.xml.
private val logoRing = PathParser().parsePathString("M77.18,47.79 A24,24 0 1 1 60.21,30.82").toPath()
private val logoPlay = PathParser().parsePathString("M49,42.3 L65,52.3 Q67.5,54 65,55.7 L49,65.7 Q46,67.5 46,64 L46,44 Q46,40.5 49,42.3 Z").toPath()
private val logoSpark = PathParser().parsePathString("M71,29 Q72,36 79,37 Q72,38 71,45 Q70,38 63,37 Q70,36 71,29 Z").toPath()

/** The Lumo mark: a ring of light opening at the top-right, a spark in the gap, a play button inside. */
@Composable
fun LumoMark(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = size.minDimension / 56f
        val brush = Brush.linearGradient(listOf(Color(0xFFFFE08A), Ochre), Offset(30f, 30f), Offset(78f, 78f))
        scale(s, pivot = Offset.Zero) {
            translate(-26f, -26f) {
                drawPath(logoRing, brush, style = Stroke(width = 7f, cap = StrokeCap.Round))
                drawPath(logoPlay, brush)
                drawPath(logoSpark, Color(0xFFFFF1C4))
            }
        }
    }
}

/** Pill chip. [filled] is the library style (solid gold); otherwise the outlined-with-dot style. */
@Composable
fun LumoChip(label: String, selected: Boolean, onClick: () -> Unit, filled: Boolean = true, icon: ImageVector? = null) {
    val bg = when {
        selected && filled -> Gold
        selected -> Container
        else -> ContainerHigh.copy(alpha = 0.6f)
    }
    val fg = when {
        selected && filled -> OnGold
        selected -> Gold
        else -> OnSurface
    }
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bg,
        border = if (selected && !filled) BorderStroke(1.dp, Gold) else null,
        modifier = if (selected) Modifier.shadow(8.dp, CircleShape, ambientColor = Gold, spotColor = Gold) else Modifier,
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            if (selected && !filled) {
                Box(Modifier.size(5.dp).clip(CircleShape).background(Gold))
                Spacer(Modifier.width(7.dp))
            }
            if (icon != null) {
                Icon(icon, null, tint = fg, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(label, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun TechBadge(text: String, gold: Boolean = false) {
    Text(
        text.uppercase(),
        color = if (gold) Gold else OnSurface,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.4.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (gold) Gold.copy(alpha = 0.15f) else Canvas.copy(alpha = 0.7f))
            .border(1.dp, if (gold) Gold.copy(alpha = 0.6f) else Border, RoundedCornerShape(4.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
    )
}

@Composable
fun VideoThumbnail(video: Video, progress: Progress?, modifier: Modifier = Modifier, corner: Dp = 8.dp) {
    Box(modifier.aspectRatio(16f / 9f).clip(RoundedCornerShape(corner)).background(Canvas)) {
        AsyncImage(
            model = VideoThumb(video.uri),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Text(
            formatTime(video.durationMs),
            style = TimecodeStyle,
            color = OnSurface,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Canvas.copy(alpha = 0.85f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
        if (progress != null && progress.fraction > 0.01f) {
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(BorderSubtle)) {
                Box(Modifier.fillMaxWidth(progress.fraction).height(3.dp).background(Gold))
            }
        }
    }
}

fun watchLabel(progress: Progress?): Pair<String, Boolean> = when {
    progress == null || progress.fraction < 0.01f -> "Not watched" to false
    progress.finished -> "Watched" to false
    else -> "${(progress.fraction * 100).toInt()}% watched" to true
}

/** Grid card: thumbnail first, title and one info line under it, no box around. */
@Composable
fun VideoCard(video: Video, progress: Progress?, subtitle: String, onClick: () -> Unit, badge: String? = null, menu: @Composable () -> Unit) {
    Column(Modifier.clip(RoundedCornerShape(18.dp)).softClick(scaleTo = 0.97f, onClick = onClick)) {
        Box {
            VideoThumbnail(video, progress, Modifier.border(1.dp, Border, RoundedCornerShape(16.dp)), corner = 16.dp)
            if (badge != null) {
                Text(
                    badge,
                    color = OnGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp).clip(RoundedCornerShape(4.dp)).background(Gold).padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        Row(Modifier.padding(top = 8.dp, start = 2.dp)) {
            Column(Modifier.weight(1f)) {
                Text(video.title, color = OnSurface, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = if (progress != null && !progress.finished && progress.fraction > 0.01f) Gold else Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            menu()
        }
    }
}

@Composable
fun VideoRow(video: Video, progress: Progress?, subtitle: String, onClick: () -> Unit, menu: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Container)
            .border(1.dp, Border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VideoThumbnail(video, progress, Modifier.width(140.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(video.title, color = OnSurface, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            val (label, gold) = watchLabel(progress)
            Text(label, color = if (gold) Gold else OnSurface.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        menu()
    }
}

/** ⋮ menu for a video: playlists, share, rename, delete. */
@Composable
fun VideoMenu(video: Video, playlist: String? = null) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<String?>(null) }
    var pendingRename by remember { mutableStateOf<String?>(null) }
    // Android's own "allow Lumo to change / delete this video?" sheet.
    val confirm = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        pendingRename?.let { MediaActions.rename(context, video.uri, it) }
        pendingRename = null
        MediaActions.changes.value++
    }
    fun launch(sender: IntentSender?) {
        if (sender != null) confirm.launch(IntentSenderRequest.Builder(sender).build())
    }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(32.dp)) { Icon(Icons.Filled.MoreVert, "More", tint = Muted, modifier = Modifier.size(20.dp)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = Container, shape = RoundedCornerShape(18.dp)) {
            DropdownMenuItem(text = { Text("Add to playlist") }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, null) }, onClick = { open = false; dialog = "playlist" })
            if (playlist != null) {
                DropdownMenuItem(
                    text = { Text("Remove from playlist") },
                    leadingIcon = { Icon(Icons.Filled.RemoveCircleOutline, null) },
                    onClick = { open = false; PlaylistStore.remove(playlist, video.id) },
                )
            }
            DropdownMenuItem(text = { Text("Share") }, leadingIcon = { Icon(Icons.Filled.Share, null) }, onClick = { open = false; MediaActions.share(context, video.uri, video.title) })
            DropdownMenuItem(text = { Text("Save as audio") }, leadingIcon = { Icon(Icons.Filled.MusicNote, null) }, onClick = { open = false; AudioExport.start(context, video.uri, video.title) })
            DropdownMenuItem(text = { Text("Move to vault") }, leadingIcon = { Icon(Icons.Filled.Lock, null) }, onClick = { open = false; VaultStore.hide(video.id) })
            DropdownMenuItem(text = { Text("Rename") }, leadingIcon = { Icon(Icons.Filled.Edit, null) }, onClick = { open = false; dialog = "rename" })
            DropdownMenuItem(
                text = { Text("Delete", color = DangerColor) },
                leadingIcon = { Icon(Icons.Filled.Delete, null, tint = DangerColor) },
                onClick = { open = false; launch(MediaActions.delete(context, video.uri)) },
            )
        }
    }
    when (dialog) {
        "playlist" -> AddToPlaylistDialog(video) { dialog = null }
        "rename" -> RenameDialog(remember { MediaActions.displayName(context, video.uri).substringBeforeLast('.') }, onDismiss = { dialog = null }) { newTitle ->
            dialog = null
            // Android 11+: ask for write access first; the rename then happens in the result callback.
            val ask = MediaActions.writeRequest(context, video.uri) ?: MediaActions.rename(context, video.uri, newTitle)
            if (ask != null) {
                pendingRename = newTitle
                launch(ask)
            }
        }
    }
}

val DangerColor = Color(0xFFFFB4AB)

@Composable
private fun RenameDialog(current: String, onDismiss: () -> Unit, onRename: (String) -> Unit) {
    var name by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Container,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Rename") },
        text = {
            OutlinedTextField(
                value = name, onValueChange = { name = it }, singleLine = true, shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, cursorColor = Gold),
            )
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && name != current, onClick = { onRename(name) }) { Text("Rename", color = Gold, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Muted) } },
    )
}

@Composable
private fun AddToPlaylistDialog(video: Video, onDismiss: () -> Unit) {
    val playlists by PlaylistStore.playlists.collectAsState()
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Container,
        title = { Text("Add to playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                playlists.keys.forEach { existing ->
                    Text(
                        existing,
                        color = OnSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { PlaylistStore.add(existing, video.id); onDismiss() }
                            .padding(12.dp),
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("New playlist") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions.Default,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, focusedLabelColor = Gold, cursorColor = Gold),
                )
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { PlaylistStore.add(name.trim(), video.id); onDismiss() }) {
                Text("Create", color = if (name.isNotBlank()) Gold else Muted)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Muted) } },
    )
}

@Composable
fun GoldPlayButton(playing: Boolean, size: Dp, onClick: () -> Unit) {
    Box(
        Modifier
            .size(size)
            .shadow(24.dp, CircleShape, ambientColor = Gold, spotColor = Gold)
            .clip(CircleShape)
            .background(GoldGradient)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            if (playing) "Pause" else "Play",
            tint = OnGold,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

@Composable
fun SectionCard(modifier: Modifier = Modifier, padding: PaddingValues = PaddingValues(16.dp), content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Container)
            .border(1.dp, Border, RoundedCornerShape(16.dp))
            .padding(padding),
        content = content,
    )
}

@Composable
fun LumoSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedTrackColor = Gold,
            checkedThumbColor = Canvas,
            checkedBorderColor = Gold,
            uncheckedTrackColor = Canvas,
            uncheckedThumbColor = Muted,
            uncheckedBorderColor = Border,
        ),
    )
}

/** Icon in a rounded square, used at the start of settings rows and folder rows. */
@Composable
fun IconTile(icon: ImageVector, tint: Color = Gold, size: Dp = 40.dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(10.dp)).background(ContainerHigh), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.55f))
    }
}

@Composable
fun SettingRow(icon: ImageVector, title: String, subtitle: String?, onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title, color = OnSurface, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            if (subtitle != null) Text(subtitle, color = Muted, fontSize = 12.sp, maxLines = 2)
        }
        trailing()
    }
}
