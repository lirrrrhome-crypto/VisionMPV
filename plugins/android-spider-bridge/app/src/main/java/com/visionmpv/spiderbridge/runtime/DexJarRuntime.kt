package com.visionmpv.spiderbridge.runtime

import android.content.Context
import com.github.catvod.Init
import com.github.catvod.crawler.Spider
import com.visionmpv.spiderbridge.core.ProxyPayload
import dalvik.system.DexClassLoader
import java.io.File
import java.io.InputStream
import java.util.concurrent.Callable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * Native Android ART DexClassLoader runtime for TVBox .jar (classes.dex) spiders.
 * Enforces read-only DEX permissions (Android 14+ targetSdk 34/35 requirement),
 * runs strictly inside this isolated plugin process, and guards every call with a timeout.
 */
class DexJarRuntime(private val context: Context) {
    private val loaders = ConcurrentHashMap<String, DexClassLoader>()
    private val spiders = ConcurrentHashMap<String, Spider>()
    private val dexCacheDir = File(context.codeCacheDir, "vision_dex_opt").apply { mkdirs() }
    private val executor = Executors.newCachedThreadPool { r ->
        Thread(r, "vision-android-dex-exec").apply { isDaemon = true }
    }

    init {
        Init.set(context.applicationContext)
    }

    @Synchronized
    private fun getOrLoadDex(jarFile: File): DexClassLoader {
        val canonical = jarFile.canonicalPath
        loaders[canonical]?.let { return it }

        if (!jarFile.isFile) throw IllegalStateException("JAR file not found: $canonical")
        // Android 14+ requires dynamically loaded DEX/JAR files to be read-only.
        jarFile.setReadOnly()

        val nativeLibDir = File(context.applicationInfo.nativeLibraryDir).absolutePath
        val loader = DexClassLoader(
            jarFile.absolutePath,
            dexCacheDir.absolutePath,
            nativeLibDir,
            javaClass.classLoader
        )
        invokeOptionalInit(loader)
        loaders[canonical] = loader
        return loader
    }

    private fun invokeOptionalInit(loader: DexClassLoader) {
        try {
            val clz = loader.loadClass("com.github.catvod.spider.Init")
            val m = clz.getMethod("init", Context::class.java)
            m.invoke(null, context.applicationContext)
        } catch (_: ClassNotFoundException) {
            // Optional global Init
        } catch (_: NoSuchMethodException) {
        } catch (e: Throwable) {
            android.util.Log.w("DexJarRuntime", "Optional Init.init warning: ${e.message}")
        }
    }

    @Synchronized
    private fun getOrCreateSpider(siteKey: String, api: String, ext: String, jarFile: File): Spider {
        val cacheKey = "${jarFile.canonicalPath}::$siteKey::$api::$ext"
        spiders[cacheKey]?.let { return it }

        val loader = getOrLoadDex(jarFile)
        val className = if (api.startsWith("csp_")) "com.github.catvod.spider.${api.substring(4)}" else api
        val clz = loader.loadClass(className)
        val instance = clz.getDeclaredConstructor().newInstance()
        if (instance !is Spider) {
            throw IllegalStateException("Class does not extend com.github.catvod.crawler.Spider: $className")
        }
        instance.siteKey = siteKey
        instance.init(context.applicationContext, ext)
        spiders[cacheKey] = instance
        return instance
    }

    fun call(
        siteKey: String,
        api: String,
        ext: String,
        jarFile: File,
        method: String,
        args: Map<String, Any?>,
        timeoutMs: Long = 15_000L
    ): Any? {
        return runWithTimeout(timeoutMs) {
            val spider = getOrCreateSpider(siteKey, api, ext, jarFile)
            when (method) {
                "home" -> {
                    val filter = args["filter"] as? Boolean ?: true
                    val home = spider.homeContent(filter).orEmpty()
                    val homeVideo = runCatching { spider.homeVideoContent().orEmpty() }.getOrDefault("")
                    mapOf("home" to home, "homeVideo" to homeVideo)
                }
                "category" -> {
                    val tid = args["tid"]?.toString().orEmpty()
                    val pg = args["pg"]?.toString()?.ifEmpty { "1" } ?: "1"
                    val filter = args["filter"] as? Boolean ?: false
                    @Suppress("UNCHECKED_CAST")
                    val extMap = HashMap<String, String>((args["extend"] as? Map<String, String>).orEmpty())
                    spider.categoryContent(tid, pg, filter, extMap).orEmpty()
                }
                "detail" -> {
                    @Suppress("UNCHECKED_CAST")
                    val ids = (args["ids"] as? List<String>).orEmpty()
                    spider.detailContent(ids).orEmpty()
                }
                "search" -> {
                    val key = args["key"]?.toString().orEmpty()
                    val quick = args["quick"] as? Boolean ?: false
                    val pg = args["pg"]?.toString()?.ifEmpty { "1" } ?: "1"
                    spider.searchContent(key, quick, pg).orEmpty()
                }
                "player" -> {
                    val flag = args["flag"]?.toString().orEmpty()
                    val id = args["id"]?.toString().orEmpty()
                    @Suppress("UNCHECKED_CAST")
                    val vip = (args["vipFlags"] as? List<String>).orEmpty()
                    spider.playerContent(flag, id, vip).orEmpty()
                }
                "proxy" -> {
                    @Suppress("UNCHECKED_CAST")
                    val params = (args["params"] as? Map<String, String>).orEmpty()
                    val arr = spider.proxy(params) ?: return@runWithTimeout null
                    if (arr.size < 3) return@runWithTimeout null
                    val status = (arr[0] as? Number)?.toInt() ?: 200
                    val contentType = arr[1]?.toString() ?: "application/octet-stream"
                    val bytes = when (val body = arr[2]) {
                        is InputStream -> body.use { it.readBytes() }
                        is ByteArray -> body
                        else -> body?.toString()?.toByteArray(Charsets.UTF_8) ?: ByteArray(0)
                    }
                    ProxyPayload(status, contentType, bytes)
                }
                else -> throw IllegalArgumentException("Unsupported spider method: $method")
            }
        }
    }

    private fun <T> runWithTimeout(timeoutMs: Long, block: Callable<T>): T {
        val future = executor.submit(block)
        return try {
            future.get(timeoutMs, TimeUnit.MILLISECONDS)
        } catch (e: TimeoutException) {
            future.cancel(true)
            throw IllegalStateException("DEX spider call timed out after ${timeoutMs}ms", e)
        } catch (e: java.util.concurrent.ExecutionException) {
            throw (e.cause ?: e)
        }
    }

    fun close() {
        for (sp in spiders.values) {
            runCatching { sp.destroy() }
        }
        spiders.clear()
        loaders.clear()
        executor.shutdownNow()
    }
}
