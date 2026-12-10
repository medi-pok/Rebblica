package app.persona

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class ChatVM(app: Application) : AndroidViewModel(app) {
    private val engine: Engine = LlamaEngine(app)
    private var job: Job? = null

    val personas = MutableStateFlow<List<Persona>>(emptyList())
    private val all = MutableStateFlow<List<Msg>>(emptyList())
    val selectedId = MutableStateFlow(0L)
    val messages = combine(all, selectedId) { a, id -> a.filter { it.personaId == id } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val streaming = MutableStateFlow("")
    val busy = MutableStateFlow(false)
    val models = MutableStateFlow(ModelStore.list(app))
    val attachment = MutableStateFlow<Pair<String, String>?>(null)
    val notice = MutableStateFlow("")

    init {
        val (p, m) = Store.read(app)
        personas.value = p.ifEmpty { listOf(Persona(1, "Aria", "A friendly assistant.")) }
        all.value = m
        selectedId.value = personas.value.first().id
        save()
    }

    private fun save() { Store.write(getApplication(), personas.value, all.value) }
    private fun nextId() = (all.value.maxOfOrNull { it.id } ?: 0L) + 1

    fun select(id: Long) { stop(); selectedId.value = id }

    fun addPersona(name: String, desc: String) {
        if (name.isBlank()) return
        val id = (personas.value.maxOfOrNull { it.id } ?: 0L) + 1
        personas.value = personas.value + Persona(id, name, desc)
        selectedId.value = id
        save()
    }

    fun clear() { all.value = all.value.filter { it.personaId != selectedId.value }; save() }

    fun importModel(uri: android.net.Uri) {
        viewModelScope.launch {
            notice.value = "Importing model..."
            notice.value = try {
                "Imported " + withContext(Dispatchers.IO) { ModelStore.import(getApplication(), uri) }
            } catch (e: Exception) { "Import failed: ${e.message}" }
            models.value = ModelStore.list(getApplication())
        }
    }

    fun attach(uri: android.net.Uri) {
        viewModelScope.launch {
            try {
                attachment.value = withContext(Dispatchers.IO) { ModelStore.readText(getApplication(), uri) }
                notice.value = "Attached " + attachment.value?.first
            } catch (e: Exception) { notice.value = "Attach failed: ${e.message}" }
        }
    }

    fun clearAttachment() { attachment.value = null }

    fun send(text: String) {
        val id = selectedId.value
        val p = personas.value.firstOrNull { it.id == id } ?: return
        if (busy.value || text.isBlank()) return
        val history = messages.value
        val att = attachment.value
        val full = if (att != null) "[File ${att.first}]\n${att.second}\n\n$text" else text
        val shown = if (att != null) "$text (attached ${att.first})" else text
        attachment.value = null
        job = viewModelScope.launch {
            busy.value = true
            all.value = all.value + Msg(nextId(), id, "user", shown)
            val sb = StringBuilder()
            try {
                engine.reply(p.persona, history, full).collect { sb.append(it); streaming.value = sb.toString() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notice.value = "Error: ${e.message}"
            } finally {
                withContext(NonCancellable) {
                    if (sb.isNotEmpty()) all.value = all.value + Msg(nextId(), id, "assistant", sb.toString().trim())
                    save()
                    streaming.value = ""
                    busy.value = false
                }
            }
        }
    }

    fun stop() { job?.cancel() }
}
