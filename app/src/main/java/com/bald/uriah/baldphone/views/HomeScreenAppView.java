/*
 * Copyright 2019 Uriah Shaul Mandel
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.bald.uriah.baldphone.views;

import android.content.ComponentName;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.StringRes;

import app.baldphone.neo.features.contacts.ui.details.ContactDetailsActivity;
import app.baldphone.neo.launcher.apps.AppIconBinder;
import app.baldphone.neo.launcher.apps.data.db.AppEntry;

import app.baldphone.neo.R;
import app.baldphone.neo.features.contacts.model.PinnedContact;
import app.baldphone.neo.features.home.model.HomePinItem;
import com.bald.uriah.baldphone.utils.S;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;

public class HomeScreenAppView {
    public final ImageView iv_icon;
    private final BaldLinearLayoutButton child;
    private final TextView tv_name;

    public HomeScreenAppView(BaldLinearLayoutButton child) {
        this.child = child;
        tv_name = child.findViewById(R.id.et_name);
        iv_icon = child.findViewById(R.id.iv_icon);
    }

    public void setText(@StringRes int resId) {
        tv_name.setText(resId);
    }

    public void setText(CharSequence charSequence) {
        tv_name.setText(charSequence);
    }

    public void setIntent(final ComponentName componentName, final long userId) {
        child.setOnClickListener(v -> S.startComponentName(v.getContext(), componentName, userId));
    }

    public void setIntent(final String contactLookupKey) {
        child.setOnClickListener(v ->
            ContactDetailsActivity.openContact(v.getContext(), contactLookupKey, true));
    }

    public void setVisibility(int visibility) {
        child.setVisibility(visibility);
    }

    public void bind(final HomePinItem pinnable) {
        if (pinnable instanceof HomePinItem.App app) {
            final AppEntry appEntry = app.getAppEntry();
            setText(appEntry.getLabel());
            AppIconBinder.loadPic(appEntry, iv_icon);
            final ComponentName compName = ComponentName.unflattenFromString(appEntry.getComponentName());
            if (compName != null) {
                setIntent(compName, appEntry.getUserId());
            }
        } else if (pinnable instanceof HomePinItem.Contact contactItem) {
            final PinnedContact contact = contactItem.getPinnedContact();
            if (S.isValidContextForGlide(iv_icon.getContext())) {
                Glide
                    .with(iv_icon)
                    .load(contact.getPhotoUri())
                    .apply(new RequestOptions()
                        .error(R.drawable.face_on_button))
                    .into(iv_icon);
            }
            setText(contact.getName());
            setIntent(contact.getLookupKey());
        }
    }
}
