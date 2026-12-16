package com.extend.smart_inventory_cold_chain.ui.fragments;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import com.extend.smart_inventory_cold_chain.AppContainer;
import com.extend.smart_inventory_cold_chain.R;
import com.extend.smart_inventory_cold_chain.databinding.FragmentDashboardBinding;
import com.extend.smart_inventory_cold_chain.model.ColdChainRules;
import com.extend.smart_inventory_cold_chain.model.LoadingMode;
import com.extend.smart_inventory_cold_chain.model.SensorReading;
import com.extend.smart_inventory_cold_chain.model.TemperatureEvent;
import com.extend.smart_inventory_cold_chain.model.User;
import com.extend.smart_inventory_cold_chain.model.WarehouseSettings;
import com.extend.smart_inventory_cold_chain.ui.activities.MainActivity;
import com.extend.smart_inventory_cold_chain.ui.components.Trend;
import com.extend.smart_inventory_cold_chain.viewmodel.TemperatureViewModel;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import static com.extend.smart_inventory_cold_chain.util.Ui.*;

public class DashboardFragment extends Fragment {
    private FragmentDashboardBinding binding;
    private TemperatureViewModel viewModel;
    private Trend trendView;
    private TextView tempMetricView;
    private TextView rhMetricView;

    private SensorReading latestReading;
    private TemperatureEvent activeEvent;
    private WarehouseSettings currentSettings = WarehouseSettings.defaults();
    private LoadingMode currentLoading = LoadingMode.inactive();
    private List<SensorReading> currentReadings = Collections.emptyList();
    private boolean isOffline = false;
    private long currentNow = System.currentTimeMillis();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity(),
                AppContainer.getInstance(requireContext()).getViewModelFactory())
                .get(TemperatureViewModel.class);

        User user = viewModel.getCurrentUser();
        if (user != null) {
            binding.categoryLabel.setText("SMART INVENTORY  /  " + user.getRole().toUpperCase(Locale.ROOT));
        }

        setupSensorMetricsViews();
        setupTrendGraph();

        binding.btnLogout.setOnClickListener(v -> ((MainActivity) requireActivity()).logout());
        binding.btnLoadMode.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.loadFragment));
        binding.btnSimulate.setOnClickListener(v -> showSimulationDialog());

        viewModel.getLatestReading().observe(getViewLifecycleOwner(), r -> {
            latestReading = r;
            render();
        });
        viewModel.getActiveEvent().observe(getViewLifecycleOwner(), ev -> {
            activeEvent = ev;
            render();
        });
        viewModel.getSettings().observe(getViewLifecycleOwner(), s -> {
            if (s != null) {
                currentSettings = s;
                trendView.setData(currentReadings, currentSettings.getWarningTemp());
                render();
            }
        });
        viewModel.getLoadingMode().observe(getViewLifecycleOwner(), m -> {
            if (m != null) {
                currentLoading = m;
                render();
            }
        });
        viewModel.getReadings().observe(getViewLifecycleOwner(), list -> {
            currentReadings = list == null ? Collections.emptyList() : list;
            trendView.setData(currentReadings, currentSettings.getWarningTemp());
        });
        viewModel.getOfflineState().observe(getViewLifecycleOwner(), off -> {
            isOffline = Boolean.TRUE.equals(off);
            render();
        });
        viewModel.getClock().observe(getViewLifecycleOwner(), now -> {
            if (now != null) {
                currentNow = now;
                render();
            }
        });
    }

    private void setupSensorMetricsViews() {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        tempMetricView = new TextView(requireContext());
        tempMetricView.setTextSize(34);
        tempMetricView.setTypeface(Typeface.DEFAULT_BOLD);
        tempMetricView.setTextColor(WHITE);
        tempMetricView.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        rhMetricView = new TextView(requireContext());
        rhMetricView.setTextSize(18);
        rhMetricView.setTypeface(Typeface.DEFAULT_BOLD);
        rhMetricView.setTextColor(WHITE);
        rhMetricView.setGravity(Gravity.END);

        row.addView(tempMetricView);
        row.addView(rhMetricView);
        binding.sensorCard.metrics.removeAllViews();
        binding.sensorCard.metrics.addView(row);
    }

    private void setupTrendGraph() {
        LinearLayout panel = binding.graphPanel.content;
        panel.removeAllViews();
        heading(panel, "Tren suhu 1 jam terakhir").setPadding(0, 0, 0, dp(panel, 8));
        trendView = new Trend(requireContext());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(panel, 160));
        panel.addView(trendView, lp);
    }

    private void render() {
        if (binding == null) return;

        int quality = viewModel.computeQuality(latestReading, activeEvent, currentNow);
        String stageName = ColdChainRules.STAGES[quality];

        if (isOffline) {
            binding.subtitle.setText("Offline · Koneksi simulasi terputus");
        } else if (latestReading == null || quality == ColdChainRules.STAGE_WAITING) {
            binding.subtitle.setText("Menunggu data sensor masuk…");
        } else {
            binding.subtitle.setText("Data simulasi · Diperbarui " + time(latestReading.getTime()));
        }

        binding.sensorCard.badge.setText(stageName.toUpperCase(Locale.ROOT));
        int badgeBg = quality == ColdChainRules.STAGE_NORMAL ? MINT
                : (quality == ColdChainRules.STAGE_WASPADA ? CREAM : WHITE);
        int badgeFg = quality == ColdChainRules.STAGE_NORMAL ? GREEN
                : (quality == ColdChainRules.STAGE_WASPADA ? AMBER : RED);
        bg(binding.sensorCard.badge, badgeBg, 8);
        binding.sensorCard.badge.setTextColor(badgeFg);

        if (latestReading == null || quality == ColdChainRules.STAGE_WAITING) {
            tempMetricView.setText("-- °C");
            rhMetricView.setText("-- % RH");
        } else if (quality == ColdChainRules.STAGE_INVALID) {
            tempMetricView.setText("Err °C");
            rhMetricView.setText("-- % RH");
        } else {
            tempMetricView.setText(latestReading.getTemp() + " °C");
            rhMetricView.setText(latestReading.getRh() + " % RH");
        }

        if (currentLoading.isActiveAt(currentNow)) {
            binding.sensorCard.detail.setText("Bongkar muat aktif · Sisa " + timer(currentLoading.getEndTime() - currentNow));
        } else {
            binding.sensorCard.detail.setText(String.format(Locale.ROOT,
                    "Ambang naik: %d °C · RH maks: %d%%",
                    currentSettings.getWarningTemp(), currentSettings.getHighRh()));
        }

        if (activeEvent != null) {
            String ack = activeEvent.isChecked() ? " · Sudah diperiksa" : " · Ketuk untuk periksa";
            binding.eventNote.setText("⚠ " + activeEvent.getId() + " · "
                    + ColdChainRules.STAGES[activeEvent.getStage()] + ack);
            bg(binding.eventNote, SOFT, 12);
            binding.eventNote.setTextColor(ContextCompat.getColor(requireContext(), R.color.red));
            binding.eventNote.setOnClickListener(v -> {
                Bundle b = new Bundle();
                b.putString("id", activeEvent.getId());
                Navigation.findNavController(v).navigate(R.id.alertFragment, b);
            });
        } else {
            binding.eventNote.setText("✓ Tidak ada kejadian aktif");
            bg(binding.eventNote, MINT, 12);
            binding.eventNote.setTextColor(ContextCompat.getColor(requireContext(), R.color.green));
            binding.eventNote.setOnClickListener(null);
        }
    }

    private void showSimulationDialog() {
        String[] options = {
                "Normal (-19 °C)",
                "Waspada (-13 °C)",
                "Bahaya (-12 °C)",
                "Berpotensi rusak (-12 °C)",
                "Data basi (> 120 detik)",
                "Sensor tidak valid",
                "Menunggu data",
                isOffline ? "Sambungkan kembali koneksi" : "Putus koneksi (Offline)"
        };
        new AlertDialog.Builder(requireContext())
                .setTitle("Simulasi sensor dan koneksi")
                .setItems(options, (dialog, which) -> {
                    if (which == 7) {
                        viewModel.toggleOffline(!isOffline);
                    } else {
                        viewModel.simulateScenario(which);
                    }
                })
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
