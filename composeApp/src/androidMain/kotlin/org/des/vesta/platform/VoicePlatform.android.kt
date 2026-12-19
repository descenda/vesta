package org.des.vesta.platform

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaDataSource
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.des.vesta.util.MAX_VOICE_RECORDING_MS
import org.des.vesta.util.buildPcmWav
import org.des.vesta.util.parseWavDurationMs
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.max

private const val VOICE_SAMPLE_RATE = 16_000

@SuppressLint("MissingPermission")
private class AndroidVoiceRecorderController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onRecorded: (ByteArray) -> Unit,
    private val onPermissionDenied: () -> Unit,
    private val onError: () -> Unit
) : VoiceRecorderController {
    private val _isRecording = mutableStateOf(false)
    override val isRecording: State<Boolean> = _isRecording

    private var recordJob: Job? = null
    private val stopRequested = AtomicBoolean(false)
    private val cancelRequested = AtomicBoolean(false)
    private var waitingForPermission = false

    var requestPermission: () -> Unit = {}

    override fun start() {
        if (_isRecording.value || recordJob?.isActive == true) return
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            waitingForPermission = true
            requestPermission()
            return
        }
        beginRecording()
    }

    fun onPermissionResult(granted: Boolean) {
        if (!waitingForPermission) return
        waitingForPermission = false
        if (granted) beginRecording() else onPermissionDenied()
    }

    private fun beginRecording() {
        if (_isRecording.value || recordJob?.isActive == true) return
        stopRequested.set(false)
        cancelRequested.set(false)
        _isRecording.value = true
        recordJob = scope.launch {
            var failed = false
            var wav: ByteArray? = null
            withContext(ioDispatcher) {
                val pcm = runCatching { capturePcm() }.getOrNull()
                if (pcm == null || pcm.isEmpty()) {
                    failed = true
                } else {
                    wav = runCatching { buildPcmWav(pcm, VOICE_SAMPLE_RATE, 1, 16) }.getOrNull()
                    if (wav == null) failed = true
                }
            }
            _isRecording.value = false
            val wasCancelled = cancelRequested.get()
            if (wasCancelled) return@launch
            if (failed) {
                onError()
            } else {
                val bytes = wav
                if (bytes != null) onRecorded(bytes) else onError()
            }
        }
    }

    private fun capturePcm(): ByteArray? {
        val minBuffer = AudioRecord.getMinBufferSize(
            VOICE_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuffer <= 0) return null
        val bufferSize = max(minBuffer, VOICE_SAMPLE_RATE / 5 * 2)
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(VOICE_SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
            .build()
        val audioRecord = runCatching {
            AudioRecord.Builder()
                .setAudioSource(MediaRecorder.AudioSource.MIC)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferSize)
                .build()
        }.getOrNull() ?: return null
        if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            audioRecord.release()
            return null
        }

        val maxPcmBytes =
            (VOICE_SAMPLE_RATE.toLong() * 2L * MAX_VOICE_RECORDING_MS / 1000L).toInt()
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        return try {
            audioRecord.startRecording()
            while (!stopRequested.get()) {
                val read = audioRecord.read(buffer, 0, buffer.size)
                if (read > 0) {
                    out.write(buffer, 0, read)
                    if (out.size() >= maxPcmBytes) break
                } else if (read < 0) {
                    return null
                }
            }
            runCatching { audioRecord.stop() }
            if (out.size() <= 0) null else out.toByteArray()
        } catch (e: Exception) {
            null
        } finally {
            runCatching { audioRecord.release() }
        }
    }

    override fun stop() {
        if (!_isRecording.value) return
        stopRequested.set(true)
    }

    override fun cancel() {
        if (!_isRecording.value) return
        cancelRequested.set(true)
        stopRequested.set(true)
    }
}

@Composable
actual fun rememberVoiceRecorderController(
    onRecorded: (ByteArray) -> Unit,
    onPermissionDenied: () -> Unit,
    onError: () -> Unit
): VoiceRecorderController {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val latestOnRecorded = rememberUpdatedState(onRecorded)
    val latestOnPermissionDenied = rememberUpdatedState(onPermissionDenied)
    val latestOnError = rememberUpdatedState(onError)
    val controllerHolder = remember { mutableStateOf<AndroidVoiceRecorderController?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        controllerHolder.value?.onPermissionResult(granted)
    }

    val controller = remember(context, scope) {
        AndroidVoiceRecorderController(
            context = context,
            scope = scope,
            onRecorded = { latestOnRecorded.value(it) },
            onPermissionDenied = { latestOnPermissionDenied.value() },
            onError = { latestOnError.value() }
        )
    }
    controller.requestPermission = {
        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
    controllerHolder.value = controller

    DisposableEffect(controller) {
        onDispose { controller.cancel() }
    }
    return controller
}

private class ByteArrayMediaDataSource(private val bytes: ByteArray) : MediaDataSource() {
    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
        if (position < 0L || position >= bytes.size.toLong()) return -1
        val remaining = bytes.size.toLong() - position
        val count = minOf(size.toLong(), remaining).toInt()
        if (count <= 0) return 0
        System.arraycopy(bytes, position.toInt(), buffer, offset, count)
        return count
    }

    override fun getSize(): Long = bytes.size.toLong()

    override fun close() = Unit
}

private class AndroidVoicePlayer : VoicePlayer {
    private val handler = Handler(Looper.getMainLooper())

    private val _activeId = mutableStateOf<String?>(null)
    private val _isPlaying = mutableStateOf(false)
    private val _positionMs = mutableStateOf(0L)
    private val _durationMs = mutableStateOf(0L)
    private val _errorCounter = mutableStateOf(0)
    private val _failedId = mutableStateOf<String?>(null)

    override val activeId: State<String?> = _activeId
    override val isPlaying: State<Boolean> = _isPlaying
    override val positionMs: State<Long> = _positionMs
    override val durationMs: State<Long> = _durationMs
    override val errorCounter: State<Int> = _errorCounter
    override val failedId: State<String?> = _failedId

    private var player: MediaPlayer? = null
    private var currentId: String? = null
    private var pollGeneration = 0

    override fun toggle(messageId: String, wavBytes: ByteArray) {
        if (currentId == messageId && player != null) {
            val mp = player ?: return
            if (_isPlaying.value) {
                runCatching { mp.pause() }
                _isPlaying.value = false
                stopPolling()
            } else {
                val started = runCatching { mp.start() }.isSuccess
                if (started) {
                    _isPlaying.value = true
                    startPolling()
                } else {
                    fail(messageId)
                }
            }
            return
        }

        releasePlayerInternal()
        currentId = messageId
        _activeId.value = messageId
        _isPlaying.value = false
        _positionMs.value = 0L
        _durationMs.value = parseWavDurationMs(wavBytes)
        val mp = MediaPlayer()
        player = mp
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(ByteArrayMediaDataSource(wavBytes))
            mp.setOnCompletionListener {
                if (currentId == messageId) finish(messageId)
            }
            mp.setOnErrorListener { _, _, _ ->
                if (currentId == messageId) fail(messageId)
                true
            }
            mp.prepare()
            val fallbackDuration = parseWavDurationMs(wavBytes)
            val playerDuration = runCatching { mp.duration.toLong() }.getOrDefault(0L)
            _durationMs.value =
                if (playerDuration > 0L) playerDuration else fallbackDuration
            mp.start()
            _isPlaying.value = true
            startPolling()
        } catch (e: Exception) {
            fail(messageId)
        }
    }

    private fun startPolling() {
        stopPolling()
        val generation = pollGeneration
        val runnable = object : Runnable {
            override fun run() {
                if (generation != pollGeneration) return
                val mp = player ?: return
                if (!_isPlaying.value) return
                val position = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                _positionMs.value = position.coerceAtLeast(0L)
                handler.postDelayed(this, 100L)
            }
        }
        handler.postDelayed(runnable, 100L)
    }

    private fun stopPolling() {
        pollGeneration++
    }

    private fun resetState() {
        _activeId.value = null
        _isPlaying.value = false
        _positionMs.value = 0L
        _durationMs.value = 0L
    }

    private fun releasePlayerInternal() {
        stopPolling()
        val mp = player
        player = null
        if (mp != null) {
            runCatching { mp.setOnCompletionListener(null) }
            runCatching { mp.setOnErrorListener(null) }
            runCatching { mp.stop() }
            runCatching { mp.release() }
        }
        currentId = null
    }

    private fun finish(messageId: String) {
        if (currentId != messageId) return
        releasePlayerInternal()
        resetState()
    }

    private fun fail(messageId: String) {
        releasePlayerInternal()
        resetState()
        _failedId.value = messageId
        _errorCounter.value = _errorCounter.value + 1
    }

    override fun stop() {
        releasePlayerInternal()
        resetState()
    }
}

actual fun createVoicePlayer(): VoicePlayer = AndroidVoicePlayer()
