package local.budscope

import android.media.*
import android.os.*
import kotlin.math.*

/** A soft click in the buds for each gesture that counts: one for a double tap, two for a triple. */
object Click {
    private const val RATE = 48_000
    private const val LOUD = 0.3        // share of full volume. It also follows the media volume
    private const val GAP = 0.16        // seconds between two clicks

    fun play(audio: AudioManager, times: Int) {
        // With nothing playing, the first moment is lost while the buds' audio wakes up.
        val lead = if (audio.isMusicActive) 0.0 else 0.4
        val pcm = ShortArray(((lead + times * GAP + 0.1) * RATE).toInt())
        for (n in 0 until times) {
            val from = ((lead + n * GAP) * RATE).toInt()
            for (i in 0 until RATE * 6 / 100) {
                val t = i.toDouble() / RATE
                pcm[from + i] = (Short.MAX_VALUE * LOUD * min(1.0, t / 0.002) * exp(-t / 0.012) * sin(2 * PI * 900 * t)).toInt().toShort()
            }
        }
        // Doesn't ask for audio focus, so music isn't paused or turned down.
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(pcm.size * 2).build()
        track.write(pcm, 0, pcm.size)
        track.play()
        Handler(Looper.getMainLooper()).postDelayed({ track.release() }, 3_000)
    }
}
