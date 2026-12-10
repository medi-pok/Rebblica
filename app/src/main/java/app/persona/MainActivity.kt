package app.persona

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { App() } } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(vm: ChatVM = viewModel()) {
    val ctx = LocalContext.current
    val speaker = remember { Speaker(ctx) }
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    val personas by vm.personas.collectAsState()
    val sel by vm.selectedId.collectAsState()
    val msgs by vm.messages.collectAsState()
    val streaming by vm.streaming.collectAsState()
    val busy by vm.busy.collectAsState()
    var input by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf(false) }
    val models by vm.models.collectAsState()
    val att by vm.attachment.collectAsState()
    val notice by vm.notice.collectAsState()
    val pickModel = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { u -> if (u != null) vm.importModel(u) }
    val pickFile = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { u -> if (u != null) vm.attach(u) }
    val current = personas.firstOrNull { it.id == sel }

    Column(Modifier.fillMaxSize().systemBarsPadding().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                TextButton(onClick = { menu = true }) { Text(current?.name ?: "...") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    personas.forEach { p ->
                        DropdownMenuItem(text = { Text(p.name) }, onClick = { vm.select(p.id); menu = false })
                    }
                }
            }
            TextButton(onClick = { dialog = true }) { Text("New") }
            TextButton(onClick = { vm.clear() }) { Text("Clear") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { pickModel.launch(arrayOf("*/*")) }) { Text("Import model") }
            TextButton(onClick = { pickFile.launch(arrayOf("text/*")) }) { Text("Attach text") }
            Text(if (models.isEmpty()) "No model" else "Models: ${models.size}", style = MaterialTheme.typography.labelSmall)
        }
        if (notice.isNotEmpty()) Text(notice, style = MaterialTheme.typography.labelSmall)
        if (att != null) TextButton(onClick = { vm.clearAttachment() }) { Text("Remove ${att?.first}") }
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            items(msgs) { m ->
                Column(Modifier.padding(vertical = 4.dp)) {
                    Text(if (m.role == "user") "You" else (current?.name ?: "AI"), style = MaterialTheme.typography.labelSmall)
                    Text(m.text)
                    if (m.role != "user") TextButton(onClick = { speaker.speak(m.text) }) { Text("Read aloud") }
                }
            }
            if (streaming.isNotEmpty()) item { Text(streaming) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(input, { input = it }, Modifier.weight(1f), placeholder = { Text("Message") })
            Spacer(Modifier.width(8.dp))
            if (busy) Button(onClick = { vm.stop() }) { Text("Stop") }
            else Button(onClick = { vm.send(input); input = "" }) { Text("Send") }
        }
    }

    if (dialog) {
        var n by remember { mutableStateOf("") }
        var d by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { dialog = false },
            confirmButton = { TextButton(onClick = { vm.addPersona(n, d); dialog = false }) { Text("Create") } },
            dismissButton = { TextButton(onClick = { dialog = false }) { Text("Cancel") } },
            title = { Text("New persona") },
            text = {
                Column {
                    OutlinedTextField(n, { n = it }, label = { Text("Name") })
                    OutlinedTextField(d, { d = it }, label = { Text("Personality") })
                }
            }
        )
    }
}
