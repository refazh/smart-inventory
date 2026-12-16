package com.extend.smart_inventory_cold_chain.repository;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.extend.smart_inventory_cold_chain.model.ColdChainRules;
import com.extend.smart_inventory_cold_chain.model.LoadingMode;
import com.extend.smart_inventory_cold_chain.model.SensorReading;
import com.extend.smart_inventory_cold_chain.model.TemperatureEvent;
import com.extend.smart_inventory_cold_chain.model.WarehouseSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Repository for cold-chain sensor readings, temperature events, settings, and loading mode.
 * Uses local demo simulation until Firebase RTDB configuration is provided.
 */
public class TemperatureRepository {
    private static final String PREF_NAME = "cold_chain_prefs";
    private static final String KEY_SETTINGS = "settings_csv";
    private static final String KEY_LOAD_ACTIVE = "load_active";
    private static final String KEY_LOAD_START = "load_start";
    private static final String KEY_LOAD_END = "load_end";
    private static final String KEY_LOAD_DUR = "load_dur";
    private static final String KEY_LOAD_BY = "load_by";

    @Nullable
    private final SharedPreferences prefs;

    private final List<SensorReading> readings = new ArrayList<>();
    private final List<TemperatureEvent> events = new ArrayList<>();
    private TemperatureEvent activeEvent;
    private WarehouseSettings currentSettings;
    private LoadingMode currentLoading;

    private final MutableLiveData<List<SensorReading>> readingsLive = new MutableLiveData<>();
    private final MutableLiveData<SensorReading> latestReadingLive = new MutableLiveData<>();
    private final MutableLiveData<List<TemperatureEvent>> eventsLive = new MutableLiveData<>();
    private final MutableLiveData<TemperatureEvent> activeEventLive = new MutableLiveData<>();
    private final MutableLiveData<WarehouseSettings> settingsLive = new MutableLiveData<>();
    private final MutableLiveData<LoadingMode> loadingModeLive = new MutableLiveData<>();

    private volatile boolean offline = false;
    private volatile int scenario = 1;
    private long nextReadingId = 1L;

    public TemperatureRepository(@Nullable Context context) {
        this.prefs = context == null ? null : context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        this.currentSettings = loadSettingsFromPrefs();
        this.currentLoading = loadLoadingFromPrefs();
        seedDemo(System.currentTimeMillis());
        publishAll();
    }

    private synchronized void seedDemo(long now) {
        events.add(new TemperatureEvent("KS-006", now - 86_400_000L, now - 78_900_000L, 3, -11, 72, "gangguan alat", 0L, null, false));
        events.add(new TemperatureEvent("KS-005", now - 172_800_000L, now - 172_620_000L, 1, -14, 74, "pintu dibuka", 0L, null, false));
        activeEvent = new TemperatureEvent("KS-008", now - 12 * 60_000L, 0L, 1, -13, 78, "pintu dibuka", 0L, null, true);
        events.add(0, activeEvent);

        for (int i = 120; i >= 1; i--) {
            readings.add(0, new SensorReading(
                    nextReadingId++,
                    now - i * 30_000L,
                    i > 60 ? -19 + (int) Math.round(Math.cos(i * 0.14)) : -13 - i / 10,
                    78 - i / 8,
                    true
            ));
        }
        readings.add(0, new SensorReading(nextReadingId++, now, -13, 78, true));
    }

    private WarehouseSettings loadSettingsFromPrefs() {
        if (prefs == null) return WarehouseSettings.defaults();
        String csv = prefs.getString(KEY_SETTINGS, null);
        if (csv == null) return WarehouseSettings.defaults();
        try {
            String[] parts = csv.split(",");
            if (parts.length != 9) return WarehouseSettings.defaults();
            int[] values = new int[9];
            for (int i = 0; i < 9; i++) {
                values[i] = Integer.parseInt(parts[i]);
            }
            return WarehouseSettings.fromArray(values);
        } catch (Exception e) {
            return WarehouseSettings.defaults();
        }
    }

    private LoadingMode loadLoadingFromPrefs() {
        if (prefs == null) return LoadingMode.inactive();
        boolean active = prefs.getBoolean(KEY_LOAD_ACTIVE, false);
        long start = prefs.getLong(KEY_LOAD_START, 0L);
        long end = prefs.getLong(KEY_LOAD_END, 0L);
        int dur = prefs.getInt(KEY_LOAD_DUR, 15);
        String by = prefs.getString(KEY_LOAD_BY, "");
        return new LoadingMode(active, start, end, dur, by);
    }

    private void publishAll() {
        readingsLive.postValue(new ArrayList<>(readings));
        latestReadingLive.postValue(readings.isEmpty() ? null : readings.get(0));
        eventsLive.postValue(new ArrayList<>(events));
        activeEventLive.postValue(activeEvent);
        settingsLive.postValue(currentSettings);
        loadingModeLive.postValue(currentLoading);
    }

    public LiveData<List<SensorReading>> observeReadings() { return readingsLive; }
    public LiveData<SensorReading> observeLatestReading() { return latestReadingLive; }
    public LiveData<List<TemperatureEvent>> observeEvents() { return eventsLive; }
    public LiveData<TemperatureEvent> observeActiveEvent() { return activeEventLive; }
    public LiveData<WarehouseSettings> observeSettings() { return settingsLive; }
    public LiveData<LoadingMode> observeLoadingMode() { return loadingModeLive; }

    public synchronized TemperatureEvent getEventById(String id) {
        if (id == null) return null;
        for (TemperatureEvent e : events) {
            if (e.id.equals(id)) return e;
        }
        return null;
    }

    public synchronized TemperatureEvent getActiveEventSync() { return activeEvent; }
    public synchronized SensorReading getLatestReadingSync() { return readings.isEmpty() ? null : readings.get(0); }
    public synchronized WarehouseSettings getSettingsSync() { return currentSettings; }
    public synchronized LoadingMode getLoadingModeSync() { return currentLoading; }

    public synchronized void acknowledgeEvent(String userRole, String eventId, long now) {
        ColdChainRules.requireRole(userRole, false);
        TemperatureEvent e = getEventById(eventId);
        ColdChainRules.require(e != null, "Pilih kejadian suhu yang sesuai");
        if (e.checked == 0L) {
            e.checked = now;
            e.checkedBy = userRole;
            eventsLive.postValue(new ArrayList<>(events));
            activeEventLive.postValue(activeEvent);
        }
    }

    public synchronized void simulateScenario(int value, long now) {
        scenario = value;
        if (value == ColdChainRules.STAGE_NORMAL && activeEvent != null) {
            activeEvent.end = now;
            activeEvent.active = false;
            activeEvent = null;
        } else if (value >= ColdChainRules.STAGE_WASPADA && value <= ColdChainRules.STAGE_RUSAK) {
            int[] backdateMins = {0, 12, 35, 125};
            if (activeEvent == null) {
                activeEvent = new TemperatureEvent(
                        String.format(Locale.ROOT, "KS-%03d", events.size() + 6),
                        now - backdateMins[value] * 60_000L,
                        0L, value, -13, 70,
                        value >= 2 ? "gangguan alat" : "pintu dibuka",
                        0L, null, true
                );
                events.add(0, activeEvent);
                scenario = activeEvent.stage;
            } else {
                activeEvent.stage = Math.max(value, activeEvent.stage);
                scenario = activeEvent.stage;
                if (scenario > 1) {
                    activeEvent.cause = "gangguan alat";
                }
            }
        }

        if (value == ColdChainRules.STAGE_STALE) {
            readings.removeIf(r -> r.getTime() > now - 150_000L);
            readings.add(0, new SensorReading(nextReadingId++, now - 150_000L, -13, 78, true));
        } else {
            insertSampleInternal(now);
        }
        publishAll();
    }

    public synchronized void recordSampleIfDue(long now) {
        if (offline || scenario == ColdChainRules.STAGE_STALE || scenario == ColdChainRules.STAGE_WAITING) {
            return;
        }
        SensorReading last = readings.isEmpty() ? null : readings.get(0);
        if (last == null || now - last.getTime() >= 30_000L) {
            insertSampleInternal(now);
            publishAll();
        }
    }

    private void insertSampleInternal(long now) {
        if (offline || scenario == ColdChainRules.STAGE_STALE || scenario == ColdChainRules.STAGE_WAITING) {
            return;
        }
        int[] temps = {-19, -13, -12, -12, 0, 99};
        int[] rhs = {66, 78, 73, 70, 0, 0};
        int idx = Math.max(0, Math.min(scenario, temps.length - 1));
        int t = temps[idx];
        int h = rhs[idx];

        SensorReading last = readings.isEmpty() ? null : readings.get(0);
        if (last != null && now - last.getTime() >= 30_000L) {
            h += (int) ((now / 30_000L) % 3) - 1;
            t -= (int) ((now / 30_000L) % 2);
        }

        readings.add(0, new SensorReading(nextReadingId++, now, t, h, scenario != ColdChainRules.STAGE_INVALID));
        while (readings.size() > 1440) {
            readings.remove(readings.size() - 1);
        }

        if (activeEvent != null && scenario != ColdChainRules.STAGE_INVALID) {
            activeEvent.peak = Math.max(activeEvent.peak, t);
            activeEvent.rh = Math.max(activeEvent.rh, h);
        }
    }

    public synchronized void saveSettings(String userRole, WarehouseSettings settings) {
        ColdChainRules.requireRole(userRole, true);
        ColdChainRules.validateSettings(settings);
        currentSettings = settings;
        if (prefs != null) {
            int[] v = settings.toArray();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < v.length; i++) {
                if (i > 0) sb.append(',');
                sb.append(v[i]);
            }
            prefs.edit().putString(KEY_SETTINGS, sb.toString()).apply();
        }
        settingsLive.postValue(currentSettings);
    }

    public synchronized void startLoading(String userRole, int durationMinutes, long now) {
        ColdChainRules.requireRole(userRole, false);
        ColdChainRules.require(durationMinutes > 0 && durationMinutes <= 30,
                "Durasi bongkar muat harus 1 sampai 30 menit");
        currentLoading = new LoadingMode(true, now, now + durationMinutes * 60_000L, durationMinutes, userRole);
        saveLoadingToPrefs();
        loadingModeLive.postValue(currentLoading);
    }

    public synchronized void endLoading(String userRole) {
        ColdChainRules.requireRole(userRole, false);
        currentLoading = LoadingMode.inactive();
        saveLoadingToPrefs();
        loadingModeLive.postValue(currentLoading);
    }

    private void saveLoadingToPrefs() {
        if (prefs == null) return;
        prefs.edit()
                .putBoolean(KEY_LOAD_ACTIVE, currentLoading.isActive())
                .putLong(KEY_LOAD_START, currentLoading.getStartTime())
                .putLong(KEY_LOAD_END, currentLoading.getEndTime())
                .putInt(KEY_LOAD_DUR, currentLoading.getDurationMinutes())
                .putString(KEY_LOAD_BY, currentLoading.getStartedBy())
                .apply();
    }

    public boolean isOffline() { return offline; }
    public void setOffline(boolean offline) { this.offline = offline; }
    public int getScenario() { return scenario; }
}
