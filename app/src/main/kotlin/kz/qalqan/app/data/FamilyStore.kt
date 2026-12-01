package kz.qalqan.app.data

import android.content.Context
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

data class Relative(val name: String, val phone: String)

/** Trusted relatives, stored only on this phone. */
class FamilyStore(context: Context, private val scope: CoroutineScope) {

    private val file = File(context.filesDir, "family.json")
    private val _people = MutableStateFlow<List<Relative>>(emptyList())
    val people: StateFlow<List<Relative>> = _people

    /** Completes once the saved file has been read. Nothing is written before that. */
    private val ready = CompletableDeferred<Unit>()
    private val lock = Mutex()

    init {
        scope.launch(Dispatchers.IO) {
            try {
                val loaded = if (!file.exists()) emptyList() else runCatching {
                    val a = JSONArray(file.readText())
                    (0 until a.length()).map { a.getJSONObject(it).let { o -> Relative(o.getString("name"), o.getString("phone")) } }
                }.getOrDefault(emptyList())
                _people.update { (loaded + it).distinct() }
            } finally {
                ready.complete(Unit)
            }
        }
    }

    fun add(r: Relative) {
        _people.update { if (r in it) it else it + r }
        persist()
    }

    fun remove(r: Relative) {
        _people.update { it - r }
        persist()
    }

    private fun persist() {
        scope.launch(Dispatchers.IO) {
            ready.await()
            lock.withLock {
                val tmp = File(file.parentFile, "family.json.tmp")
                tmp.writeText(JSONArray().apply {
                    _people.value.forEach { put(JSONObject().put("name", it.name).put("phone", it.phone)) }
                }.toString())
                tmp.renameTo(file)
            }
        }
    }
}
