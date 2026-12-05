package com.lumo.video.ui

import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.lumo.video.VideoThumb
import com.lumo.video.data.DownloadJob
import com.lumo.video.data.Downloader
import com.lumo.video.data.Source
import com.lumo.video.data.extractUrl

private val InstagramPink = Color(0xFFE1306C)
private val TikTokCyan = Color(0xFF25F4EE)
private val YouTubeRed = Color(0xFFFF3B30)

@Composable
fun DownloadScreen(onPlay: (Uri, String) -> Unit, onInstagramLogin: () -> Unit) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val jobs by Downloader.jobs.collectAsState()
    val igLoggedIn by Downloader.instagramLoggedIn.collectAsState()
    var link by remember { mutableStateOf("") }

    fun submit(text: String) {
        val url = extractUrl(text)
        if (url == null) {
            Toast.makeText(context, "That doesn't look like a link", Toast.LENGTH_SHORT).show()
            return
        }
        Downloader.start(url)
        link = ""
        focus.clearFocus()
    }

    LazyColumn(
        Modifier.fillMaxSize().background(Surface),
        contentPadding = PaddingValues(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenHeader("Downloader", "Save reels, TikToks and YouTube videos") }
        item {
            Column(
                Modifier
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(Container, ContainerHigh)))
                    .border(1.dp, Border, RoundedCornerShape(28.dp))
                    .padding(18.dp),
            ) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SourcePill(Icons.Filled.PhotoCamera, "Instagram", InstagramPink)
                    SourcePill(Icons.Filled.MusicNote, "TikTok", TikTokCyan)
                    SourcePill(Icons.Filled.SmartDisplay, "YouTube", YouTubeRed)
                }
                Spacer(Modifier.height(14.dp))
                TextField(
                    value = link,
                    onValueChange = { link = it },
                    placeholder = { Text("Paste a link here", color = Muted) },
                    leadingIcon = { Icon(Icons.Filled.Link, null, tint = Muted) },
                    trailingIcon = {
                        if (link.isNotEmpty()) {
                            Icon(Icons.Filled.Close, "Clear", tint = Muted, modifier = Modifier.softClick { link = "" })
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { submit(link) }),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Surface, unfocusedContainerColor = Surface,
                        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, cursorColor = Gold,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton(Icons.Filled.ContentPaste, "Paste", filled = false, modifier = Modifier.weight(1f)) {
                        val clip = context.getSystemService(ClipboardManager::class.java)?.primaryClip
                        val text = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                        if (extractUrl(text) != null) submit(text) else Toast.makeText(context, "No link copied yet", Toast.LENGTH_SHORT).show()
                    }
                    PillButton(Icons.Filled.Download, "Download", filled = true, modifier = Modifier.weight(1f)) { submit(link) }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Tip: in Instagram, TikTok or YouTube tap Share → Lumo, or copy the link and tap Paste.",
                    color = Muted,
                    fontSize = 12.sp,
                )
            }
        }
        if (!igLoggedIn) {
            item {
                Row(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(InstagramPink.copy(alpha = 0.1f))
                        .border(1.dp, InstagramPink.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                        .softClick(scaleTo = 0.98f, onClick = onInstagramLogin)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.PhotoCamera, null, tint = InstagramPink)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text("Sign in to Instagram", color = OnSurface, fontWeight = FontWeight.SemiBold)
                        Text("Instagram only lets signed-in people download most posts", color = Muted, fontSize = 12.sp)
                    }
                }
            }
        }
        if (jobs.isNotEmpty()) {
            item {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Recent", color = OnSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (jobs.any { it.status == DownloadJob.Status.Done || it.status == DownloadJob.Status.Failed }) {
                        Text("Clear", color = Gold, fontWeight = FontWeight.SemiBold, modifier = Modifier.softClick { Downloader.clearFinished() }.padding(6.dp))
                    }
                }
            }
        } else {
            item { EmptyDownloads() }
        }
        items(jobs, key = { it.id }) { job ->
            AnimatedVisibility(true, enter = fadeIn() + slideInVertically { it / 3 }) {
                JobCard(job, onPlay = { uri -> onPlay(uri, job.title) }, onInstagramLogin = onInstagramLogin)
            }
        }
    }
}

@Composable
private fun SourcePill(icon: ImageVector, label: String, color: Color) {
    Row(
        Modifier.clip(CircleShape).background(color.copy(alpha = 0.14f)).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = OnSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun PillButton(icon: ImageVector, label: String, filled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .height(52.dp)
            .clip(CircleShape)
            .background(if (filled) GoldGradient else Brush.linearGradient(listOf(Surface, Surface)))
            .border(1.dp, if (filled) Color.Transparent else Border, CircleShape)
            .softClick(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (filled) OnGold else OnSurface, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, color = if (filled) OnGold else OnSurface, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun JobCard(job: DownloadJob, onPlay: (Uri) -> Unit, onInstagramLogin: () -> Unit) {
    val progress by animateFloatAsState(job.progress, label = "progress")
    val accent = when (job.source) {
        Source.Instagram -> InstagramPink
        Source.TikTok -> TikTokCyan
        Source.YouTube -> YouTubeRed
        Source.Other -> Gold
    }
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Container)
            .border(1.dp, BorderSubtle, RoundedCornerShape(22.dp))
            .then(if (job.status == DownloadJob.Status.Done && job.savedUris.isNotEmpty()) Modifier.softClick(scaleTo = 0.98f) { onPlay(job.savedUris.first()) } else Modifier)
            .animateContentSize()
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(accent.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            val uri = job.savedUris.firstOrNull()
            if (uri != null) {
                AsyncImage(VideoThumb(uri), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(Modifier.size(28.dp).clip(CircleShape).background(Canvas.copy(alpha = 0.6f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.PlayArrow, null, tint = OnSurface, modifier = Modifier.size(18.dp))
                }
            } else {
                Icon(when (job.source) { Source.TikTok -> Icons.Filled.MusicNote; Source.YouTube -> Icons.Filled.SmartDisplay; else -> Icons.Filled.PhotoCamera }, null, tint = accent)
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(job.title.ifBlank { job.source.label + " video" }, color = OnSurface, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            when (job.status) {
                DownloadJob.Status.Queued -> Text("Waiting…", color = Muted, fontSize = 12.sp)
                DownloadJob.Status.Preparing -> Text("Getting ready…", color = Muted, fontSize = 12.sp)
                DownloadJob.Status.Downloading -> {
                    Text("${(progress * 100).toInt()}%", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(progress = { progress }, color = Gold, trackColor = ContainerHigh, modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape))
                }
                DownloadJob.Status.Saving -> Text("Saving to your library…", color = Muted, fontSize = 12.sp)
                DownloadJob.Status.Done -> Text(
                    if (job.savedUris.size > 1) "${job.savedUris.size} files saved · tap to play" else "Saved to Movies/Lumo · tap to play",
                    color = Muted, fontSize = 12.sp,
                )
                DownloadJob.Status.Failed -> Text(job.error ?: "Download failed", color = Color(0xFFFFB4AB), fontSize = 12.sp, maxLines = 3)
            }
        }
        when (job.status) {
            DownloadJob.Status.Done -> Icon(Icons.Filled.CheckCircle, "Done", tint = Gold)
            DownloadJob.Status.Failed -> Row {
                if (job.source == Source.Instagram && job.error?.contains("sign in") == true) {
                    SoftIconButton(Icons.Filled.PhotoCamera, "Sign in to Instagram", tint = InstagramPink, onClick = onInstagramLogin)
                    Spacer(Modifier.width(6.dp))
                }
                SoftIconButton(Icons.Filled.Refresh, "Try again", onClick = { Downloader.retry(job.id) })
            }
            DownloadJob.Status.Downloading, DownloadJob.Status.Saving -> Unit
            else -> CircularProgressIndicator(color = Gold, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun EmptyDownloads() {
    Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(84.dp).clip(CircleShape).background(Gold.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Download, null, tint = Gold, modifier = Modifier.size(38.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text("Nothing downloaded yet", color = OnSurface, fontWeight = FontWeight.SemiBold)
        Text("Your saved reels and videos will appear here", color = Muted, fontSize = 13.sp)
    }
}

/** Instagram's own sign-in page; once a session exists its cookies are handed to the downloader. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InstagramLoginScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    val loggedIn by Downloader.instagramLoggedIn.collectAsState()
    Column(Modifier.fillMaxSize().background(Surface)) {
        SubPageHeader("Instagram", onDone)
        if (loggedIn) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.CheckCircle, null, tint = Gold, modifier = Modifier.size(56.dp))
                Spacer(Modifier.height(12.dp))
                Text("You're signed in", color = OnSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("Lumo uses this only to download posts you paste. It stays on this phone.", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(20.dp))
                PillButton(Icons.Filled.ErrorOutline, "Sign out", filled = false, modifier = Modifier.fillMaxWidth()) { Downloader.signOutInstagram() }
            }
        } else {
            Text(
                "Sign in with your Instagram account. Lumo keeps the login on this phone and uses it only for downloads.",
                color = Muted, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            AndroidView(
                factory = { ctx: Context ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView, url: String) {
                                CookieManager.getInstance().flush()
                                if (Downloader.saveInstagramLogin()) {
                                    Toast.makeText(context, "Signed in to Instagram", Toast.LENGTH_SHORT).show()
                                    onDone()
                                }
                            }
                        }
                        loadUrl("https://www.instagram.com/accounts/login/")
                    }
                },
                modifier = Modifier.fillMaxSize().padding(top = 8.dp),
            )
        }
    }
}
