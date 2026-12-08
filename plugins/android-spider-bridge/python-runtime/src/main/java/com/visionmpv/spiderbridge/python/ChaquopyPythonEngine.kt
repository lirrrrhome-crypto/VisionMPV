package com.visionmpv.spiderbridge.python

import android.content.Context
import com.chaquo.python.PyObject
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.google.gson.Gson
import java.io.File

/**
 * Chaquopy CPython bridge packaged into the `full` flavor of Vision Spider Bridge.
 * Discovered reflectively by `:app` so the `lite` flavor compiles with zero Python dependencies.
 */
class ChaquopyPythonEngine(private val context: Context) {
    private val gson = Gson()
    @Volatile
    private var initialized = false

    @Synchronized
    private fun ensurePython(): PyObject {
        if (!initialized) {
            if (!Python.isStarted()) {
                Python.start(AndroidPlatform(context.applicationContext))
            }
            initialized = true
        }
        return Python.getInstance().getModule("vision_py_host")
    }

    fun isAvailable(): Boolean = true

    fun runtimeVersion(): String {
        return try {
            ensurePython().callAttr("python_version").toString()
        } catch (_: Throwable) {
            "chaquopy"
        }
    }

    fun callSpider(
        siteKey: String,
        scriptFile: File,
        ext: String,
        method: String,
        argsJson: String,
        allowPrivateNet: Boolean
    ): String {
        val mod = ensurePython()
        val result = mod.callAttr(
            "call_spider_json",
            siteKey,
            scriptFile.absolutePath,
            ext,
            method,
            argsJson,
            allowPrivateNet
        )
        return result?.toString() ?: "{}"
    }

    fun close() {
        if (!initialized) return
        try {
            Python.getInstance().getModule("vision_py_host").callAttr("close_all")
        } catch (_: Throwable) {
        }
    }
}
