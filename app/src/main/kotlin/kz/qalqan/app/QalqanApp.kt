package kz.qalqan.app

import android.app.Application
import kz.qalqan.app.data.FamilyStore
import kz.qalqan.app.data.HistoryStore
import kz.qalqan.app.data.RulesRepository
import kz.qalqan.app.data.Settings
import kz.qalqan.app.guard.Alerts
import kz.qalqan.app.guard.Guard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** The app's single set of shared objects. Built once per process. */
class Graph(app: Application) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val settings = Settings(app, scope)
    val history = HistoryStore(app, scope)
    val family = FamilyStore(app, scope)
    val rules = RulesRepository(app)
    val guard = Guard(app, this)
}

class QalqanApp : Application() {
    lateinit var graph: Graph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = Graph(this)
        Alerts.createChannels(this)
        graph.rules.scheduleUpdates()
    }
}

val android.content.Context.graph: Graph get() = (applicationContext as QalqanApp).graph
