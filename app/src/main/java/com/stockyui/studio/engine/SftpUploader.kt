package com.stockyui.studio.engine

import com.jcraft.jsch.ChannelSftp
import com.jcraft.jsch.JSch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.net.ftp.FTP
import org.apache.commons.net.ftp.FTPClient
import org.apache.commons.net.ftp.FTPSClient
import java.io.File

data class StockDestination(
    val name: String,
    val protocol: String,
    val host: String,
    val port: Int,
    val username: String = "",
    val password: String = "",
    val knownHostsEntry: String = ""
)

/**
 * Secure upload transport.
 * Plain FTP is intentionally disabled because it exposes credentials and image data.
 * SFTP fails closed unless a trusted host key is available in the SSH known_hosts store.
 * FTPS uses the platform TLS trust store and protected data channel.
 */
object SftpUploader {
    val defaultAgencies = listOf(
        StockDestination("Adobe Stock", "SFTP", "sftp.contributor.adobestock.com", 22),
        StockDestination("Shutterstock", "FTPS", "ftps.shutterstock.com", 21),
        StockDestination("Depositphotos", "FTP", "ftp.depositphotos.com", 21),
        StockDestination("Dreamstime", "FTP", "upload.dreamstime.com", 21),
        StockDestination("123RF", "FTP", "ftp.123rf.com", 21)
    )

    suspend fun uploadFile(file: File, dest: StockDestination): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(file.exists() && file.length() > 0L) { "Файл для завантаження порожній або не існує." }
                require(dest.host.isNotBlank()) { "Не вказано сервер для ${dest.name}." }
                require(dest.username.isNotBlank()) { "Вкажи логін для ${dest.name}." }
                require(dest.password.isNotBlank()) { "Вкажи пароль для ${dest.name}." }

                when (dest.protocol.uppercase()) {
                    "SFTP" -> uploadSftp(file, dest)
                    "FTPS" -> uploadFtps(file, dest)
                    "FTP" -> error("Незашифрований FTP вимкнено: він передає логін, пароль і фото відкритим каналом. Використай FTPS або SFTP з перевіреним ключем сервера.")
                    else -> error("Невідомий протокол: ${dest.protocol}")
                }
            }
        }

    private fun uploadSftp(file: File, dest: StockDestination) {
        require(dest.knownHostsEntry.isNotBlank()) {
            "Для SFTP спочатку додай перевірений рядок ключа сервера (known_hosts). Отримуй його лише з офіційної документації або підтримки фотостоку."
        }
        val jsch = JSch().apply {
            setKnownHosts(dest.knownHostsEntry.byteInputStream(Charsets.UTF_8))
        }
        val session = jsch.getSession(dest.username, dest.host, dest.port).apply {
            setPassword(dest.password)
            // Fail closed: never accept an unknown SSH host key automatically.
            // The key must be provisioned in the app's known_hosts store before upload.
            setConfig("StrictHostKeyChecking", "yes")
            connect(20_000)
        }
        try {
            val channel = session.openChannel("sftp") as ChannelSftp
            channel.connect(20_000)
            try {
                file.inputStream().use { channel.put(it, file.name) }
            } finally {
                channel.disconnect()
            }
        } finally {
            session.disconnect()
        }
    }

    private fun uploadFtps(file: File, dest: StockDestination) {
        val client = FTPSClient("TLS", false)
        client.connectTimeout = 20_000
        client.defaultTimeout = 20_000
        client.setDataTimeout(60_000)
        client.setEndpointCheckingEnabled(true)
        client.connect(dest.host, dest.port)
        try {
            check(client.login(dest.username, dest.password)) { "FTPS login failed: ${client.replyString}" }
            client.execPBSZ(0)
            client.execPROT("P")
            client.enterLocalPassiveMode()
            client.setFileType(FTP.BINARY_FILE_TYPE)
            file.inputStream().use {
                check(client.storeFile(file.name, it)) { "FTPS upload failed: ${client.replyString}" }
            }
            check(client.logout()) { "FTPS logout failed." }
        } finally {
            client.disconnect()
        }
    }

}
