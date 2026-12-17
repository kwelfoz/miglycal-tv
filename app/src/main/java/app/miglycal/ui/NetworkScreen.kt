package app.miglycal.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.miglycal.data.Track
import app.miglycal.network.SmbBrowser
import app.miglycal.network.SmbEntry
import app.miglycal.network.SmbSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val videoExtensions = setOf("mp4", "mkv", "avi", "mov", "m4v", "webm", "ts", "m2ts", "mpg", "mpeg", "3gp")
private val audioExtensions = setOf("mp3", "flac", "m4a", "aac", "ogg", "opus", "wav", "amr", "3gp")

@Composable
fun NetworkScreen(onPlay: (Track) -> Unit) {
    val p = LocalPal.current
    val scope = rememberCoroutineScope()
    var address by remember { mutableStateOf("smb://") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var streamUrl by remember { mutableStateOf("") }
    var current by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf<List<SmbEntry>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    fun load(path: String) {
        scope.launch {
            busy = true
            error = ""
            try {
                SmbSession.setCredentials(username, password)
                val result = withContext(Dispatchers.IO) { SmbBrowser.list(path) }
                current = SmbBrowser.normalizeFolder(path)
                entries = result
            } catch (e: Exception) {
                error = e.message ?: "Não foi possível abrir a partilha."
                entries = emptyList()
            } finally {
                busy = false
            }
        }
    }

    fun playEntry(entry: SmbEntry) {
        val extension = entry.name.substringAfterLast('.', "").lowercase()
        if (extension !in audioExtensions && extension !in videoExtensions) return
        val video = extension in videoExtensions
        onPlay(
            Track(
                id = entry.url.hashCode().toLong(),
                uri = entry.url,
                path = entry.url,
                folder = current,
                title = entry.name.substringBeforeLast('.', entry.name),
                artist = "network",
                album = "network",
                durationMs = 0L,
                genre = "",
                isVideo = video,
            )
        )
    }

    Column(Modifier.fillMaxSize()) {
        Prompt("network") {
            if (current.isNotBlank()) Btn("voltar pasta", {
                val trimmed = current.trimEnd('/')
                val parent = trimmed.substringBeforeLast('/', "")
                val next = if (parent.startsWith("smb://")) "$parent/" else "smb://"
                load(next)
            }, size = 12.sp)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { TermField("partilha SMB", address, { address = it }) }
            Btn("ligar", { load(address.trim()) }, active = true, enabled = !busy)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) { TermField("utilizador", username, { username = it }) }
            Column(Modifier.weight(1f)) { TermField("palavra-passe", password, { password = it }) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { TermField("URL stream", streamUrl, { streamUrl = it }) }
            Btn("reproduzir", {
                val value = streamUrl.trim()
                if (value.startsWith("https://", true) || value.startsWith("http://", true) || value.startsWith("rtsp://", true)) {
                    val extension = value.substringBefore('?').substringAfterLast('.', "").lowercase()
                    val video = extension in videoExtensions || extension !in audioExtensions
                    onPlay(
                        Track(
                            id = value.hashCode().toLong(),
                            uri = value,
                            path = value,
                            folder = "streams",
                            title = value.substringAfterLast('/').ifBlank { "stream" },
                            artist = "stream",
                            album = "stream",
                            durationMs = 0L,
                            isVideo = video,
                        )
                    )
                    error = ""
                } else {
                    error = "Usa um URL HTTP, HTTPS ou RTSP válido."
                }
            }, active = true, enabled = streamUrl.isNotBlank())
        }
        Rule()
        when {
            busy -> Txt("> a ligar à rede...", color = p.dim, modifier = Modifier.padding(16.dp))
            error.isNotBlank() -> Txt("> $error", color = p.accent, modifier = Modifier.padding(16.dp))
            current.isBlank() -> Txt("> introduz smb://servidor/partilha/ para explorar ficheiros.", color = p.dim, modifier = Modifier.padding(16.dp))
            entries.isEmpty() -> Txt("> esta pasta está vazia ou não existem ficheiros acessíveis.", color = p.dim, modifier = Modifier.padding(16.dp))
        }
        if (current.isNotBlank()) {
            Txt(current, color = p.dim, size = 11.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp), maxLines = 1)
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(entries, key = { it.url }) { entry ->
                Row(
                    Modifier.fillMaxWidth()
                        .clickable {
                            if (entry.isDirectory) load(entry.url) else playEntry(entry)
                        }
                        .focusable()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Txt(if (entry.isDirectory) "[DIR]" else "[FILE]", color = p.accent, size = 12.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Txt(entry.name, bold = entry.isDirectory, maxLines = 1)
                        if (!entry.isDirectory) {
                            Txt(if (entry.sizeBytes > 0) (entry.sizeBytes / 1024).toString() + " KB" else "media", color = p.dim, size = 10.sp)
                        }
                    }
                    if (!entry.isDirectory && entry.name.substringAfterLast('.', "").lowercase() !in audioExtensions + videoExtensions) {
                        Txt("—", color = p.dim, size = 10.sp)
                    }
                }
                Rule()
            }
        }
    }
}
