package app.miglycal.network

import jcifs.smb.SmbFile

data class SmbEntry(
    val name: String,
    val url: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
)

object SmbBrowser {
    /** Lists one SMB folder. Call from Dispatchers.IO, never from the UI thread. */
    fun list(url: String): List<SmbEntry> {
        val normalized = normalizeFolder(url)
        val root = SmbFile(normalized, SmbSession.context())
        return root.listFiles()
            .map { child ->
                val directory = child.isDirectory
                val childUrl = child.path.let {
                    if (directory && !it.endsWith("/")) "$it/" else it
                }
                SmbEntry(
                    name = child.name.trimEnd('/').ifBlank { childUrl },
                    url = childUrl,
                    isDirectory = directory,
                    sizeBytes = if (directory) 0L else runCatching { child.length() }.getOrDefault(0L),
                )
            }
            .sortedWith(compareByDescending<SmbEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
    }

    fun normalizeFolder(value: String): String {
        val trimmed = value.trim()
        require(trimmed.startsWith("smb://", ignoreCase = true)) { "Use um endereço smb://." }
        return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
    }
}
