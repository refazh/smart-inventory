package com.extend.smart_inventory_cold_chain.model;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Locale;

/**
 * Pure domain validation, formatting, and sensor stage rules.
 */
public final class ColdChainRules {
    public static final int STAGE_NORMAL = 0;
    public static final int STAGE_WASPADA = 1;
    public static final int STAGE_BAHAYA = 2;
    public static final int STAGE_RUSAK = 3;
    public static final int STAGE_STALE = 4;
    public static final int STAGE_INVALID = 5;
    public static final int STAGE_WAITING = 6;

    public static final String[] STAGES = {
            "Normal", "Waspada", "Bahaya", "Berpotensi rusak",
            "Data basi", "Sensor tidak valid", "Menunggu data"
    };

    public static final long STALE_THRESHOLD_MS = 120_000L;

    private ColdChainRules() {}

    public static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }

    public static void requireRole(String role, boolean adminOnly) {
        boolean valid = User.ROLE_ADMIN.equals(role) || (!adminOnly && User.ROLE_STAFF.equals(role));
        require(valid, "Akses ditolak");
    }

    public static boolean isFractionalUnit(String unit) {
        if (unit == null) return false;
        return Arrays.asList("kg", "g", "l", "liter").contains(unit.trim().toLowerCase(Locale.ROOT));
    }

    public static long parseAmount(String input, String unit) {
        if (input == null || input.trim().isEmpty()) {
            throw new IllegalArgumentException("Jumlah tidak boleh kosong");
        }
        try {
            BigDecimal n = new BigDecimal(input.trim().replace(',', '.'));
            require(n.signum() >= 0, "Jumlah tidak boleh negatif");
            if (!isFractionalUnit(unit)) {
                n.toBigIntegerExact();
            }
            return n.movePointRight(3).longValueExact();
        } catch (ArithmeticException | NumberFormatException e) {
            throw new IllegalArgumentException(
                    isFractionalUnit(unit)
                            ? "Gunakan angka dengan maksimal 3 desimal"
                            : "Gunakan jumlah bulat sesuai satuan"
            );
        }
    }

    public static String formatAmount(long scaled) {
        return BigDecimal.valueOf(scaled, 3)
                .stripTrailingZeros()
                .toPlainString()
                .replace('.', ',');
    }

    public static void validateSettings(WarehouseSettings s) {
        require(s != null, "Pengaturan tidak valid");
        int[] v = s.toArray();
        require(v[0] < v[1], "Suhu normal harus di bawah ambang kenaikan");
        require(v[2] >= 0 && v[2] <= 100, "RH harus 0 sampai 100%");
        for (int i = 3; i < v.length; i++) {
            require(v[i] > 0, "Durasi harus positif");
        }
        require(v[4] < v[5] && v[5] < v[6], "Urutkan durasi Waspada < Bahaya < Rusak");
        require(v[8] <= 30, "Bongkar muat maksimal 30 menit");
    }

    public static int computeSensorQuality(SensorReading latest, TemperatureEvent activeEvent, int scenario, long now) {
        if (latest == null || scenario == STAGE_WAITING) {
            return STAGE_WAITING;
        }
        if (!latest.isValid()
                || latest.getRh() < 0 || latest.getRh() > 100
                || latest.getTemp() < -40 || latest.getTemp() > 80) {
            return STAGE_INVALID;
        }
        if (now - latest.getTime() > STALE_THRESHOLD_MS) {
            return STAGE_STALE;
        }
        return activeEvent == null ? STAGE_NORMAL : activeEvent.getStage();
    }
}
