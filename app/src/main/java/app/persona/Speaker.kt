package app.persona

import android.content.Context
import android.speech.tts.TextToSpeech

class Speaker(ctx: Context) {
    private var ready = false
    private val tts: TextToSpeech = TextToSpeech(ctx.applicationContext) { ready = it == TextToSpeech.SUCCESS }
    fun speak(t: String) { if (ready) tts.speak(t, TextToSpeech.QUEUE_FLUSH, null, "p") }
    fun stop() { tts.stop() }
    fun shutdown() { tts.shutdown() }
}
