package com.example.ui.overlays

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.LocalMusicPlayerState
import com.example.audio.SavedSongItem
import com.example.ui.theme.OutfitFontFamily
import java.util.Locale
import kotlin.math.roundToInt

private val SUPPORTED_AUDIO_MIME_TYPES = arrayOf(
    "audio/*",
    "audio/mpeg",
    "audio/wav",
    "audio/x-wav",
    "audio/mp4",
    "audio/m4a",
    "audio/aac",
    "audio/ogg",
    "audio/flac"
)

private val MusicObsidian = Color(0xFF0D0D12)
private val MusicCard = Color(0xFF151520)
private val MusicGold = Color(0xFFF5C451)
private val MusicGoldBright = Color(0xFFFFE58F)

/**
 * Floating dark-obsidian & gold (`#0D0D12` & `#F5C451`) Persistent Music Player drawer.
 * Supports multi-file local audio upload (copied permanently to app-private storage),
 * direct audio URL entries with custom titles, persistent playlist playback, and per-song delete.
 */
@Composable
fun LocalMusicMiniPlayerSheet(
    state: LocalMusicPlayerState,
    onSelectSongUri: (Uri) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleLoop: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onDismiss: () -> Unit,
    onPickerLaunching: () -> Unit = {},
    onAddSongUris: (List<Uri>) -> Unit = { uris -> uris.firstOrNull()?.let(onSelectSongUri) },
    onAddSongUrl: (title: String, url: String) -> Unit = { _, _ -> },
    onPlaySavedSong: (SavedSongItem) -> Unit = {},
    onDeleteSavedSong: (String) -> Unit = {}
) {
    val multiAudioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            onAddSongUris(uris)
        }
    }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubProgressMs by remember { mutableFloatStateOf(0f) }
    var showAddSongPanel by remember { mutableStateOf(false) }
    var urlTitleDraft by remember { mutableStateOf("") }
    var urlInputDraft by remember { mutableStateOf("") }
    var urlError by remember { mutableStateOf<String?>(null) }

    val displayPositionMs = if (isScrubbing) scrubProgressMs.toLong() else state.currentPositionMs
    val maxDurationMs = state.durationMs.coerceAtLeast(1L)
    val sliderPosition = if (state.durationMs > 0L) {
        displayPositionMs.coerceIn(0L, state.durationMs).toFloat()
    } else {
        0f
    }

    val discTransition = rememberInfiniteTransition(label = "miniPlayerDisc")
    val discAngle by discTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "discRotation"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 56.dp, start = 12.dp, end = 12.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
                .shadow(20.dp, RoundedCornerShape(22.dp), ambientColor = MusicGold, spotColor = MusicGold)
                .clip(RoundedCornerShape(22.dp))
                .background(MusicObsidian.copy(alpha = 0.97f))
                .border(1.2.dp, MusicGold.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("local_music_mini_player_sheet")
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // 1. Header row + "Add Song" toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(MusicGoldBright, MusicGold, Color(0xFFB45309)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MusicNote,
                            contentDescription = null,
                            tint = Color(0xFF1A1202),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Music Player",
                                color = Color.White,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MusicGold.copy(alpha = 0.18f))
                                    .border(0.8.dp, MusicGold.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "SAVED",
                                    color = MusicGoldBright,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Smartphone,
                                contentDescription = null,
                                tint = MusicGold,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = "${state.savedSongs.size} song(s) stored permanently",
                                color = Color(0xFF9CA3AF),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("local_music_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close Music Player",
                        tint = Color(0xFFCBD5E1),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Primary "Add Song" Button Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showAddSongPanel = !showAddSongPanel },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MusicGold,
                        contentColor = Color(0xFF1A1202)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("music_add_song_toggle_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showAddSongPanel) "Close Add Song" else "Add Song",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                }
                OutlinedButton(
                    onClick = {
                        onPickerLaunching()
                        multiAudioPickerLauncher.launch(SUPPORTED_AUDIO_MIME_TYPES)
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MusicGold.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MusicCard,
                        contentColor = MusicGoldBright
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("select_song_from_phone_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.LibraryMusic,
                        contentDescription = "Upload Audio File",
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Files",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }
            }

            // Expandable "Add Song" Panel (Local multi-file upload + Direct Audio URL with Title)
            AnimatedVisibility(visible = showAddSongPanel) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MusicCard)
                        .border(1.dp, MusicGold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onPickerLaunching()
                            multiAudioPickerLauncher.launch(SUPPORTED_AUDIO_MIME_TYPES)
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MusicGold),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFF1F1A10),
                            contentColor = MusicGoldBright
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("music_upload_files_btn")
                    ) {
                        if (state.isImporting) {
                            CircularProgressIndicator(
                                color = MusicGold,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Saving to Library...", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        } else {
                            Icon(Icons.Filled.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upload Audio File(s) (Multi-Select)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    Text(
                        text = "OR ADD DIRECT AUDIO URL",
                        color = Color(0xFF9CA3AF),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                    OutlinedTextField(
                        value = urlTitleDraft,
                        onValueChange = { if (it.length <= 60) urlTitleDraft = it },
                        placeholder = { Text("Song Title (e.g. Late Night Vibe)", color = Color(0xFF6B7280), fontSize = 11.5.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = MusicGold,
                            unfocusedBorderColor = Color(0xFF313142)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("music_url_title_input")
                    )
                    OutlinedTextField(
                        value = urlInputDraft,
                        onValueChange = {
                            urlInputDraft = it
                            urlError = null
                        },
                        placeholder = { Text("https://example.com/song.mp3", color = Color(0xFF6B7280), fontSize = 11.5.sp) },
                        leadingIcon = {
                            Icon(Icons.Filled.Link, contentDescription = null, tint = MusicGold, modifier = Modifier.size(16.dp))
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = MusicGold,
                            unfocusedBorderColor = Color(0xFF313142)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("music_url_input")
                    )
                    if (urlError != null) {
                        Text(urlError!!, color = Color(0xFFF87171), fontSize = 10.5.sp)
                    }
                    Button(
                        onClick = {
                            val trimmedUrl = urlInputDraft.trim()
                            if (!trimmedUrl.startsWith("http://", true) && !trimmedUrl.startsWith("https://", true)) {
                                urlError = "Enter a valid http:// or https:// audio link"
                                return@Button
                            }
                            onAddSongUrl(urlTitleDraft.trim(), trimmedUrl)
                            urlTitleDraft = ""
                            urlInputDraft = ""
                            urlError = null
                            showAddSongPanel = false
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MusicGold, contentColor = Color(0xFF1A1202)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("music_save_url_btn")
                    ) {
                        Text("Save URL to Playlist", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3. Loaded Song Filename Card
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MusicCard)
                    .border(
                        1.dp,
                        if (state.isPlaying) MusicGold.copy(alpha = 0.7f) else Color(0xFF282838),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Album,
                    contentDescription = null,
                    tint = if (state.isPlaying) MusicGold else Color(0xFF6B7280),
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(if (state.isPlaying) discAngle else 0f)
                )
                Spacer(modifier = Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.hasTrack) state.trackName else "Tap Add Song or pick a saved track below",
                        color = if (state.hasTrack) Color.White else Color(0xFF9CA3AF),
                        fontSize = 12.sp,
                        fontWeight = if (state.hasTrack) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("local_music_filename")
                    )
                    if (state.errorMessage != null) {
                        Text(
                            text = state.errorMessage,
                            color = Color(0xFFF87171),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 4. Seek Progress Bar + Elapsed/Total Time
            Slider(
                value = sliderPosition,
                onValueChange = { newVal ->
                    if (state.durationMs > 0L) {
                        isScrubbing = true
                        scrubProgressMs = newVal
                    }
                },
                onValueChangeFinished = {
                    if (isScrubbing) {
                        onSeekTo(scrubProgressMs.toLong())
                        isScrubbing = false
                    }
                },
                valueRange = 0f..maxDurationMs.toFloat(),
                enabled = state.hasTrack && state.durationMs > 0L,
                colors = SliderDefaults.colors(
                    thumbColor = MusicGoldBright,
                    activeTrackColor = MusicGold,
                    inactiveTrackColor = Color(0xFF2D2D3D),
                    disabledThumbColor = Color(0xFF4B5563),
                    disabledActiveTrackColor = Color(0xFF2D2D3D),
                    disabledInactiveTrackColor = Color(0xFF1F1F2E)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("local_music_seek_slider")
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatTimeMs(displayPositionMs), color = Color(0xFFD1D5DB), fontSize = 10.sp, fontWeight = FontWeight.Medium)
                Text(formatTimeMs(state.durationMs), color = Color(0xFF9CA3AF), fontSize = 10.sp, fontWeight = FontWeight.Medium)
            }

            Spacer(modifier = Modifier.height(4.dp))

            // 5. Playback Controls: Loop toggle & Play/Pause
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleLoop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (state.isLooping) MusicGold.copy(alpha = 0.22f) else MusicCard)
                        .border(1.dp, if (state.isLooping) MusicGold else Color(0xFF2B2B3B), CircleShape)
                        .testTag("local_music_loop_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Repeat,
                        contentDescription = if (state.isLooping) "Disable Loop" else "Enable Loop",
                        tint = if (state.isLooping) MusicGoldBright else Color(0xFFCBD5E1),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(18.dp))

                IconButton(
                    onClick = onTogglePlayPause,
                    enabled = state.hasTrack || state.savedSongs.isNotEmpty(),
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(
                            if (state.hasTrack || state.savedSongs.isNotEmpty()) {
                                Brush.linearGradient(listOf(MusicGoldBright, MusicGold, Color(0xFFB45309)))
                            } else {
                                Brush.linearGradient(listOf(Color(0xFF2E2E3E), Color(0xFF1A1A26)))
                            }
                        )
                        .testTag("local_music_play_pause_btn")
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (state.isPlaying) "Pause Music" else "Play Music",
                        tint = if (state.hasTrack || state.savedSongs.isNotEmpty()) Color(0xFF1A1202) else Color(0xFF9CA3AF),
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(modifier = Modifier.width(18.dp))

                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (state.isLooping) "LOOP" else "AUTO",
                        color = if (state.isLooping) MusicGoldBright else Color(0xFF9CA3AF),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 6. Manual Volume Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (state.volume <= 0.01f) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Music Volume",
                    tint = MusicGold,
                    modifier = Modifier.size(18.dp)
                )
                Slider(
                    value = state.volume,
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = MusicGoldBright,
                        activeTrackColor = MusicGold,
                        inactiveTrackColor = Color(0xFF2D2D3D)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("local_music_volume_slider")
                )
                Text(
                    text = "${(state.volume * 100f).roundToInt()}%",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(36.dp)
                )
            }

            // 7. Permanent Saved Playlist (tap to play, delete icon to remove permanently)
            if (state.savedSongs.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Saved Playlist (${state.savedSongs.size})",
                    color = MusicGoldBright,
                    fontFamily = OutfitFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 176.dp)
                        .testTag("music_saved_playlist"),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    items(state.savedSongs, key = { it.id }) { song ->
                        val isActive = song.id == state.activeSongId
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isActive) Color(0xFF2A210D) else MusicCard)
                                .border(
                                    width = if (isActive) 1.dp else 0.6.dp,
                                    color = if (isActive) MusicGold else Color(0xFF282838),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { onPlaySavedSong(song) }
                                .testTag("music_saved_song_${song.id}")
                                .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
                        ) {
                            Icon(
                                imageVector = if (isActive && state.isPlaying) Icons.Filled.GraphicEq else if (song.isRemoteUrl) Icons.Filled.Link else Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = if (isActive) MusicGoldBright else Color(0xFF9CA3AF),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = song.title,
                                    color = if (isActive) MusicGoldBright else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (song.isRemoteUrl) "Direct URL" else "Saved Audio File",
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 9.5.sp
                                )
                            }
                            IconButton(
                                onClick = { onDeleteSavedSong(song.id) },
                                modifier = Modifier.testTag("music_delete_song_${song.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete ${song.title}",
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatTimeMs(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}
