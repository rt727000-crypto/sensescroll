package com.example.sensescroll

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {

    private var speechRecognizer: SpeechRecognizer? = null

    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        permissionsLauncher.launch(
            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        )

        setContent {
            var activeMode by remember { mutableStateOf(ControlEngine.mode) }
            var autoDown by remember { mutableStateOf(ControlEngine.autoDownOnNeutralEye) }
            var lastEvent by remember { mutableStateOf(ControlEngine.lastEventText) }

            fun refresh() {
                activeMode = ControlEngine.mode
                lastEvent = ControlEngine.lastEventText
            }

            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("SenseScroll", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Samsung Galaxy S26 Ultra · Глаза / Рука / Голос",
                            style = MaterialTheme.typography.bodySmall
                        )

                        Card(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Статус: $lastEvent",
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ControlMode.entries.forEach { mode ->
                                Button(
                                    onClick = {
                                        ControlEngine.mode = mode
                                        ControlEngine.lastEventText = "Режим: ${mode.title}"
                                        refresh()
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (activeMode == mode)
                                            MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ) {
                                    Text(mode.title)
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Switch(
                                checked = autoDown,
                                onCheckedChange = {
                                    autoDown = it
                                    ControlEngine.autoDownOnNeutralEye = it
                                }
                            )
                            Text("Плавный скролл вниз при спокойном взгляде")
                        }

                        Button(
                            onClick = { startVoiceListening { refresh() } },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Слушать голос (вниз / вверх / в конец / в начало)")
                        }

                        Button(
                            onClick = {
                                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("1. Включить AccessibilityService")
                        }

                        Button(
                            onClick = {
                                startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:$packageName")
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("2. Разрешить показ поверх других окон")
                        }
                    }
                }
            }
        }
    }

    private fun startVoiceListening(onUpdate: () -> Unit) {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            ControlEngine.lastEventText = "Голос недоступен на устройстве"
            onUpdate()
            return
        }
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    ControlEngine.lastEventText = "Слушаю команду (RU)..."
                    onUpdate()
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) {
                    ControlEngine.lastEventText = "Ошибка микрофона ($error)"
                    onUpdate()
                }
                override fun onResults(results: Bundle?) {
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    ControlEngine.onVoiceCommand(spoken)
                    onUpdate()
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            }
            startListening(intent)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        speechRecognizer?.destroy()
    }
}
