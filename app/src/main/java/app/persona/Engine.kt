package app.persona

import android.content.Context
import com.arm.aichat.AiChat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import java.io.File

interface Engine {
    fun reply(system: String, history: List<Msg>, user: String): Flow<String>
}

class EchoEngine : Engine {
    override fun reply(system: String, history: List<Msg>, user: String): Flow<String> = flow {
        for (w in "You said: ${user.take(200)}".split(" ")) { emit("$w "); delay(60) }
    }
}

class LlamaEngine(private val ctx: Context) : Engine {
    private val engine by lazy { AiChat.getInferenceEngine(ctx.applicationContext) }
    private var loadedPath: String? = null

    override fun reply(system: String, history: List<Msg>, user: String): Flow<String> = flow {
        val name = ModelStore.list(ctx).firstOrNull() ?: error("Import a .gguf model first")
        val path = File(ModelStore.dir(ctx), name).absolutePath
        if (loadedPath != path) {
            withContext(Dispatchers.Default) {
                engine.loadModel(path)
                if (system.isNotBlank()) engine.setSystemPrompt(system)
            }
            loadedPath = path
        }
        emitAll(engine.sendUserPrompt(user))
    }
}
