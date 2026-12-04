package com.mediawave.downloader.download

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.webkit.MimeTypeMap
import com.mediawave.downloader.R
import com.mediawave.downloader.data.model.ActiveDownload
import com.mediawave.downloader.data.model.CookieProfile
import com.mediawave.downloader.data.model.DownloadQuality
import com.mediawave.downloader.data.model.DownloadRequest
import com.mediawave.downloader.data.model.DownloadStatus
import com.mediawave.downloader.data.model.SubtitleOption
import com.mediawave.downloader.data.model.VideoFormat
import com.mediawave.downloader.data.model.VideoInfo
import com.yausername.aria2c.Aria2c
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DownloadManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val _activeDownloads = MutableStateFlow<Map<String, ActiveDownload>>(emptyMap())
    val activeDownloads: StateFlow<Map<String, ActiveDownload>> = _activeDownloads.asStateFlow()

    private var isInitialized = false
    private val downloadSemaphore = Semaphore(permits = 5)
    private val cancelledDownloads = ConcurrentHashMap.newKeySet<String>()

    fun init() {
        if (isInitialized) return
        try {
            YoutubeDL.getInstance().init(context)
            FFmpeg.getInstance().init(context)
            Aria2c.getInstance().init(context)
            isInitialized = true
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getYtdlpVersion(): String {
        return try {
            YoutubeDL.getInstance().version(context) ?: "Unknown"
        } catch (e: Exception) {
            "Unknown"
        }
    }

    suspend fun updateYtdlp(onProgress: (String) -> Unit): String {
        return withContext(Dispatchers.IO) {
            try {
                val result = YoutubeDL.getInstance().updateYoutubeDL(context)
                when (result) {
                    YoutubeDL.UpdateStatus.DONE, YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> {
                        val version = getYtdlpVersion()
                        onProgress(version)
                        version
                    }
                    else -> "Update failed"
                }
            } catch (e: Exception) {
                "Update failed: ${e.message}"
            }
        }
    }

    suspend fun getVideoInfo(url: String, cookieProfile: CookieProfile? = null): VideoInfo = withContext(Dispatchers.IO) {
        init()
        val request = YoutubeDLRequest(url).apply {
            addOption("--dump-single-json")
            addOption("--no-playlist")
            addOption("--no-warnings")
            addOption("--skip-download")
        }
        val cookieFile = cookieProfile?.let { createTempCookieFile(it.content, context.cacheDir) }
        try {
            cookieFile?.let { request.addOption("--cookies", it.absolutePath) }
            val response = YoutubeDL.getInstance().execute(request)
            val jsonLine = response.out.lineSequence().firstOrNull { it.trim().startsWith("{") } ?: "{}"
            val json = JSONObject(jsonLine)
            val formats = parseFormats(json.optJSONArray("formats"))
            val subtitles = parseSubtitles(json.optJSONObject("subtitles"), json.optJSONObject("automatic_captions"))
            VideoInfo(
                title = json.optString("title", json.optString("fulltitle", url)),
                uploader = json.optString("uploader", json.optString("channel", "Unknown")),
                duration = json.optLong("duration", 0L),
                thumbnail = pickThumbnail(json),
                url = url,
                formats = formats,
                subtitles = subtitles,
                extractor = json.optString("extractor_key", json.optString("extractor", "Unknown")),
            )
        } finally {
            cookieFile?.delete()
        }
    }

    suspend fun startDownload(
        url: String,
        request: DownloadRequest,
        cookieProfile: CookieProfile? = null,
        dbRecordId: Long? = null,
        onProgress: (ActiveDownload) -> Unit,
        onComplete: (filePath: String, title: String, author: String, thumbnail: String, extractor: String) -> Unit,
        onError: (String) -> Unit,
    ) = withContext(Dispatchers.IO) {
        downloadSemaphore.withPermit {
            val downloadId = UUID.randomUUID().toString()
            val outputDir = getOutputDirectory(request.quality)
            if (!outputDir.exists() && !outputDir.mkdirs()) {
                onError(context.getString(R.string.error_no_storage_permission))
                return@withContext
            }

            // Download into a per-job folder so two concurrent downloads can
            // never pick up each other's output file.
            val workDir = File(outputDir, ".mediawave-tmp-$downloadId").apply { mkdirs() }
            val outputTemplate = "${workDir.absolutePath}/%(uploader).50s - %(title).100s.%(ext)s"

            val ydlRequest = YoutubeDLRequest(url).apply {
                addOption("--user-agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")

                if (request.isCustomFormat) {
                    addOption("-f", request.formatId!!)
                    if (request.quality != DownloadQuality.AUDIO_ONLY) {
                        addOption("--merge-output-format", "mp4")
                    }
                } else {
                    when (request.quality) {
                        DownloadQuality.HD -> addOption("-f", "bestvideo[ext=mp4]+bestaudio[ext=m4a]/bestvideo+bestaudio/best")
                        DownloadQuality.SD -> addOption("-f", "bestvideo[height<=720][ext=mp4]+bestaudio[ext=m4a]/best[height<=720]/best")
                        DownloadQuality.AUDIO_ONLY -> {
                            addOption("-f", "bestaudio/best")
                            addOption("-x")
                            addOption("--audio-format", "mp3")
                            addOption("--audio-quality", "0")
                        }
                    }
                }

                addOption("-o", outputTemplate)
                if (request.quality != DownloadQuality.AUDIO_ONLY && !request.isCustomFormat) addOption("--merge-output-format", "mp4")

                if (request.subtitlesEnabled && request.subtitleLangs.isNotEmpty()) {
                    addOption("--write-subs")
                    addOption("--write-auto-subs")
                    addOption("--sub-langs", request.subtitleLangs.joinToString(","))
                    addOption("--sub-format", "best/srt/vtt/ass")
                    if (request.embedSubtitles && request.quality != DownloadQuality.AUDIO_ONLY) {
                        addOption("--embed-subs")
                    }
                }

                addOption("--add-metadata")
                addOption("--no-playlist")
                addOption("--newline") // Crucial for progress parsing
                addOption("--progress") // Force progress output
                addOption("--print-json") // RESTORED for thumbnails

                cookieProfile?.let { addOption("--cookies", createTempCookieFile(it.content, workDir).absolutePath) }

                addOption("--retries", "10")
                addOption("--fragment-retries", "10")
                addOption("--trim-filenames", "120")
                addOption("--no-warnings")
            }

            val initialDownload = ActiveDownload(
                id = downloadId, url = url, title = context.getString(R.string.status_getting_info),
                progress = 0f, speed = "", eta = "", status = DownloadStatus.DOWNLOADING,
                quality = request.quality, dbRecordId = dbRecordId
            )
            updateActiveDownload(downloadId, initialDownload)

            var attempt = 0
            val maxAttempts = 3
            while (attempt < maxAttempts) {
                attempt++
                if (downloadId in cancelledDownloads) {
                    cancelledDownloads.remove(downloadId)
                    removeActiveDownload(downloadId)
                    workDir.deleteRecursively()
                    return@withPermit
                }
                try {
                    var lastTitle = ""
                    var lastAuthor = ""
                    var lastThumbnail = ""
                    var lastExtractor = ""
                    var lastFilePath = ""
                    var isAudioPart = false

                    YoutubeDL.getInstance().execute(ydlRequest, downloadId) { progress, etaInSeconds, line ->
                        // 1. Parsing Metadata from JSON line
                        if (line.trim().startsWith("{")) {
                            try {
                                val json = JSONObject(line.trim())
                                if (lastTitle.isBlank()) lastTitle = json.optString("title", json.optString("fulltitle", ""))
                                if (lastAuthor.isBlank()) lastAuthor = json.optString("uploader", json.optString("channel", "Unknown"))
                                if (lastThumbnail.isBlank()) {
                                    val thumb = json.optString("thumbnail", "")
                                    if (thumb.isNotBlank()) lastThumbnail = thumb
                                    else {
                                        val arr = json.optJSONArray("thumbnails")
                                        if (arr != null && arr.length() > 0) {
                                            lastThumbnail = arr.getJSONObject(arr.length() - 1).optString("url", "")
                                        }
                                    }
                                }
                                if (lastExtractor.isBlank()) lastExtractor = json.optString("extractor_key", json.optString("extractor", "Unknown"))
                                val reportedPath = json.optString("filepath", json.optString("_filename", ""))
                                if (reportedPath.isNotBlank()) lastFilePath = reportedPath
                            } catch (_: Exception) {}
                        }

                        // 2. Detection of the current stream (video vs audio)
                        if (line.contains("Destination:")) {
                            isAudioPart = listOf(".m4a", ".mp3", ".aac", ".opus", ".ogg", ".wav", ".flac")
                                .any { line.contains(it, ignoreCase = true) }
                        }

                        // 3. Parsing Speed
                        val speedRegex = Regex("""([\d.]+\s*[KMGk]iB/s)""")
                        val speed = speedRegex.find(line)?.groupValues?.get(1) ?: ""

                        // 4. Parsing ETA
                        val eta = if (etaInSeconds > 0) {
                            val m = etaInSeconds / 60
                            val s = etaInSeconds % 60
                            if (m > 0) "${m}${context.getString(R.string.time_min)} ${s}${context.getString(R.string.time_sec)}"
                            else "${s}${context.getString(R.string.time_sec)}"
                        } else ""

                        // 5. Smooth Progress (Video 90%, Audio 10%)
                        val adjustedProgress = if (request.quality == DownloadQuality.AUDIO_ONLY) {
                            progress / 100f
                        } else {
                            if (!isAudioPart) (progress * 0.9f) / 100f
                            else (90f + (progress * 0.1f)) / 100f
                        }

                        // 6. Update state
                        val displayTitle = if (lastTitle.isNotBlank()) lastTitle else initialDownload.title
                        val activeDownload = initialDownload.copy(
                            title = displayTitle,
                            progress = adjustedProgress.coerceIn(0f, 1f),
                            speed = speed,
                            eta = eta
                        )
                        updateActiveDownload(downloadId, activeDownload)
                        onProgress(activeDownload)
                    }

                    // The work folder belongs to this job only, so the finished
                    // media file is unambiguous. Fall back to yt-dlp's report.
                    val downloadedFile = findLatestFile(workDir)
                        ?: lastFilePath
                            .takeIf { it.isNotBlank() && File(it).isFile }
                            ?.let(::File)
                    cancelledDownloads.remove(downloadId)
                    removeActiveDownload(downloadId)

                    if (downloadedFile != null) {
                        val finalFile = moveToOutputDir(downloadedFile, outputDir)
                        workDir.deleteRecursively()
                        val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(finalFile.extension)
                            ?: if (request.quality == DownloadQuality.AUDIO_ONLY) "audio/mpeg" else "video/mp4"
                        MediaScannerConnection.scanFile(context, arrayOf(finalFile.absolutePath), arrayOf(mimeType), null)
                        onComplete(finalFile.absolutePath, lastTitle.ifBlank { finalFile.nameWithoutExtension }, lastAuthor, lastThumbnail, lastExtractor)
                        return@withPermit
                    } else {
                        workDir.deleteRecursively()
                        throw Exception(context.getString(R.string.error_file_not_found))
                    }
                } catch (e: Exception) {
                    if (downloadId in cancelledDownloads) {
                        cancelledDownloads.remove(downloadId)
                        removeActiveDownload(downloadId)
                        workDir.deleteRecursively()
                        return@withPermit
                    }
                    if (attempt >= maxAttempts || e.message?.contains("Operation not permitted") == true) {
                        removeActiveDownload(downloadId)
                        workDir.deleteRecursively()
                        onError(e.message ?: context.getString(R.string.error_download_failed))
                        return@withPermit
                    }
                    delay(2000L * attempt)
                }
            }
        }
    }

    fun cancelDownload(downloadId: String) {
        cancelledDownloads.add(downloadId)
        try {
            YoutubeDL.getInstance().destroyProcessById(downloadId)
            removeActiveDownload(downloadId)
        } catch (_: Exception) {}
    }

    fun getOutputDirectory(quality: DownloadQuality): File {
        val subDir = "MediaWave"
        val mediaType = if (quality == DownloadQuality.AUDIO_ONLY) Environment.DIRECTORY_MUSIC else Environment.DIRECTORY_MOVIES
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {

            if (Environment.isExternalStorageManager()) File(Environment.getExternalStoragePublicDirectory(mediaType), subDir)
            else File(context.getExternalFilesDir(mediaType), subDir)
        } else File(Environment.getExternalStoragePublicDirectory(mediaType), subDir)
    }

    private fun createTempCookieFile(content: String, directory: File): File {
        val file = File(directory, "cookies.txt")
        file.writeText(content)
        return file
    }

    private fun findLatestFile(directory: File): File? {
        return directory.listFiles()
            ?.filter { file ->
                file.isFile &&
                    file.extension.lowercase() in MEDIA_EXTENSIONS &&
                    !file.name.endsWith(".part") &&
                    !file.name.endsWith(".ytdl")
            }
            ?.maxByOrNull { it.lastModified() }
    }

    /** Moves a finished download out of the per-job folder without overwriting. */
    private fun moveToOutputDir(source: File, outputDir: File): File {
        var target = File(outputDir, source.name)
        if (target.exists()) {
            val baseName = source.nameWithoutExtension
            val extension = source.extension
            var index = 1
            while (target.exists()) {
                target = File(
                    outputDir,
                    if (extension.isBlank()) "$baseName ($index)" else "$baseName ($index).$extension",
                )
                index++
            }
        }

        if (source.renameTo(target)) return target

        // Fallback for filesystems that do not support rename across directories.
        source.copyTo(target, overwrite = false)
        source.delete()
        return target
    }

    private fun updateActiveDownload(id: String, download: ActiveDownload) {
        val current = _activeDownloads.value.toMutableMap()
        current[id] = download
        _activeDownloads.value = current
    }

    private fun removeActiveDownload(id: String) {
        val current = _activeDownloads.value.toMutableMap()
        current.remove(id)
        _activeDownloads.value = current
    }

    private fun parseFormats(formatsArray: JSONArray?): List<VideoFormat> {
        if (formatsArray == null) return emptyList()
        val formats = mutableListOf<VideoFormat>()
        for (i in 0 until formatsArray.length()) {
            val f = formatsArray.optJSONObject(i) ?: continue
            val formatId = f.optString("format_id", "").takeIf { it.isNotBlank() } ?: continue
            val vcodec = f.optString("vcodec", "none")
            val acodec = f.optString("acodec", "none")
            val hasVideo = vcodec != "none" && vcodec.isNotBlank()
            val hasAudio = acodec != "none" && acodec.isNotBlank()
            if (!hasVideo && !hasAudio) continue
            val ext = f.optString("ext", "")
            val height = f.optInt("height", 0)
            val width = f.optInt("width", 0)
            val fps = f.optDouble("fps", Double.NaN).takeUnless { it.isNaN() }
            val tbr = f.optDouble("tbr", Double.NaN).takeUnless { it.isNaN() }
            val note = f.optString("format_note", "")
            val filesize = f.optLong("filesize", 0L).takeIf { it > 0 }
                ?: f.optLong("filesize_approx", 0L).takeIf { it > 0 }
            val resolution = when {
                hasVideo && height > 0 -> "${height}p"
                hasVideo && width > 0 -> "${width}w"
                hasAudio -> "audio"
                else -> note.ifBlank { ext }
            }
            formats += VideoFormat(
                formatId = formatId,
                ext = ext,
                resolution = resolution,
                filesize = filesize,
                vcodec = vcodec,
                acodec = acodec,
                fps = fps,
                tbr = tbr,
                note = note,
                isAudioOnly = !hasVideo && hasAudio,
            )
        }
        return formats
            .distinctBy { it.formatId }
            .sortedWith(
                compareByDescending<VideoFormat> { it.resolution.removeSuffix("p").toIntOrNull() ?: if (it.isAudioOnly) -1 else 0 }
                    .thenByDescending { it.tbr ?: 0.0 }
                    .thenByDescending { it.filesize ?: 0L }
            )
    }

    private fun parseSubtitles(subtitles: JSONObject?, autoCaptions: JSONObject?): List<SubtitleOption> {
        val result = linkedMapOf<String, SubtitleOption>()
        fun addFrom(obj: JSONObject?, isAuto: Boolean) {
            if (obj == null) return
            val keys = obj.keys()
            while (keys.hasNext()) {
                val lang = keys.next()
                if (lang.isBlank()) continue
                val display = try {
                    val locale = Locale.forLanguageTag(lang.replace('_', '-'))
                    val name = locale.getDisplayLanguage(Locale.getDefault()).ifBlank { lang }
                    if (isAuto) "$name (auto)" else name
                } catch (_: Exception) { if (isAuto) "$lang (auto)" else lang }
                val key = if (isAuto) "auto:$lang" else lang
                if (!result.containsKey(key)) {
                    result[key] = SubtitleOption(lang = lang, name = display, isAuto = isAuto)
                }
            }
        }
        addFrom(subtitles, false)
        addFrom(autoCaptions, true)
        return result.values.sortedWith(compareBy<SubtitleOption> { it.isAuto }.thenBy { it.name.lowercase(Locale.getDefault()) })
    }

    private fun pickThumbnail(json: JSONObject): String {
        val direct = json.optString("thumbnail", "")
        if (direct.isNotBlank()) return direct
        val thumbs = json.optJSONArray("thumbnails") ?: return ""
        var best = ""
        var bestPref = -1
        for (i in 0 until thumbs.length()) {
            val t = thumbs.optJSONObject(i) ?: continue
            val url = t.optString("url", "")
            if (url.isBlank()) continue
            val pref = t.optInt("preference", 0)
            if (pref >= bestPref) { best = url; bestPref = pref }
        }
        return best
    }

    private companion object {
        val MEDIA_EXTENSIONS = setOf(
            "mp4", "mkv", "webm", "mov", "avi", "flv", "m4v", "3gp",
            "mp3", "m4a", "aac", "ogg", "opus", "wav", "flac", "wma", "mka",
        )
    }
}
