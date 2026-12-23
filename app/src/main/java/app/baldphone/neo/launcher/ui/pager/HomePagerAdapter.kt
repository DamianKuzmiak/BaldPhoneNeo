// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.launcher.ui.pager

import android.view.View
import android.view.ViewGroup

import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

import app.baldphone.neo.core.assisttouch.enableAssistTouchHierarchy
import app.baldphone.neo.launcher.ui.HomePage1
import app.baldphone.neo.launcher.ui.HomePage2
import app.baldphone.neo.launcher.ui.HomePage3
import app.baldphone.neo.launcher.ui.HomeScreenActivity

/**
 * ViewPager2 adapter for the Home Screen pages ([HomePageItem]).
 */
class HomePagerAdapter(private val homeScreen: HomeScreenActivity) :
    ListAdapter<HomePageItem, HomePagerAdapter.PageViewHolder>(DiffCallback) {
    class PageViewHolder(val page: View) : RecyclerView.ViewHolder(page)

    override fun getItemViewType(position: Int): Int =
        when (getItem(position)) {
            HomePageItem.Main -> VIEW_TYPE_MAIN
            HomePageItem.Page2 -> VIEW_TYPE_PAGE2
            is HomePageItem.Page3 -> VIEW_TYPE_PAGE3
        }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageViewHolder {
        val page =
            when (viewType) {
                VIEW_TYPE_PAGE2 -> HomePage2(homeScreen)
                VIEW_TYPE_MAIN -> HomePage1(homeScreen)
                VIEW_TYPE_PAGE3 -> HomePage3(homeScreen)
                else -> throw IllegalArgumentException("Unknown view type: $viewType")
            }
        // ViewPager2 requires every page to fill the whole pager.
        page.layoutParams =
            RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        // HomePage3 tiles become clickable only in bind(), so they are handled in onBindViewHolder.
        if (viewType != VIEW_TYPE_PAGE3) {
            page.enableAssistTouchHierarchy()
        }
        return PageViewHolder(page)
    }

    override fun onBindViewHolder(holder: PageViewHolder, position: Int) {
        val item = getItem(position)
        if (item is HomePageItem.Page3) {
            val pinsPage = holder.page as HomePage3
            pinsPage.bind(item.items)

            pinsPage.enableAssistTouchHierarchy() // Safe to call on every bind
        }
    }

    override fun onViewRecycled(holder: PageViewHolder) {
        (holder.page as? HomePage3)?.recycle()
        super.onViewRecycled(holder)
    }

    /** Compares Home Screen pages by type (and index for pins pages), then by content. */
    private object DiffCallback : DiffUtil.ItemCallback<HomePageItem>() {
        override fun areItemsTheSame(oldItem: HomePageItem, newItem: HomePageItem): Boolean =
            when (oldItem) {
                is HomePageItem.Page3 -> newItem is HomePageItem.Page3 && oldItem.index == newItem.index
                else -> oldItem == newItem
            }

        override fun areContentsTheSame(oldItem: HomePageItem, newItem: HomePageItem): Boolean = oldItem == newItem
    }

    private companion object {
        const val VIEW_TYPE_PAGE2 = 0
        const val VIEW_TYPE_MAIN = 1
        const val VIEW_TYPE_PAGE3 = 2
    }
}
