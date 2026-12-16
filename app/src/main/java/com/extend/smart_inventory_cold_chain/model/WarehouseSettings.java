package com.extend.smart_inventory_cold_chain.model;

/**
 * Cold-chain monitoring thresholds and operational tolerances.
 */
public class WarehouseSettings {
    public static final String[] LABELS = {
            "Suhu normal", "Ambang kenaikan", "Kelembapan tinggi", "Durasi RH tinggi",
            "Waspada", "Bahaya", "Rusak", "Toleransi pintu", "Bongkar muat"
    };
    public static final String[] UNITS = {"°C", "°C", "% RH", "mnt", "mnt", "mnt", "mnt", "mnt", "mnt"};

    private final int normalTemp;
    private final int warningTemp;
    private final int highRh;
    private final int highRhDurationMin;
    private final int waspadaMin;
    private final int bahayaMin;
    private final int rusakMin;
    private final int doorToleranceMin;
    private final int loadingDurationMin;

    public WarehouseSettings(int normalTemp, int warningTemp, int highRh, int highRhDurationMin,
                             int waspadaMin, int bahayaMin, int rusakMin,
                             int doorToleranceMin, int loadingDurationMin) {
        this.normalTemp = normalTemp;
        this.warningTemp = warningTemp;
        this.highRh = highRh;
        this.highRhDurationMin = highRhDurationMin;
        this.waspadaMin = waspadaMin;
        this.bahayaMin = bahayaMin;
        this.rusakMin = rusakMin;
        this.doorToleranceMin = doorToleranceMin;
        this.loadingDurationMin = loadingDurationMin;
    }

    public static WarehouseSettings defaults() {
        return new WarehouseSettings(-18, -15, 80, 30, 10, 30, 120, 10, 15);
    }

    public static WarehouseSettings fromArray(int[] v) {
        if (v == null || v.length != 9) {
            throw new IllegalArgumentException("Pengaturan harus memiliki 9 parameter");
        }
        return new WarehouseSettings(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8]);
    }

    public int[] toArray() {
        return new int[]{
                normalTemp, warningTemp, highRh, highRhDurationMin,
                waspadaMin, bahayaMin, rusakMin, doorToleranceMin, loadingDurationMin
        };
    }

    public int getNormalTemp() { return normalTemp; }
    public int getWarningTemp() { return warningTemp; }
    public int getHighRh() { return highRh; }
    public int getHighRhDurationMin() { return highRhDurationMin; }
    public int getWaspadaMin() { return waspadaMin; }
    public int getBahayaMin() { return bahayaMin; }
    public int getRusakMin() { return rusakMin; }
    public int getDoorToleranceMin() { return doorToleranceMin; }
    public int getLoadingDurationMin() { return loadingDurationMin; }
}
