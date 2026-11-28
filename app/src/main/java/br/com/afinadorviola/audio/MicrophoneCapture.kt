package br.com.afinadorviola.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import br.com.afinadorviola.dsp.PitchStabilizer
import br.com.afinadorviola.dsp.YinPitchDetector
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class MicrophoneCapture(private val context: Context) {
    fun frequencies(): Flow<Double?> = flow {
        session.withLock { capture { emit(it) } }
    }.flowOn(Dispatchers.IO).conflate()

    private suspend fun capture(onFrequency: suspend (Double?) -> Unit) {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            throw SecurityException("Microphone permission is required")
        }

        val minimumBuffer = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL, ENCODING)
        if (minimumBuffer <= 0) throw IOException("Microphone format unavailable")

        val record = AudioRecord.Builder()
            .setAudioSource(MediaRecorder.AudioSource.MIC)
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(ENCODING)
                    .setChannelMask(CHANNEL)
                    .setSampleRate(SAMPLE_RATE)
                    .build(),
            )
            .setBufferSizeInBytes(maxOf(minimumBuffer, FRAME_SIZE * Short.SIZE_BYTES * 2))
            .build()

        try {
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                throw IOException("Could not initialize microphone")
            }
            record.startRecording()
            if (record.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                throw IOException("Could not start microphone")
            }

            val detector = YinPitchDetector(SAMPLE_RATE, FRAME_SIZE)
            val stabilizer = PitchStabilizer()
            val frame = ShortArray(FRAME_SIZE)
            var offset = 0
            while (currentCoroutineContext().isActive) {
                val read = record.read(frame, offset, frame.size - offset, AudioRecord.READ_BLOCKING)
                if (read < 0) throw IOException("Microphone read failed ($read)")
                if (read == 0) {
                    delay(10)
                    continue
                }

                offset += read
                if (offset == frame.size) {
                    onFrequency(stabilizer.update(detector.detect(frame)))
                    frame.copyInto(frame, startIndex = HOP_SIZE)
                    offset = frame.size - HOP_SIZE
                }
            }
        } finally {
            try {
                if (record.recordingState == AudioRecord.RECORDSTATE_RECORDING) record.stop()
            } finally {
                record.release()
            }
        }
    }

    private companion object {
        // A previous session may still be releasing AudioRecord after a quick restart.
        val session = Mutex()

        const val SAMPLE_RATE = 44_100
        const val CHANNEL = AudioFormat.CHANNEL_IN_MONO
        const val ENCODING = AudioFormat.ENCODING_PCM_16BIT
        const val FRAME_SIZE = 4096
        const val HOP_SIZE = 1024
    }
}
