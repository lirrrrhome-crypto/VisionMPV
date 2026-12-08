package com.visionmpv.spiderbridge.core

import java.io.File

data class SiteEntry(
    val key: String,
    val name: String,
    val type: Int = 3,
    val api: String,
    val ext: String = "",
    val jar: String = "",
    val runtime: String = "unknown",
    val compatible: Boolean = true,
    val warning: String = "",
    val searchable: Boolean = true,
    val filterable: Boolean = true,
    val inlineScript: String? = null,
    val headers: Map<String, String> = emptyMap(),
    val subscriptionName: String = ""
)

data class ProxyPayload(
    val status: Int = 200,
    val contentType: String = "application/octet-stream",
    val bytes: ByteArray
)

data class SiteTestResult(
    val ok: Boolean,
    val siteKey: String,
    val latencyMs: Long,
    val categoryCount: Int = 0,
    val sampleCount: Int = 0,
    val error: String = ""
)

data class ImportSummary(
    val kind: String,
    val method: String,
    val totalSites: Int = 0,
    val readyCount: Int = 0,
    val incompatibleCount: Int = 0,
    val repos: List<Map<String, String>> = emptyList(),
    val sites: List<SiteEntry> = emptyList(),
    val warnings: List<String> = emptyList()
)

interface PythonRuntimeAdapter {
    fun isAvailable(): Boolean
    fun runtimeVersion(): String
    fun callSpider(
        siteKey: String,
        scriptFile: File,
        ext: String,
        method: String,
        argsJson: String,
        allowPrivateNet: Boolean
    ): String
    fun close()
}
