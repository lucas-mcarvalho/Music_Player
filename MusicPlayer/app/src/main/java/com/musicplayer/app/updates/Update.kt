package com.musicplayer.app.updates

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

class UpdateProvider : FileProvider()

private const val API = "https://api.github.com/repos/$REPO/releases/latest"
private class UpdateError(message: String) : Exception(message)

private fun <T> request(url: String, read: (HttpsURLConnection) -> T): T {
    val connection = URL(url).openConnection() as HttpsURLConnection
    try {
        connection.connectTimeout = 12000
        connection.readTimeout = 25000
        connection.setRequestProperty("User-Agent", "MusicPlayer-Android")
        if (url == API) connection.setRequestProperty("Accept", "application/vnd.github+json")
        when (connection.responseCode) {
            200 -> return read(connection)
            404 -> throw UpdateError("A versão pública ainda não está disponível no GitHub.")
            403, 429 -> throw UpdateError("O GitHub limitou as consultas. Tente mais tarde.")
            else -> throw UpdateError("O GitHub não respondeu como esperado. Tente novamente.")
        }
    } finally {
        connection.disconnect()
    }
}

private fun latest(installed: String): Release? = request(API) { connection ->
    val data = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
    val tag = data.getString("tag_name")
    if (data.optBoolean("draft") || data.optBoolean("prerelease") || !newer(tag, installed)) return@request null
    val name = apkName(Build.SUPPORTED_ABIS.toList())
    val assets = data.getJSONArray("assets")
    for (i in 0 until assets.length()) {
        val asset = assets.getJSONObject(i)
        if (asset.getString("name") == name && asset.optString("state") == "uploaded") {
            val digest = if (asset.isNull("digest")) "" else asset.getString("digest")
            return@request Release(tag, name, asset.getLong("size"), digest)
        }
    }
    throw UpdateError("Não há APK compatível com este aparelho na versão $tag.")
}

@Suppress("DEPRECATION")
private fun Context.installed(): PackageInfo =
    packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)

@Suppress("DEPRECATION")
private fun verify(context: Context, file: File, release: Release) {
    val info = context.packageManager.getPackageArchiveInfo(file.path, PackageManager.GET_SIGNATURES)
    val current = context.installed()
    if (info == null || info.packageName != context.packageName ||
        info.versionName != release.tag.removePrefix("v") ||
        PackageInfoCompat.getLongVersionCode(info) <= PackageInfoCompat.getLongVersionCode(current) ||
        current.signatures.isNullOrEmpty() || current.signatures?.toSet() != info.signatures?.toSet()
    ) throw UpdateError("O pacote, a versão ou a assinatura não corresponde ao app. Instalação bloqueada.")
}

internal class UpdateModel(app: Application) : AndroidViewModel(app) {
    val installedVersion = app.installed().versionName.orEmpty()
    private val folder = File(app.cacheDir, "updates")
    private val apk = File(folder, "Music.apk")
    private var task: Job? = null
    var status by mutableStateOf("")
        private set
    var release by mutableStateOf<Release?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var ready by mutableStateOf(false)
        private set

    private fun start(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        task = viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: UpdateError) {
                status = e.message.orEmpty()
            } catch (_: Exception) {
                status = "Não foi possível concluir. Confira a conexão e o espaço livre."
            } finally {
                busy = false
            }
        }
    }

    fun cancel() { task?.cancel() }

    fun check() = start {
        ready = false
        release = null
        status = "Consultando as versões no GitHub…"
        val found = withContext(Dispatchers.IO) { latest(installedVersion) }
        release = found
        status = if (found == null) "Você já tem a versão mais recente."
        else "Versão ${found.tag} disponível · ${(found.bytes + 999999) / 1000000} MB"
    }

    fun download() {
        val update = release ?: return
        start {
            status = "Baixando a atualização…"
            withContext(Dispatchers.IO) {
                folder.mkdirs()
                val part = File(folder, "download.part.apk")
                val hash = MessageDigest.getInstance("SHA-256")
                try {
                    request(update.url) { connection ->
                        connection.inputStream.use { source ->
                            part.outputStream().use { target ->
                                val buffer = ByteArray(65536)
                                var count = 0L
                                var last = -1
                                while (true) {
                                    ensureActive()
                                    val size = source.read(buffer)
                                    if (size < 0) break
                                    count += size
                                    if (count > update.bytes) throw UpdateError("Tamanho do APK inválido.")
                                    hash.update(buffer, 0, size)
                                    target.write(buffer, 0, size)
                                    val percent = (count * 100 / update.bytes).toInt()
                                    if (percent != last) {
                                        last = percent
                                        status = "Baixando a atualização · $percent%"
                                    }
                                }
                            }
                        }
                    }
                    ensureActive()
                    if (part.length() != update.bytes || update.digest.isNotEmpty() &&
                        update.digest != "sha256:" + hash.digest().joinToString("") { "%02x".format(it) }
                    ) throw UpdateError("O download está incompleto ou corrompido.")
                    verify(getApplication(), part, update)
                    kotlin.check(part.renameTo(apk))
                } finally {
                    part.delete()
                }
            }
            ready = true
            status = "Assinatura verificada. Confirme a instalação no Android."
        }
    }

    fun install(context: Context) {
        if (!ready || !apk.isFile) {
            ready = false
            status = "Baixe o arquivo novamente."
            return
        }
        try {
            if (!context.packageManager.canRequestPackageInstalls()) {
                status = "Permita a instalação por este app, volte aqui e toque em Instalar."
                context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
                return
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
            context.startActivity(Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            })
        } catch (_: Exception) {
            status = "O Android não conseguiu abrir o instalador. Verifique as permissões."
        }
    }
}
