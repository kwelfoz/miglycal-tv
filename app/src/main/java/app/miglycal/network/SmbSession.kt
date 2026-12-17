package app.miglycal.network

import jcifs.CIFSContext
import jcifs.context.SingletonContext
import jcifs.smb.NtlmPasswordAuthenticator

/** Session credentials stay in memory and are never written to preferences. */
object SmbSession {
    @Volatile private var username: String = ""
    @Volatile private var password: String = ""

    fun setCredentials(user: String, pass: String) {
        username = user.trim()
        password = pass
    }

    fun context(): CIFSContext {
        val base = SingletonContext.getInstance()
        return if (username.isBlank() && password.isBlank()) base
        else base.withCredentials(NtlmPasswordAuthenticator("", username, password))
    }
}
