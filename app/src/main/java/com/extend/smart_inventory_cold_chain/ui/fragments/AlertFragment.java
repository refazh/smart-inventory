package com.extend.smart_inventory_cold_chain.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import com.extend.smart_inventory_cold_chain.AppContainer;
import com.extend.smart_inventory_cold_chain.R;
import com.extend.smart_inventory_cold_chain.databinding.FragmentAlertBinding;
import com.extend.smart_inventory_cold_chain.model.ColdChainRules;
import com.extend.smart_inventory_cold_chain.model.SensorReading;
import com.extend.smart_inventory_cold_chain.model.TemperatureEvent;
import com.extend.smart_inventory_cold_chain.model.WarehouseSettings;
import com.extend.smart_inventory_cold_chain.viewmodel.ActionResult;
import com.extend.smart_inventory_cold_chain.viewmodel.TemperatureViewModel;
import java.util.Locale;

import static com.extend.smart_inventory_cold_chain.util.Ui.date;
import static com.extend.smart_inventory_cold_chain.util.Ui.time;
import static com.extend.smart_inventory_cold_chain.util.Ui.timer;
import static com.extend.smart_inventory_cold_chain.util.Ui.toast;

public class AlertFragment extends Fragment {
    private FragmentAlertBinding binding;
    private TemperatureViewModel viewModel;

    private TemperatureEvent currentEvent;
    private SensorReading latestReading;
    private WarehouseSettings currentSettings = WarehouseSettings.defaults();
    private long currentNow = System.currentTimeMillis();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentAlertBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AppContainer container = AppContainer.getInstance(requireContext());
        viewModel = new ViewModelProvider(requireActivity(), container.getViewModelFactory())
                .get(TemperatureViewModel.class);

        String eventId = getArguments() != null ? getArguments().getString("id") : null;
        viewModel.loadEvent(eventId);

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).popBackStack());
        binding.btnLoadMode.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.loadFragment));
        binding.btnStockOut.setOnClickListener(v -> {
            Bundle b = new Bundle();
            b.putString("screen", "Keluar");
            Navigation.findNavController(v).navigate(R.id.transactionFragment, b);
        });
        binding.btnCheck.setOnClickListener(v -> {
            if (currentEvent != null) {
                viewModel.acknowledgeEvent(currentEvent.getId());
            }
        });

        viewModel.getSelectedEvent().observe(getViewLifecycleOwner(), ev -> {
            currentEvent = ev;
            render();
        });
        viewModel.getLatestReading().observe(getViewLifecycleOwner(), r -> {
            latestReading = r;
            render();
        });
        viewModel.getSettings().observe(getViewLifecycleOwner(), s -> {
            if (s != null) {
                currentSettings = s;
                render();
            }
        });
        viewModel.getClock().observe(getViewLifecycleOwner(), now -> {
            if (now != null) {
                currentNow = now;
                render();
            }
        });

        viewModel.getActionResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            binding.btnCheck.setEnabled(result.getStatus() != ActionResult.Status.LOADING);
            if (result.getStatus() == ActionResult.Status.ERROR && result.consumeIfUnhandled()) {
                toast(requireContext(), result.getMessage());
            } else if (result.getStatus() == ActionResult.Status.SUCCESS && result.consumeIfUnhandled()) {
                toast(requireContext(), result.getMessage());
            }
        });
    }

    private void render() {
        if (binding == null || currentEvent == null) return;

        int stage = currentEvent.getStage();
        String stageName = ColdChainRules.STAGES[stage].toUpperCase(Locale.ROOT);
        int colorRes = stage <= 1 ? R.color.amber : R.color.red;
        int color = ContextCompat.getColor(requireContext(), colorRes);

        binding.subtitle.setText("Gudang rantai dingin · " + currentEvent.getId());
        binding.stageLabel.setText("⚠ TAHAP " + stage + " · " + stageName);
        binding.stageLabel.setTextColor(color);
        binding.statusTitle.setText(stage >= 2 ? "Risiko kerusakan stok" : "Suhu di atas ambang");
        binding.statusTitle.setTextColor(color);

        int displayTemp = (currentEvent.isActive() && latestReading != null && latestReading.isValid())
                ? latestReading.getTemp() : currentEvent.getPeak();
        int displayRh = (currentEvent.isActive() && latestReading != null && latestReading.isValid())
                ? latestReading.getRh() : currentEvent.getRh();

        binding.tempLabel.setTextColor(color);
        binding.tempValue.setTextColor(color);
        binding.tempValue.setText(displayTemp + " °C");

        binding.rhLabel.setTextColor(color);
        binding.rhValue.setTextColor(color);
        binding.rhValue.setText(displayRh + " % RH");

        binding.startTime.setText(time(currentEvent.getStart()));
        long end = currentEvent.isActive() ? currentNow : currentEvent.getEnd();
        long durMin = Math.max(0L, (end - currentEvent.getStart()) / 60_000L);
        binding.duration.setText(durMin + " menit");

        if (!currentEvent.isActive()) {
            binding.nextStepNote.setText("Kejadian telah berakhir pada " + time(currentEvent.getEnd()));
        } else if (stage == ColdChainRules.STAGE_WASPADA) {
            long rem = Math.max(0L, currentSettings.getBahayaMin() * 60_000L - (currentNow - currentEvent.getStart()));
            binding.nextStepNote.setText("Menuju Bahaya · " + timer(rem));
        } else if (stage == ColdChainRules.STAGE_BAHAYA) {
            long rem = Math.max(0L, currentSettings.getRusakMin() * 60_000L - (currentNow - currentEvent.getStart()));
            binding.nextStepNote.setText("Menuju Berpotensi rusak · " + timer(rem));
        } else {
            binding.nextStepNote.setText("Segera periksa kondisi barang dan catat barang rusak bila perlu.");
        }

        binding.causeNote.setText("Dugaan: " + currentEvent.getCause()
                + "\nPeriksa pintu, freezer dan kondisi barang. Dugaan ini belum pasti.");

        if (currentEvent.isChecked()) {
            binding.btnCheck.setVisibility(View.GONE);
            binding.checkNote.setVisibility(View.VISIBLE);
            binding.checkNote.setText("Diperiksa " + currentEvent.getCheckedBy() + " · " + date(currentEvent.getChecked()));
        } else {
            binding.btnCheck.setVisibility(currentEvent.isActive() ? View.VISIBLE : View.GONE);
            binding.checkNote.setVisibility(View.GONE);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
