package com.extend.smart_inventory_cold_chain.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import com.extend.smart_inventory_cold_chain.AppContainer;
import com.extend.smart_inventory_cold_chain.R;
import com.extend.smart_inventory_cold_chain.databinding.FragmentSettingsBinding;
import com.extend.smart_inventory_cold_chain.model.User;
import com.extend.smart_inventory_cold_chain.model.WarehouseSettings;
import com.extend.smart_inventory_cold_chain.viewmodel.ActionResult;
import com.extend.smart_inventory_cold_chain.viewmodel.TemperatureViewModel;

import static com.extend.smart_inventory_cold_chain.util.Ui.toast;
import static com.extend.smart_inventory_cold_chain.util.Ui.val;

public class SettingsFragment extends Fragment {
    private FragmentSettingsBinding binding;
    private TemperatureViewModel viewModel;
    private EditText[] fields;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity(),
                AppContainer.getInstance(requireContext()).getViewModelFactory())
                .get(TemperatureViewModel.class);

        User user = viewModel.getCurrentUser();
        if (user == null || !user.isAdmin()) {
            toast(requireContext(), "Akses ditolak");
            Navigation.findNavController(view).navigate(R.id.dashboardFragment);
            return;
        }

        TextView[] labels = {
                binding.label0, binding.label1, binding.label2, binding.label3,
                binding.label4, binding.label5, binding.label6, binding.label7, binding.label8
        };
        fields = new EditText[]{
                binding.field0, binding.field1, binding.field2, binding.field3,
                binding.field4, binding.field5, binding.field6, binding.field7, binding.field8
        };

        for (int i = 0; i < 9; i++) {
            labels[i].setText(WarehouseSettings.LABELS[i] + " (" + WarehouseSettings.UNITS[i] + ")");
        }

        viewModel.getSettings().observe(getViewLifecycleOwner(), settings -> {
            if (settings == null) return;
            // Do not overwrite values that Android already restored after rotation.
            boolean formEmpty = true;
            for (EditText field : fields) {
                if (!val(field).isEmpty()) {
                    formEmpty = false;
                    break;
                }
            }
            if (!formEmpty) return;
            int[] values = settings.toArray();
            for (int i = 0; i < 9; i++) {
                fields[i].setText(String.valueOf(values[i]));
            }
        });

        viewModel.getActionResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            binding.btnSave.setEnabled(result.getStatus() != ActionResult.Status.LOADING);
            if (result.getStatus() == ActionResult.Status.ERROR && result.consumeIfUnhandled()) {
                toast(requireContext(), result.getMessage());
            } else if (result.getStatus() == ActionResult.Status.SUCCESS && result.consumeIfUnhandled()) {
                toast(requireContext(), result.getMessage());
            }
        });

        binding.btnCancel.setOnClickListener(v -> Navigation.findNavController(v).popBackStack());
        binding.btnSave.setOnClickListener(v -> {
            String[] raw = new String[9];
            for (int i = 0; i < 9; i++) {
                raw[i] = val(fields[i]);
            }
            viewModel.saveSettings(raw);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
