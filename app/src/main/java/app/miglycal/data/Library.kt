package app.miglycal.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import java.util.Locale

object Library {
    private val audioExtensions = setOf("mp3", "flac", "m4a", "aac", "ogg", "opus", "wav", "amr", "3gp")
    private val videoExtensions = setOf("mp4", "mkv", "avi", "mov", "m4v", "webm", "ts", "m2ts", "mpg", "mpeg", "3gp")

    private data class Metadata(
        val title: String?,
        val artist: String?,
        val album: String?,
        val genre: String?,
        val durationMs: Long,
    )

    /**
     * Indexes only folders explicitly authorised by the user. SAF keeps access to USB
     * sticks and SD cards without broad storage permissions or direct filesystem paths.
     */
    fun scan(ctx: Context, treeUris: Set<String>): List<Track> {
        val found = LinkedHashMap<String, Track>()
        treeUris.forEach { raw ->
            runCatching {
                val root = DocumentFile.fromTreeUri(ctx, Uri.parse(raw)) ?: return@runCatching
                walk(ctx, root, root.name?.takeIf { it.isNotBlank() } ?: "storage", 0, found)
            }
        }
        return found.values.sortedWith(compareBy<Track> { it.isVideo }.thenBy { it.title.lowercase(Locale.ROOT) })
    }

    private fun walk(
        ctx: Context,
        folder: DocumentFile,
        relativePath: String,
        depth: Int,
        out: MutableMap<String, Track>,
    ) {
        if (depth > 18) return
        val children = runCatching { folder.listFiles().toList() }.getOrDefault(emptyList())
            .sortedBy { it.name?.lowercase(Locale.ROOT).orEmpty() }
        children.forEach { child ->
            val name = child.name ?: return@forEach
            if (child.isDirectory) {
                walk(ctx, child, relativePath + "/" + name, depth + 1, out)
                return@forEach
            }
            val extension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
            val isVideo = extension in videoExtensions
            if (!isVideo && extension !in audioExtensions) return@forEach

            val uri = child.uri
            val key = uri.toString()
            if (out.containsKey(key)) return@forEach
            val metadata = readMetadata(ctx, uri)
            val title = metadata.title?.takeIf { it.isNotBlank() && it != "<unknown>" }
                ?: name.substringBeforeLast('.', name)
            out[key] = Track(
                id = key.hashCode().toLong(),
                uri = key,
                path = key,
                folder = relativePath,
                title = title,
                artist = metadata.artist?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "desconhecido",
                album = metadata.album?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "desconhecido",
                durationMs = metadata.durationMs,
                genre = metadata.genre.orEmpty(),
                isVideo = isVideo,
            )
        }
    }

    private fun readMetadata(ctx: Context, uri: Uri): Metadata {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(ctx, uri)
            Metadata(
                title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE),
                artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST),
                album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM),
                genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE),
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L,
            )
        } catch (_: Exception) {
            Metadata(null, null, null, null, 0L)
        } finally {
            runCatching { retriever.release() }
        }
    }

    /** Retained for compatibility with the original folder-picker helper. */
    fun pathFromTreeUri(uri: Uri): String? = runCatching {
        val documentId = DocumentsContract.getTreeDocumentId(uri)
        val split = documentId.indexOf(':')
        if (split < 0) return@runCatching null
        val volume = documentId.substring(0, split)
        val relative = documentId.substring(split + 1).trim('/')
        val root = if (volume.equals("primary", ignoreCase = true)) "/storage/emulated/0" else "/storage/" + volume
        if (relative.isBlank()) root else root + "/" + relative
    }.getOrNull()

    fun shortPath(folder: String): String {
        if (folder.startsWith("content://")) {
            return runCatching {
                val id = DocumentsContract.getTreeDocumentId(Uri.parse(folder))
                id.substringAfter(':', id).ifBlank { "external storage" }
            }.getOrDefault("external storage")
        }
        return folder.removePrefix("/storage/emulated/0/").removePrefix("/storage/emulated/0").ifBlank { "/" }
    }
}
