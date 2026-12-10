package app.persona

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

object ModelStore {
    fun dir(ctx: Context) = File(ctx.filesDir, "models").apply { mkdirs() }

    fun list(ctx: Context): List<String> =
        dir(ctx).listFiles()?.map { it.name }?.sorted() ?: emptyList()

    private fun nameOf(ctx: Context, uri: Uri): String {
        var n = "file"
        ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (i >= 0 && c.moveToFirst()) n = c.getString(i) ?: n
        }
        return File(n).name
    }

    fun import(ctx: Context, uri: Uri): String {
        val name = nameOf(ctx, uri)
        require(name.endsWith(".gguf", true)) { "Pick a .gguf file" }
        val input = ctx.contentResolver.openInputStream(uri) ?: error("Cannot open file")
        input.use { i -> File(dir(ctx), name).outputStream().use { o -> i.copyTo(o) } }
        return name
    }

    fun readText(ctx: Context, uri: Uri): Pair<String, String> {
        val name = nameOf(ctx, uri)
        val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("Cannot open file")
        return name to text.take(20000)
    }
}
