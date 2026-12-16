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
import com.extend.smart_inventory_cold_chain.databinding.FragmentLoadBinding;
import com.extend.smart_inventory_cold_chain.model.LoadingMode;
import com.extend.smart_inventory_cold_chain.viewmodel.ActionResult;
import com.extend.smart_inventory_cold_chain.viewmodel.TemperatureViewModel;

import static com.extend.smart_inventory_cold_chain.util.Ui.time;
import static com.extend.smart_inventory_cold_chain.util.Ui.timer;
import static com.extend.smart_inventory_cold_chain.util.Ui.toast;

public class LoadFragment extends Fragment {
    private FragmentLoadBinding binding;
    private TemperatureViewModel viewModel;

    private LoadingMode currentMode = LoadingMode.inactive();
    private int defaultDuration = 15;
    private long currentNow = System.currentTimeMillis();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentLoadBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AppContainer container = AppContainer.getInstance(requireContext());
        viewModel = new ViewModelProvider(requireActivity(), container.getViewModelFactory())
                .get(TemperatureViewModel.class);

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).popBackStack());
        binding.btnCancel.setOnClickListener(v -> Navigation.findNavController(v).popBackStack());
        binding.choice15.setOnClickListener(v -> viewModel.selectDuration(defaultDuration));
        binding.choice30.setOnClickListener(v -> viewModel.selectDuration(30));
        binding.btnStartLoad.setOnClickListener(v -> viewModel.startLoading());
        binding.btnEndLoad.setOnClickListener(v -> viewModel.endLoading());

        viewModel.getSettings().observe(getViewLifecycleOwner(), s -> {
            if (s != null) {
                defaultDuration = s.getLoadingDurationMin();
                binding.choice15.setText(defaultDuration + " menit");
                viewModel.selectDuration(defaultDuration);
            }
        });

        viewModel.getSelectedDuration().observe(getViewLifecycleOwner(), dur -> {
            if (dur == null) return;
            boolean isFirst = dur != 30;
            binding.choice15.setBackgroundResource(isFirst ? R.drawable.white : 0);
            binding.choice15.setTextColor(ContextCompat.getColor(requireContext(), isFirst ? R.color.wine : R.color.muted));
            binding.choice30.setBackgroundResource(isFirst ? 0 : R.drawable.white);
            binding.choice30.setTextColor(ContextCompat.getColor(requireContext(), isFirst ? R.color.muted : R.color.wine));
            binding.btnStartLoad.setText("✓ Aktifkan selama " + dur + " menit");
        });

        viewModel.getLoadingMode().observe(getViewLifecycleOwner(), mode -> {
            currentMode = mode == null ? LoadingMode.inactive() : mode;
            render();
        });

        viewModel.getClock().observe(getViewLifecycleOwner(), now -> {
            if (now != null) {
                currentNow = now;
                render();
            }
        });

        viewModel.getActionResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            boolean loading = result.getStatus() == ActionResult.Status.LOADING;
            binding.btnStartLoad.setEnabled(!loading);
            binding.btnEndLoad.setEnabled(!loading);
            if (result.getStatus() == ActionResult.Status.ERROR && result.consumeIfUnhandled()) {
                toast(requireContext(), result.getMessage());
            } else if (result.getStatus() == ActionResult.Status.SUCCESS && result.consumeIfUnhandled()) {
                toast(requireContext(), result.getMessage());
            }
        });
    }

    private void render() {
        if (binding == null) return;
        boolean active = currentMode.isActiveAt(currentNow);
        binding.activeContainer.setVisibility(active ? View.VISIBLE : View.GONE);
        binding.setupContainer.setVisibility(active ? View.GONE : View.VISIBLE);

        if (active) {
            long remainingMs = Math.max(0L, currentMode.getEndTime() - currentNow);
            long totalMs = Math.max(1L, currentMode.getEndTime() - currentMode.getStartTime());
            binding.timerClock.setText(timer(remainingMs));
            binding.timerLabel.setText("Sisa waktu dari " + currentMode.getDurationMinutes() + " menit");
            binding.progressBar.setProgress((int) Math.round((remainingMs * 100.0) / totalMs));
            binding.timeRange.setText("Mulai " + time(currentMode.getStartTime())
                    + " · Berakhir " + time(currentMode.getEndTime())
                    + "\n" + currentMode.getStartedBy());
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
