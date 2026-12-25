package com.pomodoro.paper.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.pomodoro.paper.domain.ALERT_SOUNDS
import com.pomodoro.paper.domain.SOUNDS
import com.pomodoro.paper.domain.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * 环境音与提示音引擎：MediaPlayer 多轨循环 + 独立音量 + 淡入淡出 + 音频焦点 + 拔耳机暂停。
 */
class AudioEngine(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val players = LinkedHashMap<String, MediaPlayer>()
    private val volumes = mutableMapOf<String, Float>()
    private val curVols = mutableMapOf<String, Float>()
    private val fadeJobs = mutableMapOf<String, Job>()

    private var previewPlayer: MediaPlayer? = null
    private var alertPlayer: MediaPlayer? = null
    private var ringtone: Ringtone? = null
    private var alertStopJob: Job? = null

    private var focusRequest: AudioFocusRequest? = null
    private var hasFocus = false
    private var playing = false
    private var interrupted = false

    var onInterrupted: (() -> Unit)? = null
    var onResumed: (() -> Unit)? = null
    var onNoisy: (() -> Unit)? = null

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY && playing) {
                pause()
                onNoisy?.invoke()
            }
        }
    }
    private var receiverRegistered = false

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasFocus = false
                if (playing) {
                    interrupted = true
                    pauseInternal()
                    onInterrupted?.invoke()
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasFocus = true
                if (interrupted) {
                    interrupted = false
                    resumeInternal()
                    onResumed?.invoke()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                players.values.forEach { it.setVolume(0.2f, 0.2f) }
            }
        }
    }

    private val mediaAttrs: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private fun requestFocus(): Boolean {
        val attrs = mediaAttrs
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attrs)
            .setAcceptsDelayedFocusGain(false)
            .setOnAudioFocusChangeListener(focusListener)
            .build()
        focusRequest = req
        val result = audioManager.requestAudioFocus(req)
        hasFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasFocus
    }

    private fun abandonFocus() {
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        focusRequest = null
        hasFocus = false
    }

    private fun registerNoisy() {
        if (!receiverRegistered) {
            val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            if (Build.VERSION.SDK_INT >= 33) {
                context.registerReceiver(noisyReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(noisyReceiver, filter)
            }
            receiverRegistered = true
        }
    }

    private fun unregisterNoisy() {
        if (receiverRegistered) {
            try {
                context.unregisterReceiver(noisyReceiver)
            } catch (_: Exception) {
            }
            receiverRegistered = false
        }
    }

    /** 开始播放一组音轨（替换当前列表）。 */
    fun playTracks(tracks: List<Track>, fadeInMs: Int = 250) {
        stopAll(fadeMs = 0)
        if (tracks.isEmpty()) return
        requestFocus()
        registerNoisy()
        interrupted = false
        for (t in tracks.take(3)) {
            val def = SOUNDS.firstOrNull { it.id == t.soundId } ?: continue
            val mp = MediaPlayer.create(context, def.rawRes) ?: continue
            mp.setAudioAttributes(mediaAttrs)
            mp.isLooping = true
            val target = (t.volume.coerceIn(0, 100) / 100f)
            mp.setVolume(0f, 0f)
            try {
                mp.start()
            } catch (e: Exception) {
                Log.w(TAG, "start failed ${t.soundId}", e)
                mp.release()
                continue
            }
            players[t.soundId] = mp
            volumes[t.soundId] = target
            curVols[t.soundId] = 0f
            fadeTo(t.soundId, target, fadeInMs)
        }
        playing = players.isNotEmpty()
    }

    fun setVolume(soundId: String, volume: Int) {
        val target = volume.coerceIn(0, 100) / 100f
        volumes[soundId] = target
        if (players.containsKey(soundId)) {
            fadeTo(soundId, target, 80)
        }
    }

    fun removeTrack(soundId: String) {
        val mp = players.remove(soundId) ?: return
        volumes.remove(soundId)
        val startVol = curVols.remove(soundId) ?: 0f
        fadeJobs.remove(soundId)?.cancel()
        scope.launch {
            fadePlayer(mp, startVol, 0f, 250)
            mp.release()
        }
        if (players.isEmpty()) {
            playing = false
            abandonFocus()
            unregisterNoisy()
        }
    }

    fun pause() {
        if (playing) pauseInternal()
    }

    private fun pauseInternal() {
        playing = false
        players.values.forEach {
            try {
                it.pause()
            } catch (_: Exception) {
            }
        }
    }

    fun resume() {
        if (players.isNotEmpty() && !playing) resumeInternal()
    }

    private fun resumeInternal() {
        if (!hasFocus) requestFocus()
        registerNoisy()
        players.values.forEach {
            try {
                it.start()
            } catch (_: Exception) {
            }
        }
        playing = true
    }

    val isPlaying: Boolean get() = playing

    /** 1.5 秒淡出并释放全部音轨。 */
    fun stopAll(fadeMs: Int = 1500) {
        val snapshot = players.entries.map { it.key to it.value }
        val startVols = curVols.toMap()
        players.clear()
        volumes.clear()
        curVols.clear()
        fadeJobs.values.forEach { it.cancel() }
        fadeJobs.clear()
        playing = false
        interrupted = false
        abandonFocus()
        unregisterNoisy()
        if (snapshot.isEmpty()) return
        if (fadeMs <= 0) {
            snapshot.forEach { try { it.second.release() } catch (_: Exception) {} }
            return
        }
        scope.launch {
            val steps = (fadeMs / 50).coerceAtLeast(1)
            for (step in 1..steps) {
                val f = 1f - step.toFloat() / steps
                snapshot.forEach { (id, mp) ->
                    val v = (f * (startVols[id] ?: 0.6f)).coerceIn(0f, 1f)
                    try {
                        mp.setVolume(v, v)
                    } catch (_: Exception) {
                    }
                }
                delay(50)
            }
            snapshot.forEach { try { it.second.release() } catch (_: Exception) {} }
        }
    }

    private fun fadeTo(soundId: String, target: Float, ms: Int) {
        val mp = players[soundId] ?: return
        fadeJobs.remove(soundId)?.cancel()
        val start = curVols[soundId] ?: 0f
        if (ms <= 0) {
            curVols[soundId] = target
            mp.setVolume(target, target)
            return
        }
        fadeJobs[soundId] = scope.launch {
            val steps = (ms / 30).coerceAtLeast(1)
            for (i in 1..steps) {
                val v = (start + (target - start) * i / steps).coerceIn(0f, 1f)
                curVols[soundId] = v
                try {
                    mp.setVolume(v, v)
                } catch (_: Exception) {
                    break
                }
                delay(30)
            }
            curVols[soundId] = target
        }
    }

    private suspend fun fadePlayer(mp: MediaPlayer, from: Float, to: Float, ms: Int) {
        val steps = (ms / 30).coerceAtLeast(1)
        for (i in 1..steps) {
            val v = from + (to - from) * i / steps
            try {
                mp.setVolume(v.coerceIn(0f, 1f), v.coerceIn(0f, 1f))
            } catch (_: Exception) {
                return
            }
            delay(30)
        }
    }

    /** 单轨循环试听（不影响已选列表），一次仅一条。 */
    fun preview(soundId: String, volume: Int = 60) {
        stopPreview()
        val def = SOUNDS.firstOrNull { it.id == soundId } ?: return
        val mp = MediaPlayer.create(context, def.rawRes) ?: return
        mp.setAudioAttributes(mediaAttrs)
        mp.isLooping = true
        val v = volume.coerceIn(0, 100) / 100f
        mp.setVolume(v, v)
        mp.start()
        previewPlayer = mp
    }

    fun stopPreview() {
        previewPlayer?.let {
            try {
                it.stop()
            } catch (_: Exception) {
            }
            it.release()
        }
        previewPlayer = null
    }

    /** 结束提示音：走闹钟音频流、只播一遍；系统铃声最长 10 秒。 */
    fun playAlert(setting: String) {
        stopAlert()
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val builtin = ALERT_SOUNDS.firstOrNull { it.first == setting && it.second != 0 }
        if (builtin != null) {
            val mp = MediaPlayer.create(context, builtin.second) ?: return
            alertPlayer = mp
            mp.setAudioAttributes(attrs)
            mp.setOnCompletionListener { p ->
                if (alertPlayer === p) alertPlayer = null
                p.release()
            }
            try {
                mp.start()
            } catch (e: Exception) {
                Log.w(TAG, "alert start failed", e)
            }
        } else {
            try {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                val rt = RingtoneManager.getRingtone(context, uri)
                rt.audioAttributes = attrs
                rt.play()
                ringtone = rt
                alertStopJob = scope.launch {
                    delay(10_000)
                    stopAlert()
                }
            } catch (e: Exception) {
                Log.w(TAG, "ringtone failed", e)
            }
        }
    }

    fun stopAlert() {
        alertStopJob?.cancel()
        alertStopJob = null
        alertPlayer?.let {
            try {
                it.stop()
            } catch (_: Exception) {
            }
            it.release()
        }
        alertPlayer = null
        ringtone?.let {
            try {
                it.stop()
            } catch (_: Exception) {
            }
        }
        ringtone = null
    }

    /** 试听提示音（设置页选中即试听）。 */
    fun previewAlert(setting: String) {
        playAlert(setting)
    }

    /** 两短一长震动。 */
    fun vibrate() {
        val pattern = longArrayOf(0, 180, 90, 180, 90, 420)
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                @Suppress("DEPRECATION")
                v.vibrate(pattern, -1)
            }
        } catch (_: Exception) {
        }
    }

    fun release() {
        stopAll(fadeMs = 0)
        stopPreview()
        stopAlert()
        unregisterNoisy()
        abandonFocus()
    }

    companion object {
        private const val TAG = "AudioEngine"
    }
}
