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

package com.bald.uriah.baldphone.utils;

import android.graphics.Color;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import app.baldphone.neo.R;
import com.bald.uriah.baldphone.activities.BaldActivity;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * S - Static. Static methods which are used everywhere in the platform.
 */
public class S {
    public static final String BALD_IMPORTANT_MESSAGE = "Bald Important Message";

    public static void logImportant(@Nullable CharSequence charSequence) {
        Log.e(BALD_IMPORTANT_MESSAGE, String.valueOf(charSequence));
    }

    @StringRes
    public static int balddayToStringId(int baldDay) {
        switch (baldDay) {
            case 0:
                throw new RuntimeException("0 is not defined in a baldday int");
            case -1:
                throw new RuntimeException("-1 doesn't have a String id");
            case D.Days.SUNDAY:
                return R.string.sunday;
            case D.Days.MONDAY:
                return R.string.monday;
            case D.Days.TUESDAY:
                return R.string.tuesday;
            case D.Days.WEDNESDAY:
                return R.string.wednesday;
            case D.Days.THURSDAY:
                return R.string.thursday;
            case D.Days.FRIDAY:
                return R.string.friday;
            case D.Days.SATURDAY:
                return R.string.saturday;

        }
        throw new RuntimeException(baldDay + " is not defined in a specific baldday int");
    }

    public static String numberToAlarmString(int hours, int minutes) {
        return String.format("%s:%s", hours < 10 ? "0" + hours : hours, minutes < 10 ? "0" + minutes : minutes);
    }

    public static void showAreYouSureYouWantToDelete(@NonNull final String what, @NonNull final BaldActivity baldActivity, @NonNull final Runnable deleteRunnable) {
        final CharSequence title = String.format(baldActivity.getString(R.string.delete___), what);
        final CharSequence message = String.format(baldActivity.getString(R.string.are_you_sure_you_want_to_delete___), what);
        BDB.from(baldActivity)
                .setTitle(title)
                .setSubText(message)
                .setPositiveButtonListener((params -> {
                    deleteRunnable.run();
                    return true;
                }))
                .addFlag(BDialog.FLAG_YES | BDialog.FLAG_CANCEL)
                .setBaldActivityToAutoDismiss(baldActivity)
                .show();
    }

    public static <T> List<WeakReference<T>> cleanWeakList(List<WeakReference<T>> list) {
        final List<WeakReference<T>> ret = new ArrayList<>();
        for (WeakReference<T> tWeakReference : list) {
            final T t = tWeakReference.get();
            if (t != null)
                ret.add(new WeakReference<>(t));
        }
        return ret;
    }

    public static int blendColors(final int color1, final int color2, final float ratio) {
        final float inverseRation = 1f - ratio;
        final float r = (Color.red(color1) * ratio) + (Color.red(color2) * inverseRation);
        final float g = (Color.green(color1) * ratio) + (Color.green(color2) * inverseRation);
        final float b = (Color.blue(color1) * ratio) + (Color.blue(color2) * inverseRation);
        return Color.rgb((int) r, (int) g, (int) b);
    }
}
