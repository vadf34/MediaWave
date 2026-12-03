package com.mediawave.downloader.ui.screens.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn as AndroidxOptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.mediawave.downloader.R
import com.mediawave.downloader.data.model.DownloadRecord
import com.mediawave.downloader.data.model.DownloadStatus
import com.mediawave.downloader.data.repository.DownloadRepository
import com.mediawave.downloader.ui.theme.Accent
import com.mediawave.downloader.ui.theme.AccentCyan
import com.mediawave.downloader.ui.theme.ErrorColor
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

private val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "aac", "ogg", "opus", "wav", "flac", "wma")

fun DownloadRecord.isAudioFile(): Boolean {
    val extension = filePath.substringAfterLast('.', "").lowercase()
    return extension in AUDIO_EXTENSIONS || quality.contains("audio", ignoreCase = true)
}

@AndroidxOptIn(UnstableApi::class)
@HiltViewModel
class PlayerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    repository: DownloadRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val initialRecordId: Int = savedStateHandle.get<Int>("recordId") ?: -1

    private val _queue = MutableStateFlow<List<DownloadRecord>>(emptyList())
    val queue: StateFlow<List<DownloadRecord>> = _queue.asStateFlow()

    private val _currentId = MutableStateFlow(initialRecordId)
    val currentRecord: StateFlow<DownloadRecord?> = combine(_queue, _currentId) { records, id ->
        records.firstOrNull { it.id == id } ?: records.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _position = MutableStateFlow(0L)
    val position: StateFlow<Long> = _position.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    val player: ExoPlayer = ExoPlayer.Builder(context).build().apply {
        setAudioAttributes(AudioAttributes.DEFAULT, true)
        setHandleAudioBecomingNoisy(true)
        repeatMode = Player.REPEAT_MODE_OFF
    }

    private var loadedId: Int? = null

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                _isPlaying.value = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                _isBuffering.value = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    _duration.value = player.duration.coerceAtLeast(0L)
                }
                if (playbackState == Player.STATE_ENDED && hasNext()) {
                    playNext()
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                _error.value = error.message ?: context.getString(R.string.playback_error)
            }
        })

        viewModelScope.launch {
            while (true) {
                if (player.isPlaying) {
                    _position.value = player.currentPosition.coerceAtLeast(0L)
                    _duration.value = player.duration.coerceAtLeast(0L)
                }
                delay(500L)
            }
        }

        viewModelScope.launch {
            repository.allDownloads.collect { records ->
                val playable = records.filter { record ->
                    record.status == DownloadStatus.COMPLETED &&
                        record.filePath.isNotBlank() &&
                        File(record.filePath).isFile
                }
                _queue.value = playable

                val ids = playable.map { it.id }
                if (_currentId.value !in ids) {
                    _currentId.value = initialRecordId.takeIf { it in ids }
                        ?: playable.firstOrNull()?.id
                        ?: -1
                }
                loadCurrentIfNeeded()
            }
        }
    }

    private fun loadCurrentIfNeeded() {
        val record = _queue.value.firstOrNull { it.id == _currentId.value } ?: return
        if (loadedId == record.id && player.mediaItemCount > 0) return

        val file = File(record.filePath)
        if (!file.isFile) {
            _error.value = context.getString(R.string.file_not_found)
            return
        }

        loadedId = record.id
        _error.value = null
        _position.value = 0L
        _duration.value = 0L

        val metadata = MediaMetadata.Builder()
            .setTitle(record.title.ifBlank { file.nameWithoutExtension })
            .setArtist(record.author.ifBlank { "MediaWave" })
            .build()

        player.setMediaItem(
            MediaItem.Builder()
                .setUri(Uri.fromFile(file))
                .setMediaMetadata(metadata)
                .build()
        )
        player.prepare()
        player.playWhenReady = true
    }

    fun playRecord(recordId: Int) {
        _currentId.value = recordId
        loadCurrentIfNeeded()
        player.play()
    }

    fun togglePlayPause() {
        if (player.playbackState == Player.STATE_ENDED) {
            player.seekTo(0L)
            player.play()
        } else if (player.isPlaying) {
            player.pause()
        } else {
            player.play()
        }
    }

    fun seekTo(positionMs: Long) {
        player.seekTo(positionMs.coerceAtLeast(0L))
        _position.value = positionMs.coerceAtLeast(0L)
    }

    fun seekBy(offsetMs: Long) {
        val target = (player.currentPosition + offsetMs).coerceAtLeast(0L)
        seekTo(target)
    }

    fun hasPrevious(): Boolean {
        val index = _queue.value.indexOfFirst { it.id == _currentId.value }
        return index > 0
    }

    fun hasNext(): Boolean {
        val index = _queue.value.indexOfFirst { it.id == _currentId.value }
        return index >= 0 && index < _queue.value.lastIndex
    }

    fun playPrevious() {
        val index = _queue.value.indexOfFirst { it.id == _currentId.value }
        if (index > 0) playRecord(_queue.value[index - 1].id)
    }

    fun playNext() {
        val index = _queue.value.indexOfFirst { it.id == _currentId.value }
        if (index >= 0 && index < _queue.value.lastIndex) playRecord(_queue.value[index + 1].id)
    }

    fun setPlaybackSpeed(speed: Float) {
        player.setPlaybackSpeed(speed)
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@AndroidxOptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    onNavigateBack: () -> Unit,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val queue by viewModel.queue.collectAsState()
    val record by viewModel.currentRecord.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val isBuffering by viewModel.isBuffering.collectAsState()
    val position by viewModel.position.collectAsState()
    val duration by viewModel.duration.collectAsState()
    val error by viewModel.error.collectAsState()

    var showQueue by remember { mutableStateOf(false) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var speed by remember { mutableStateOf(1f) }
    var dragPosition by remember(record?.id) { mutableStateOf<Float?>(null) }

    val isAudio = record?.isAudioFile() == true
    val maxDuration = duration.coerceAtLeast(1L)

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.now_playing),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = { showQueue = true }) {
                        Icon(Icons.Filled.PlaylistPlay, contentDescription = stringResource(R.string.playlist))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.background,
                        )
                    )
                )
                .padding(padding),
        ) {
            if (record == null) {
                EmptyPlayer(queueSize = queue.size)
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    PlayerArtwork(
                        record = record!!,
                        isAudio = isAudio,
                        player = viewModel.player,
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = record!!.title.ifBlank { stringResource(R.string.no_title) },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = record!!.author.ifBlank { stringResource(R.string.unknown_artist) },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (error != null) {
                        Surface(
                            color = ErrorColor.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.ErrorOutline, null, tint = ErrorColor, modifier = Modifier.size(18.dp))
                                Text(
                                    text = error!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ErrorColor,
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Slider(
                            value = (dragPosition ?: position.toFloat()).coerceIn(0f, maxDuration.toFloat()),
                            onValueChange = { dragPosition = it },
                            onValueChangeFinished = {
                                dragPosition?.let { viewModel.seekTo(it.toLong()) }
                                dragPosition = null
                            },
                            valueRange = 0f..maxDuration.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = Accent,
                                activeTrackColor = Accent,
                                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = formatTime((dragPosition ?: position.toFloat()).toLong()),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = formatTime(duration),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = viewModel::playPrevious, enabled = viewModel.hasPrevious()) {
                            Icon(Icons.Filled.SkipPrevious, contentDescription = stringResource(R.string.previous), modifier = Modifier.size(32.dp))
                        }
                        IconButton(onClick = { viewModel.seekBy(-10_000L) }) {
                            Icon(Icons.Filled.Replay10, contentDescription = stringResource(R.string.rewind_10), modifier = Modifier.size(30.dp))
                        }
                        FilledIconButton(
                            onClick = viewModel::togglePlayPause,
                            modifier = Modifier.size(72.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = Accent,
                                contentColor = Color.White,
                            ),
                        ) {
                            if (isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    color = Color.White,
                                    strokeWidth = 3.dp,
                                )
                            } else {
                                Icon(
                                    if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) stringResource(R.string.pause) else stringResource(R.string.play),
                                    modifier = Modifier.size(38.dp),
                                )
                            }
                        }
                        IconButton(onClick = { viewModel.seekBy(10_000L) }) {
                            Icon(Icons.Filled.Forward10, contentDescription = stringResource(R.string.forward_10), modifier = Modifier.size(30.dp))
                        }
                        IconButton(onClick = viewModel::playNext, enabled = viewModel.hasNext()) {
                            Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.next), modifier = Modifier.size(32.dp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box {
                            AssistChip(
                                onClick = { showSpeedMenu = true },
                                label = { Text(if (speed == 1f) "1×" else "${speed}×") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Speed, null, modifier = Modifier.size(16.dp))
                                },
                            )
                            DropdownMenu(
                                expanded = showSpeedMenu,
                                onDismissRequest = { showSpeedMenu = false },
                            ) {
                                listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { value ->
                                    DropdownMenuItem(
                                        text = { Text(if (value == 1f) "1×" else "$value×") },
                                        onClick = {
                                            speed = value
                                            viewModel.setPlaybackSpeed(value)
                                            showSpeedMenu = false
                                        },
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        AssistChip(
                            onClick = { showQueue = true },
                            label = { Text(stringResource(R.string.queue_count, queue.size)) },
                            leadingIcon = {
                                Icon(Icons.Filled.QueueMusic, null, modifier = Modifier.size(16.dp))
                            },
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (showQueue) {
        ModalBottomSheet(
            onDismissRequest = { showQueue = false },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Text(
                text = stringResource(R.string.playlist),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            LazyColumn(
                contentPadding = PaddingValues(bottom = 32.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(queue, key = { it.id }) { item ->
                    val selected = item.id == record?.id
                    Surface(
                        onClick = {
                            viewModel.playRecord(item.id)
                            showQueue = false
                        },
                        color = if (selected) Accent.copy(alpha = 0.12f) else Color.Transparent,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (item.thumbnailUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = item.thumbnailUrl,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Icon(
                                        if (item.isAudioFile()) Icons.Filled.MusicNote else Icons.Filled.PlayArrow,
                                        null,
                                        tint = if (selected) Accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title.ifBlank { stringResource(R.string.no_title) },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) Accent else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.author.ifBlank { formatFileSize(item.fileSize) },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (selected) {
                                Icon(Icons.Filled.GraphicEq, null, tint = Accent, modifier = Modifier.size(20.dp))
                            } else {
                                Text(
                                    text = item.duration,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@AndroidxOptIn(UnstableApi::class)
@Composable
private fun PlayerArtwork(
    record: DownloadRecord,
    isAudio: Boolean,
    player: ExoPlayer,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(if (isAudio) 1f else 16f / 9f)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.surface,
                    )
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isAudio) {
            if (record.thumbnailUrl.isNotBlank()) {
                AsyncImage(
                    model = record.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                            )
                        ),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Accent.copy(alpha = 0.85f),
                                    AccentCyan.copy(alpha = 0.55f),
                                )
                            )
                        ),
                )
            }
            Surface(
                modifier = Modifier.size(84.dp),
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.35f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(42.dp),
                    )
                }
            }
        } else {
            AndroidView(
                factory = { context ->
                    PlayerView(context).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                        setBackgroundColor(android.graphics.Color.BLACK)
                        this.player = player
                    }
                },
                update = { view -> view.player = player },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun EmptyPlayer(queueSize: Int) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(96.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Outlined.MusicOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(42.dp),
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.no_playable_files),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (queueSize == 0) stringResource(R.string.no_playable_files_desc) else stringResource(R.string.queue_count, queueSize),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun formatTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val units = listOf("B", "KB", "MB", "GB")
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1024 && unit < units.lastIndex) {
        value /= 1024
        unit++
    }
    return "%.1f %s".format(value, units[unit])
}
