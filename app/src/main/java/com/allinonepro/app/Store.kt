package com.allinonepro.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

class AppStore(context: Context) {
    private val prefs = context.getSharedPreferences("allinonepro_prefs", Context.MODE_PRIVATE)

    var accounts by mutableStateOf(listOf<AiAccount>())
        private set
    var serviceStates by mutableStateOf(mapOf<String, ServiceState>())
        private set
    var settings by mutableStateOf(AppSettings())
        private set
    var logs by mutableStateOf(listOf<LogEntry>())
        private set

    init {
        load()
    }

    // ------------------------------------------------------------- persistence
    private fun load() {
        try {
            val accArr = JSONArray(prefs.getString("accounts", "[]"))
            val list = ArrayList<AiAccount>()
            for (i in 0 until accArr.length()) {
                val o = accArr.getJSONObject(i)
                list.add(
                    AiAccount(
                        id = o.optInt("id"),
                        serviceId = o.optString("serviceId"),
                        label = o.optString("label"),
                        email = o.optString("email"),
                        plan = o.optString("plan"),
                        loginMethod = o.optString("loginMethod"),
                        notes = o.optString("notes"),
                        signedIn = o.optBoolean("signedIn"),
                        credits = if (o.has("credits") && !o.isNull("credits")) o.optInt("credits") else null,
                        usedCycle = o.optInt("usedCycle"),
                        addedAt = o.optLong("addedAt"),
                        lastChecked = o.optLong("lastChecked")
                    )
                )
            }
            accounts = list

            val svcObj = JSONObject(prefs.getString("services", "{}"))
            val map = HashMap<String, ServiceState>()
            val keys = svcObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val o = svcObj.getJSONObject(k)
                map[k] = ServiceState(
                    atOnce = o.optInt("atOnce"),
                    url = o.optString("url"),
                    proxy = o.optString("proxy"),
                    vpnFile = o.optString("vpnFile"),
                    checks = o.optInt("checks"),
                    lastRun = o.optLong("lastRun")
                )
            }
            serviceStates = map

            val st = JSONObject(prefs.getString("settings", "{}"))
            settings = AppSettings(
                ngrokToken = st.optString("ngrokToken"),
                ngrokDomain = st.optString("ngrokDomain"),
                connectorPassword = st.optString("connectorPassword"),
                autoStartConnector = if (st.has("autoStartConnector")) st.optBoolean("autoStartConnector") else true,
                autoRefreshCredits = if (st.has("autoRefreshCredits")) st.optBoolean("autoRefreshCredits") else true,
                refreshEveryHours = if (st.optInt("refreshEveryHours", 0) > 0) st.optInt("refreshEveryHours") else 6,
                supportWhatsApp = st.optString("supportWhatsApp")
            )

            val logArr = JSONArray(prefs.getString("logs", "[]"))
            val logList = ArrayList<LogEntry>()
            for (i in 0 until logArr.length()) {
                val o = logArr.getJSONObject(i)
                logList.add(LogEntry(o.optLong("t"), o.optString("text")))
            }
            logs = logList
        } catch (e: Exception) {
            // Corrupt or missing storage: start clean.
            accounts = emptyList()
            serviceStates = emptyMap()
            settings = AppSettings()
            logs = emptyList()
        }
    }

    private fun persist() {
        try {
            val accArr = JSONArray()
            accounts.forEach { a ->
                val o = JSONObject()
                o.put("id", a.id)
                o.put("serviceId", a.serviceId)
                o.put("label", a.label)
                o.put("email", a.email)
                o.put("plan", a.plan)
                o.put("loginMethod", a.loginMethod)
                o.put("notes", a.notes)
                o.put("signedIn", a.signedIn)
                if (a.credits != null) o.put("credits", a.credits) else o.put("credits", JSONObject.NULL)
                o.put("usedCycle", a.usedCycle)
                o.put("addedAt", a.addedAt)
                o.put("lastChecked", a.lastChecked)
                accArr.put(o)
            }

            val svcObj = JSONObject()
            serviceStates.forEach { (k, s) ->
                val o = JSONObject()
                o.put("atOnce", s.atOnce)
                o.put("url", s.url)
                o.put("proxy", s.proxy)
                o.put("vpnFile", s.vpnFile)
                o.put("checks", s.checks)
                o.put("lastRun", s.lastRun)
                svcObj.put(k, o)
            }

            val st = JSONObject()
            st.put("ngrokToken", settings.ngrokToken)
            st.put("ngrokDomain", settings.ngrokDomain)
            st.put("connectorPassword", settings.connectorPassword)
            st.put("autoStartConnector", settings.autoStartConnector)
            st.put("autoRefreshCredits", settings.autoRefreshCredits)
            st.put("refreshEveryHours", settings.refreshEveryHours)
            st.put("supportWhatsApp", settings.supportWhatsApp)

            val logArr = JSONArray()
            logs.forEach { l ->
                val o = JSONObject()
                o.put("t", l.time)
                o.put("text", l.text)
                logArr.put(o)
            }

            prefs.edit()
                .putString("accounts", accArr.toString())
                .putString("services", svcObj.toString())
                .putString("settings", st.toString())
                .putString("logs", logArr.toString())
                .apply()
        } catch (_: Exception) {
        }
    }

    // ------------------------------------------------------------------- logs
    fun log(text: String) {
        logs = (listOf(LogEntry(System.currentTimeMillis(), text)) + logs).take(200)
        persist()
    }

    fun clearLogs() {
        logs = emptyList()
        persist()
    }

    // --------------------------------------------------------------- accounts
    fun nextId(): Int = (accounts.maxOfOrNull { it.id } ?: 0) + 1

    fun accountsFor(serviceId: String): List<AiAccount> = accounts.filter { it.serviceId == serviceId }

    fun addAccount(account: AiAccount) {
        accounts = accounts + account
        log("Added ${serviceById(account.serviceId)?.navLabel ?: account.serviceId} account \"${account.label}\"")
        persist()
    }

    fun addAccounts(items: List<AiAccount>) {
        if (items.isEmpty()) return
        accounts = accounts + items
        log("Added ${items.size} account(s) to ${serviceById(items.first().serviceId)?.navLabel ?: "a service"}")
        persist()
    }

    fun updateAccount(account: AiAccount) {
        val before = accounts.firstOrNull { it.id == account.id }
        accounts = accounts.map { if (it.id == account.id) account else it }
        if (before != null && before.signedIn != account.signedIn) {
            log(if (account.signedIn) "Marked \"${account.label}\" as signed in" else "Marked \"${account.label}\" as not signed in")
        }
        persist()
    }

    fun deleteAccount(id: Int) {
        val acc = accounts.firstOrNull { it.id == id }
        accounts = accounts.filterNot { it.id == id }
        if (acc != null) log("Removed account \"${acc.label}\"")
        persist()
    }

    // --------------------------------------------------------------- services
    fun state(serviceId: String): ServiceState = serviceStates[serviceId] ?: ServiceState()

    fun updateState(serviceId: String, transform: (ServiceState) -> ServiceState) {
        serviceStates = serviceStates + (serviceId to transform(state(serviceId)))
        persist()
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        settings = transform(settings)
        persist()
    }

    /**
     * "Run" / "Check all" on a service page. Everything is local: it stamps the
     * accounts as checked just now and counts the run. For Gemini the accounts
     * live in Google Flow, so that section's accounts are stamped too.
     */
    fun runCheck(def: ServiceDef, background: Boolean = false): Int {
        val sourceId = if (def.usesGoogleFlow) "googleflow" else def.id
        val now = System.currentTimeMillis()
        val list = accounts.filter { it.serviceId == sourceId }
        accounts = accounts.map { if (it.serviceId == sourceId) it.copy(lastChecked = now) else it }
        serviceStates = serviceStates + (def.id to state(def.id).copy(checks = state(def.id).checks + 1, lastRun = now))
        val signed = list.count { it.signedIn }
        val where = if (background) " in background" else ""
        log("Checked ${list.size} ${def.navLabel} account(s)$where · $signed signed in")
        persist()
        return list.size
    }

    fun refreshCredits(): Int {
        val flow = serviceById("googleflow")!!
        val now = System.currentTimeMillis()
        val list = accounts.filter { it.serviceId == "googleflow" }
        accounts = accounts.map { if (it.serviceId == "googleflow") it.copy(lastChecked = now) else it }
        serviceStates = serviceStates + ("googleflow" to state("googleflow").copy(checks = state("googleflow").checks + 1, lastRun = now))
        val withData = list.count { it.credits != null }
        log("Refreshed Google Flow credits · $withData account(s) with credit data")
        persist()
        return withData
    }

    fun resetAll() {
        accounts = emptyList()
        serviceStates = emptyMap()
        settings = AppSettings()
        logs = emptyList()
        persist()
    }
}
