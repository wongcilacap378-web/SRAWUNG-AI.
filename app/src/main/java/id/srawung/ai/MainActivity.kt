package id.srawung.ai

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import androidx.core.content.FileProvider
import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.io.File
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var recording by mutableStateOf(false)
    private var status by mutableStateOf("Siap memulai rapat")
    private var recordings by mutableStateOf(listOf<File>())
    private var playingFile by mutableStateOf<String?>(null)
    private var player: MediaPlayer? = null

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                if (startRecordingService()) {
                    recording = true
                    status = "Sedang merekam"
                } else status = "Gagal memulai rekaman. Periksa izin mikrofon."
            } else status = "Izin mikrofon belum diberikan"
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        refreshArchive()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Color(0xFF087F5B),
                secondary = Color(0xFF20A67A),
                background = Color(0xFFF5F8F6)
            )) {
                Surface(Modifier.fillMaxSize(), color = Color(0xFFF5F8F6)) {
                    Column(Modifier.fillMaxSize().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(Modifier.height(20.dp))
                        Text("SRAWUNG AI", style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold, color = Color(0xFF087F5B))
                        Text("Asisten Rapat Cerdas", color = Color(0xFF63736B))
                        Spacer(Modifier.height(24.dp))
                        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Column(Modifier.padding(20.dp)) {
                                Text("Rekaman baru", style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(8.dp))
                                Text("Audio disimpan secara lokal di perangkat ini.",
                                    color = Color(0xFF63736B))
                                Spacer(Modifier.height(18.dp))
                                Button(onClick = {
                                    if (!recording) {
                                        if (ContextCompat.checkSelfPermission(
                                            this@MainActivity, Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED) {
                                            if (startRecordingService()) {
                                                recording = true
                                                status = "Sedang merekam"
                                            } else status = "Gagal memulai rekaman"
                                        } else {
                                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            status = "Izinkan mikrofon untuk mulai merekam"
                                        }
                                    } else {
                                        stopRecordingService()
                                        recording = false
                                        status = "Rekaman dihentikan"
                                        refreshArchive()
                                    }
                                }, Modifier.fillMaxWidth().height(54.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (recording) Color(0xFFB42318) else Color(0xFF087F5B)
                                    )) {
                                    Icon(if (recording) Icons.Default.Stop else Icons.Default.Mic,
                                        contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (recording) "HENTIKAN REKAMAN" else "MULAI REKAMAN")
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(status, color = Color(0xFF087F5B),
                                    fontWeight = FontWeight.Medium)
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Arsip rekaman", style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { refreshArchive() }) { Text("Muat ulang") }
                        }
                        if (recordings.isEmpty()) {
                            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                                containerColor = Color.White)) {
                                Text("Belum ada rekaman tersimpan.", Modifier.padding(18.dp),
                                    color = Color(0xFF63736B))
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth().weight(1f)) {
                                items(recordings, key = { it.absolutePath }) { file ->
                                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                                        containerColor = Color.White)) {
                                        Row(Modifier.fillMaxWidth().padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(file.name, fontWeight = FontWeight.SemiBold)
                                                Text(formatSize(file.length()),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color(0xFF63736B))
                                            }
                                            IconButton(onClick = { shareRecording(file) }) {
                                                Icon(Icons.Default.Share, contentDescription = "Bagikan")
                                            }
                                            IconButton(onClick = { playRecording(file) }) {
                                                Icon(Icons.Default.PlayArrow, contentDescription = "Putar")
                                            }
                                            IconButton(onClick = { deleteRecording(file) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Hapus",
                                                    tint = Color(0xFFB42318))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (playingFile != null) {
                            Text("Memutar: ${File(playingFile!!).name}",
                                style = MaterialTheme.typography.bodySmall, color = Color(0xFF087F5B))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Versi uji coba 0.2.0 • Arsip tersimpan lokal",
                            style = MaterialTheme.typography.bodySmall, color = Color(0xFF87938D))
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshArchive()
    }

    private fun refreshArchive() {
        val dir = File(filesDir, "recordings")
        recordings = dir.listFiles()?.filter { it.isFile && it.extension.lowercase() == "m4a" }
            ?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    private fun playRecording(file: File) {
        try {
            player?.release()
            player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    playingFile = null
                    it.release()
                    player = null
                }
                setOnErrorListener { mp, _, _ ->
                    playingFile = null
                    mp.release()
                    player = null
                    true
                }
                setOnPreparedListener { it.start(); playingFile = file.absolutePath }
                prepareAsync()
            }
        } catch (_: Exception) {
            status = "Rekaman tidak dapat diputar"
        }
    }

    private fun shareRecording(file: File) {
        try {
            val uri: Uri = FileProvider.getUriForFile(this, packageName + ".fileprovider", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "audio/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(send, "Bagikan rekaman"))
        } catch (_: Exception) {
            status = "Rekaman tidak dapat dibagikan"
        }
    }

    private fun deleteRecording(file: File) {
        if (playingFile == file.absolutePath) {
            player?.release()
            player = null
            playingFile = null
        }
        file.delete()
        refreshArchive()
    }

    private fun formatSize(bytes: Long): String =
        if (bytes < 1024 * 1024) "${bytes / 1024} KB"
        else String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))

    private fun startRecordingService(): Boolean = try {
        val intent = Intent(this, RecordingService::class.java)
            .setAction(RecordingService.ACTION_START)
        ContextCompat.startForegroundService(this, intent)
        true
    } catch (_: Exception) { false }

    private fun stopRecordingService() {
        val intent = Intent(this, RecordingService::class.java)
            .setAction(RecordingService.ACTION_STOP)
        startService(intent)
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }
}
