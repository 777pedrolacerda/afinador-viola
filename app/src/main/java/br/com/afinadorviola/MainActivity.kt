package br.com.afinadorviola

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.repeatOnLifecycle
import br.com.afinadorviola.audio.MicrophoneCapture
import br.com.afinadorviola.dsp.GuitarString
import br.com.afinadorviola.ui.AfinadorTheme
import br.com.afinadorviola.ui.MicStatus
import br.com.afinadorviola.ui.TunerScreen
import java.io.IOException
import kotlinx.coroutines.flow.catch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val transparent = android.graphics.Color.TRANSPARENT
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(transparent),
            navigationBarStyle = SystemBarStyle.dark(transparent),
        )
        val microphone = MicrophoneCapture(applicationContext)
        setContent { AfinadorTheme { Tuner(microphone) } }
    }

    @Composable
    private fun Tuner(microphone: MicrophoneCapture) {
        var permissionGranted by remember { mutableStateOf(hasMicrophonePermission()) }
        var permissionDenied by rememberSaveable { mutableStateOf(false) }
        var permissionBlocked by rememberSaveable { mutableStateOf(false) }
        var wantsToListen by rememberSaveable { mutableStateOf(false) }
        var selectedString by rememberSaveable { mutableStateOf<GuitarString?>(null) }
        var attempt by remember { mutableIntStateOf(0) }
        var capture by remember(permissionGranted, wantsToListen, attempt) {
            mutableStateOf<Capture>(Capture.Idle)
        }

        val permissionRequest = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { granted ->
            permissionGranted = granted
            permissionDenied = !granted
            permissionBlocked = !granted &&
                !shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)
        }

        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            permissionGranted = hasMicrophonePermission()
            if (permissionGranted) {
                permissionDenied = false
                permissionBlocked = false
            }
        }

        LaunchedEffect(permissionGranted, wantsToListen, attempt) {
            if (!permissionGranted || !wantsToListen) return@LaunchedEffect

            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                capture = Capture.Listening(null)
                try {
                    microphone.frequencies()
                        .catch { error ->
                            when (error) {
                                is SecurityException,
                                is IllegalStateException,
                                is IllegalArgumentException,
                                is UnsupportedOperationException,
                                is IOException -> capture = Capture.Failed
                                else -> throw error
                            }
                        }
                        .collect { capture = Capture.Listening(it) }
                } finally {
                    if (capture is Capture.Listening) capture = Capture.Idle
                }
            }
        }

        val status = when {
            !permissionGranted && permissionBlocked -> MicStatus.PERMISSION_BLOCKED
            !permissionGranted && permissionDenied -> MicStatus.PERMISSION_DENIED
            capture is Capture.Failed -> MicStatus.ERROR
            capture is Capture.Listening -> MicStatus.LISTENING
            else -> MicStatus.IDLE
        }

        TunerScreen(
            selectedString = selectedString,
            onSelectString = { selectedString = it },
            frequency = (capture as? Capture.Listening)?.frequency,
            status = status,
            onToggleListening = {
                when (status) {
                    MicStatus.LISTENING -> wantsToListen = false
                    MicStatus.ERROR -> attempt++
                    MicStatus.PERMISSION_BLOCKED -> {
                        wantsToListen = true
                        startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", packageName, null),
                            ),
                        )
                    }
                    else -> {
                        wantsToListen = true
                        if (!permissionGranted) {
                            permissionRequest.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                }
            },
        )
    }

    private fun hasMicrophonePermission(): Boolean =
        checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private sealed interface Capture {
        data object Idle : Capture
        data class Listening(val frequency: Double?) : Capture
        data object Failed : Capture
    }
}
