package org.lineageos.device.settings.banner;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.TextView;

import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import org.lineageos.device.settings.R;

public class DeviceBannerPreference extends Preference {
    private BannerStats.Snapshot mSnap;

    public DeviceBannerPreference(Context c, AttributeSet a) {
        super(c, a);
        setLayoutResource(R.layout.preference_device_banner);
        setSelectable(false);
    }

    public void refreshStats() {
        mSnap = BannerStats.read(getContext());
        notifyChanged();
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder h) {
        super.onBindViewHolder(h);
        h.setDividerAllowedAbove(false);
        h.setDividerAllowedBelow(false);
        if (mSnap == null) mSnap = BannerStats.read(getContext());
        set(h.findViewById(R.id.banner_device_sku), mSnap.sku);
        set(h.findViewById(R.id.banner_device_model), mSnap.model);
        set(h.findViewById(R.id.banner_ram_value), mSnap.ramText);
        set(h.findViewById(R.id.banner_storage_value), mSnap.storageText);
        set(h.findViewById(R.id.banner_battery_temp), mSnap.batteryTempText);
        set(h.findViewById(R.id.banner_battery_pct), mSnap.batteryPctText);
        set(h.findViewById(R.id.banner_health_value), mSnap.healthText);
    }

    private static void set(View v, String t) {
        if (v instanceof TextView) {
            ((TextView) v).setText(t != null ? t : "");
            v.setVisibility((t == null || t.isEmpty()) ? View.GONE : View.VISIBLE);
        }
    }
}
