package com.visionmpv.spiderbridge.core

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import java.io.File

class BridgeStore(dataDir: File) {
    data class PersistedState(
        val schemaVersion: Int = 1,
        val port: Int = DEFAULT_PORT,
        val lanShareEnabled: Boolean = false,
        val bridgeToken: String = SecurityGuard.generateToken(24),
        val sites: List<SiteEntry> = emptyList(),
        val parsesJson: String = "[]",
        val flagsJson: String = "[]",
        val rulesJson: String = "[]",
        val livesJson: String = "[]"
    )

    companion object {
        const val DEFAULT_PORT = 17900
    }

    private val gson: Gson = GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()
    private val configFile: File = File(dataDir, "bridge.json")

    @Volatile
    var state: PersistedState
        private set

    init {
        dataDir.mkdirs()
        state = load()
    }

    private fun load(): PersistedState {
        if (!configFile.isFile) {
            val initial = PersistedState()
            persist(initial)
            return initial
        }
        return try {
            val loaded = gson.fromJson(configFile.readText(Charsets.UTF_8), PersistedState::class.java)
            if (loaded == null || loaded.bridgeToken.isBlank()) {
                val fixed = (loaded ?: PersistedState()).copy(bridgeToken = SecurityGuard.generateToken(24))
                persist(fixed)
                fixed
            } else {
                loaded
            }
        } catch (_: Throwable) {
            val reset = PersistedState()
            persist(reset)
            reset
        }
    }

    @Synchronized
    private fun persist(next: PersistedState) {
        val tmp = File(configFile.parentFile, "bridge.json.tmp")
        tmp.writeText(gson.toJson(next), Charsets.UTF_8)
        if (!tmp.renameTo(configFile)) {
            configFile.writeText(gson.toJson(next), Charsets.UTF_8)
            tmp.delete()
        }
        state = next
    }

    @Synchronized
    fun setLanShare(enabled: Boolean): Boolean {
        persist(state.copy(lanShareEnabled = enabled))
        return state.lanShareEnabled
    }

    @Synchronized
    fun rotateToken(): String {
        val next = SecurityGuard.generateToken(24)
        persist(state.copy(bridgeToken = next))
        return next
    }

    fun getToken(): String = state.bridgeToken
    fun getSites(): List<SiteEntry> = state.sites
    fun getSite(key: String): SiteEntry? = state.sites.firstOrNull { it.key == key }

    @Synchronized
    fun upsertSites(
        newSites: List<SiteEntry>,
        parsesJson: String? = null,
        flagsJson: String? = null,
        rulesJson: String? = null,
        livesJson: String? = null
    ): List<SiteEntry> {
        val map = LinkedHashMap<String, SiteEntry>()
        for (s in state.sites) map[s.key] = s
        for (s in newSites) map[s.key] = s
        val merged = state.copy(
            sites = map.values.toList(),
            parsesJson = parsesJson?.takeIf { it != "[]" } ?: state.parsesJson,
            flagsJson = flagsJson?.takeIf { it != "[]" } ?: state.flagsJson,
            rulesJson = rulesJson?.takeIf { it != "[]" } ?: state.rulesJson,
            livesJson = livesJson?.takeIf { it != "[]" } ?: state.livesJson
        )
        persist(merged)
        return merged.sites
    }

    @Synchronized
    fun removeSite(key: String): Boolean {
        val filtered = state.sites.filterNot { it.key == key }
        if (filtered.size == state.sites.size) return false
        persist(state.copy(sites = filtered))
        return true
    }
}
