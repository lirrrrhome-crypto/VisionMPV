package com.visionmpv.spiderbridge.runtime

import android.content.Context
import com.visionmpv.spiderbridge.core.PythonRuntimeAdapter
import java.io.File

/**
 * Reflectively binds `ChaquopyPythonEngine` when packaged in the `full` flavor,
 * while degrading gracefully in the `lite` flavor with zero compile-time dependency on Chaquopy.
 */
object PythonEngineLoader {
    private const val IMPL_CLASS = "com.visionmpv.spiderbridge.python.ChaquopyPythonEngine"

    fun create(context: Context?): PythonRuntimeAdapter {
        if (context == null) return DisabledPythonAdapter
        return try {
            val clz = Class.forName(IMPL_CLASS)
            val ctor = clz.getConstructor(Context::class.java)
            val inst = ctor.newInstance(context.applicationContext)
            val callMethod = clz.getMethod(
                "callSpider",
                String::class.java,
                File::class.java,
                String::class.java,
                String::class.java,
                String::class.java,
                Boolean::class.javaPrimitiveType
            )
            val versionMethod = clz.getMethod("runtimeVersion")
            val closeMethod = clz.getMethod("close")
            object : PythonRuntimeAdapter {
                override fun isAvailable(): Boolean = true
                override fun runtimeVersion(): String = runCatching { versionMethod.invoke(inst)?.toString() ?: "python" }.getOrDefault("python")
                override fun callSpider(
                    siteKey: String,
                    scriptFile: File,
                    ext: String,
                    method: String,
                    argsJson: String,
                    allowPrivateNet: Boolean
                ): String {
                    return try {
                        callMethod.invoke(inst, siteKey, scriptFile, ext, method, argsJson, allowPrivateNet)?.toString() ?: "{}"
                    } catch (e: java.lang.reflect.InvocationTargetException) {
                        throw (e.targetException ?: e)
                    }
                }
                override fun close() { runCatching { closeMethod.invoke(inst) } }
            }
        } catch (_: Throwable) {
            DisabledPythonAdapter
        }
    }

    private object DisabledPythonAdapter : PythonRuntimeAdapter {
        override fun isAvailable(): Boolean = false
        override fun runtimeVersion(): String = "disabled"
        override fun callSpider(
            siteKey: String,
            scriptFile: File,
            ext: String,
            method: String,
            argsJson: String,
            allowPrivateNet: Boolean
        ): String {
            throw IllegalStateException("当前为 Lite 轻量化插件（不含 Python 运行时），请安装 Full 三合一版本或连接局域网 PC Companion 运行 .py 源。")
        }
        override fun close() {}
    }
}
