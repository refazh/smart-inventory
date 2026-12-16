package com.extend.smart_inventory_cold_chain.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import com.extend.smart_inventory_cold_chain.AppContainer;
import com.extend.smart_inventory_cold_chain.databinding.FragmentEditBinding;
import com.extend.smart_inventory_cold_chain.model.ColdChainRules;
import com.extend.smart_inventory_cold_chain.model.User;
import com.extend.smart_inventory_cold_chain.viewmodel.ActionResult;
import com.extend.smart_inventory_cold_chain.viewmodel.StockViewModel;

import static com.extend.smart_inventory_cold_chain.util.Ui.toast;
import static com.extend.smart_inventory_cold_chain.util.Ui.val;

public class EditFragment extends Fragment {
    private FragmentEditBinding binding;
    private StockViewModel viewModel;
    private String productId;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentEditBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity(),
                AppContainer.getInstance(requireContext()).getViewModelFactory())
                .get(StockViewModel.class);

        productId = getArguments() != null ? getArguments().getString("id") : null;
        User user = viewModel.getCurrentUser();
        boolean isAdmin = user != null && user.isAdmin();

        if (productId != null && !isAdmin) {
            toast(requireContext(), "Akses ditolak");
            Navigation.findNavController(view).popBackStack();
            return;
        }

        boolean isEdit = productId != null;
        binding.categoryLabel.setText(isEdit ? "INVENTARIS  /  KELOLA BARANG" : "INVENTARIS  /  BARANG BARU");
        binding.title.setText(isEdit ? "Kelola barang" : "Tambah barang");
        binding.subtitle.setText(isEdit ? "Ubah detail atau arsipkan barang." : "Masukkan detail barang secara manual.");
        binding.initialStockContainer.setVisibility(isEdit ? View.GONE : View.VISIBLE);
        binding.btnArchive.setVisibility(isEdit && isAdmin ? View.VISIBLE : View.GONE);

        if (isEdit) {
            viewModel.loadProduct(productId);
        }

        viewModel.getEditingProduct().observe(getViewLifecycleOwner(), product -> {
            // Only fill the form once. Android restores EditText values on rotation, so an
            // already filled form must not be overwritten with the last saved product.
            boolean formEmpty = val(binding.editName).isEmpty()
                    && val(binding.editCode).isEmpty()
                    && val(binding.editUnit).isEmpty();
            if (product != null && isEdit && formEmpty) {
                binding.editName.setText(product.getName());
                binding.editCode.setText(product.getCode());
                binding.editUnit.setText(product.getUnit());
                binding.editMinStock.setText(ColdChainRules.formatAmount(product.getMin()));
            }
        });

        viewModel.getActionResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            boolean loading = result.getStatus() == ActionResult.Status.LOADING;
            binding.btnSave.setEnabled(!loading);
            binding.btnArchive.setEnabled(!loading);

            if (result.getStatus() == ActionResult.Status.ERROR && result.consumeIfUnhandled()) {
                toast(requireContext(), result.getMessage());
            } else if (result.getStatus() == ActionResult.Status.SUCCESS && result.consumeIfUnhandled()) {
                toast(requireContext(), result.getMessage());
                Navigation.findNavController(view).popBackStack();
            }
        });

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).popBackStack());
        binding.btnCancel.setOnClickListener(v -> Navigation.findNavController(v).popBackStack());

        binding.btnSave.setOnClickListener(v -> viewModel.saveProduct(
                productId,
                val(binding.editName),
                val(binding.editCode),
                val(binding.editUnit),
                val(binding.editInitialStock),
                val(binding.editMinStock)
        ));

        binding.btnArchive.setOnClickListener(v -> new AlertDialog.Builder(requireContext())
                .setTitle("Arsipkan barang?")
                .setMessage("Barang bersejarah akan disembunyikan dari daftar aktif tanpa menghapus riwayat.")
                .setPositiveButton("Arsipkan", (d, w) -> viewModel.archiveProduct(productId))
                .setNegativeButton("Batal", null)
                .show());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
