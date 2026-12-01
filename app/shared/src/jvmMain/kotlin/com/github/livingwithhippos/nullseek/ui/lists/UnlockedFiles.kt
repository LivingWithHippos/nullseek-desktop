package com.github.livingwithhippos.nullseek.ui.lists

import androidx.compose.runtime.Immutable
import com.github.livingwithhippos.nullseek.core.data.download.DownloadOrigin
import com.github.livingwithhippos.nullseek.core.domain.DebridFile
import com.github.livingwithhippos.nullseek.core.domain.DebridLink
import com.github.livingwithhippos.nullseek.core.domain.DebridResult
import com.github.livingwithhippos.nullseek.core.domain.reason
import com.github.livingwithhippos.nullseek.utils.FileTypeCategory
import com.github.livingwithhippos.nullseek.utils.detectFileTypeCategory
import com.github.livingwithhippos.nullseek.utils.isAudioFile
import com.github.livingwithhippos.nullseek.utils.isSubtitleFile
import com.github.livingwithhippos.nullseek.utils.isVideoFile

/**
 * A link got from the provider: one file of a download, or the whole download ([wholeItem]).
 * Every link of a detail page is kept in one list of these.
 */
@Immutable
data class UnlockedFile(
    val name: String,
    val size: Long?,
    val url: String,
    val streamingPageUrl: String?,
    val fileType: FileTypeCategory?,
    /** the file it comes from, when the provider unlocks single files (TorBox) */
    val fileId: Int? = null,
    /** why the provider refused to unlock it, the url is empty then */
    val error: String? = null,
    /** where the link comes from, kept by the downloads queued from it */
    val origin: DownloadOrigin? = null,
    /** the link is for the whole download, not one of its files */
    val wholeItem: Boolean = false,
    /** the provider bundles the content in a zip archive */
    val isZipped: Boolean = false,
) {
    val failed: Boolean get() = error != null

    /** What the link is for: a newer link for the same target replaces this one in the list. */
    val key: String
        get() =
            when {
                wholeItem -> "whole"
                fileId != null -> "file:$fileId"
                origin?.hosterLink != null -> "hoster:${origin.hosterLink}"
                url.isNotBlank() -> "url:$url"
                else -> "name:$name"
            }
}

/** The list with [link] in place of the link for the same target, or added at the end. */
fun List<UnlockedFile>.withLink(link: UnlockedFile): List<UnlockedFile> {
    val index = indexOfFirst { it.key == link.key }
    return if (index < 0) this + link else toMutableList().also { it[index] = link }
}

/** The video and audio files that can be downloaded. */
fun List<DebridFile>.mediaFiles(): List<DebridFile> =
    filter { it.selected && (isVideoFile(it.name, it.mimetype) || isAudioFile(it.name, it.mimetype)) }

/** How an unlock of several files ended. */
data class UnlockOutcome(
    val unlocked: Int,
    val failures: List<String>,
)

/**
 * Asks a link for each of [targets], one at a time, adding each file to [existing] as soon as it's ready.
 * Files that failed before are replaced by the new try.
 * @param onUpdate gets the files so far and the done/total progress, null progress when finished
 * @return null when [isStillCurrent] turned false, e.g. the account or the item changed
 */
suspend fun unlockOneByOne(
    targets: List<DebridFile>,
    existing: List<UnlockedFile>,
    fetch: suspend (DebridFile) -> DebridResult<DebridLink>,
    onUpdate: (List<UnlockedFile>, Pair<Int, Int>?) -> Unit,
    isStillCurrent: () -> Boolean = { true },
    origin: (DebridFile) -> DownloadOrigin? = { null },
): UnlockOutcome? {
    val retried = targets.map { it.id }.toSet()
    var files = existing.filterNot { it.failed && it.fileId in retried }
    onUpdate(files, 0 to targets.size)
    var unlocked = 0
    val failures = mutableListOf<String>()
    targets.forEachIndexed { index, file ->
        val result = fetch(file)
        if (!isStillCurrent()) return null
        val name = file.shortName.ifBlank { file.name.substringAfterLast('/') }
        val fileType = detectFileTypeCategory(file.name, file.mimetype)
        val entry =
            when (result) {
                is DebridResult.Ok -> {
                    unlocked++
                    UnlockedFile(
                        name = name,
                        size = file.size,
                        url = result.value.url,
                        streamingPageUrl = result.value.streamingPageUrl,
                        fileType = fileType,
                        fileId = file.id,
                        origin = origin(file),
                    )
                }

                is DebridResult.Err -> {
                    val reason = result.error.reason()
                    failures.add(reason)
                    UnlockedFile(
                        name = name,
                        size = file.size,
                        url = "",
                        streamingPageUrl = null,
                        fileType = fileType,
                        fileId = file.id,
                        error = reason,
                        origin = origin(file),
                    )
                }
            }
        files = files.withLink(entry)
        onUpdate(files, index + 1 to targets.size)
    }
    onUpdate(files, null)
    return UnlockOutcome(unlocked, failures)
}

/** The files of [candidates] not unlocked yet, the failed ones are tried again. */
fun List<DebridFile>.notUnlockedIn(unlocked: List<UnlockedFile>): List<DebridFile> {
    val done = unlocked.filter { !it.failed && !it.wholeItem }.mapNotNull { it.fileId }.toSet()
    return filter { it.id !in done }
}

/** The final message of an unlock, naming the reason when all the failures share it. */
fun unlockSummary(
    unlocked: Int,
    failures: List<String>,
): String {
    val reason = failures.distinct().singleOrNull()
    return when {
        failures.isEmpty() -> "Got links for $unlocked files"
        unlocked == 0 && reason != null -> "Failed to get the links: $reason"
        unlocked == 0 -> "Failed to get the links, see the list for the reasons"
        reason != null -> "Got links for $unlocked files, ${failures.size} failed: $reason"
        else -> "Got links for $unlocked files, ${failures.size} failed, see the list for the reasons"
    }
}

/**
 * Compares names ignoring case and reading runs of digits as numbers,
 * so "Ep2" comes before "Ep10" and a series plays in order.
 */
val naturalNameOrder: Comparator<String> =
    Comparator { a, b ->
        var i = 0
        var j = 0
        while (i < a.length && j < b.length) {
            val ca = a[i]
            val cb = b[j]
            if (ca.isDigit() && cb.isDigit()) {
                val startA = i
                val startB = j
                while (i < a.length && a[i].isDigit()) i++
                while (j < b.length && b[j].isDigit()) j++
                val numA = a.substring(startA, i).trimStart('0')
                val numB = b.substring(startB, j).trimStart('0')
                if (numA.length != numB.length) return@Comparator numA.length - numB.length
                val byValue = numA.compareTo(numB)
                if (byValue != 0) return@Comparator byValue
            } else {
                val byChar = ca.lowercaseChar().compareTo(cb.lowercaseChar())
                if (byChar != 0) return@Comparator byChar
                i++
                j++
            }
        }
        (a.length - i) - (b.length - j)
    }

/** The type of the saved playlists. */
const val PLAYLIST_MIME_TYPE = "application/vnd.apple.mpegurl"

/** True for video and audio files, the only ones a playlist can play. */
fun UnlockedFile.isPlayable(): Boolean =
    !isZipped &&
    when (fileType) {
        FileTypeCategory.VIDEO, FileTypeCategory.AUDIO -> true
        null -> isVideoFile(name) || isAudioFile(name)
        else -> false
    }

private fun UnlockedFile.isVideo(): Boolean = fileType == FileTypeCategory.VIDEO || (fileType == null && isVideoFile(name))

private fun UnlockedFile.isSubtitle(): Boolean = fileType == FileTypeCategory.SUBTITLE || (fileType == null && isSubtitleFile(name))

private fun UnlockedFile.works(): Boolean = !failed && url.isNotBlank()

/** The working video and audio links, the entries of a playlist. */
fun List<UnlockedFile>.playlistEntries(): List<UnlockedFile> = filter { it.works() && it.isPlayable() }

/**
 * The subtitle for each video of [files], matched by name: `Movie.mkv` takes `Movie.srt`,
 * `Movie.en.srt` or `Movie.eng.forced.srt`. With several matches, the shortest name wins.
 * Videos without a match are left out.
 */
fun matchSubtitles(files: List<UnlockedFile>): Map<UnlockedFile, UnlockedFile> {
    val subtitles = files.filter { it.works() && it.isSubtitle() }
    if (subtitles.isEmpty()) return emptyMap()
    return files
        .filter { it.works() && it.isVideo() }
        .mapNotNull { video ->
            val stem = video.name.substringBeforeLast('.').lowercase()
            subtitles
                .filter {
                    val subStem = it.name.substringBeforeLast('.').lowercase()
                    subStem == stem || subStem.startsWith("$stem.")
                }.minByOrNull { it.name.length }
                ?.let { video to it }
        }.toMap()
}

/**
 * An M3U8 playlist with the video and audio links that worked, in list order or sorted by name.
 * With [attachSubtitles], a matching subtitle is added to each video as a VLC option,
 * which other players skip as a comment.
 */
fun buildM3u8Playlist(
    files: List<UnlockedFile>,
    sortByName: Boolean,
    attachSubtitles: Boolean = false,
): String {
    val entries = files.playlistEntries()
    val ordered = if (sortByName) entries.sortedWith(compareBy(naturalNameOrder) { it.name }) else entries
    val subtitles = if (attachSubtitles) matchSubtitles(files) else emptyMap()
    return buildString {
        append("#EXTM3U\n")
        ordered.forEach { file ->
            val title = file.name.replace('\r', ' ').replace('\n', ' ')
            append("#EXTINF:-1,").append(title).append('\n')
            subtitles[file]?.let { append("#EXTVLCOPT:sub-file=").append(it.url).append('\n') }
            append(file.url).append('\n')
        }
    }
}

/** A file name for the playlist of [itemName], without characters file systems refuse. */
fun playlistFileName(itemName: String): String {
    val clean =
        itemName
            .replace(Regex("""[/\\:*?"<>|]"""), "_")
            .trim()
            .take(100)
            .ifBlank { "playlist" }
    return "$clean.m3u8"
}
