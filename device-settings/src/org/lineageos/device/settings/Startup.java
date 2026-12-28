/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.device.settings;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import org.lineageos.device.settings.fastcharge.FastChargeController;

public class Startup extends BroadcastReceiver {

    private static final String TAG = "Startup";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        final String action = intent.getAction();
        if (lineageos.content.Intent.ACTION_INITIALIZE_LINEAGE_HARDWARE.equals(action)
                || Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)) {
            try {
                DeviceSettings.restoreSliderStates(context);
            } catch (Exception e) {
                Log.e(TAG, "Failed to restore slider states", e);
            }
            try {
                FastChargeController.getInstance(context).restore();
            } catch (Exception e) {
                Log.e(TAG, "Failed to restore fast charge state", e);
            }
        }
    }
}
