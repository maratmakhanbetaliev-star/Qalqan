package kz.qalqan.app.data

import android.content.Context
import kz.qalqan.engine.Channel
import kz.qalqan.engine.FraudType
import kz.qalqan.engine.Level
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** One warning Qalqan raised. Only risky items are kept; safe messages are never stored. */
data class Event(
    val id: Long,
    val time: Long,
    val channel: Channel,
    val source: String,
    val sender: String,
    val text: String,
    val score: Int,
    val type: FraudType?,
    val link: String?,
    val falsePositive: Boolean = false,
) {
    val level: Level get() = Level.of(score)
}

/** Warning history in a private file on the phone (excluded from backups). */
class HistoryStore(context: Context, private val scope: CoroutineScope) {

    private val file = File(context.filesDir, "history.json")
    private val lock = Mutex()
    private val _events = MutableStateFlow<List<Event>>(emptyList())
    val events: StateFlow<List<Event>> = _events

    /** Completes once the saved file has been read. Nothing is written before that. */
    private val ready = CompletableDeferred<Unit>()

    init {
        scope.launch(Dispatchers.IO) {
            try {
                val loaded = if (file.exists()) runCatching { parse(file.readText()) }.getOrDefault(emptyList()) else emptyList()
                _events.update { (it + loaded).distinctBy { e -> e.id }.sortedByDescending { e -> e.time }.take(MAX) }
            } finally {
                ready.complete(Unit)
            }
        }
    }

    fun get(id: Long): Event? = _events.value.firstOrNull { it.id == id }

    fun add(e: Event): Event {
        _events.update { (listOf(e) + it).take(MAX) }
        persist()
        return e
    }

    fun markFalse(id: Long) {
        _events.update { list -> list.map { if (it.id == id) it.copy(falsePositive = true) else it } }
        persist()
    }

    fun clear() {
        _events.value = emptyList()
        persist()
    }

    private fun persist() {
        scope.launch(Dispatchers.IO) {
            // A warning raised in a cold process must not overwrite the history
            // that has not been read yet.
            ready.await()
            lock.withLock {
                val tmp = File(file.parentFile, "history.json.tmp")
                tmp.writeText(serialize(_events.value))
                tmp.renameTo(file)
            }
        }
    }

    private fun serialize(list: List<Event>): String = JSONArray().apply {
        list.forEach { e ->
            put(JSONObject().apply {
                put("id", e.id); put("time", e.time); put("channel", e.channel.name)
                put("source", e.source); put("sender", e.sender); put("text", e.text)
                put("score", e.score); put("type", e.type?.name ?: ""); put("link", e.link ?: "")
                put("fp", e.falsePositive)
            })
        }
    }.toString()

    private fun parse(s: String): List<Event> {
        val a = JSONArray(s)
        return (0 until a.length()).mapNotNull { i ->
            val o = a.getJSONObject(i)
            runCatching {
                Event(
                    id = o.getLong("id"), time = o.getLong("time"),
                    channel = Channel.valueOf(o.getString("channel")),
                    source = o.optString("source"), sender = o.optString("sender"), text = o.optString("text"),
                    score = o.getInt("score"),
                    type = o.optString("type").takeIf { it.isNotEmpty() }?.let { FraudType.valueOf(it) },
                    link = o.optString("link").takeIf { it.isNotEmpty() },
                    falsePositive = o.optBoolean("fp"),
                )
            }.getOrNull()
        }
    }

    companion object { const val MAX = 300 }
}
