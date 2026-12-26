package kz.qalqan.app.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kz.qalqan.app.BuildConfig
import kz.qalqan.app.QalqanApp
import kz.qalqan.engine.Analyzer
import kz.qalqan.engine.FraudType
import kz.qalqan.engine.Keyword
import kz.qalqan.engine.Pattern
import kz.qalqan.engine.PhoneAnalyzer
import kz.qalqan.engine.Rules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * The rules the analysers use: built-in defaults, replaced by a newer
 * rules.json when one has been downloaded. Only the rules file is downloaded;
 * nothing about the user is ever sent.
 */
class RulesRepository(private val context: Context) {

    private val file = File(context.filesDir, "rules.json")

    @Volatile var rules: Rules = load()
        private set

    @Volatile var analyzer: Analyzer = Analyzer(rules)
        private set

    fun phone(userBlocked: Set<String>) = PhoneAnalyzer(rules, userBlocked)

    private fun load(): Rules = runCatching {
        if (file.exists()) parse(file.readText(), Rules.DEFAULT).takeIf { it.version >= Rules.DEFAULT.version } else null
    }.getOrNull() ?: Rules.DEFAULT

    /** Applies a downloaded file if it parses and is newer. Returns true when rules changed. */
    fun apply(json: String): Boolean {
        val next = runCatching { parse(json, Rules.DEFAULT) }.getOrNull() ?: return false
        if (next.version <= rules.version) return false
        file.writeText(json)
        rules = next
        analyzer = Analyzer(next)
        return true
    }

    fun scheduleUpdates() {
        if (BuildConfig.RULES_URL.isBlank()) return
        val req = PeriodicWorkRequestBuilder<RulesUpdateWorker>(1, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("rules", ExistingPeriodicWorkPolicy.KEEP, req)
    }

    companion object {
        /**
         * rules.json: {"version":2,"official":[..],"popular":[..],"brands":[..],"shorteners":[..],
         * "riskyTlds":[..],"blockedNumbers":["+7..."],"keywords":[{"stem":"..","weight":20,"types":["CARD"]}],
         * "patterns":[{"regex":"..","weight":35,"types":["DROPPER"]}]}
         * Any list left out keeps the built-in one.
         */
        fun parse(s: String, base: Rules): Rules {
            val o = JSONObject(s)
            fun set(key: String, def: Set<String>): Set<String> =
                o.optJSONArray(key)?.let { a -> (0 until a.length()).map { a.getString(it).lowercase().trim() }.toSet() } ?: def
            fun types(k: JSONObject): Set<FraudType> {
                val t = k.optJSONArray("types") ?: JSONArray()
                return (0 until t.length()).mapNotNull { runCatching { FraudType.valueOf(t.getString(it)) }.getOrNull() }.toSet()
            }
            val keywords = o.optJSONArray("keywords")?.let { a ->
                (0 until a.length()).map { i ->
                    val k = a.getJSONObject(i)
                    Keyword(k.getString("stem").lowercase(), k.getInt("weight").coerceIn(-50, 60), types(k))
                }
            } ?: base.keywords
            // A pattern that does not compile is dropped, so one typo cannot switch the protection off.
            val patterns = o.optJSONArray("patterns")?.let { a ->
                (0 until a.length()).mapNotNull { i ->
                    val k = a.getJSONObject(i)
                    val regex = k.getString("regex")
                    if (runCatching { Regex(regex) }.isFailure) null
                    else Pattern(regex, k.getInt("weight").coerceIn(-70, 60), types(k))
                }
            } ?: base.patterns
            return Rules(
                version = o.getInt("version"),
                official = set("official", base.official),
                popular = set("popular", base.popular),
                brands = set("brands", base.brands),
                shorteners = set("shorteners", base.shorteners),
                riskyTlds = set("riskyTlds", base.riskyTlds),
                keywords = keywords,
                patterns = patterns,
                // Numbers may be written as "8 700 ...", "+7 (700) ...": store them the way calls are compared.
                blockedNumbers = o.optJSONArray("blockedNumbers")?.let { a ->
                    val p = PhoneAnalyzer()
                    (0 until a.length()).map { p.normalize(a.getString(it)) }.filter { it.isNotEmpty() }.toSet()
                } ?: base.blockedNumbers,
            )
        }
    }
}

class RulesUpdateWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val url = BuildConfig.RULES_URL
        if (!url.startsWith("https://")) return@withContext Result.success()
        runCatching {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 15_000; c.readTimeout = 15_000
            c.setRequestProperty("Accept", "application/json")
            try {
                when (c.responseCode) {
                    200 -> Unit
                    // No file published (yet): nothing to do until the next daily run.
                    404, 410 -> return@withContext Result.success()
                    else -> return@withContext Result.retry()
                }
                val body = c.inputStream.bufferedReader().use { it.readText() }
                if (body.length > 2_000_000) return@withContext Result.failure()
                (applicationContext as QalqanApp).graph.rules.apply(body)
            } finally {
                c.disconnect()
            }
        }.fold({ Result.success() }, { Result.retry() })
    }
}
