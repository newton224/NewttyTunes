package com.newtty.tunes.ui.lockscreen

import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil3.compose.AsyncImage
import com.google.common.util.concurrent.ListenableFuture
import com.newtty.tunes.R
import com.newtty.tunes.data.settings.AppSettings
import com.newtty.tunes.data.settings.ThemePacks
import com.newtty.tunes.playback.PlaybackService
import kotlinx.coroutines.delay
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.media3.session.SessionCommand
import coil3.request.ImageRequest
import com.newtty.tunes.playback.ACTION_DOWNLOAD_CURRENT
import com.newtty.tunes.playback.ACTION_TOGGLE_FAVORITE
import kotlin.math.roundToInt

class LockScreenActivity : ComponentActivity() {
    private var future: ListenableFuture<MediaController>? = null
    private var controller by mutableStateOf<MediaController?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
        setContent { Screen() }
    }

    override fun onStart() {
        super.onStart()
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val pending = MediaController.Builder(this, token).buildAsync()
        future = pending
        pending.addListener(
            { if (!pending.isCancelled) controller = runCatching { pending.get() }.getOrNull() },
            ContextCompat.getMainExecutor(this),
        )
    }

    override fun onStop() {
        controller = null
        future?.let { MediaController.releaseFuture(it) }
        future = null
        super.onStop()
    }

    private fun formatTime(ms: Long): String {
        val seconds = (ms / 1000).coerceAtLeast(0)
        return String.format(java.util.Locale.US, "%d:%02d", seconds / 60, seconds % 60)
    }

    @Composable
    private fun Screen() {
        var tick by remember { mutableIntStateOf(0) }
        LaunchedEffect(Unit) { while (true) { delay(500); tick++ } }
        // Reading the tick redraws the clock, the progress and the player state.
        val player = tick.let { controller }
        val track = tick.let { player?.mediaMetadata }
        val playing = tick.let { player?.isPlaying == true }
        val position = tick.let { player?.currentPosition ?: 0L }
        val duration = tick.let { player?.duration?.takeIf { d -> d > 0 } ?: 0L }
        var seeking by remember { mutableStateOf<Float?>(null) }
        val now = tick.let { java.util.Date() }
        val time = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(now)
        val date = java.text.SimpleDateFormat("EEEE, d MMMM", java.util.Locale.getDefault()).format(now)
        val art = track?.artworkUri

        Box(Modifier.fillMaxSize().background(Color(0xFF132A30))) {
            // A tiny decode stretched to the screen reads as a blur on every Android version.
            if (art != null) {
                AsyncImage(
                    ImageRequest.Builder(this@LockScreenActivity).data(art).size(24).build(),
                    null,
                    Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color(0x99132A30), Color(0xCC264653), Color(0xF2132A30))),
                ),
            )
            Column(
                Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 28.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(time, color = CREAM, fontSize = 68.sp, fontWeight = FontWeight.Light)
                Text(date, color = CREAM.copy(alpha = 0.8f), fontSize = 15.sp)

                Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) {
                    val frame = Modifier.aspectRatio(1f).clip(RoundedCornerShape(28.dp)).background(Color(0xFF264653))
                    if (art != null) {
                        AsyncImage(art, null, frame, contentScale = ContentScale.Crop)
                    } else {
                        androidx.compose.foundation.Image(painterResource(R.drawable.newtty_logo), null, frame)
                    }
                }

                Text(
                    track?.title?.toString() ?: "Newtty Tunes",
                    color = CREAM, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    track?.artist?.toString() ?: "Every Music Has A Story",
                    color = CREAM.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )

                Slider(
                    value = seeking ?: if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f,
                    onValueChange = { seeking = it },
                    onValueChangeFinished = {
                        seeking?.let { if (duration > 0) player?.seekTo((it * duration).toLong()) }
                        seeking = null
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = CREAM.copy(alpha = 0.25f),
                    ),
                    modifier = Modifier.padding(top = 8.dp),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatTime(position), color = CREAM.copy(alpha = 0.7f), fontSize = 12.sp)
                    Text(formatTime(duration), color = CREAM.copy(alpha = 0.7f), fontSize = 12.sp)
                }

                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Control(Icons.Rounded.Favorite, "Favorite", 44.dp, Color.Transparent) {
                        player?.sendCustomCommand(SessionCommand(ACTION_TOGGLE_FAVORITE, Bundle.EMPTY), Bundle.EMPTY)
                    }
                    Control(Icons.Rounded.SkipPrevious, "Previous", 56.dp, Color(0x99264653)) { player?.seekToPrevious() }
                    Control(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Play or pause", 76.dp, accentColor) {
                        if (playing) player?.pause() else player?.play()
                    }
                    Control(Icons.Rounded.SkipNext, "Next", 56.dp, Color(0x99264653)) { player?.seekToNextMediaItem() }
                    Control(Icons.Rounded.Download, "Download", 44.dp, Color.Transparent) {
                        player?.sendCustomCommand(SessionCommand(ACTION_DOWNLOAD_CURRENT, Bundle.EMPTY), Bundle.EMPTY)
                    }
                }

                SlideToUnlock(Modifier.padding(top = 22.dp))
            }
        }
    }

    @Composable
    private fun SlideToUnlock(modifier: Modifier = Modifier) {
        BoxWithConstraints(
            modifier.fillMaxWidth().height(56.dp).clip(CircleShape).background(Color(0x66F4EDE4)),
        ) {
            val density = LocalDensity.current
            val travel = with(density) { (maxWidth - 56.dp).toPx() }
            var offset by remember { mutableFloatStateOf(0f) }
            Text("Slide to unlock  \u203a\u203a", color = CREAM, modifier = Modifier.align(Alignment.Center))
            Box(
                Modifier
                    .offset { IntOffset(offset.roundToInt(), 0) }
                    .size(56.dp)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2A9D8F))
                    .pointerInput(travel) {
                        detectHorizontalDragGestures(
                            onDragEnd = { if (offset > travel * 0.7f) finish() else offset = 0f },
                        ) { _, amount -> offset = (offset + amount).coerceIn(0f, travel) }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.LockOpen, "Unlock", tint = Color.White)
            }
        }
    }

    @Composable
    private fun Control(icon: ImageVector, label: String, size: Dp, color: Color, onClick: () -> Unit) {
        Box(Modifier.size(size).clip(CircleShape).background(color).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
            Icon(icon, label, tint = CREAM, modifier = Modifier.size(size / 2))
        }
    }

    private val accentColor: Color
        get() = Color(
            android.graphics.Color.parseColor(
                ThemePacks.resolve(AppSettings.selectedThemePackId.value, AppSettings.customThemePacks.value).primaryHex,
            ),
        )

    private companion object {
        val CREAM = Color(0xFFF4EDE4)
    }
}
