package com.nacar.android

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val UpdateInk = Color(0xFF100A19)
private val UpdatePlum = Color(0xFF21132F)
private val UpdateGold = Color(0xFFE8BD69)
private val UpdateText = Color(0xFFF4E8D8)
private val UpdateMuted = Color(0xFFB9AFC5)
private val UpdateGreen = Color(0xFF86C59A)
private const val RELEASE_API = "https://api.github.com/repos/eShokTech/Nacar/releases/tags/android-prototype"

private data class NacarRelease(
    val versionCode: Long,
    val versionName: String,
    val downloadUrl: String,
    val notes: String,
    val publishedAt: String
)

@Composable
internal fun UpdateCenter(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val installed = remember {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        @Suppress("DEPRECATION")
        val code = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
        "v${info.versionName ?: "0.1.0"} · build $code" to code
    }

    var release by remember { mutableStateOf<NacarRelease?>(null) }
    var checking by remember { mutableStateOf(true) }
    var downloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf(0) }
    var downloadedUri by remember { mutableStateOf<Uri?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    suspend fun checkRelease() {
        checking = true
        error = null
        message = null
        try {
            release = fetchNacarRelease()
            if (release!!.versionCode <= installed.second) {
                message = "Ya tienes la versión más reciente instalada."
            } else {
                message = "Hay una actualización disponible."
            }
        } catch (exception: Exception) {
            error = exception.message ?: "No se pudo consultar GitHub."
        } finally {
            checking = false
        }
    }

    LaunchedEffect(Unit) { checkRelease() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(UpdatePlum, UpdateInk, Color(0xFF08060D))))
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("NÁCAR", color = UpdateGold, fontWeight = FontWeight.Black, fontSize = 28.sp, letterSpacing = 3.sp)
                Text("CENTRO DE ACTUALIZACIONES", color = UpdateMuted, fontSize = 10.sp, letterSpacing = 1.5.sp)
            }
            OutlinedButton(onClick = onBack) { Text("VOLVER") }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1027)),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("TU INSTALACIÓN", color = UpdateGold, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Text(installed.first, color = UpdateText, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Las actualizaciones se descargan desde el repositorio oficial de NÁCAR en GitHub.", color = UpdateMuted, fontSize = 13.sp)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF251832)),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("✦", color = UpdateGold, fontSize = 26.sp)
                    Text("VERSIÓN DISPONIBLE", color = UpdateGold, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
                when {
                    checking -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = UpdateGold, strokeWidth = 2.dp)
                            Text("Consultando GitHub…", color = UpdateMuted)
                        }
                    }
                    error != null -> Text(error!!, color = Color(0xFFE68B91), fontSize = 13.sp)
                    release != null -> {
                        Text(release!!.versionName, color = UpdateText, fontSize = 26.sp, fontWeight = FontWeight.Black)
                        Text("Build ${release!!.versionCode}", color = UpdateMuted, fontSize = 12.sp)
                        Text(message ?: "", color = if (release!!.versionCode > installed.second) UpdateGreen else UpdateMuted, fontWeight = FontWeight.SemiBold)
                        if (release!!.notes.isNotBlank()) {
                            Divider(color = UpdateGold.copy(alpha = 0.2f))
                            Text(release!!.notes, color = UpdateMuted, fontSize = 12.sp, lineHeight = 18.sp)
                        }
                    }
                }

                if (downloading) {
                    Text("Descargando actualización… $downloadProgress%", color = UpdateGold, fontWeight = FontWeight.SemiBold)
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { downloadProgress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                        color = UpdateGold,
                        trackColor = UpdateInk
                    )
                }

                if (downloadedUri != null) {
                    Text("Descarga completada. Android instalará la actualización conservando tus datos.", color = UpdateGreen, fontSize = 13.sp)
                    Button(
                        onClick = { openAndroidInstaller(context, downloadedUri!!) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = UpdateGold, contentColor = UpdateInk)
                    ) { Text("INSTALAR ACTUALIZACIÓN", fontWeight = FontWeight.Black) }
                } else if (!checking && !downloading && release != null && release!!.versionCode > installed.second) {
                    Button(
                        onClick = {
                            val selectedRelease = release ?: return@Button
                            scope.launch {
                                downloading = true
                                downloadProgress = 0
                                error = null
                                try {
                                    downloadedUri = downloadRelease(context, selectedRelease.downloadUrl) { downloadProgress = it }
                                    message = "Actualización descargada. Lista para instalar."
                                } catch (exception: Exception) {
                                    error = exception.message ?: "Falló la descarga."
                                } finally {
                                    downloading = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = UpdateGold, contentColor = UpdateInk)
                    ) { Text("DESCARGAR ACTUALIZACIÓN", fontWeight = FontWeight.Black) }
                } else if (!checking && !downloading && error == null && downloadedUri == null) {
                    OutlinedButton(onClick = { scope.launch { checkRelease() } }, modifier = Modifier.fillMaxWidth()) {
                        Text("BUSCAR ACTUALIZACIONES")
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            "La instalación se realiza mediante el instalador oficial de Android. Si el sistema lo solicita, permite a NÁCAR instalar aplicaciones y vuelve a pulsar Instalar.",
            color = UpdateMuted,
            fontSize = 11.sp,
            lineHeight = 16.sp
        )
        Spacer(Modifier.weight(1f))
        Text("eShokTech · NÁCAR TCG", color = UpdateMuted.copy(alpha = 0.6f), fontSize = 10.sp)
    }
}

private suspend fun fetchNacarRelease(): NacarRelease = withContext(Dispatchers.IO) {
    val connection = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 12000
        readTimeout = 12000
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        setRequestProperty("User-Agent", "NACAR-Android-Updater")
    }
    try {
        val status = connection.responseCode
        if (status !in 200..299) throw IllegalStateException("GitHub respondió HTTP $status.")
        val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        val body = json.optString("body", "")
        val versionCode = Regex("(?im)^\\s*-?\\s*VersionCode:\\s*(\\d+)").find(body)
            ?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val versionName = Regex("(?im)^\\s*-?\\s*Version:\\s*([^\\r\\n]+)").find(body)
            ?.groupValues?.get(1)?.trim() ?: json.optString("tag_name", "Versión desconocida")
        val assets = json.getJSONArray("assets")
        var apkUrl: String? = null
        for (index in 0 until assets.length()) {
            val asset = assets.getJSONObject(index)
            if (asset.optString("name") == "app-release.apk") {
                apkUrl = asset.optString("browser_download_url")
                break
            }
        }
        NacarRelease(
            versionCode = versionCode,
            versionName = versionName,
            downloadUrl = apkUrl ?: throw IllegalStateException("La Release no contiene el APK."),
            notes = body.lineSequence().filterNot { it.trimStart().removePrefix("- ").startsWith("Version:", true) || it.trimStart().removePrefix("- ").startsWith("VersionCode:", true) }.joinToString("\n").trim(),
            publishedAt = json.optString("published_at", "")
        )
    } finally {
        connection.disconnect()
    }
}

private suspend fun downloadRelease(
    context: Context,
    url: String,
    onProgress: (Int) -> Unit
): Uri = withContext(Dispatchers.IO) {
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    val request = DownloadManager.Request(Uri.parse(url))
        .setTitle("Actualización de NÁCAR")
        .setDescription("Descargando la nueva versión del juego")
        .setMimeType("application/vnd.android.package-archive")
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        .setAllowedOverMetered(true)
        .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, "nacar-update.apk")
    val id = manager.enqueue(request)
    while (true) {
        val cursor = manager.query(DownloadManager.Query().setFilterById(id))
        cursor.use {
            if (it == null || !it.moveToFirst()) throw IllegalStateException("No se encontró la descarga.")
            val status = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            val total = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
            val downloaded = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
            if (total > 0) onProgress(((downloaded * 100) / total).toInt().coerceIn(0, 100))
            when (status) {
                DownloadManager.STATUS_SUCCESSFUL -> return@withContext manager.getUriForDownloadedFile(id)
                    ?: throw IllegalStateException("Android no pudo abrir el APK descargado.")
                DownloadManager.STATUS_FAILED -> {
                    val reason = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                    throw IllegalStateException("La descarga falló (código $reason).")
                }
            }
        }
        delay(500)
    }
    @Suppress("UNREACHABLE_CODE")
    throw IllegalStateException("Descarga interrumpida.")
}

private fun openAndroidInstaller(context: Context, uri: Uri) {
    if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
        val settings = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(settings)
        return
    }
    val install = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, "application/vnd.android.package-archive")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(install)
}
