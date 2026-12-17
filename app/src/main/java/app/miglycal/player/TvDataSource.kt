package app.miglycal.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.TransferListener
import app.miglycal.network.SmbSession
import jcifs.smb.SmbFile
import jcifs.smb.SmbRandomAccessFile
import java.io.IOException
import java.util.Collections

/** Random-access SMB source required by Media3 for seeking in network files. */
private class SmbDataSource : DataSource {
    private var file: SmbRandomAccessFile? = null
    private var uri: Uri? = null
    private var remaining: Long = C.LENGTH_UNSET.toLong()
    private val listeners = mutableListOf<TransferListener>()

    override fun addTransferListener(transferListener: TransferListener) {
        listeners += transferListener
    }

    @Throws(IOException::class)
    override fun open(dataSpec: DataSpec): Long {
        close()
        try {
            val smbFile = SmbFile(dataSpec.uri.toString(), SmbSession.context())
            val opened = SmbRandomAccessFile(smbFile, "r")
            val total = smbFile.length()
            if (dataSpec.position > total) {
                opened.close()
                throw IOException("A posição pedida ultrapassa o fim do ficheiro.")
            }
            opened.seek(dataSpec.position)
            file = opened
            uri = dataSpec.uri
            remaining = if (dataSpec.length != C.LENGTH_UNSET.toLong()) dataSpec.length
            else (total - dataSpec.position).coerceAtLeast(0L)
            return remaining
        } catch (error: Exception) {
            close()
            if (error is IOException) throw error
            throw IOException("Não foi possível abrir o ficheiro SMB.", error)
        }
    }

    @Throws(IOException::class)
    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (remaining == 0L) return C.RESULT_END_OF_INPUT
        val active = file ?: throw IOException("A origem SMB não está aberta.")
        val requested = if (remaining == C.LENGTH_UNSET.toLong()) length else minOf(length.toLong(), remaining).toInt()
        val count = try {
            active.read(buffer, offset, requested)
        } catch (error: Exception) {
            throw IOException("Falha ao ler o ficheiro SMB.", error)
        }
        if (count < 0) return C.RESULT_END_OF_INPUT
        if (remaining != C.LENGTH_UNSET.toLong()) remaining -= count.toLong()
        return count
    }

    override fun getUri(): Uri? = uri
    override fun getResponseHeaders(): Map<String, List<String>> = Collections.emptyMap()

    @Throws(IOException::class)
    override fun close() {
        val active = file
        file = null
        uri = null
        remaining = C.LENGTH_UNSET.toLong()
        try {
            active?.close()
        } catch (error: Exception) {
            throw IOException("Não foi possível fechar a ligação SMB.", error)
        }
    }
}

/** Routes SMB URLs to jCIFS and other schemes to Android/Media3 data sources. */
class TvDataSourceFactory(context: Context) : DataSource.Factory {
    private val fallback = DefaultDataSource.Factory(context)

    override fun createDataSource(): DataSource = object : DataSource {
        private var delegate: DataSource? = null
        private val listeners = mutableListOf<TransferListener>()

        override fun addTransferListener(transferListener: TransferListener) {
            listeners += transferListener
            delegate?.addTransferListener(transferListener)
        }

        @Throws(IOException::class)
        override fun open(dataSpec: DataSpec): Long {
            val selected = if (dataSpec.uri.scheme.equals("smb", ignoreCase = true)) SmbDataSource()
            else fallback.createDataSource()
            listeners.forEach(selected::addTransferListener)
            delegate = selected
            return selected.open(dataSpec)
        }

        @Throws(IOException::class)
        override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
            (delegate ?: throw IOException("A origem ainda não foi aberta.")).read(buffer, offset, length)

        override fun getUri(): Uri? = delegate?.uri
        override fun getResponseHeaders(): Map<String, List<String>> = delegate?.responseHeaders ?: emptyMap()

        @Throws(IOException::class)
        override fun close() {
            val active = delegate
            delegate = null
            active?.close()
        }
    }
}
