package id.srawung.ai

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var recorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var recording by mutableStateOf(false)
    private var status by mutableStateOf("Siap memulai rapat")
    private var latest by mutableStateOf("Belum ada rekaman")

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                if (startLocalRecording()) {
                    recording = true
                    status = "Sedang merekam"
                } else {
                    status = "Gagal memulai rekaman. Periksa izin mikrofon dan ruang penyimpanan."
                }
            } else {
                status = "Izin mikrofon belum diberikan"
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Color(0xFF087F5B),
                secondary = Color(0xFF20A67A),
                background = Color(0xFFF5F8F6)
            )) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFF5F8F6)) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(Modifier.height(28.dp))
                        Text("SRAWUNG AI", style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold, color = Color(0xFF087F5B))
                        Text("Asisten Rapat Cerdas", color = Color(0xFF63736B))
                        Spacer(Modifier.height(36.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(Modifier.padding(22.dp)) {
                                Text("Rapat baru", style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(8.dp))
                                Text("Rekam pembicaraan rapat. Audio disimpan di perangkat ini.",
                                    color = Color(0xFF63736B))
                                Spacer(Modifier.height(24.dp))
                                Button(
                                    onClick = {
                                        if (!recording) {
                                            if (ContextCompat.checkSelfPermission(
                                                this@MainActivity, Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED) {
                                                if (startLocalRecording()) {
                                                    status = "Sedang merekam"
                                                    recording = true
                                                } else {
                                                    status = "Gagal memulai rekaman. Periksa mikrofon dan penyimpanan."
                                                }
                                            } else {
                                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                status = "Izinkan mikrofon untuk mulai merekam"
                                            }
                                        } else {
                                            stopLocalRecording()
                                            recording = false
                                            status = "Rekaman tersimpan"
                                            latest = recordingFile?.name ?: "Rekaman tersimpan"
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(56.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (recording) Color(0xFFB42318) else Color(0xFF087F5B)
                                    )
                                ) {
                                    Icon(if (recording) Icons.Default.Stop else Icons.Default.Mic,
                                        contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (recording) "HENTIKAN REKAMAN" else "MULAI REKAMAN")
                                }
                                Spacer(Modifier.height(16.dp))
                                Text(status, color = Color(0xFF087F5B), fontWeight = FontWeight.Medium)
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(Modifier.padding(20.dp)) {
                                Text("Arsip rekaman", fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(8.dp))
                                Text(latest, color = Color(0xFF63736B))
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Text("Versi uji coba 0.1.0 • Rekaman tersimpan lokal",
                            style = MaterialTheme.typography.bodySmall, color = Color(0xFF87938D))
                    }
                }
            }
        }
    }

    private fun startLocalRecording(): Boolean {
        return try {
            val dir = File(filesDir, "recordings").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            recordingFile = File(dir, "Rapat_$stamp.m4a")
            recorder = MediaRecorder(this).apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(recordingFile!!.absolutePath)
                prepare()
                start()
            }
            true
        } catch (e: Exception) {
            recorder?.release()
            recorder = null
            recordingFile?.delete()
            recordingFile = null
            false
        }
    }

    private fun stopLocalRecording() {
        try { recorder?.stop() } catch (_: Exception) { }
        recorder?.release()
        recorder = null
        recording = false
    }

    override fun onDestroy() {
        super.onDestroy()
        // Do not silently stop a valid recording here; background recording service
        // will be added and tested in the next development stage.
    }
}
