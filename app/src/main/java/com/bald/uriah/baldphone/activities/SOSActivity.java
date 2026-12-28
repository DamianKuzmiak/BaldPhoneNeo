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

package com.bald.uriah.baldphone.activities;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.provider.ContactsContract;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;

import kotlin.Unit;

import app.baldphone.neo.R;
import com.bald.uriah.baldphone.databases.contacts.MiniContact;
import com.bald.uriah.baldphone.utils.BaldToast;
import com.bald.uriah.baldphone.views.BaldLinearLayoutButton;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import app.baldphone.neo.features.calls.CallUiHelper;
import app.baldphone.neo.features.contacts.data.ContactRepository;
import app.baldphone.neo.features.contacts.ui.list.ContactsActivity;
import app.baldphone.neo.ui.dialogs.BaldDialog;
import app.baldphone.neo.utils.PhoneNumberUtils;

import static app.baldphone.neo.data.PrefsMigrations.LEGACY_CONTACTS_PREFS;

public class SOSActivity extends BaldActivity {
    private static final int MAX_PINNED_CONTACTS = 2;
    private static final String SOS_KEY = "PINNED_CONTACTS_SET_KEY_SOS";
    private static final String SOS_ORDER_KEY = "PINNED_CONTACTS_ORDER_KEY_SOS";

    private BaldLinearLayoutButton[] ec;
    private BaldLinearLayoutButton ecReal;

    private static void setupEC(BaldLinearLayoutButton baldLinearLayoutButton, MiniContact miniContact) {
        if (miniContact.photo != null)
            ((ImageView) baldLinearLayoutButton.getChildAt(0)).setImageURI(Uri.parse(miniContact.photo));
        else
            ((ImageView) baldLinearLayoutButton.getChildAt(0)).setImageResource(R.drawable.face_on_button);

        ((TextView) baldLinearLayoutButton.getChildAt(1)).setText(miniContact.name);
        baldLinearLayoutButton.setOnClickListener(v -> {
            String phoneNumber = ContactRepository.Companion.getInstance(v.getContext()).resolvePhoneNumberJava(miniContact.lookupKey);
            if (phoneNumber != null) {
                CallUiHelper.INSTANCE.callDirectly(v.getContext(), phoneNumber);
            } else {
                BaldToast.error(v.getContext(), "Could not find a phone number for this contact");
            }
        });
    }    private final ActivityResultLauncher<Intent> pickContactLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    final String lookupKey = result.getData().getStringExtra(ContactsActivity.EXTRA_CONTACT_LOOKUP_KEY);
                    if (lookupKey != null) {
                        PinHelper.pinContact(this, lookupKey);
                        refreshContacts();
                    }
                }
            }
    );

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_sos);
        ec = new BaldLinearLayoutButton[]{findViewById(R.id.ec1), findViewById(R.id.ec2)};
        ecReal = findViewById(R.id.ec_real);
        final String emergencyNo = PhoneNumberUtils.INSTANCE.getPrimaryEmergencyNumber(this);
        ((TextView) findViewById(R.id.ec_label)).setText(
                getString(R.string.text_with_count, getString(R.string.emergency_services), emergencyNo));
    }

    @Override
    protected void onStart() {
        super.onStart();
        refreshContacts();
    }

    private void refreshContacts() {
        final View.OnClickListener addContactListener = v -> {
            Intent intent = new Intent(getApplicationContext(), ContactsActivity.class);
            intent.putExtra(ContactsActivity.EXTRA_PICK_CONTACT, true);
            pickContactLauncher.launch(intent);
        };
        final List<MiniContact> miniContacts = PinHelper.getAllPinnedContacts(this);
        final int size = miniContacts == null ? 0 : miniContacts.size();
        for (int i = 0; i < MAX_PINNED_CONTACTS; i++) {
            if (size > i) {
                final MiniContact contact = miniContacts.get(i);
                setupEC(ec[i], contact);
                ec[i].setOnLongClickListener(v -> {
                    confirmRemoval(contact);
                    return true;
                });
            } else {
                ec[i].setOnClickListener(addContactListener);
                ec[i].setOnLongClickListener(null);
                ec[i].setLongClickable(false);
            }
        }

        ecReal.setOnClickListener((v) -> callEmergencyNumber());
    }

    private void confirmRemoval(MiniContact contact) {
        final String name = contact.name != null ? contact.name : getString(R.string.unknown);
        new BaldDialog.Builder(this)
                .setTitle(name)
                .setMessage(R.string.sos_remove_message)
                .setPositiveButton(R.string.sos_remove_confirm, dialog -> {
                    PinHelper.removeContact(this, contact.lookupKey);
                    // Rebuild so the freed button gets its empty look back.
                    recreate();
                    return Unit.INSTANCE;
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void callEmergencyNumber() {
        String emergencyNumber = PhoneNumberUtils.INSTANCE.getPrimaryEmergencyNumber(this);
        CallUiHelper.INSTANCE.callDirectly(this, emergencyNumber);
    }

    @Override
    protected int requiredPermissions() {
        return PERMISSION_CALL_PHONE | PERMISSION_READ_CONTACTS;
    }

    public static class PinHelper {
        /**
         * @return true if succeeded
         */
        public static boolean pinContact(Context context, String lookupKey) {
            final SharedPreferences sharedPreferences = context.getSharedPreferences(LEGACY_CONTACTS_PREFS, Context.MODE_PRIVATE);
            final Set<String> befSet = sharedPreferences.getStringSet(SOS_KEY, null);
            final Set<String> newSet;
            if (befSet == null)
                newSet = new HashSet<>();
            else {
                if (befSet.size() >= SOSActivity.MAX_PINNED_CONTACTS)
                    return false;
                else
                    newSet = new HashSet<>(befSet);
            }
            newSet.add(lookupKey);
            final List<String> order = readOrder(sharedPreferences);
            order.remove(lookupKey);
            order.add(lookupKey);
            sharedPreferences.edit()
                    .putStringSet(SOS_KEY, newSet)
                    .putString(SOS_ORDER_KEY, TextUtils.join("\n", order))
                    .apply();
            return true;
        }

        public static boolean isPinned(Context context, String lookupKey) {
            Set<String> set = context.getSharedPreferences(LEGACY_CONTACTS_PREFS, Context.MODE_PRIVATE).getStringSet(SOS_KEY, null);
            return set != null && set.contains(lookupKey);
        }

        public static void removeContact(Context context, String lookupKey) {
            final SharedPreferences sharedPreferences = context.getSharedPreferences(LEGACY_CONTACTS_PREFS, Context.MODE_PRIVATE);
            final Set<String> befSet = sharedPreferences.getStringSet(SOS_KEY, null);
            final Set<String> newSet;
            if (befSet == null)
                newSet = new HashSet<>();
            else
                newSet = new HashSet<>(befSet);
            newSet.remove(lookupKey);
            final List<String> order = readOrder(sharedPreferences);
            order.remove(lookupKey);
            sharedPreferences.edit()
                    .putStringSet(SOS_KEY, newSet)
                    .putString(SOS_ORDER_KEY, TextUtils.join("\n", order))
                    .apply();
        }

        private static List<String> readOrder(SharedPreferences preferences) {
            final String raw = preferences.getString(SOS_ORDER_KEY, "");
            return raw.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(raw.split("\n")));
        }

        /**
         * @param context
         * @return sorted list of lookup keys
         */
        private static List<MiniContact> getAllPinnedContacts(Context context) {
            final Set<String> lookupKeys = context.getSharedPreferences(LEGACY_CONTACTS_PREFS, Context.MODE_PRIVATE).getStringSet(SOS_KEY, null);
            if (lookupKeys == null)
                return null;
            final List<MiniContact> ret = new ArrayList<>(lookupKeys.size());
            final ContentResolver contentResolver = context.getContentResolver();
            for (String lookupKey :
                    lookupKeys) {
                try (Cursor cursor = contentResolver.query(
                        ContactsContract.Contacts.CONTENT_URI,
                        MiniContact.PROJECTION,
                        ContactsContract.Data.LOOKUP_KEY + " = ?",
                        new String[]{
                                lookupKey
                        }, null)) {
                    if (cursor.moveToFirst()) {
                        ret.add(new MiniContact(
                                lookupKey,
                                cursor.getString(cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)),
                                cursor.getString(cursor.getColumnIndex(ContactsContract.Contacts.PHOTO_URI)),
                                cursor.getInt(cursor.getColumnIndex(ContactsContract.Contacts._ID)),
                                cursor.getInt(cursor.getColumnIndex(ContactsContract.Contacts.STARRED)) == 1
                        ));
                    } else {
                        removeContact(context, lookupKey);
                    }

                } catch (Exception e) {
                    throw new AssertionError(e);
                }
            }
            // Contacts keep the order in which they were added; those added before this
            // order was stored go last, alphabetically.
            final List<String> order = readOrder(context.getSharedPreferences(LEGACY_CONTACTS_PREFS, Context.MODE_PRIVATE));
            Collections.sort(ret, (o1, o2) -> {
                int i1 = order.indexOf(o1.lookupKey);
                int i2 = order.indexOf(o2.lookupKey);
                if (i1 < 0) i1 = Integer.MAX_VALUE;
                if (i2 < 0) i2 = Integer.MAX_VALUE;
                return i1 != i2 ? Integer.compare(i1, i2) : String.valueOf(o1.name).compareTo(String.valueOf(o2.name));
            });
            return ret;
        }
    }


}
