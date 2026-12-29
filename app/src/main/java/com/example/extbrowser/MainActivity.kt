package com.example.extbrowser

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.UUID

class MainActivity : AppCompatActivity() {

    private data class BrowserTab(
        val id: String = UUID.randomUUID().toString(),
        val session: GeckoSession,
        var title: String = "Tab Baru",
        var url: String = HOME_URL,
        var canGoBack: Boolean = false,
        var canGoForward: Boolean = false,
        var desktopMode: Boolean = false
    )

    private lateinit var runtime: GeckoRuntime
    private lateinit var geckoView: GeckoView
    private lateinit var urlBar: EditText
    private lateinit var progressBar: ProgressBar
    private lateinit var btnBack: ImageButton
    private lateinit var btnForward: ImageButton
    private lateinit var btnReload: ImageButton
    private lateinit var btnHome: ImageButton
    private lateinit var btnExtensions: ImageButton
    private lateinit var btnTabsContainer: FrameLayout
    private lateinit var btnTabs: TextView
    private lateinit var btnMenu: ImageButton

    private val tabs = mutableListOf<BrowserTab>()
    private var currentTabIndex = -1
    private var isLoading = false

    private val installPromptDelegate = object : WebExtensionController.PromptDelegate {
        override fun onInstallPrompt(extension: WebExtension): GeckoResult<AllowOrDeny>? {
            val result = GeckoResult<AllowOrDeny>()
            runOnUiThread {
                val extName = extension.metaData.name ?: extension.id
                val extVersion = extension.metaData.version
                val desc = extension.metaData.description?.takeIf { it.isNotBlank() } ?: "-"

                AlertDialog.Builder(this@MainActivity)
                    .setTitle(getString(R.string.confirm_install_title))
                    .setMessage(
                        "Nama: $extName\nVersi: $extVersion\n\n$desc\n\nPasang ekstensi ini?"
                    )
                    .setPositiveButton(R.string.install) { _, _ ->
                        result.complete(AllowOrDeny.ALLOW)
                    }
                    .setNegativeButton(R.string.cancel) { _, _ ->
                        result.complete(AllowOrDeny.DENY)
                    }
                    .setOnCancelListener {
                        result.complete(AllowOrDeny.DENY)
                    }
                    .show()
            }
            return result
        }
    }

    private val xpiPickerLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                installExtensionFromContentUri(uri)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        runtime = (application as BrowserApplication).geckoRuntime
        runtime.webExtensionController.promptDelegate = installPromptDelegate

        bindViews()
        setupListeners()
        setupBackNavigation()

        val initialUrl = extractUrlFromIntent(intent) ?: HOME_URL
        createAndSelectTab(initialUrl, openNow = true)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val url = extractUrlFromIntent(intent)
        if (!url.isNullOrBlank()) {
            createAndSelectTab(url, openNow = true)
        }
    }

    override fun onDestroy() {
        if (runtime.webExtensionController.promptDelegate === installPromptDelegate) {
            runtime.webExtensionController.promptDelegate = null
        }
        if (geckoView.session != null) {
            geckoView.releaseSession()
        }
        for (tab in tabs) {
            if (tab.session.isOpen) {
                tab.session.close()
            }
        }
        tabs.clear()
        super.onDestroy()
    }

    private fun bindViews() {
        geckoView = findViewById(R.id.geckoView)
        urlBar = findViewById(R.id.urlBar)
        progressBar = findViewById(R.id.progressBar)
        btnBack = findViewById(R.id.btnBack)
        btnForward = findViewById(R.id.btnForward)
        btnReload = findViewById(R.id.btnReload)
        btnHome = findViewById(R.id.btnHome)
        btnExtensions = findViewById(R.id.btnExtensions)
        btnTabsContainer = findViewById(R.id.btnTabsContainer)
        btnTabs = findViewById(R.id.btnTabs)
        btnMenu = findViewById(R.id.btnMenu)
    }

    private fun setupListeners() {
        urlBar.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_DONE) {
                hideKeyboard()
                urlBar.clearFocus()
                loadInput(urlBar.text.toString())
                true
            } else {
                false
            }
        }

        btnBack.setOnClickListener {
            currentTab()?.session?.goBack()
        }

        btnForward.setOnClickListener {
            currentTab()?.session?.goForward()
        }

        btnReload.setOnClickListener {
            val tab = currentTab() ?: return@setOnClickListener
            if (isLoading) {
                tab.session.stop()
            } else {
                tab.session.reload()
            }
        }

        btnHome.setOnClickListener {
            currentTab()?.session?.loadUri(HOME_URL)
        }

        btnExtensions.setOnClickListener {
            showExtensionsDialog()
        }

        btnTabsContainer.setOnClickListener {
            showTabsDialog()
        }

        btnMenu.setOnClickListener {
            showMenuDialog()
        }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val tab = currentTab()
                if (tab != null && tab.canGoBack) {
                    tab.session.goBack()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    private fun currentTab(): BrowserTab? {
        return tabs.getOrNull(currentTabIndex)
    }

    private fun attachSession(session: GeckoSession) {
        if (geckoView.session !== session) {
            if (geckoView.session != null) {
                geckoView.releaseSession()
            }
            geckoView.setSession(session)
        }
    }

    private fun createAndSelectTab(initialUrl: String?, openNow: Boolean): BrowserTab {
        val session = GeckoSession()
        val tab = BrowserTab(
            session = session,
            url = initialUrl ?: HOME_URL
        )
        attachDelegates(tab)
        tabs.add(tab)
        currentTabIndex = tabs.lastIndex

        if (openNow && !session.isOpen) {
            session.open(runtime)
        }
        attachSession(session)
        updateUiForTab(tab)

        if (openNow && !initialUrl.isNullOrBlank()) {
            session.loadUri(initialUrl)
        }
        return tab
    }

    private fun switchToTab(index: Int) {
        val tab = tabs.getOrNull(index) ?: return
        currentTabIndex = index
        if (!tab.session.isOpen) {
            tab.session.open(runtime)
        }
        attachSession(tab.session)
        updateUiForTab(tab)
    }

    private fun closeTab(index: Int) {
        if (index !in tabs.indices) return
        val removed = tabs.removeAt(index)
        if (removed.session === geckoView.session) {
            geckoView.releaseSession()
        }
        if (removed.session.isOpen) {
            removed.session.close()
        }

        if (tabs.isEmpty()) {
            createAndSelectTab(HOME_URL, openNow = true)
        } else {
            val nextIndex = index.coerceAtMost(tabs.lastIndex)
            switchToTab(nextIndex)
        }
    }

    private fun attachDelegates(tab: BrowserTab) {
        tab.session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onLocationChange(
                session: GeckoSession,
                url: String?,
                perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean
            ) {
                if (!url.isNullOrBlank()) {
                    tab.url = url
                }
                if (tab === currentTab()) {
                    runOnUiThread {
                        if (!urlBar.hasFocus()) {
                            urlBar.setText(tab.url)
                        }
                    }
                }
            }

            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                tab.canGoBack = canGoBack
                if (tab === currentTab()) {
                    runOnUiThread { updateNavButtons(tab) }
                }
            }

            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                tab.canGoForward = canGoForward
                if (tab === currentTab()) {
                    runOnUiThread { updateNavButtons(tab) }
                }
            }

            override fun onNewSession(
                session: GeckoSession,
                uri: String
            ): GeckoResult<GeckoSession>? {
                // GeckoView opens the returned session automatically; do NOT call open().
                val newTab = createAndSelectTab(uri, openNow = false)
                return GeckoResult.fromValue(newTab.session)
            }
        }

        tab.session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                tab.url = url
                if (tab === currentTab()) {
                    isLoading = true
                    runOnUiThread {
                        progressBar.visibility = View.VISIBLE
                        progressBar.progress = 10
                        btnReload.setImageResource(R.drawable.ic_close)
                        if (!urlBar.hasFocus()) {
                            urlBar.setText(url)
                        }
                    }
                }
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                if (tab === currentTab()) {
                    runOnUiThread {
                        progressBar.progress = progress
                    }
                }
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                if (tab === currentTab()) {
                    isLoading = false
                    runOnUiThread {
                        progressBar.visibility = View.GONE
                        btnReload.setImageResource(R.drawable.ic_refresh)
                    }
                }
            }
        }

        tab.session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                if (!title.isNullOrBlank()) {
                    tab.title = title
                }
            }

            override fun onCloseRequest(session: GeckoSession) {
                runOnUiThread {
                    val idx = tabs.indexOfFirst { it.session === session }
                    if (idx >= 0) {
                        closeTab(idx)
                    }
                }
            }
        }
    }

    private fun updateUiForTab(tab: BrowserTab) {
        urlBar.setText(tab.url)
        btnTabs.text = tabs.size.toString()
        updateNavButtons(tab)
    }

    private fun updateNavButtons(tab: BrowserTab) {
        btnBack.isEnabled = tab.canGoBack
        btnBack.alpha = if (tab.canGoBack) 1.0f else 0.4f
        btnForward.isEnabled = tab.canGoForward
        btnForward.alpha = if (tab.canGoForward) 1.0f else 0.4f
        btnTabs.text = tabs.size.toString()
    }

    private fun loadInput(raw: String) {
        val text = raw.trim()
        if (text.isEmpty()) return

        val url = when {
            text.startsWith("http://", ignoreCase = true) ||
                text.startsWith("https://", ignoreCase = true) ||
                text.startsWith("about:", ignoreCase = true) ||
                text.startsWith("file://", ignoreCase = true) -> text
            !text.contains(" ") && text.contains(".") -> "https://$text"
            else -> "https://www.google.com/search?q=${URLEncoder.encode(text, "UTF-8")}"
        }
        currentTab()?.session?.loadUri(url)
    }

    private fun extractUrlFromIntent(intent: Intent?): String? {
        if (intent?.action == Intent.ACTION_VIEW) {
            return intent.dataString
        }
        return null
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(urlBar.windowToken, 0)
    }

    private fun showMenuDialog() {
        val tab = currentTab() ?: return
        val desktopLabel = if (tab.desktopMode) {
            "Mode Desktop: AKTIF (Matikan)"
        } else {
            "Mode Desktop: NONAKTIF (Aktifkan)"
        }
        val items = arrayOf(
            "Tab Baru",
            desktopLabel,
            "Kelola Ekstensi (.xpi)",
            "Buka Mozilla Add-ons",
            "Buka about:config"
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.app_name)
            .setItems(items) { _, which ->
                when (which) {
                    0 -> createAndSelectTab(HOME_URL, openNow = true)
                    1 -> {
                        tab.desktopMode = !tab.desktopMode
                        tab.session.settings.userAgentMode = if (tab.desktopMode) {
                            GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
                        } else {
                            GeckoSessionSettings.USER_AGENT_MODE_MOBILE
                        }
                        tab.session.reload()
                        Toast.makeText(
                            this,
                            if (tab.desktopMode) "Mode desktop aktif" else "Mode mobile aktif",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    2 -> showExtensionsDialog()
                    3 -> createAndSelectTab("https://addons.mozilla.org/", openNow = true)
                    4 -> createAndSelectTab("about:config", openNow = true)
                }
            }
            .show()
    }

    private fun showTabsDialog() {
        val labels = tabs.mapIndexed { idx, tab ->
            val prefix = if (idx == currentTabIndex) "● " else ""
            val title = tab.title.ifBlank { tab.url }
            "$prefix$title"
        }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Tab (${tabs.size})")
            .setItems(labels) { _, which ->
                switchToTab(which)
            }
            .setPositiveButton("+ Tab Baru") { _, _ ->
                createAndSelectTab(HOME_URL, openNow = true)
            }
            .setNeutralButton("Tutup Tab Aktif") { _, _ ->
                closeTab(currentTabIndex)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showExtensionsDialog() {
        runtime.webExtensionController.list().accept(
            { list ->
                runOnUiThread {
                    val installed = list ?: emptyList()
                    val actions = mutableListOf<String>()
                    actions.add("+ Pasang dari File .xpi")
                    actions.add("+ Pasang dari URL .xpi")
                    actions.add("Buka addons.mozilla.org")

                    for (ext in installed) {
                        val name = ext.metaData.name ?: ext.id
                        val ver = ext.metaData.version
                        val status = if (ext.metaData.disabledFlags == 0) "Aktif" else "Nonaktif"
                        actions.add("[$status] $name v$ver")
                    }

                    AlertDialog.Builder(this)
                        .setTitle("Ekstensi (${installed.size})")
                        .setItems(actions.toTypedArray()) { _, which ->
                            when (which) {
                                0 -> xpiPickerLauncher.launch(arrayOf("*/*"))
                                1 -> showInstallFromUrlDialog()
                                2 -> createAndSelectTab(
                                    "https://addons.mozilla.org/",
                                    openNow = true
                                )
                                else -> showExtensionActionsDialog(installed[which - 3])
                            }
                        }
                        .setNegativeButton(R.string.close, null)
                        .show()
                }
            },
            { error ->
                runOnUiThread {
                    Toast.makeText(
                        this,
                        "Gagal memuat daftar ekstensi: ${error?.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        )
    }

    private fun showInstallFromUrlDialog() {
        val input = EditText(this).apply {
            hint = "https://addons.mozilla.org/.../file.xpi"
            inputType = InputType.TYPE_TEXT_VARIATION_URI
            val pad = (16 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
        }

        AlertDialog.Builder(this)
            .setTitle("Pasang Ekstensi dari URL (.xpi)")
            .setView(input)
            .setPositiveButton(R.string.install) { _, _ ->
                val url = input.text.toString().trim()
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    installExtensionUri(url)
                } else {
                    Toast.makeText(
                        this,
                        "Masukkan URL http:// atau https:// yang valid",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun installExtensionFromContentUri(contentUri: Uri) {
        try {
            val extDir = File(filesDir, "extensions").apply { mkdirs() }
            val dest = File(extDir, "ext_${System.currentTimeMillis()}.xpi")
            contentResolver.openInputStream(contentUri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: throw IllegalStateException("Tidak dapat membuka file.")

            installExtensionUri(Uri.fromFile(dest).toString())
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Gagal membaca file .xpi: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun installExtensionUri(uri: String) {
        Toast.makeText(this, "Memasang ekstensi...", Toast.LENGTH_SHORT).show()
        runtime.webExtensionController.install(uri).accept(
            { extension ->
                runOnUiThread {
                    val name = extension?.metaData?.name ?: extension?.id ?: "Ekstensi"
                    Toast.makeText(
                        this,
                        "$name berhasil dipasang",
                        Toast.LENGTH_LONG
                    ).show()
                }
            },
            { error ->
                runOnUiThread {
                    Toast.makeText(
                        this,
                        "Gagal memasang ekstensi: ${error?.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        )
    }

    private fun showExtensionActionsDialog(extension: WebExtension) {
        val isEnabled = extension.metaData.disabledFlags == 0
        val name = extension.metaData.name ?: extension.id
        val optionsUrl = extension.metaData.optionsPageUrl

        val options = mutableListOf<String>()
        options.add(if (isEnabled) "Nonaktifkan" else "Aktifkan")
        if (!optionsUrl.isNullOrBlank()) {
            options.add("Buka Pengaturan Ekstensi")
        }
        options.add("Hapus Ekstensi")

        AlertDialog.Builder(this)
            .setTitle("$name v${extension.metaData.version}")
            .setItems(options.toTypedArray()) { _, which ->
                when (options[which]) {
                    "Aktifkan" -> {
                        runtime.webExtensionController
                            .enable(extension, WebExtensionController.EnableSource.USER)
                            .accept(
                                {
                                    runOnUiThread {
                                        Toast.makeText(this, "$name diaktifkan", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                { err ->
                                    runOnUiThread {
                                        Toast.makeText(this, "Gagal: ${err?.message}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                    }
                    "Nonaktifkan" -> {
                        runtime.webExtensionController
                            .disable(extension, WebExtensionController.EnableSource.USER)
                            .accept(
                                {
                                    runOnUiThread {
                                        Toast.makeText(this, "$name dinonaktifkan", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                { err ->
                                    runOnUiThread {
                                        Toast.makeText(this, "Gagal: ${err?.message}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                    }
                    "Buka Pengaturan Ekstensi" -> {
                        if (!optionsUrl.isNullOrBlank()) {
                            createAndSelectTab(optionsUrl, openNow = true)
                        }
                    }
                    "Hapus Ekstensi" -> {
                        runtime.webExtensionController.uninstall(extension).accept(
                            {
                                runOnUiThread {
                                    Toast.makeText(this, "$name dihapus", Toast.LENGTH_SHORT).show()
                                }
                            },
                            { err ->
                                runOnUiThread {
                                    Toast.makeText(this, "Gagal menghapus: ${err?.message}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }
            }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    companion object {
        private const val HOME_URL = "https://www.google.com"
    }
}
