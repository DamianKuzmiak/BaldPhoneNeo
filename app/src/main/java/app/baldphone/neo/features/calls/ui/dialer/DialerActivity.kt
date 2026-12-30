// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.features.calls.ui.dialer

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.View

import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import app.baldphone.neo.R
import app.baldphone.neo.activities.BaseActivity
import app.baldphone.neo.data.DialpadSound
import app.baldphone.neo.data.Prefs
import app.baldphone.neo.databinding.DialerBinding
import app.baldphone.neo.databinding.DialpadButtonBinding
import app.baldphone.neo.features.calls.CallUiHelper
import app.baldphone.neo.features.contacts.data.ContactRepository
import app.baldphone.neo.features.contacts.ui.AddContactActivity
import app.baldphone.neo.features.contacts.ui.details.ContactDetailsActivity
import app.baldphone.neo.features.contacts.ui.list.ContactAdapter
import app.baldphone.neo.permissions.PermissionManager
import app.baldphone.neo.permissions.model.RuntimePermission
import app.baldphone.neo.settings.ui.SettingsActivity
import app.baldphone.neo.utils.getTextFromClipboard

class DialerActivity : BaseActivity() {
    private val viewModel: DialerViewModel by viewModels()
    private lateinit var binding: DialerBinding

    private val dtmfPlayer = DtmfPlayer { Prefs.dialpadSound != DialpadSound.OFF }
    private val digitSpeaker = DigitSpeaker(this) { Prefs.dialpadSound == DialpadSound.VOICE }
    private val contactAdapter by lazy {
        ContactAdapter(showPhoneNumbers = true) { contact ->
            ContactDetailsActivity.openContact(this, contact.lookupKey)
        }
    }

    private var isPageLoading = false

    override val useTransparentNavBar: Boolean
        get() = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = DialerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        lifecycle.addObserver(dtmfPlayer)
        lifecycle.addObserver(digitSpeaker)

        setupRecyclerView()
        setupDialPad()
        setupEmptyState()
        observeViewModel()

        // An unpermitted refresh would cache an empty list and skip the full
        // scan after the permission is later granted.
        if (RuntimePermission.ReadWriteContacts.isGranted(this)) {
            viewModel.refresh()
        }
    }

    private fun setupRecyclerView() {
        binding.contactsRecyclerView.apply {
            val lm = LinearLayoutManager(this@DialerActivity)
            layoutManager = lm
            adapter = contactAdapter
            setHasFixedSize(true)

            val divider = DividerItemDecoration(this@DialerActivity, DividerItemDecoration.VERTICAL)
            ContextCompat.getDrawable(this@DialerActivity, R.drawable.ll_divider)?.let(divider::setDrawable)
            addItemDecoration(divider)

            addOnScrollListener(
                object : RecyclerView.OnScrollListener() {
                    override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                        if (dy <= 0 || isPageLoading) return
                        val lastVisible = lm.findLastVisibleItemPosition()
                        val totalItems = contactAdapter.itemCount
                        val triggerIndex = totalItems - PREFETCH_THRESHOLD
                        if (totalItems >= ContactRepository.PAGE_SIZE && lastVisible >= triggerIndex) {
                            isPageLoading = true
                            Log.d(TAG, "Loading next page: lastVisible=$lastVisible, total=$totalItems")
                            viewModel.loadNextPage()
                        }
                    }
                }
            )
        }
    }

    private fun setupEmptyState() {
        binding.emptyStateContainer.btAddContact.setOnClickListener {
            PermissionManager.checkOrRequest(this, RuntimePermission.ReadWriteContacts) {
                onGranted {
                    viewModel.refresh()
                    AddContactActivity.start(this@DialerActivity, viewModel.rawNumber.value)
                }
            }
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.formattedNumber.collect { formatted ->
                        binding.dialPad.tvNumber.text = formatted
                        val isEmpty = formatted.isEmpty()
                        binding.dialPad.bBackspace.apply {
                            alpha = if (isEmpty) DISABLED_ALPHA else ENABLED_ALPHA
                            isEnabled = !isEmpty
                        }
                    }
                }
                launch {
                    viewModel.searchResults.collect { contacts ->
                        contactAdapter.submitList(contacts)
                        updateEmptyState(!contacts.isNullOrEmpty())
                        isPageLoading = false
                    }
                }
                launch {
                    viewModel.openSettingsEvent.collect {
                        if (!Prefs.isSettingsLockActive) return@collect

                        // Let the last DTMF tone finish before leaving the screen.
                        delay(DtmfPlayer.TONE_LENGTH_MS.toLong().milliseconds)
                        startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                "baldphone://settings/security".toUri(),
                                this@DialerActivity,
                                SettingsActivity::class.java
                            )
                        )
                        finish()
                    }
                }
            }
        }
    }

    private fun playDialpadSound(char: Char) {
        when (Prefs.dialpadSound) {
            DialpadSound.OFF -> Unit
            DialpadSound.DTMF -> dtmfPlayer.play(char)
            DialpadSound.VOICE -> if (!digitSpeaker.speak(char)) dtmfPlayer.play(char) // fallback
        }
    }

    private fun setupDialPad() {
        with(binding.dialPad) {
            fun handleDialClick(char: Char) {
                root.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                playDialpadSound(char)
                viewModel.addDigit(char)
            }

            val buttonList =
                listOf(
                    DialKey(b0, '0', "+"),
                    DialKey(b1, '1', null),
                    DialKey(b2, '2', getString(R.string.t9_key_2)),
                    DialKey(b3, '3', getString(R.string.t9_key_3)),
                    DialKey(b4, '4', getString(R.string.t9_key_4)),
                    DialKey(b5, '5', getString(R.string.t9_key_5)),
                    DialKey(b6, '6', getString(R.string.t9_key_6)),
                    DialKey(b7, '7', getString(R.string.t9_key_7)),
                    DialKey(b8, '8', getString(R.string.t9_key_8)),
                    DialKey(b9, '9', getString(R.string.t9_key_9)),
                    DialKey(bStar, '*', null),
                    DialKey(bHash, '#', null)
                )

            buttonList.forEach { key ->
                key.view.tvDigit.text = key.digit.toString()
                key.view.tvLetters.text = key.letters
                key.view.root.contentDescription =
                    buildString {
                        append(key.digit)
                        if (!key.letters.isNullOrEmpty()) {
                            append(", ").append(key.letters)
                        }
                    }
                key.view.root.setOnClickListener { handleDialClick(key.digit) }
            }

            b0.root.setOnLongClickListener {
                handleDialClick('+')
                true
            }

            bBackspace.setOnClickListener { viewModel.removeLastDigit() }
            bBackspace.setOnLongClickListener {
                viewModel.clearNumber()
                true
            }

            bCall.setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                if (viewModel.rawNumber.value.isBlank()) return@setOnClickListener
                PermissionManager.checkOrRequest(this@DialerActivity, RuntimePermission.CallPhone) {
                    onGranted {
                        CallUiHelper.call(this@DialerActivity, viewModel.rawNumber.value, directly = false)
                    }
                }
            }

            tvNumber.setOnLongClickListener {
                val text = getTextFromClipboard()
                viewModel.pasteNumber(text)
            }
        }
    }

    private fun updateEmptyState(hasContacts: Boolean) {
        binding.emptyStateContainer.root.visibility = if (hasContacts) View.GONE else View.VISIBLE
        binding.scrollingHelper.visibility = if (hasContacts) View.VISIBLE else View.INVISIBLE
    }

    private data class DialKey(
        val view: DialpadButtonBinding,
        val digit: Char,
        val letters: String?
    )

    companion object {
        private const val TAG = "DialerActivity"
        private const val PREFETCH_THRESHOLD = 10
        private const val DISABLED_ALPHA = 0.5f
        private const val ENABLED_ALPHA = 1.0f
    }
}
