package com.extend.smart_inventory_cold_chain.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.extend.smart_inventory_cold_chain.model.ColdChainRules;
import com.extend.smart_inventory_cold_chain.model.LoadingMode;
import com.extend.smart_inventory_cold_chain.model.SensorReading;
import com.extend.smart_inventory_cold_chain.model.TemperatureEvent;
import com.extend.smart_inventory_cold_chain.model.User;
import com.extend.smart_inventory_cold_chain.model.WarehouseSettings;
import com.extend.smart_inventory_cold_chain.repository.AuthRepository;
import com.extend.smart_inventory_cold_chain.repository.TemperatureRepository;
import java.util.List;
import java.util.concurrent.ExecutorService;

/**
 * Feature-group ViewModel for Dashboard, Alerts, Temperature/Event History, Settings, and Loading Mode.
 */
public class TemperatureViewModel extends ViewModel {
    private final AuthRepository authRepository;
    private final TemperatureRepository temperatureRepository;
    private final ExecutorService ioExecutor;

    private final MutableLiveData<Long> clock = new MutableLiveData<>(System.currentTimeMillis());
    private final MutableLiveData<Boolean> offlineState = new MutableLiveData<>(false);
    private final MutableLiveData<TemperatureEvent> selectedEvent = new MutableLiveData<>();
    private final MutableLiveData<Integer> selectedDuration = new MutableLiveData<>(15);
    private final MutableLiveData<ActionResult> actionResult = new MutableLiveData<>(ActionResult.idle());

    public TemperatureViewModel(AuthRepository authRepository,
                                TemperatureRepository temperatureRepository,
                                ExecutorService ioExecutor) {
        this.authRepository = authRepository;
        this.temperatureRepository = temperatureRepository;
        this.ioExecutor = ioExecutor;
        this.offlineState.setValue(temperatureRepository.isOffline());
    }

    public User getCurrentUser() { return authRepository.getCurrentUser(); }
    public LiveData<List<SensorReading>> getReadings() { return temperatureRepository.observeReadings(); }
    public LiveData<SensorReading> getLatestReading() { return temperatureRepository.observeLatestReading(); }
    public LiveData<List<TemperatureEvent>> getEvents() { return temperatureRepository.observeEvents(); }
    public LiveData<TemperatureEvent> getActiveEvent() { return temperatureRepository.observeActiveEvent(); }
    public LiveData<WarehouseSettings> getSettings() { return temperatureRepository.observeSettings(); }
    public LiveData<LoadingMode> getLoadingMode() { return temperatureRepository.observeLoadingMode(); }
    public LiveData<Long> getClock() { return clock; }
    public LiveData<Boolean> getOfflineState() { return offlineState; }
    public LiveData<TemperatureEvent> getSelectedEvent() { return selectedEvent; }
    public LiveData<Integer> getSelectedDuration() { return selectedDuration; }
    public LiveData<ActionResult> getActionResult() { return actionResult; }

    public int computeQuality(SensorReading latest, TemperatureEvent active, long now) {
        return ColdChainRules.computeSensorQuality(latest, active, temperatureRepository.getScenario(), now);
    }

    public void tick(long now) {
        clock.setValue(now);
        ioExecutor.execute(() -> temperatureRepository.recordSampleIfDue(now));
    }

    public void simulateScenario(int scenario) {
        long now = System.currentTimeMillis();
        ioExecutor.execute(() -> {
            temperatureRepository.setOffline(false);
            temperatureRepository.simulateScenario(scenario, now);
            offlineState.postValue(false);
            clock.postValue(now);
        });
    }

    public void toggleOffline(boolean offline) {
        temperatureRepository.setOffline(offline);
        offlineState.setValue(offline);
        clock.setValue(System.currentTimeMillis());
    }

    public void loadEvent(String eventId) {
        // Drop the previous event so a different alert never shows stale details.
        selectedEvent.setValue(null);
        ioExecutor.execute(() -> {
            TemperatureEvent ev = eventId != null
                    ? temperatureRepository.getEventById(eventId)
                    : temperatureRepository.getActiveEventSync();
            selectedEvent.postValue(ev);
        });
    }

    public void acknowledgeEvent(String eventId) {
        User user = authRepository.getCurrentUser();
        if (user == null) {
            actionResult.setValue(ActionResult.error("Sesi berakhir, silakan masuk kembali"));
            return;
        }
        actionResult.setValue(ActionResult.loading());
        long now = System.currentTimeMillis();
        ioExecutor.execute(() -> {
            try {
                temperatureRepository.acknowledgeEvent(user.getRole(), eventId, now);
                selectedEvent.postValue(temperatureRepository.getEventById(eventId));
                actionResult.postValue(ActionResult.success("Pemeriksaan dicatat"));
            } catch (IllegalArgumentException ex) {
                actionResult.postValue(ActionResult.error(ex.getMessage()));
            }
        });
    }

    public void saveSettings(String[] rawValues) {
        User user = authRepository.getCurrentUser();
        if (user == null || !user.isAdmin()) {
            actionResult.setValue(ActionResult.error("Akses ditolak"));
            return;
        }
        if (rawValues == null || rawValues.length != 9) {
            actionResult.setValue(ActionResult.error("Lengkapi semua parameter"));
            return;
        }

        int[] parsed = new int[9];
        try {
            for (int i = 0; i < 9; i++) {
                String s = rawValues[i] == null ? "" : rawValues[i].trim();
                ColdChainRules.require(!s.isEmpty(), "Lengkapi semua parameter");
                parsed[i] = Integer.parseInt(s);
            }
            WarehouseSettings candidate = WarehouseSettings.fromArray(parsed);
            ColdChainRules.validateSettings(candidate);

            actionResult.setValue(ActionResult.loading());
            ioExecutor.execute(() -> {
                try {
                    temperatureRepository.saveSettings(user.getRole(), candidate);
                    actionResult.postValue(ActionResult.success("Pengaturan disimpan"));
                } catch (IllegalArgumentException ex) {
                    actionResult.postValue(ActionResult.error(ex.getMessage()));
                }
            });
        } catch (NumberFormatException ex) {
            actionResult.setValue(ActionResult.error("Gunakan angka bulat untuk parameter pengaturan"));
        } catch (IllegalArgumentException ex) {
            actionResult.setValue(ActionResult.error(ex.getMessage()));
        }
    }

    public void selectDuration(int minutes) {
        selectedDuration.setValue(minutes);
    }

    public void startLoading() {
        User user = authRepository.getCurrentUser();
        if (user == null) {
            actionResult.setValue(ActionResult.error("Sesi berakhir, silakan masuk kembali"));
            return;
        }
        int duration = selectedDuration.getValue() == null ? 15 : selectedDuration.getValue();
        long now = System.currentTimeMillis();
        actionResult.setValue(ActionResult.loading());
        ioExecutor.execute(() -> {
            try {
                temperatureRepository.startLoading(user.getRole(), duration, now);
                actionResult.postValue(ActionResult.success("Mode bongkar muat aktif"));
            } catch (IllegalArgumentException ex) {
                actionResult.postValue(ActionResult.error(ex.getMessage()));
            }
        });
    }

    public void endLoading() {
        User user = authRepository.getCurrentUser();
        if (user == null) {
            actionResult.setValue(ActionResult.error("Sesi berakhir, silakan masuk kembali"));
            return;
        }
        actionResult.setValue(ActionResult.loading());
        ioExecutor.execute(() -> {
            try {
                temperatureRepository.endLoading(user.getRole());
                actionResult.postValue(ActionResult.success("Mode bongkar muat selesai"));
            } catch (IllegalArgumentException ex) {
                actionResult.postValue(ActionResult.error(ex.getMessage()));
            }
        });
    }
}
