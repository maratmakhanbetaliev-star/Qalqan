package kz.qalqan.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate

private val Context.store by preferencesDataStore(name = "qalqan_settings")

data class Prefs(
    /** false until DataStore has been read once. */
    val loaded: Boolean = false,
    val onboarded: Boolean = false,
    val guardMessages: Boolean = true,
    val guardCalls: Boolean = true,
    val autoBlock: Boolean = true,
    val guardLinks: Boolean = true,
    val region: Int = 0,
    val reportRussian: Boolean = false,
    val checkedDay: String = "",
    val checkedCount: Int = 0,
    val userBlocked: Set<String> = emptySet(),
    val browserPackage: String = "",
) {
    fun checkedToday(): Int = if (checkedDay == LocalDate.now().toString()) checkedCount else 0
}

/**
 * User settings in DataStore. [current] is an in-memory mirror so background
 * services (call screening must answer within seconds) never wait on disk.
 */
class Settings(private val context: Context, private val scope: CoroutineScope) {

    private object K {
        val onboarded = booleanPreferencesKey("onboarded")
        val guardMessages = booleanPreferencesKey("guard_messages")
        val guardCalls = booleanPreferencesKey("guard_calls")
        val autoBlock = booleanPreferencesKey("auto_block")
        val guardLinks = booleanPreferencesKey("guard_links")
        val region = intPreferencesKey("region")
        val reportRussian = booleanPreferencesKey("report_russian")
        val checkedDay = stringPreferencesKey("checked_day")
        val checkedCount = intPreferencesKey("checked_count")
        val userBlocked = stringSetPreferencesKey("user_blocked")
        val browserPackage = stringPreferencesKey("browser_package")
    }

    val current: StateFlow<Prefs> = context.store.data
        .map { it.toPrefs() }
        .stateIn(scope, SharingStarted.Eagerly, Prefs())

    /**
     * The saved settings, waiting (at most [timeoutMs]) for the first disk read.
     * Background entry points (call screening, SMS, notifications, link gate) often
     * start in a cold process, where [current] still holds defaults: without this,
     * the user's blocked numbers and switched-off guards would be ignored.
     */
    suspend fun awaitLoaded(timeoutMs: Long = 1_500): Prefs =
        withTimeoutOrNull(timeoutMs) { current.first { it.loaded } } ?: current.value

    private fun Preferences.toPrefs() = Prefs(
        loaded = true,
        onboarded = this[K.onboarded] ?: false,
        guardMessages = this[K.guardMessages] ?: true,
        guardCalls = this[K.guardCalls] ?: true,
        autoBlock = this[K.autoBlock] ?: true,
        guardLinks = this[K.guardLinks] ?: true,
        region = this[K.region] ?: 0,
        reportRussian = this[K.reportRussian] ?: false,
        checkedDay = this[K.checkedDay] ?: "",
        checkedCount = this[K.checkedCount] ?: 0,
        userBlocked = this[K.userBlocked] ?: emptySet(),
        browserPackage = this[K.browserPackage] ?: "",
    )

    private fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        scope.launch { context.store.edit { block(it) } }
    }

    fun setOnboarded() = edit { it[K.onboarded] = true }
    fun setGuardMessages(v: Boolean) = edit { it[K.guardMessages] = v }
    fun setGuardCalls(v: Boolean) = edit { it[K.guardCalls] = v }
    fun setAutoBlock(v: Boolean) = edit { it[K.autoBlock] = v }
    fun setGuardLinks(v: Boolean) = edit { it[K.guardLinks] = v }
    fun setRegion(v: Int) = edit { it[K.region] = v }
    fun setReportRussian(v: Boolean) = edit { it[K.reportRussian] = v }
    fun setBrowserPackage(v: String) = edit { it[K.browserPackage] = v }

    fun block(number: String) = edit { it[K.userBlocked] = (it[K.userBlocked] ?: emptySet()) + number }
    fun unblock(number: String) = edit { it[K.userBlocked] = (it[K.userBlocked] ?: emptySet()) - number }

    /** Counts every checked message for the "checked today" line. Never stores the message. */
    fun countChecked() = edit {
        val today = LocalDate.now().toString()
        val same = it[K.checkedDay] == today
        it[K.checkedDay] = today
        it[K.checkedCount] = (if (same) it[K.checkedCount] ?: 0 else 0) + 1
    }
}
