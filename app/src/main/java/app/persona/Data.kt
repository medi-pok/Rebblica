package app.persona

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Persona(val id: Long, val name: String, val persona: String)
data class Msg(val id: Long, val personaId: Long, val role: String, val text: String)

object Store {
    private fun file(ctx: Context) = File(ctx.filesDir, "data.json")

    fun read(ctx: Context): Pair<List<Persona>, List<Msg>> {
        val f = file(ctx)
        if (!f.exists()) return emptyList<Persona>() to emptyList()
        return try {
            val o = JSONObject(f.readText())
            val ps = o.getJSONArray("p").let { a -> (0 until a.length()).map { a.getJSONObject(it) }.map { Persona(it.getLong("id"), it.getString("n"), it.getString("d")) } }
            val ms = o.getJSONArray("m").let { a -> (0 until a.length()).map { a.getJSONObject(it) }.map { Msg(it.getLong("id"), it.getLong("p"), it.getString("r"), it.getString("t")) } }
            ps to ms
        } catch (e: Exception) { emptyList<Persona>() to emptyList() }
    }

    fun write(ctx: Context, ps: List<Persona>, ms: List<Msg>) {
        val o = JSONObject()
        o.put("p", JSONArray().apply { ps.forEach { put(JSONObject().put("id", it.id).put("n", it.name).put("d", it.persona)) } })
        o.put("m", JSONArray().apply { ms.forEach { put(JSONObject().put("id", it.id).put("p", it.personaId).put("r", it.role).put("t", it.text)) } })
        file(ctx).writeText(o.toString())
    }
}
