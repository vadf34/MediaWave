package com.mediawave.downloader.ui.screens.home

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mediawave.downloader.R
import com.mediawave.downloader.data.model.ActiveDownload
import com.mediawave.downloader.data.model.CookieProfile
import com.mediawave.downloader.data.model.DownloadQuality
import com.mediawave.downloader.data.model.SubtitleOption
import com.mediawave.downloader.data.model.VideoFormat
import com.mediawave.downloader.data.model.VideoInfo
import com.mediawave.downloader.ui.theme.*
import com.mediawave.downloader.data.repository.DownloadRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onSettingsClick: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    val activeDownloads by viewModel.activeDownloads.collectAsState()
    val cookies by viewModel.cookies.collectAsState(initial = emptyList())
    val keyboardController = LocalSoftwareKeyboardController.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.autoPasteOnLaunch()
    }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
            viewModel.dismissSnackbar()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "glow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow_alpha",
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { scaffoldPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding),
        ) {
            Box(
                modifier = Modifier
                    .size(320.dp)
                    .offset((-70).dp, (-80).dp)
                    .alpha(glowAlpha * 0.18f)
                    .background(
                        brush = Brush.radialGradient(colors = listOf(Accent, Color.Transparent)),
                        shape = CircleShape,
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(260.dp)
                    .offset(80.dp, 80.dp)
                    .alpha(glowAlpha * 0.10f)
                    .background(
                        brush = Brush.radialGradient(colors = listOf(AccentCyan, Color.Transparent)),
                        shape = CircleShape,
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                HomeTopBar(
                    onSettingsClick = onSettingsClick,
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Spacer(Modifier.height(8.dp))

                    YtdlpStatusBadge(version = uiState.ytdlpVersion)

                    UrlInputCard(
                        url = uiState.urlInput,
                        onUrlChange = viewModel::onUrlChange,
                        onPaste = viewModel::pasteFromClipboard,
                        onClear = viewModel::clearUrl,
                        onDone = {
                            keyboardController?.hide()
                            viewModel.quickDownload()
                        },
                    )

                    // Cookie status badge — shows which profile matches the URL
                    CookieStatusBadge(
                        url = uiState.urlInput,
                        cookies = cookies,
                    )

                    DownloadButton(
                        enabled = uiState.urlInput.isNotBlank(),
                        onClick = {
                            keyboardController?.hide()
                            viewModel.quickDownload()
                        },
                    )

                    if (activeDownloads.isNotEmpty()) {
                        activeDownloads.values.forEach { download ->
                            ActiveDownloadCard(
                                download = download,
                                onCancel = { viewModel.cancelDownload(download.id) },
                            )
                        }
                    }

                    InfoRow()
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (uiState.showQualityDialog) {
        QualityPickerDialog(
            uiState = uiState,
            onQualitySelected = { q, f -> viewModel.selectFormat(f); viewModel.startDownload(q, f) },
            onSubtitlesEnabled = viewModel::setSubtitlesEnabled,
            onToggleSubtitleLang = viewModel::toggleSubtitleLang,
            onEmbedSubtitles = viewModel::setEmbedSubtitles,
            onDismiss = viewModel::dismissQualityDialog,
        )
    }
}

@Composable
private fun HomeTopBar(onSettingsClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(AccentGradient),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }
            Column {
                Text(
                    text = "MediaWave",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.home_tagline),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(
            onClick = onSettingsClick,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)),
        ) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.settings),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun YtdlpStatusBadge(version: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(SuccessColor, CircleShape),
            )
            Text(
                text = stringResource(R.string.ytdlp_active),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = version,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Checks whether any saved cookie profile matches the entered URL.
 * Matching logic: the cookie's stored site URL domain must appear in the download URL.
 * Active profiles are preferred over inactive ones.
 * The badge is only shown when the URL field is non-empty.
 */
@Composable
private fun CookieStatusBadge(
    url: String,
    cookies: List<CookieProfile>,
) {
    if (url.isBlank()) return

    val matchedCookie = remember(url, cookies) {
        // Use root domain (last two labels) so subdomains like "vt.tiktok.com"
        // match a profile stored as "www.tiktok.com" or "tiktok.com".
        fun rootDomain(raw: String) = DownloadRepository.rootDomainOf(raw)

        // Only active profiles are actually used for downloads.
        cookies.firstOrNull {
            it.isActive && rootDomain(it.url).let { root ->
                root.isNotEmpty() && url.contains(root, ignoreCase = true)
            }
        }
    }

    AnimatedVisibility(
        visible = true,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        Surface(
            color = if (matchedCookie != null)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            else
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (matchedCookie != null) Icons.Outlined.Cookie else Icons.Outlined.NoEncryption,
                    contentDescription = null,
                    tint = if (matchedCookie != null) Accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                if (matchedCookie != null) {
                    Column {
                        Text(
                            text = stringResource(R.string.cookie_active_for_url, matchedCookie.name),
                            style = MaterialTheme.typography.labelMedium,
                            color = Accent,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = matchedCookie.url,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.cookie_none_for_url),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UrlInputCard(
    url: String,
    onUrlChange: (String) -> Unit,
    onPaste: () -> Unit,
    onClear: () -> Unit,
    onDone: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Accent.copy(alpha = 0.22f)),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(14.dp, RoundedCornerShape(24.dp), ambientColor = Accent.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Link, null, tint = Accent, modifier = Modifier.size(18.dp))
                Text(
                    text = stringResource(R.string.paste_url_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            OutlinedTextField(
                value = url,
                onValueChange = onUrlChange,
                placeholder = {
                    Text(
                        stringResource(R.string.paste_url),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Accent,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Go,
                ),
                keyboardActions = KeyboardActions(onGo = { onDone() }),
                singleLine = true,
                trailingIcon = {
                    if (url.isNotEmpty()) {
                        IconButton(onClick = onClear) {
                            Icon(
                                Icons.Filled.Clear,
                                contentDescription = stringResource(R.string.clear),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onPaste,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.paste).uppercase(), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onClear,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.clear).uppercase(), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun DownloadButton(enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .then(
                if (enabled) {
                    Modifier.background(AccentGradient, shape)
                } else {
                    Modifier.background(MaterialTheme.colorScheme.surfaceVariant, shape)
                }
            ),
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = if (enabled) 10.dp else 0.dp),
    ) {
        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.download).uppercase(), fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
private fun ActiveDownloadCard(
    download: ActiveDownload,
    onCancel: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = download.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${(download.progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = Accent,
                )
                IconButton(onClick = onCancel, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cancel),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            LinearProgressIndicator(
                progress = { download.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = Accent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (download.speed.isNotBlank()) {
                    Text(
                        text = "🚀 ${download.speed}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (download.eta.isNotBlank()) {
                    Text(
                        text = "⏱ ${download.eta}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = download.quality.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentLight,
                )
            }
        }
    }
}

@Composable
private fun InfoRow() {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.files_saved_to),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "🎬 ${stringResource(R.string.video_folder)}\n🎵 ${stringResource(R.string.audio_folder)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 20.sp,
            )
        }
    }
}

@Composable
private fun QualityPickerDialog(
    uiState: HomeUiState,
    onQualitySelected: (DownloadQuality, String?) -> Unit,
    onSubtitlesEnabled: (Boolean) -> Unit,
    onToggleSubtitleLang: (String) -> Unit,
    onEmbedSubtitles: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.select_quality), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (uiState.isFetchingFormats) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Accent)
                        Text(stringResource(R.string.fetching_formats), style = MaterialTheme.typography.bodyMedium)
                    }
                }

                uiState.videoInfo?.let { info ->
                    Text(info.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 2)
                    Text(
                        listOfNotNull(info.uploader.takeIf { it.isNotBlank() && it != "Unknown" }, info.extractor.takeIf { it.isNotBlank() && it != "Unknown" }).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Text(stringResource(R.string.quick_presets), style = MaterialTheme.typography.labelLarge, color = Accent)
                DownloadQuality.entries.forEach { quality ->
                    val selected = uiState.selectedFormatId == null && !uiState.isFetchingFormats && false
                    QualityOption(
                        quality = quality,
                        selected = uiState.selectedFormatId == null && quality == DownloadQuality.HD && uiState.videoInfo == null,
                        onClick = { onQualitySelected(quality, null) },
                    )
                }

                val formats = uiState.videoInfo?.formats.orEmpty()
                if (formats.isNotEmpty()) {
                    Text(stringResource(R.string.available_formats), style = MaterialTheme.typography.labelLarge, color = Accent)
                    val videoFormats = formats.filter { !it.isAudioOnly }.take(12)
                    val audioFormats = formats.filter { it.isAudioOnly }.take(6)
                    videoFormats.forEach { fmt ->
                        FormatOption(
                            format = fmt,
                            selected = uiState.selectedFormatId == fmt.formatId,
                            onClick = { onQualitySelected(DownloadQuality.HD, fmt.formatId) },
                        )
                    }
                    if (audioFormats.isNotEmpty()) {
                        Text(stringResource(R.string.audio_formats), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        audioFormats.forEach { fmt ->
                            FormatOption(
                                format = fmt,
                                selected = uiState.selectedFormatId == fmt.formatId,
                                onClick = { onQualitySelected(DownloadQuality.AUDIO_ONLY, fmt.formatId) },
                            )
                        }
                    }
                }

                val subtitles = uiState.videoInfo?.subtitles.orEmpty()
                if (subtitles.isNotEmpty()) {
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.download_subtitles), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(stringResource(R.string.download_subtitles_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = uiState.subtitlesEnabled, onCheckedChange = onSubtitlesEnabled)
                    }

                    AnimatedVisibility(visible = uiState.subtitlesEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(stringResource(R.string.embed_subtitles), style = MaterialTheme.typography.bodySmall)
                                Switch(checked = uiState.embedSubtitles, onCheckedChange = onEmbedSubtitles)
                            }
                            subtitles.take(20).forEach { sub ->
                                val checked = sub.lang in uiState.selectedSubtitleLangs
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onToggleSubtitleLang(sub.lang) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(checked = checked, onCheckedChange = { onToggleSubtitleLang(sub.lang) })
                                    Text(sub.name, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
    )
}

@Composable
private fun QualityOption(quality: DownloadQuality, selected: Boolean = false, onClick: () -> Unit) {
    val icon = when (quality) {
        DownloadQuality.HD -> Icons.Outlined.Hd
        DownloadQuality.SD -> Icons.Outlined.Sd
        DownloadQuality.AUDIO_ONLY -> Icons.Outlined.AudioFile
    }
    Surface(
        onClick = onClick,
        color = if (selected) Accent.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
        border = if (selected) BorderStroke(1.dp, Accent.copy(alpha = 0.5f)) else null,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = Accent, modifier = Modifier.size(24.dp))
            Text(
                text = when (quality) {
                    DownloadQuality.HD -> stringResource(R.string.quality_hd)
                    DownloadQuality.SD -> stringResource(R.string.quality_sd)
                    DownloadQuality.AUDIO_ONLY -> stringResource(R.string.quality_audio)
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun FormatOption(format: VideoFormat, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (selected) Accent.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
        border = if (selected) BorderStroke(1.dp, Accent.copy(alpha = 0.45f)) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                if (format.isAudioOnly) Icons.Outlined.AudioFile else Icons.Outlined.VideoFile,
                contentDescription = null,
                tint = if (selected) Accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    buildString {
                        append(format.resolution)
                        if (format.ext.isNotBlank()) append(" • ${format.ext.uppercase()}")
                        if (format.note.isNotBlank() && !format.note.equals(format.resolution, true)) append(" • ${format.note}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                )
                val detail = buildList {
                    format.fps?.let { append("${it.toInt()}fps") }
                    format.filesize?.let { append(formatBytes(it)) }
                    if (format.isAudioOnly) format.acodec.takeIf { it != "none" }?.let { append(it) }
                    else format.vcodec.takeIf { it != "none" }?.let { append(it.substringBefore('.')) }
                }.joinToString(" · ")
                if (detail.isNotBlank()) {
                    Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (selected) Icon(Icons.Filled.CheckCircle, null, tint = Accent, modifier = Modifier.size(18.dp))
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return ""
    val mb = bytes / 1024.0 / 1024.0
    return if (mb >= 1024) "%.1f GB".format(mb / 1024.0) else "%.0f MB".format(mb)
}
