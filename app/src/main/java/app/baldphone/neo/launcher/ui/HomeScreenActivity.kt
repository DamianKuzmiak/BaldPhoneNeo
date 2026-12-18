// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.launcher.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.os.SystemClock
import android.speech.RecognizerIntent
import android.util.Log
import android.view.View
import android.view.WindowManager

import androidx.activity.OnBackPressedCallback
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.net.toUri
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.withStarted

import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import app.baldphone.neo.R
import app.baldphone.neo.activities.BaseActivity
import app.baldphone.neo.audio.OverlayVolumeFeedback
import app.baldphone.neo.data.Prefs
import app.baldphone.neo.data.StatusBarMode
import app.baldphone.neo.extensions.applyTopBarInsets
import app.baldphone.neo.extensions.ensureValidSurface
import app.baldphone.neo.features.notifications.ui.NotificationsActivity
import app.baldphone.neo.launcher.apps.data.AppsRepository
import app.baldphone.neo.launcher.data.TopBarItem
import app.baldphone.neo.launcher.reminder.LegacyAndroidNotice
import app.baldphone.neo.launcher.ui.topbar.TopBarView
import app.baldphone.neo.permissions.PermissionManager
import app.baldphone.neo.permissions.PermissionRepository
import app.baldphone.neo.settings.ui.SettingsActivity
import app.baldphone.neo.ui.dialogs.BaldDialog
import app.baldphone.neo.ui.dialogs.BaldSnackbar
import app.baldphone.neo.ui.dialogs.PinEntryDialog
import app.baldphone.neo.ui.dialogs.showErrorSnackbar
import app.baldphone.neo.ui.menu.showActionMenu
import app.baldphone.neo.utils.HomeAppUtils
import app.baldphone.neo.utils.startActivitySafe

import com.bald.uriah.baldphone.adapters.BaldPagerAdapter
import com.bald.uriah.baldphone.views.ViewPagerHolder
import com.bald.uriah.baldphone.views.home.NotesView

class HomeScreenActivity : BaseActivity() {
    private val viewModel: HomeScreenViewModel by viewModels()

    private val volumeFeedback by lazy { OverlayVolumeFeedback(this) }

    val recognizerManager = NotesView.RecognizerManager()

    var baldPagerAdapter: BaldPagerAdapter? = null
        private set

    private var viewPagerHolder: ViewPagerHolder? = null
    private var updatePagerJob: Job? = null

    private val speechRecognizerLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val spokenText =
                    result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
                        ?: return@registerForActivityResult
                recognizerManager.onSpeechRecognizerResult(spokenText)
            }
        }

    private var lastBackPressedTime = 0L
    private var isFirstResume = true
    private var permissionBannerDismissed = false
    private var permissionBanner: View? = null
    private var initialPrefsSnapshot: PrefsSnapshot? = null
    private var legacyAndroidNoticeDialog: BaldDialog? = null
    private var unlockSettingsDialog: BaldDialog? = null

    override val useTransparentNavBar: Boolean
        get() = true

    override fun onCreate(savedInstanceState: Bundle?) {
        Log.d(TAG, "onCreate")

        installSplashScreen()
        super.onCreate(savedInstanceState)

        initialPrefsSnapshot = PrefsSnapshot.capture()

        setContentView(R.layout.home_screen)
        setupViews()
        observeStateFlows()
    }

    override fun onStart() {
        super.onStart()
        Log.d(TAG, "onStart")

        // Handle prefs that might change while we were stopped
        if (initialPrefsSnapshot != null && initialPrefsSnapshot != PrefsSnapshot.capture()) {
            recreate()
            return
        }
    }

    override fun onStop() {
        unlockSettingsDialog?.dismiss()
        unlockSettingsDialog = null
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        Log.v(TAG, "onResume")

        if (isFinishing || isDestroyed) return

        // User may have returned from Settings after granting missing permissions.
        if (!permissionBannerDismissed) {
            PermissionRepository.refresh()
        }

        if (isFirstResume) {
            isFirstResume = false
            permissionBanner?.visibility = View.GONE
            lifecycleScope.launch {
                delay(PERMISSION_BANNER_DELAY.milliseconds)
                showPermissionBanner()
            }
        } else {
            showPermissionBanner()
        }

        lifecycleScope.launch {
            if (LegacyAndroidNotice.shouldShow(this@HomeScreenActivity)) {
                lifecycle.withStarted { showLegacyAndroidNoticeDialog() }
                return@launch
            }
        }
    }

    override fun onPostResume() {
        super.onPostResume()
        // Workaround for invalid surface on some devices (e.g. Xiaomi) — deferred to let
        // the window settle before checking.
        // ensureValidSurface() guards against stale state.
        lifecycleScope.launch {
            delay(SURFACE_CHECK_DELAY.milliseconds)
            ensureValidSurface()
        }
    }

    override fun onDestroy() {
        recognizerManager.setHomeScreen(null)
        updatePagerJob?.cancel()
        updatePagerJob = null
        viewPagerHolder = null
        baldPagerAdapter = null
        permissionBanner = null
        volumeFeedback.dismiss()
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (isFinishing || isDestroyed) return

        setIntent(intent)
        val isHomeLaunch = isHomeLaunch(intent)
        if (isHomeLaunch) {
            updateViewPager(animate = true, resetToHome = true)
        }
    }

    fun displaySpeechRecognizer() {
        try {
            speechRecognizerLauncher.launch(
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
            )
        } catch (e: ActivityNotFoundException) {
            Log.e(TAG, "Speech recognizer not found: ${e.message}")
            showErrorSnackbar(R.string.no_app_was_found)
        }
    }

    private fun setupViews() {
        viewPagerHolder = findViewById(R.id.view_pager_holder)

        val topBar = findViewById<View>(R.id.top_bar)
        if (resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE) {
            topBar.applyTopBarInsets()
        }
        setupTopBarButtons()

        val adapter = BaldPagerAdapter(this)
        baldPagerAdapter = adapter
        viewPagerHolder?.run {
            setViewPagerAdapter(adapter)
            setCurrentItem(adapter.startingPage)
        }

        recognizerManager.setHomeScreen(this)
        setupPermissionBanner()

        onBackPressedDispatcher.addCallback(this) {
            Log.v(TAG, "onBackPressed")
            handleBackPressed(this)
        }
    }

    private fun handleBackPressed(callback: OnBackPressedCallback) {
        val holder = viewPagerHolder
        val adapter = baldPagerAdapter

        if (holder == null || adapter == null) {
            callback.isEnabled = false
            onBackPressedDispatcher.onBackPressed()
            callback.isEnabled = true
            return
        }

        if (holder.viewPager.currentItem != adapter.startingPage) {
            holder.setCurrentItem(adapter.startingPage)
            return
        }

        val isHomeApp = HomeAppUtils.isDefaultLauncher(this)
        if (!isHomeApp) {
            val currentTime = SystemClock.elapsedRealtime()
            if (currentTime - lastBackPressedTime < BACK_PRESS_TIMEOUT) {
                finish()
            } else {
                lastBackPressedTime = currentTime
                BaldSnackbar.show(
                    this,
                    R.string.press_back_again_to_exit,
                    BaldSnackbar.TYPE_INFO,
                    BaldSnackbar.LENGTH_LONG
                )
            }
        }
    }

    private fun observeStateFlows() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    AppsRepository.pinnedAppsFlow.collect {
                        updateViewPager(animate = false, resetToHome = false)
                    }
                }
                launch {
                    viewModel.volumeChanges.collect { change -> volumeFeedback.show(change) }
                }
            }
        }
    }

    /**
     * Refreshes [baldPagerAdapter] app list.
     * Optionally resets the visible page to [BaldPagerAdapter.startingPage].
     */
    private fun updateViewPager(animate: Boolean, resetToHome: Boolean) {
        val adapter = baldPagerAdapter ?: return

        // Load off the UI thread; apply on the UI thread.
        updatePagerJob?.cancel()
        updatePagerJob =
            lifecycleScope.launch {
                val list = withContext(Dispatchers.IO) { adapter.loadAppList() }

                // Back on the main thread: skip if outdated or if the Activity/Adapter was destroyed.
                ensureActive()
                if (isFinishing || isDestroyed) return@launch
                val adapter = baldPagerAdapter ?: return@launch
                val holder = viewPagerHolder ?: return@launch

                adapter.obtainAppList(list)
                if (resetToHome) {
                    holder.viewPager.setCurrentItem(adapter.startingPage, animate)
                }
                holder.onDataChanged()
            }
    }

    private fun setupTopBarButtons() {
        findViewById<TopBarView>(R.id.top_bar).bind(
            lifecycleOwner = this,
            hiddenItems = Prefs.hiddenTopBarItems,
            actions =
                object : TopBarView.Actions {
                    override fun requestCameraPermission(onGranted: () -> Unit) {
                        PermissionManager.checkOrRequest(
                            this@HomeScreenActivity,
                            PermissionManager.CAMERA
                        ) { result ->
                            if (result == PermissionManager.GRANTED) {
                                onGranted()
                            }
                        }
                    }

                    override fun onBatteryClick(detailedDescription: String) {
                        BaldSnackbar.show(
                            this@HomeScreenActivity,
                            detailedDescription,
                            BaldSnackbar.TYPE_INFO,
                            BaldSnackbar.LENGTH_LONG
                        )
                    }

                    override fun onVolumeUp() = viewModel.raiseVolume()

                    override fun onVolumeDown() = viewModel.lowerVolume()

                    override fun onNotificationsClick() {
                        startActivitySafe(Intent(this@HomeScreenActivity, NotificationsActivity::class.java))
                    }

                    override fun onShowSettingsMenu(anchor: View) {
                        val isSettingsLockActive = Prefs.isSettingsLockActive
                        showActionMenu(anchor) {
                            val settingsLabel =
                                if (isSettingsLockActive) {
                                    getString(
                                        R.string.label_with_symbol,
                                        getString(R.string.settings),
                                        getString(R.string.lock_symbol)
                                    )
                                } else {
                                    getString(R.string.settings)
                                }

                            option(settingsLabel, R.drawable.ic_settings) {
                                val openSettings = {
                                    startActivity(Intent(this@HomeScreenActivity, SettingsActivity::class.java))
                                }
                                if (isSettingsLockActive) {
                                    showUnlockSettingsDialog(openSettings)
                                } else {
                                    openSettings()
                                }
                            }
                        }
                    }
                }
        )
    }

    /** Asks for the PIN and calls [onUnlocked] when it is correct. */
    private fun showUnlockSettingsDialog(onUnlocked: () -> Unit) {
        val pin = Prefs.settingsLockPin ?: return

        unlockSettingsDialog?.dismiss()
        val dialog = PinEntryDialog.show(this, pin) { onUnlocked() }
        dialog.setOnDismissListener { if (unlockSettingsDialog === dialog) unlockSettingsDialog = null }
        unlockSettingsDialog = dialog
    }

    private fun setupPermissionBanner() {
        val banner = findViewById<View>(R.id.permission_banner) ?: return
        permissionBanner = banner

        banner.findViewById<View>(R.id.permission_banner_text).setOnClickListener {
            startActivity(
                Intent(
                    this,
                    SettingsActivity::class.java
                ).setData("myapp://settings/system/permissions".toUri())
            )
        }
        banner.findViewById<View>(R.id.permission_banner_close).setOnClickListener {
            banner.visibility = View.GONE
            permissionBannerDismissed = true
        }
    }

    private fun showPermissionBanner() {
        val banner = permissionBanner ?: return
        val hasPermission = PermissionRepository.isMandatoryGranted(this)
        if (hasPermission) {
            banner.visibility = View.GONE
        } else if (!permissionBannerDismissed) {
            banner.visibility = View.VISIBLE
        }
    }

    private fun showLegacyAndroidNoticeDialog() {
        if (legacyAndroidNoticeDialog != null || isFinishing || isDestroyed) return

        legacyAndroidNoticeDialog =
            try {
                BaldDialog
                    .Builder(this)
                    .setIcon(R.drawable.ic_android)
                    .setTitle(R.string.dialog_legacy_title)
                    .setMessage(R.string.dialog_legacy_message)
                    .setPositiveButton(R.string.dialog_legacy_confirm) {
                        LegacyAndroidNotice.acknowledge(this)
                    }.setNegativeButton(R.string.cancel)
                    .setOnDismissListener { legacyAndroidNoticeDialog = null }
                    .show()
            } catch (e: WindowManager.BadTokenException) {
                Log.e(TAG, "Failed to show legacy Android notice dialog", e)
                null
            }
    }

    /** Snapshot for detecting background preference changes */
    private data class PrefsSnapshot(
        val accessibilityLevel: Int,
        val hiddenTopBarItems: Set<TopBarItem>,
        val noteVisible: Boolean,
        val statusBarMode: StatusBarMode
    ) {
        companion object {
            fun capture() =
                PrefsSnapshot(
                    accessibilityLevel = Prefs.accessibilityLevel.value,
                    hiddenTopBarItems = Prefs.hiddenTopBarItems,
                    noteVisible = Prefs.noteVisible,
                    statusBarMode = Prefs.statusBarMode
                )
        }
    }

    companion object {
        private val TAG = HomeScreenActivity::class.java.simpleName

        private const val BACK_PRESS_TIMEOUT = 3000L
        private const val PERMISSION_BANNER_DELAY = 2000L
        private const val SURFACE_CHECK_DELAY = 500L
    }
}

/** Returns `true` if the [intent] was launched from the Home button. */
private fun isHomeLaunch(intent: Intent?): Boolean {
    val isHome = intent?.hasCategory(Intent.CATEGORY_HOME) == true
    val source =
        when {
            intent == null -> "null intent"
            isHome -> "HOME"
            intent.action == Intent.ACTION_MAIN -> "LAUNCHER"
            else -> "UNKNOWN"
        }
    Log.d(HomeScreenActivity::class.java.simpleName, "launchSource: $source")
    return isHome
}
