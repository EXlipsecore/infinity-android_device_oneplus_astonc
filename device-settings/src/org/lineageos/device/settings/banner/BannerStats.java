package org.lineageos.device.settings.banner;

import android.app.usage.StorageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Environment;
import android.os.StatFs;
import android.os.SystemProperties;
import android.os.storage.StorageManager;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.Locale;

public final class BannerStats {
    public static final class Snapshot {
        public final String sku;
        public final String model;
        public final String ramText;
        public final String storageText;
        public final String batteryTempText;
        public final String batteryPctText;
        public final String healthText;

        Snapshot(String sku, String model, String ram, String st, String bt, String bp, String h) {
            this.sku = sku;
            this.model = model;
            this.ramText = ram;
            this.storageText = st;
            this.batteryTempText = bt;
            this.batteryPctText = bp;
            this.healthText = h;
        }
    }

    private static final double DECIMAL_GB = 1_000_000_000.0;
    private static final double KIB_PER_GIB = 1024.0 * 1024.0;
    private static final int[] RAM_HW_TIERS_GB = {6, 8, 12, 16, 24};

    private static final String[] SKU_PROPS = {
        "ro.product.odm.device",
        "ro.product.system.device",
        "ro.product.vendor.device",
        "ro.product.device",
        "ro.build.product",
    };

    private static final String[] SOH_NODES = {
        "/sys/class/oplus_chg/battery/battery_ui_soh",
        "/sys/class/oplus_chg/battery/ui_soh",
        "/sys/class/oplus_chg/battery/battery_soh",
    };

    private BannerStats() {}

    public static Snapshot read(Context c) {
        String sku = readSku();
        String model = "OP5CF9L1".equalsIgnoreCase(sku) ? "Ace 3" : "12R";
        String[] b = readBatt(c);
        return new Snapshot(sku, model, readRam(), readStorage(c), b[0], b[1], readHealth());
    }

    private static String readSku() {
        String first = null;
        for (String p : SKU_PROPS) {
            String v = SystemProperties.get(p, "").trim();
            if (v.isEmpty()) continue;
            if (first == null) first = v;
            String u = v.toUpperCase(Locale.US);
            if (u.startsWith("OP") || u.startsWith("CPH")) return u;
        }
        return first != null ? first.toUpperCase(Locale.US) : "--";
    }

    private static int snapPhysicalRamGb(double memTotalGib) {
        for (int tier : RAM_HW_TIERS_GB) {
            if (memTotalGib <= tier + 0.25) return tier;
        }
        return (int) Math.round(memTotalGib);
    }

    private static String readRam() {
        long totalKb = 0;
        long availKb = 0;
        try (BufferedReader br = new BufferedReader(new FileReader("/proc/meminfo"))) {
            for (String l; (l = br.readLine()) != null && (totalKb == 0 || availKb == 0);) {
                if (l.startsWith("MemTotal:")) totalKb = parseKb(l);
                else if (l.startsWith("MemAvailable:")) availKb = parseKb(l);
            }
        } catch (Exception ignored) {}
        if (totalKb <= 0) return "--";
        double usedGb = Math.max(0.0, (totalKb - availKb) / KIB_PER_GIB);
        int totalGb = snapPhysicalRamGb(totalKb / KIB_PER_GIB);
        return String.format(Locale.US, "%.1f/%d GB", usedGb, totalGb);
    }

    private static long parseKb(String l) {
        String[] p = l.trim().split("\\s+");
        try {
            return p.length >= 2 ? Long.parseLong(p[1]) : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    private static String readStorage(Context c) {
        try {
            StorageStatsManager ssm = c.getSystemService(StorageStatsManager.class);
            if (ssm != null) {
                long total = ssm.getTotalBytes(StorageManager.UUID_DEFAULT);
                long free = ssm.getFreeBytes(StorageManager.UUID_DEFAULT);
                if (total > 0) {
                    long used = Math.max(0L, total - free);
                    return String.format(Locale.US, "%d/%d GB",
                            Math.round(used / DECIMAL_GB), Math.round(total / DECIMAL_GB));
                }
            }
        } catch (Exception ignored) {}
        try {
            StatFs st = new StatFs(Environment.getDataDirectory().getAbsolutePath());
            long total = st.getTotalBytes();
            long avail = st.getAvailableBytes();
            if (total <= 0) return "--";
            long used = Math.max(0L, total - avail);
            return String.format(Locale.US, "%d/%d GB",
                    Math.round(used / DECIMAL_GB), Math.round(total / DECIMAL_GB));
        } catch (Exception e) {
            return "--";
        }
    }

    private static String[] readBatt(Context c) {
        Intent i = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (i == null) return new String[]{"", "--"};
        int lv = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int sc = i.getIntExtra(BatteryManager.EXTRA_SCALE, 0);
        int td = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Integer.MIN_VALUE);
        String temp = td != Integer.MIN_VALUE
                ? String.format(Locale.US, "%d\u00B0C", Math.round(td / 10f))
                : "";
        String pct = (lv >= 0 && sc > 0)
                ? String.format(Locale.US, "%d%%", (lv * 100) / sc)
                : "--";
        return new String[]{temp, pct};
    }

    private static String readHealth() {
        for (String p : SOH_NODES) {
            Integer v = readPct(p);
            if (v != null) return String.format(Locale.US, "%d%%", v);
        }
        Long full = readLong("/sys/class/power_supply/battery/charge_full");
        Long design = readLong("/sys/class/power_supply/battery/charge_full_design");
        if (full != null && design != null && full > 0 && design > 0) {
            int pct = (int) Math.min(100L, Math.max(1L, (100L * full) / design));
            return String.format(Locale.US, "%d%%", pct);
        }
        return "--";
    }

    private static Integer readPct(String p) {
        String raw = readLine(p);
        if (raw == null) return null;
        try {
            int v = (int) Float.parseFloat(raw);
            return (v >= 1 && v <= 100) ? v : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static Long readLong(String p) {
        String raw = readLine(p);
        if (raw == null) return null;
        try {
            return Long.parseLong(raw);
        } catch (Exception e) {
            return null;
        }
    }

    private static String readLine(String p) {
        File f = new File(p);
        if (!f.canRead()) return null;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String s = br.readLine();
            return s != null ? s.trim() : null;
        } catch (Exception e) {
            return null;
        }
    }
}
