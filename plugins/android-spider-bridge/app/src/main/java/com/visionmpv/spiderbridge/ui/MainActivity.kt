package com.visionmpv.spiderbridge.ui

import android.app.UiModeManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import com.visionmpv.spiderbridge.BuildConfig
import com.visionmpv.spiderbridge.R
import com.visionmpv.spiderbridge.core.PairingQr
import com.visionmpv.spiderbridge.core.SecurityGuard
import com.visionmpv.spiderbridge.core.SiteEntry
import com.visionmpv.spiderbridge.server.BridgeForegroundService
import com.visionmpv.spiderbridge.server.BridgeRuntimeHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Single-screen utility console for both Android phones (touch) and Android TV (D-Pad remote).
 * Follows a restrained neutral hierarchy with explicit focus outlines, zero decorative chrome,
 * and direct access to connection credentials, pairing QR, subscription import, and site diagnostics.
 */
class MainActivity : AppCompatActivity() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var isTvMode: Boolean = false
    private var isWideLayout: Boolean = false

    private lateinit var runtimeSummaryText: TextView
    private lateinit var serviceToggleBtn: Button
    private lateinit var localUrlText: TextView
    private lateinit var lanUrlText: TextView
    private lateinit var tokenText: TextView
    private lateinit var lanSwitch: SwitchCompat
    private lateinit var qrImage: ImageView
    private lateinit var qrCaption: TextView
    private lateinit var importInput: EditText
    private lateinit var importMsg: TextView
    private lateinit var siteHeaderText: TextView
    private lateinit var siteListContainer: LinearLayout

    private var suppressSwitchCallback = false

    private val runtimeListener: () -> Unit = { renderState() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val uiMode = getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        isTvMode = uiMode?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
        isWideLayout = isTvMode || resources.configuration.screenWidthDp >= 640

        BridgeRuntimeHolder.ensureInitialized(this)
        if (!BridgeRuntimeHolder.isRunning()) {
            BridgeForegroundService.start(this)
        }

        setContentView(buildRootView())
        BridgeRuntimeHolder.addListener(runtimeListener)
        renderState()
    }

    override fun onResume() {
        super.onResume()
        renderState()
    }

    override fun onDestroy() {
        BridgeRuntimeHolder.removeListener(runtimeListener)
        scope.cancel()
        super.onDestroy()
    }

    private fun buildRootView(): View {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(COLOR_BG)
            isFillViewport = true
        }

        val outerPadH = dp(if (isTvMode) 44 else 16)
        val outerPadV = dp(if (isTvMode) 28 else 18)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(outerPadH, outerPadV, outerPadH, outerPadV + dp(16))
        }

        // ---- Header ----
        val headerRow = LinearLayout(this).apply {
            orientation = if (isWideLayout) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            gravity = if (isWideLayout) Gravity.CENTER_VERTICAL else Gravity.START
            setPadding(0, 0, 0, dp(14))
        }
        val titleBlock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                if (isWideLayout) 0 else ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                if (isWideLayout) 1f else 0f
            )
        }
        val title = TextView(this).apply {
            text = getString(R.string.app_name)
            setTextColor(COLOR_TEXT)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isTvMode) 22f else 19f)
            setTypeface(typeface, Typeface.BOLD)
        }
        runtimeSummaryText = TextView(this).apply {
            setTextColor(COLOR_MUTED)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isTvMode) 14f else 13f)
            setPadding(0, dp(4), 0, 0)
        }
        titleBlock.addView(title)
        titleBlock.addView(runtimeSummaryText)

        serviceToggleBtn = makeButton(getString(R.string.action_stop_service), primary = false).apply {
            setOnClickListener {
                if (BridgeRuntimeHolder.isRunning()) {
                    BridgeForegroundService.stop(this@MainActivity)
                } else {
                    BridgeForegroundService.start(this@MainActivity)
                }
            }
        }
        headerRow.addView(titleBlock)
        headerRow.addView(
            serviceToggleBtn,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = if (isWideLayout) 0 else dp(10)
            }
        )
        root.addView(headerRow)
        root.addView(makeDivider())

        // ---- Section 1: Connection & LAN Pairing ----
        root.addView(makeSectionTitle(getString(R.string.section_connection)))
        val connectPanel = makePanel().apply {
            orientation = if (isWideLayout) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        }

        val infoCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                if (isWideLayout) 0 else ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                if (isWideLayout) 1f else 0f
            )
        }

        localUrlText = addKvRow(infoCol, getString(R.string.label_local_url))
        lanUrlText = addKvRow(infoCol, getString(R.string.label_lan_url))
        tokenText = addKvRow(infoCol, getString(R.string.label_token))

        lanSwitch = SwitchCompat(this).apply {
            text = getString(R.string.label_lan_toggle)
            setTextColor(COLOR_TEXT)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isTvMode) 15f else 14f)
            isFocusable = true
            background = getDrawable(R.drawable.focus_control_bg)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            setOnCheckedChangeListener { _, checked ->
                if (suppressSwitchCallback) return@setOnCheckedChangeListener
                BridgeRuntimeHolder.store.setLanShare(checked)
                BridgeForegroundService.restart(this@MainActivity)
            }
        }
        infoCol.addView(
            lanSwitch,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(8)
            }
        )

        val credActions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(10), 0, 0)
        }
        val copyConfigBtn = makeButton(getString(R.string.action_copy_url), primary = false).apply {
            setOnClickListener {
                val url = "${BridgeRuntimeHolder.primaryLanOrigin()}/config"
                copyToClipboard("Vision T4 Config", url)
            }
        }
        val copyTokenBtn = makeButton(getString(R.string.action_copy_token), primary = false).apply {
            setOnClickListener {
                copyToClipboard("Vision Bridge Token", BridgeRuntimeHolder.store.getToken())
            }
        }
        val rotateBtn = makeButton(getString(R.string.action_rotate_token), primary = false).apply {
            setOnClickListener {
                BridgeRuntimeHolder.store.rotateToken()
                renderState()
                Toast.makeText(this@MainActivity, R.string.toast_token_rotated, Toast.LENGTH_SHORT).show()
            }
        }
        credActions.addView(copyConfigBtn, actionLp())
        credActions.addView(copyTokenBtn, actionLp())
        credActions.addView(rotateBtn, actionLp(end = true))
        infoCol.addView(credActions)

        val securityHint = TextView(this).apply {
            text = getString(R.string.hint_security)
            setTextColor(COLOR_MUTED)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setPadding(0, dp(10), 0, 0)
        }
        infoCol.addView(securityHint)

        val qrCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(if (isWideLayout) dp(20) else 0, if (isWideLayout) 0 else dp(14), 0, 0)
        }
        val qrSize = dp(if (isTvMode) 184 else 164)
        qrImage = ImageView(this).apply {
            setBackgroundColor(Color.WHITE)
            setPadding(dp(6), dp(6), dp(6), dp(6))
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = getString(R.string.qr_desc)
        }
        qrCaption = TextView(this).apply {
            text = getString(R.string.qr_caption)
            setTextColor(COLOR_MUTED)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setPadding(0, dp(6), 0, 0)
        }
        qrCol.addView(qrImage, LinearLayout.LayoutParams(qrSize, qrSize))
        qrCol.addView(qrCaption)

        connectPanel.addView(infoCol)
        connectPanel.addView(qrCol)
        root.addView(connectPanel)

        // ---- Section 2: Import TVBox Subscription ----
        root.addView(makeSectionTitle(getString(R.string.section_import)))
        val importPanel = makePanel().apply { orientation = LinearLayout.VERTICAL }

        importInput = EditText(this).apply {
            hint = getString(R.string.hint_import_input)
            setHintTextColor(COLOR_MUTED)
            setTextColor(COLOR_TEXT)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isTvMode) 15f else 14f)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 2
            maxLines = 4
            background = getDrawable(R.drawable.focus_control_bg)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            isFocusable = true
        }
        importPanel.addView(
            importInput,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        val importActions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(10), 0, 0)
        }
        val importBtn = makeButton(getString(R.string.action_import), primary = true).apply {
            setOnClickListener { runImport() }
        }
        val pasteBtn = makeButton(getString(R.string.action_paste_clipboard), primary = false).apply {
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val text = cm?.primaryClip?.getItemAt(0)?.coerceToText(this@MainActivity)?.toString().orEmpty().trim()
                if (text.isNotEmpty()) {
                    importInput.setText(text)
                } else {
                    Toast.makeText(this@MainActivity, R.string.toast_clipboard_empty, Toast.LENGTH_SHORT).show()
                }
            }
        }
        importActions.addView(importBtn, actionLp())
        importActions.addView(pasteBtn, actionLp(end = true))
        importPanel.addView(importActions)

        importMsg = TextView(this).apply {
            setTextColor(COLOR_MUTED)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, dp(8), 0, 0)
            visibility = View.GONE
        }
        importPanel.addView(importMsg)
        root.addView(importPanel)

        // ---- Section 3: Hosted Sites ----
        siteHeaderText = makeSectionTitle(getString(R.string.section_sites, 0))
        root.addView(siteHeaderText)
        val sitesPanel = makePanel().apply { orientation = LinearLayout.VERTICAL }
        siteListContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        sitesPanel.addView(siteListContainer)
        root.addView(sitesPanel)

        scroll.addView(root)
        return scroll
    }

    private fun renderState() {
        val store = BridgeRuntimeHolder.store
        val manager = BridgeRuntimeHolder.manager
        val running = BridgeRuntimeHolder.isRunning()
        val port = BridgeRuntimeHolder.activePort()
        val caps = manager.capabilities()
        val tierLabel = if (BuildConfig.PYTHON_BUNDLED) "Full 三合一" else "Lite 轻量化"
        val statusText = if (running) "运行中 :$port" else if (BridgeRuntimeHolder.lastError.isNotEmpty()) {
            "启动失败: ${BridgeRuntimeHolder.lastError}"
        } else {
            "已停止"
        }
        val engineText = caps.joinToString(" · ") {
            when (it) {
                "jar" -> "DEX/JAR"
                "js" -> "QuickJS"
                "python" -> "Python"
                else -> it.uppercase()
            }
        }
        runtimeSummaryText.text = "$statusText  |  $tierLabel ($engineText)"
        runtimeSummaryText.setTextColor(if (running) COLOR_OK else COLOR_ERR)
        serviceToggleBtn.text = getString(if (running) R.string.action_stop_service else R.string.action_start_service)

        val localOrigin = "http://127.0.0.1:$port"
        val lanIp = SecurityGuard.detectLanIPv4Addresses().firstOrNull()
        val lanEnabled = store.state.lanShareEnabled
        localUrlText.text = "$localOrigin/config"
        lanUrlText.text = when {
            !lanEnabled -> getString(R.string.value_lan_disabled)
            lanIp != null -> "http://$lanIp:$port/config"
            else -> getString(R.string.value_lan_no_ip)
        }
        tokenText.text = store.getToken()

        suppressSwitchCallback = true
        lanSwitch.isChecked = lanEnabled
        suppressSwitchCallback = false

        val qrOrigin = if (lanEnabled && lanIp != null) "http://$lanIp:$port" else localOrigin
        val qrPayload = PairingQr.buildPayloadJson(qrOrigin, store.getToken())
        runCatching { QrGenerator.createBitmap(qrPayload, 360) }.getOrNull()?.let { bmp ->
            qrImage.setImageBitmap(bmp)
        }
        qrCaption.text = if (lanEnabled && lanIp != null) {
            getString(R.string.qr_caption_lan, lanIp)
        } else {
            getString(R.string.qr_caption)
        }

        renderSiteList(store.getSites())
    }

    private fun renderSiteList(sites: List<SiteEntry>) {
        siteHeaderText.text = getString(R.string.section_sites, sites.size)
        siteListContainer.removeAllViews()
        if (sites.isEmpty()) {
            siteListContainer.addView(
                TextView(this).apply {
                    text = getString(R.string.empty_sites)
                    setTextColor(COLOR_MUTED)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                    setPadding(0, dp(4), 0, dp(4))
                }
            )
            return
        }

        sites.forEachIndexed { idx, site ->
            if (idx > 0) siteListContainer.addView(makeDivider(verticalMargin = dp(8)))
            val row = LinearLayout(this).apply {
                orientation = if (isWideLayout) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
                gravity = if (isWideLayout) Gravity.CENTER_VERTICAL else Gravity.START
            }

            val meta = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    if (isWideLayout) 0 else ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    if (isWideLayout) 1f else 0f
                )
            }
            val nameLine = TextView(this).apply {
                text = "${site.name}  [${site.runtime}]"
                setTextColor(COLOR_TEXT)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isTvMode) 15f else 14f)
                setTypeface(typeface, Typeface.BOLD)
            }
            val keyLine = TextView(this).apply {
                text = site.key
                setTextColor(COLOR_MUTED)
                typeface = Typeface.MONOSPACE
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            }
            val statusLine = TextView(this).apply {
                text = when {
                    !site.compatible && site.warning.isNotEmpty() -> site.warning
                    !site.compatible -> getString(R.string.status_incompatible)
                    else -> getString(R.string.status_ready)
                }
                setTextColor(if (site.compatible) COLOR_OK else COLOR_WARN)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                setPadding(0, dp(2), 0, 0)
            }
            meta.addView(nameLine)
            meta.addView(keyLine)
            meta.addView(statusLine)

            val btns = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, if (isWideLayout) 0 else dp(8), 0, 0)
            }
            val testBtn = makeButton(getString(R.string.action_test), primary = false).apply {
                isEnabled = site.compatible
                setOnClickListener {
                    isEnabled = false
                    statusLine.setTextColor(COLOR_MUTED)
                    statusLine.text = getString(R.string.status_testing)
                    scope.launch {
                        val res = withContext(Dispatchers.IO) {
                            BridgeRuntimeHolder.manager.testSite(site.key)
                        }
                        isEnabled = site.compatible
                        if (res.ok) {
                            statusLine.setTextColor(COLOR_OK)
                            statusLine.text = getString(R.string.status_test_ok, res.categoryCount, res.latencyMs)
                        } else {
                            statusLine.setTextColor(COLOR_ERR)
                            statusLine.text = getString(R.string.status_test_fail, res.error)
                        }
                    }
                }
            }
            val delBtn = makeButton(getString(R.string.action_remove), primary = false, danger = true).apply {
                setOnClickListener {
                    BridgeRuntimeHolder.store.removeSite(site.key)
                    renderState()
                }
            }
            btns.addView(testBtn, actionLp())
            btns.addView(delBtn, actionLp(end = true))

            row.addView(meta)
            row.addView(btns)
            siteListContainer.addView(row)
        }
    }

    private fun runImport() {
        val raw = importInput.text?.toString()?.trim().orEmpty()
        if (raw.isEmpty()) {
            showImportMessage(getString(R.string.err_empty_import), isError = true)
            return
        }
        showImportMessage(getString(R.string.status_importing), isError = false)
        val isUrl = raw.startsWith("http://", true) || raw.startsWith("https://", true)
        scope.launch {
            try {
                val summary = withContext(Dispatchers.IO) {
                    if (isUrl) {
                        BridgeRuntimeHolder.manager.importSubscription(url = raw)
                    } else {
                        BridgeRuntimeHolder.manager.importSubscription(content = raw)
                    }
                }
                if (summary.kind != "single") {
                    showImportMessage(getString(R.string.msg_multirepo, summary.repos.size), isError = false)
                } else {
                    showImportMessage(
                        getString(R.string.msg_import_done, summary.totalSites, summary.readyCount, summary.incompatibleCount),
                        isError = false
                    )
                    importInput.setText("")
                }
                renderState()
            } catch (e: Throwable) {
                showImportMessage(getString(R.string.err_import_failed, e.message ?: e.javaClass.simpleName), isError = true)
            }
        }
    }

    private fun showImportMessage(text: String, isError: Boolean) {
        importMsg.visibility = View.VISIBLE
        importMsg.text = text
        importMsg.setTextColor(if (isError) COLOR_ERR else COLOR_OK)
    }

    private fun copyToClipboard(label: String, text: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(this, getString(R.string.toast_copied, label), Toast.LENGTH_SHORT).show()
    }

    private fun addKvRow(parent: LinearLayout, label: String): TextView {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(8))
        }
        val labelView = TextView(this).apply {
            text = label
            setTextColor(COLOR_MUTED)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
        }
        val valueView = TextView(this).apply {
            setTextColor(COLOR_TEXT)
            typeface = Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isTvMode) 13.5f else 12.5f)
            setBackgroundColor(COLOR_CODE_BG)
            setPadding(dp(8), dp(5), dp(8), dp(5))
            setTextIsSelectable(!isTvMode)
            ellipsize = TextUtils.TruncateAt.MIDDLE
            maxLines = 2
        }
        row.addView(labelView)
        row.addView(
            valueView,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(3)
            }
        )
        parent.addView(row)
        return valueView
    }

    private fun makeSectionTitle(title: String): TextView = TextView(this).apply {
        text = title
        setTextColor(COLOR_TEXT)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isTvMode) 16f else 15f)
        setTypeface(typeface, Typeface.BOLD)
        setPadding(0, dp(18), 0, dp(8))
    }

    private fun makePanel(): LinearLayout = LinearLayout(this).apply {
        background = getDrawable(R.drawable.panel_surface_bg)
        val pad = dp(14)
        setPadding(pad, pad, pad, pad)
    }

    private fun makeButton(label: String, primary: Boolean, danger: Boolean = false): Button = Button(this).apply {
        text = label
        isAllCaps = false
        isFocusable = true
        setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isTvMode) 14.5f else 13.5f)
        setTextColor(
            when {
                primary -> Color.WHITE
                danger -> COLOR_ERR
                else -> COLOR_TEXT
            }
        )
        background = getDrawable(if (primary) R.drawable.focus_primary_bg else R.drawable.focus_control_bg)
        minHeight = dp(38)
        minimumHeight = dp(38)
        setPadding(dp(14), dp(6), dp(14), dp(6))
    }

    private fun makeDivider(verticalMargin: Int = 0): View = View(this).apply {
        setBackgroundColor(COLOR_BORDER)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)).apply {
            topMargin = verticalMargin
            bottomMargin = verticalMargin
        }
    }

    private fun actionLp(end: Boolean = false): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            if (!end) marginEnd = dp(8)
        }

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        v.toFloat(),
        resources.displayMetrics
    ).toInt()

    companion object {
        private val COLOR_BG = Color.parseColor("#0F1115")
        private val COLOR_TEXT = Color.parseColor("#F3F4F6")
        private val COLOR_MUTED = Color.parseColor("#9CA3AF")
        private val COLOR_BORDER = Color.parseColor("#2A2F3A")
        private val COLOR_CODE_BG = Color.parseColor("#1F242E")
        private val COLOR_OK = Color.parseColor("#4ADE80")
        private val COLOR_WARN = Color.parseColor("#FBBF24")
        private val COLOR_ERR = Color.parseColor("#F87171")
    }
}
