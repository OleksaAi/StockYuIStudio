package com.stockyui.studio.engine

import com.jcraft.jsch.ChannelSftp
import com.jcraft.jsch.JSch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class StockDestination(
    val name: String,
    val protocol: String,
    val host: String,
    val port: Int,
    val username: String,
    val password: String
)

/**
 * SFTP uploader. Only endpoints that are actually supported by the JSch SFTP
 * implementation are listed here; FTP/FTPS endpoints must not be sent over SFTP.
 */
object SftpUploader {
    val defaultAgencies = listOf(
        StockDestination(
            name = "Adobe Stock",
            protocol = "SFTP",
            host = "sftp.contributor.adobestock.com",
            port = 22,
            username = "",
            password = ""
        )
    )

    suspend fun uploadSftp(file: File, dest: StockDestination): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(dest.protocol.equals("SFTP", ignoreCase = true)) {
                    "Підтримується лише SFTP; FTP/FTPS не можна передавати через цей клієнт."
                }
                require(dest.username.isNotBlank()) { "Вкажи логін SFTP." }
                require(dest.password.isNotBlank()) { "Вкажи пароль SFTP." }
                val jsch = JSch()
                val session = jsch.getSession(dest.username, dest.host, dest.port)
                session.setPassword(dest.password)
                session.setConfig("StrictHostKeyChecking", "no")
                session.connect(15_000)
                try {
                    val channel = session.openChannel("sftp") as ChannelSftp
                    channel.connect(15_000)
                    try {
                        file.inputStream().use { fis -> channel.put(fis, file.name) }
                    } finally {
                        channel.disconnect()
                    }
                } finally {
                    session.disconnect()
                }
            }
        }
}
