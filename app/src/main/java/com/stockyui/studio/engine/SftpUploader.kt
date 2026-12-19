package com.stockyui.studio.engine

import com.jcraft.jsch.ChannelSftp
import com.jcraft.jsch.JSch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class StockDestination(
    val name: String,
    val protocol: String, // "SFTP" | "FTPS" | "FTP"
    val host: String,
    val port: Int,
    val username: String,
    val password: String
)

/**
 * Free multi-stock SFTP batch uploader scaffold (Adobe Stock, Shutterstock, etc.).
 * Store real credentials securely via Android Keystore / EncryptedSharedPreferences.
 */
object SftpUploader {
    val defaultAgencies = listOf(
        "Adobe Stock" to "sftp.contributor.adobestock.com:22",
        "Shutterstock" to "ftps.shutterstock.com:21",
        "Depositphotos" to "ftp.depositphotos.com:21",
        "Dreamstime" to "upload.dreamstime.com:21",
        "123RF" to "ftp.123rf.com:21"
    )

    suspend fun uploadSftp(file: File, dest: StockDestination): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val jsch = JSch()
                val session = jsch.getSession(dest.username, dest.host, dest.port)
                session.setPassword(dest.password)
                session.setConfig("StrictHostKeyChecking", "no")
                session.connect(15_000)
                val channel = session.openChannel("sftp") as ChannelSftp
                channel.connect(15_000)
                file.inputStream().use { fis ->
                    channel.put(fis, file.name)
                }
                channel.disconnect()
                session.disconnect()
            }
        }
}
