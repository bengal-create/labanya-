package com.labanya.ai

import android.os.Bundle
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray
import org.json.JSONObject

data class ChatLine(val text: String, val fromUser: Boolean)

class ChatMemory(context: Context) : SQLiteOpenHelper(context, "labanya_memory.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE messages (id INTEGER PRIMARY KEY AUTOINCREMENT, body TEXT NOT NULL, from_user INTEGER NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
    fun add(line: ChatLine) {
        writableDatabase.execSQL("INSERT INTO messages(body, from_user) VALUES(?, ?)", arrayOf(line.text, if (line.fromUser) 1 else 0))
    }
    fun all(): List<ChatLine> {
        val result = mutableListOf<ChatLine>()
        readableDatabase.rawQuery("SELECT body, from_user FROM messages ORDER BY id", null).use { c ->
            while (c.moveToNext()) result.add(ChatLine(c.getString(0), c.getInt(1) == 1))
        }
        return result
    }
    fun clear() { writableDatabase.delete("messages", null, null) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("labanya", MODE_PRIVATE)
        val memory = ChatMemory(this)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFFFF78B7),
                background = Color(0xFF171321),
                surface = Color(0xFF241D32)
            )) {
                LabanyaScreen(
                    endpoint = prefs.getString("endpoint", "") ?: "",
                    onEndpointChange = { prefs.edit().putString("endpoint", it).apply() },
                    memory = memory
                )
            }
        }
    }
}

@Composable
fun LabanyaScreen(endpoint: String, onEndpointChange: (String) -> Unit, memory: ChatMemory) {
    var server by remember { mutableStateOf(endpoint) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Set your secure AI backend URL in Settings to connect.") }
    val messages = remember { mutableStateListOf<ChatLine>().also { list ->
        list.addAll(memory.all())
        if (list.isEmpty()) {
            val welcome = ChatLine("হ্যালো! আমি LABANYA. কেমন আছো? আজ কী নিয়ে কথা বলব?", false)
            list.add(welcome); memory.add(welcome)
        }
    } }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().background(Color(0xFF171321)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🌸", fontSize = 30.sp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("LABANYA", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("AI companion • Bengali-first", color = Color(0xFFFFA6CF), fontSize = 12.sp)
            }
            TextButton(onClick = { status = "Set your private HTTPS backend URL below. Chat history is saved on this device." }) {
                Text("Settings")
            }
            TextButton(onClick = { memory.clear(); messages.clear(); val welcome = ChatLine("হ্যালো! আমি LABANYA. কেমন আছো? আজ কী নিয়ে কথা বলব?", false); messages.add(welcome); memory.add(welcome); status = "Chat history cleared." }) {
                Text("Clear")
            }
        }
        Spacer(Modifier.height(12.dp))
        Surface(color = Color(0xFF2A2238), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(12.dp)) {
                Text("Backend URL (HTTPS)", color = Color(0xFFFFB7D8), fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = server,
                    onValueChange = { server = it; onEndpointChange(it) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("https://your-private-server/chat") },
                    singleLine = true
                )
                Text("Your chat history stays in local app storage. Keep your Gemini API key on the backend — never inside the APK.", color = Color.LightGray, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(status, color = Color(0xFFD6CADD), fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(messages) { line ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (line.fromUser) Arrangement.End else Arrangement.Start) {
                    Surface(
                        color = if (line.fromUser) Color(0xFF75436D) else Color(0xFF30283D),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(line.text, Modifier.padding(12.dp).widthIn(max = 290.dp), color = Color.White)
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input, onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("বাংলায় লিখো…") },
                maxLines = 4
            )
            Spacer(Modifier.width(8.dp))
            IconButton(
                enabled = !busy && input.isNotBlank(),
                onClick = {
                    val prompt = input.trim()
                    input = ""
                    val userLine = ChatLine(prompt, true)
                    messages.add(userLine)
                    memory.add(userLine)
                    busy = true
                    scope.launch {
                        val answer = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            callBackend(server, prompt)
                        }
                        val replyLine = ChatLine(answer, false)
                        messages.add(replyLine)
                        memory.add(replyLine)
                        status = if (answer.startsWith("Connection error:")) "Not connected" else "Ready"
                        busy = false
                    }
                }
            ) { Icon(Icons.Default.Send, contentDescription = "Send", tint = Color(0xFFFF8FC5)) }
        }
    }
}

fun callBackend(endpoint: String, prompt: String): String {
    if (!endpoint.startsWith("https://")) return "Connection error: Add your private HTTPS backend URL in Settings first."
    return try {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 30000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
        }
        val body = JSONObject().put("message", prompt).toString()
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
        val response = stream.bufferedReader().use { it.readText() }
        connection.disconnect()
        JSONObject(response).optString("reply", "The server returned no reply.")
    } catch (e: Exception) {
        "Connection error: ${e.message ?: "Could not reach the backend."}"
    }
}
