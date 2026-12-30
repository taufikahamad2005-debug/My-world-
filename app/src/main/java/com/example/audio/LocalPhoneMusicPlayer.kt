package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class SavedSongItem(
    val id: String,
    val title: String,
    val sourcePathOrUrl: String,
    val isRemoteUrl: Boolean,
    val addedAtMs: Long = System.currentTimeMillis()
)

data class LocalMusicPlayerState(
    val hasTrack: Boolean = false,
    val activeSongId: String? = null,
    val trackName: String = "",
    val isPlaying: Boolean = false,
    val isLooping: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val volume: Float = 0.8f,
    val errorMessage: String? = null,
    val isImporting: Boolean = false,
    val savedSongs: List<SavedSongItem> = emptyList()
)

private const val MUSIC_PREFS_NAME = "DreamWorldMusicDB"
private const val MUSIC_KEY_PLAYLIST = "saved_songs_json"
private const val MUSIC_DIR_NAME = "dream_world_music"

/**
 * Persistent local & direct-URL audio player backed by Android MediaPlayer,
 * app-private permanent audio storage (`filesDir/dream_world_music/`), and
 * `DreamWorldMusicDB` SharedPreferences playlist metadata.
 *
 * Songs remain permanently saved across room exits and app restarts until the user
 * explicitly deletes them or clears app data. Never requests audio focus or applies
 * auto-ducking, keeping playback volume locked to the user's chosen manual slider.
 */
class LocalPhoneMusicPlayer(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val prefs by lazy {
        appContext.getSharedPreferences(MUSIC_PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val musicDir: File by lazy {
        File(appContext.filesDir, MUSIC_DIR_NAME).apply { mkdirs() }
    }

    private val _state = MutableStateFlow(LocalMusicPlayerState())
    val state: StateFlow<LocalMusicPlayerState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var isPrepared: Boolean = false

    init {
        val loaded = loadSavedSongsFromPrefs()
        _state.update { it.copy(savedSongs = loaded) }
    }

    fun addLocalAudioUris(uris: List<Uri>, onDone: (Int) -> Unit = {}) {
        if (uris.isEmpty()) return
        scope.launch {
            _state.update { it.copy(isImporting = true, errorMessage = null) }
            val addedSongs = withContext(Dispatchers.IO) {
                val created = mutableListOf<SavedSongItem>()
                for (uri in uris) {
                    val displayName = resolveDisplayName(uri)
                    val id = "song_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
                    val ext = resolveExtension(displayName, appContext.contentResolver.getType(uri))
                    val targetFile = File(musicDir, "$id.$ext")
                    val copiedOk = runCatching {
                        appContext.contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(targetFile).use { output ->
                                input.copyTo(output, bufferSize = 32 * 1024)
                            }
                            true
                        } ?: false
                    }.getOrDefault(false)

                    if (copiedOk && targetFile.exists() && targetFile.length() > 0L) {
                        val cleanTitle = displayName.substringBeforeLast('.').ifBlank { displayName }.take(80)
                        created += SavedSongItem(
                            id = id,
                            title = cleanTitle,
                            sourcePathOrUrl = targetFile.absolutePath,
                            isRemoteUrl = false,
                            addedAtMs = System.currentTimeMillis()
                        )
                    } else {
                        runCatching { targetFile.delete() }
                    }
                }
                created
            }

            if (addedSongs.isNotEmpty()) {
                val updated = _state.value.savedSongs + addedSongs
                persistSavedSongs(updated)
                _state.update { it.copy(savedSongs = updated, isImporting = false, errorMessage = null) }
                // Auto-start first newly added song if nothing is currently playing
                if (!_state.value.isPlaying) {
                    playSavedSong(addedSongs.first())
                }
            } else {
                _state.update {
                    it.copy(
                        isImporting = false,
                        errorMessage = "Could not import selected audio file(s)"
                    )
                }
            }
            onDone(addedSongs.size)
        }
    }

    fun loadLocalAudioUri(uri: Uri) {
        addLocalAudioUris(listOf(uri))
    }

    fun addRemoteAudioUrl(rawTitle: String, rawUrl: String): Result<SavedSongItem> {
        val cleanUrl = rawUrl.trim()
        if (!cleanUrl.startsWith("https://", ignoreCase = true) &&
            !cleanUrl.startsWith("http://", ignoreCase = true)
        ) {
            return Result.failure(IllegalArgumentException("Enter a valid http:// or https:// audio URL."))
        }
        val fallbackTitle = cleanUrl.substringAfterLast('/').substringBefore('?').ifBlank { "Stream Track" }
        val cleanTitle = rawTitle.trim().ifBlank { fallbackTitle }.take(80)
        val item = SavedSongItem(
            id = "url_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
            title = cleanTitle,
            sourcePathOrUrl = cleanUrl,
            isRemoteUrl = true,
            addedAtMs = System.currentTimeMillis()
        )
        val updated = _state.value.savedSongs + item
        persistSavedSongs(updated)
        _state.update { it.copy(savedSongs = updated, errorMessage = null) }
        if (!_state.value.isPlaying) {
            playSavedSong(item)
        }
        return Result.success(item)
    }

    fun deleteSavedSong(songId: String) {
        val existing = _state.value.savedSongs.firstOrNull { it.id == songId } ?: return
        val wasActive = _state.value.activeSongId == songId
        val updated = _state.value.savedSongs.filterNot { it.id == songId }
        persistSavedSongs(updated)
        if (!existing.isRemoteUrl) {
            runCatching { File(existing.sourcePathOrUrl).delete() }
        }
        if (wasActive) {
            releasePlayer()
            _state.update {
                it.copy(
                    savedSongs = updated,
                    hasTrack = false,
                    activeSongId = null,
                    trackName = "",
                    isPlaying = false,
                    currentPositionMs = 0L,
                    durationMs = 0L,
                    errorMessage = null
                )
            }
        } else {
            _state.update { it.copy(savedSongs = updated) }
        }
    }

    fun playSavedSong(song: SavedSongItem) {
        releasePlayer()
        val currentVol = _state.value.volume.coerceIn(0f, 1f)
        val loop = _state.value.isLooping

        _state.update {
            it.copy(
                hasTrack = true,
                activeSongId = song.id,
                trackName = song.title,
                isPlaying = false,
                currentPositionMs = 0L,
                durationMs = 0L,
                errorMessage = null
            )
        }

        try {
            if (!song.isRemoteUrl) {
                val file = File(song.sourcePathOrUrl)
                if (!file.exists() || file.length() <= 0L) {
                    throw IllegalStateException("Saved audio file missing from storage")
                }
            }

            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(song.sourcePathOrUrl)
                isLooping = loop
                setVolume(currentVol, currentVol)

                setOnPreparedListener { mp ->
                    if (mp !== mediaPlayer) return@setOnPreparedListener
                    isPrepared = true
                    val dur = runCatching { mp.duration.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
                    val vol = _state.value.volume.coerceIn(0f, 1f)
                    runCatching { mp.setVolume(vol, vol) }
                    val started = runCatching {
                        mp.start()
                        true
                    }.getOrDefault(false)
                    _state.update {
                        it.copy(
                            durationMs = dur,
                            currentPositionMs = 0L,
                            isPlaying = started,
                            errorMessage = if (started) null else "Could not start playback"
                        )
                    }
                    if (started) {
                        startProgressPolling()
                    }
                }

                setOnCompletionListener { mp ->
                    if (mp !== mediaPlayer) return@setOnCompletionListener
                    if (!_state.value.isLooping) {
                        stopProgressPolling()
                        val list = _state.value.savedSongs
                        val curIdx = list.indexOfFirst { it.id == _state.value.activeSongId }
                        if (curIdx >= 0 && list.size > 1) {
                            val next = list[(curIdx + 1) % list.size]
                            playSavedSong(next)
                        } else {
                            runCatching { mp.seekTo(0) }
                            _state.update { it.copy(isPlaying = false, currentPositionMs = 0L) }
                        }
                    }
                }

                setOnErrorListener { mp, _, _ ->
                    if (mp === mediaPlayer) {
                        releasePlayer()
                        _state.update {
                            it.copy(
                                isPlaying = false,
                                currentPositionMs = 0L,
                                durationMs = 0L,
                                errorMessage = if (song.isRemoteUrl) {
                                    "Could not stream URL (check link/format)"
                                } else {
                                    "Unsupported or unreadable audio file"
                                }
                            )
                        }
                    }
                    true
                }

                prepareAsync()
            }
            mediaPlayer = player
        } catch (t: Throwable) {
            releasePlayer()
            _state.update {
                it.copy(
                    isPlaying = false,
                    currentPositionMs = 0L,
                    durationMs = 0L,
                    errorMessage = "Could not load song: ${t.message ?: "invalid source"}"
                )
            }
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer
        if (mp == null || !isPrepared) {
            val active = _state.value.savedSongs.firstOrNull { it.id == _state.value.activeSongId }
                ?: _state.value.savedSongs.firstOrNull()
            if (active != null) {
                playSavedSong(active)
            }
            return
        }
        if (runCatching { mp.isPlaying }.getOrDefault(false)) {
            runCatching { mp.pause() }
            stopProgressPolling()
            val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(_state.value.currentPositionMs)
            _state.update { it.copy(isPlaying = false, currentPositionMs = pos.coerceAtLeast(0L)) }
        } else {
            val vol = _state.value.volume.coerceIn(0f, 1f)
            val started = runCatching {
                mp.setVolume(vol, vol)
                mp.start()
                true
            }.getOrDefault(false)
            _state.update {
                it.copy(
                    isPlaying = started,
                    errorMessage = if (started) null else "Could not resume playback"
                )
            }
            if (started) {
                startProgressPolling()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val dur = _state.value.durationMs
        val clamped = positionMs.coerceIn(0L, dur.coerceAtLeast(0L))
        val mp = mediaPlayer
        if (mp != null && isPrepared) {
            runCatching { mp.seekTo(clamped.toInt()) }
        }
        _state.update { it.copy(currentPositionMs = clamped) }
    }

    fun toggleLoop() {
        val nextLoop = !_state.value.isLooping
        mediaPlayer?.let { mp ->
            runCatching { mp.isLooping = nextLoop }
        }
        _state.update { it.copy(isLooping = nextLoop) }
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        mediaPlayer?.let { mp ->
            runCatching { mp.setVolume(clamped, clamped) }
        }
        _state.update { it.copy(volume = clamped) }
    }

    /**
     * Stops active playback when leaving the room or losing Host seat, while preserving
     * the user's permanently saved DreamWorldMusicDB playlist intact.
     */
    fun clearAndRelease() {
        releasePlayer()
        _state.update {
            LocalMusicPlayerState(
                volume = it.volume,
                isLooping = it.isLooping,
                savedSongs = it.savedSongs
            )
        }
    }

    fun releaseAll() {
        releasePlayer()
        scope.cancel()
    }

    private fun startProgressPolling() {
        stopProgressPolling()
        progressJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp == null || !isPrepared) break
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
                _state.update { it.copy(currentPositionMs = pos, isPlaying = playing) }
                if (!playing) break
                delay(250L)
            }
        }
    }

    private fun stopProgressPolling() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun releasePlayer() {
        stopProgressPolling()
        isPrepared = false
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
    }

    private fun persistSavedSongs(list: List<SavedSongItem>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("source", item.sourcePathOrUrl)
                    put("isRemoteUrl", item.isRemoteUrl)
                    put("addedAtMs", item.addedAtMs)
                }
            )
        }
        prefs.edit().putString(MUSIC_KEY_PLAYLIST, arr.toString()).apply()
    }

    private fun loadSavedSongsFromPrefs(): List<SavedSongItem> {
        val raw = prefs.getString(MUSIC_KEY_PLAYLIST, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val title = obj.optString("title").takeIf { it.isNotBlank() } ?: "Saved Track"
                    val source = obj.optString("source").takeIf { it.isNotBlank() } ?: continue
                    val isRemote = obj.optBoolean("isRemoteUrl", false)
                    val addedAt = obj.optLong("addedAtMs", 0L)
                    if (isRemote || File(source).exists()) {
                        add(
                            SavedSongItem(
                                id = id,
                                title = title,
                                sourcePathOrUrl = source,
                                isRemoteUrl = isRemote,
                                addedAtMs = addedAt
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun resolveDisplayName(uri: Uri): String {
        val queried = runCatching {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()

        return queried?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "Local Audio Track"
    }

    private fun resolveExtension(displayName: String, mimeType: String?): String {
        val fromName = displayName.substringAfterLast('.', "").lowercase()
        if (fromName in setOf("mp3", "wav", "m4a", "aac", "ogg", "flac", "opus")) return fromName
        return when (mimeType?.lowercase()) {
            "audio/mpeg" -> "mp3"
            "audio/wav", "audio/x-wav" -> "wav"
            "audio/mp4", "audio/m4a" -> "m4a"
            "audio/aac" -> "aac"
            "audio/ogg" -> "ogg"
            "audio/flac" -> "flac"
            else -> "mp3"
        }
    }
}
