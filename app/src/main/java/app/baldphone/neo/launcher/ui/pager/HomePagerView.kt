// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.launcher.ui.pager

import android.content.Context
import android.content.res.Configuration
import android.util.AttributeSet
import android.view.LayoutInflater

import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.viewpager2.widget.ViewPager2

import com.google.android.material.tabs.TabLayoutMediator

import app.baldphone.neo.data.Prefs
import app.baldphone.neo.databinding.ViewHomePagerBinding
import app.baldphone.neo.extensions.applyTopBarInsets
import app.baldphone.neo.launcher.ui.HomeScreenActivity

/**
 * Home Screen pager: a [ViewPager2] with the Home Screen pages, page dots and,
 * when swiping is disabled in the settings, previous/next arrow buttons.
 *
 * Call [setup] once, then [submitPages] whenever the pages change.
 */
class HomePagerView
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = 0
    ) : android.widget.LinearLayout(context, attrs, defStyleAttr) {
        /** `false` when the user turned off swiping and uses the arrow buttons instead. */
        private val isSwipeEnabled = Prefs.isTouchScrollingEnabled

        private val binding = ViewHomePagerBinding.inflate(LayoutInflater.from(context), this)
        private val viewPager = binding.pager

        private lateinit var pagesAdapter: HomePagerAdapter

        private var shouldOpenMainPageOnFirstSubmit = false

        /** Whether the current page is [HomePageItem.Main]. */
        val isOnMainPage: Boolean
            get() = viewPager.currentItem == mainPageIndex(currentPages)

        private val currentPages: List<HomePageItem>
            get() = pagesAdapter.currentList

        init {
            orientation = VERTICAL

            // In portrait the top bar handles the top inset.
            // In landscape, it is on the side, so the pages must do.
            if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
                viewPager.applyTopBarInsets()
            }

            viewPager.isUserInputEnabled = isSwipeEnabled
            viewPager.offscreenPageLimit = 1
            viewPager.registerOnPageChangeCallback(
                object : ViewPager2.OnPageChangeCallback() {
                    override fun onPageSelected(position: Int) {
                        updateNavigationVisibility()
                    }
                }
            )

            binding.arrows.leftArrow.setOnClickListener { viewPager.currentItem -= 1 }
            binding.arrows.rightArrow.setOnClickListener { viewPager.currentItem += 1 }
        }

        /** Connects the pager to its adapter. Must be called once, before [submitPages]. */
        fun setup(homeScreen: HomeScreenActivity) {
            check(!::pagesAdapter.isInitialized) { "setup() was already called" }
            pagesAdapter = HomePagerAdapter(homeScreen)
            viewPager.adapter = pagesAdapter
            TabLayoutMediator(binding.dots.tab, viewPager) { _, _ -> }.attach()
        }

        /**
         * Makes the first [submitPages] open [HomePageItem.Main]. Call it on a fresh start only; when the
         * activity is recreated, ViewPager2 restores the page that was shown.
         */
        fun openMainPageOnFirstSubmit() {
            shouldOpenMainPageOnFirstSubmit = true
        }

        /**
         * Shows [pages]. ViewPager2 keeps the current page, or moves to a remaining page when the current
         * one was removed. The first call may open [HomePageItem.Main], see [openMainPageOnFirstSubmit].
         */
        fun submitPages(pages: List<HomePageItem>) {
            pagesAdapter.submitList(pages) {
                if (shouldOpenMainPageOnFirstSubmit) {
                    shouldOpenMainPageOnFirstSubmit = false
                    viewPager.setCurrentItem(mainPageIndex(pages), false)
                }
                updateNavigationVisibility()
            }
        }

        /** Shows [HomePageItem.Main]. */
        fun goToMainPage() {
            viewPager.setCurrentItem(mainPageIndex(currentPages), true)
        }

        /** Hides the dots and arrows when there is only one page; hides an arrow at the first/last page. */
        private fun updateNavigationVisibility() {
            val pageCount = currentPages.size
            val hasMultiplePages = pageCount > 1
            val position = viewPager.currentItem

            binding.dots.tab.isVisible = hasMultiplePages

            binding.arrows.root.isVisible = !isSwipeEnabled && hasMultiplePages
            binding.arrows.leftArrow.isInvisible = position <= 0
            binding.arrows.rightArrow.isInvisible = position + 1 >= pageCount
        }
    }
