package com.extend.smart_inventory_cold_chain.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import com.extend.smart_inventory_cold_chain.AppContainer;
import com.extend.smart_inventory_cold_chain.R;
import com.extend.smart_inventory_cold_chain.databinding.FragmentTransactionBinding;
import com.extend.smart_inventory_cold_chain.model.ColdChainRules;
import com.extend.smart_inventory_cold_chain.model.Product;
import com.extend.smart_inventory_cold_chain.model.StockTransaction;
import com.extend.smart_inventory_cold_chain.model.TemperatureEvent;
import com.extend.smart_inventory_cold_chain.viewmodel.ActionResult;
import com.extend.smart_inventory_cold_chain.viewmodel.StockViewModel;
import com.extend.smart_inventory_cold_chain.viewmodel.TemperatureViewModel;
import java.util.ArrayList;
import java.util.List;

import static com.extend.smart_inventory_cold_chain.util.Ui.toast;
import static com.extend.smart_inventory_cold_chain.util.Ui.val;

public class TransactionFragment extends Fragment {
    private static final String[] OUT_REASONS = {
            "Penjualan",
            "Pengiriman cabang",
            StockTransaction.REASON_DAMAGE,
            "Penyesuaian stok"
    };

    private FragmentTransactionBinding binding;
    private StockViewModel stockViewModel;
    private TemperatureViewModel temperatureViewModel;

    private boolean incoming = true;
    private String initialProductId;
    private Product selectedProduct;
    private String selectedReason = "";
    private String selectedEventId;

    private List<Product> products = new ArrayList<>();
    private List<TemperatureEvent> events = new ArrayList<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentTransactionBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AppContainer container = AppContainer.getInstance(requireContext());
        stockViewModel = new ViewModelProvider(requireActivity(), container.getViewModelFactory())
                .get(StockViewModel.class);
        temperatureViewModel = new ViewModelProvider(requireActivity(), container.getViewModelFactory())
                .get(TemperatureViewModel.class);

        Bundle args = getArguments();
        if (savedInstanceState == null) {
            String screen = args != null ? args.getString("screen", "Masuk") : "Masuk";
            String productId = args != null ? args.getString("id") : null;
            stockViewModel.beginTransactionEntry(!"Keluar".equalsIgnoreCase(screen), productId);
        }

        incoming = stockViewModel.isTransactionIncoming();
        initialProductId = stockViewModel.getTransactionProductId();
        selectedReason = stockViewModel.getTransactionReason();
        selectedEventId = stockViewModel.getTransactionEventId();

        binding.offlineNote.setVisibility(stockViewModel.isOffline() ? View.VISIBLE : View.GONE);
        renderTypeToggle();
        if (!selectedReason.isEmpty()) {
            binding.btnSelectReason.setText(selectedReason);
        }
        if (selectedEventId != null) {
            updateEventSelectorText();
        }

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).popBackStack());
        binding.choiceIn.setOnClickListener(v -> {
            incoming = true;
            stockViewModel.setTransactionIncoming(true);
            renderTypeToggle();
        });
        binding.choiceOut.setOnClickListener(v -> {
            incoming = false;
            stockViewModel.setTransactionIncoming(false);
            renderTypeToggle();
        });

        binding.btnSelectProduct.setOnClickListener(v -> showProductPicker());
        binding.btnSelectReason.setOnClickListener(v -> showReasonPicker());
        binding.eventSelector.setOnClickListener(v -> showEventPicker());

        binding.btnSave.setOnClickListener(v -> stockViewModel.submitTransaction(
                selectedProduct,
                incoming,
                val(binding.editQty),
                selectedReason,
                val(binding.editMemo),
                selectedEventId
        ));

        stockViewModel.getProducts().observe(getViewLifecycleOwner(), list -> {
            products = list == null ? new ArrayList<>() : list;
            if (selectedProduct == null && initialProductId != null) {
                for (Product p : products) {
                    if (p.getId().equals(initialProductId)) {
                        selectProduct(p);
                        break;
                    }
                }
            }
        });

        temperatureViewModel.getEvents().observe(getViewLifecycleOwner(), list -> {
            events = list == null ? new ArrayList<>() : list;
            if (selectedEventId == null && !events.isEmpty()) {
                selectedEventId = events.get(0).getId();
                stockViewModel.setTransactionEventId(selectedEventId);
                updateEventSelectorText();
            }
        });

        stockViewModel.getActionResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            boolean loading = result.getStatus() == ActionResult.Status.LOADING;
            binding.btnSave.setEnabled(!loading);

            if (result.getStatus() == ActionResult.Status.ERROR && result.consumeIfUnhandled()) {
                toast(requireContext(), result.getMessage());
            } else if (result.getStatus() == ActionResult.Status.SUCCESS && result.consumeIfUnhandled()) {
                toast(requireContext(), result.getMessage());
                Navigation.findNavController(view).popBackStack();
            }
        });
    }

    private void renderTypeToggle() {
        binding.choiceIn.setBackgroundResource(incoming ? R.drawable.white : 0);
        binding.choiceIn.setTextColor(ContextCompat.getColor(requireContext(), incoming ? R.color.wine : R.color.muted));
        binding.choiceOut.setBackgroundResource(incoming ? 0 : R.drawable.white);
        binding.choiceOut.setTextColor(ContextCompat.getColor(requireContext(), incoming ? R.color.muted : R.color.wine));

        binding.reasonContainer.setVisibility(incoming ? View.GONE : View.VISIBLE);
        boolean isDamage = !incoming && StockTransaction.REASON_DAMAGE.equals(selectedReason);
        binding.eventSelector.setVisibility(isDamage ? View.VISIBLE : View.GONE);
    }

    private void selectProduct(Product p) {
        selectedProduct = p;
        stockViewModel.setTransactionProductId(p.getId());
        binding.btnSelectProduct.setText(p.getName() + " (" + p.getCode() + ")");
        binding.editUnit.setText(p.getUnit());
        binding.stockHint.setText("Stok tersedia: " + ColdChainRules.formatAmount(p.getStock()) + " " + p.getUnit());
    }

    private void showProductPicker() {
        if (products.isEmpty()) {
            toast(requireContext(), "Belum ada barang aktif");
            return;
        }
        String[] labels = new String[products.size()];
        for (int i = 0; i < products.size(); i++) {
            Product p = products.get(i);
            labels[i] = p.getName() + " · " + ColdChainRules.formatAmount(p.getStock()) + " " + p.getUnit();
        }
        new AlertDialog.Builder(requireContext())
                .setTitle("Pilih barang")
                .setItems(labels, (d, which) -> selectProduct(products.get(which)))
                .show();
    }

    private void showReasonPicker() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Pilih alasan keluar")
                .setItems(OUT_REASONS, (d, which) -> {
                    selectedReason = OUT_REASONS[which];
                    stockViewModel.setTransactionReason(selectedReason);
                    binding.btnSelectReason.setText(selectedReason);
                    boolean isDamage = StockTransaction.REASON_DAMAGE.equals(selectedReason);
                    binding.eventSelector.setVisibility(isDamage ? View.VISIBLE : View.GONE);
                    if (isDamage) {
                        updateEventSelectorText();
                    }
                })
                .show();
    }

    private void showEventPicker() {
        if (events.isEmpty()) {
            toast(requireContext(), "Belum ada kejadian suhu");
            return;
        }
        String[] labels = new String[events.size()];
        for (int i = 0; i < events.size(); i++) {
            TemperatureEvent ev = events.get(i);
            labels[i] = ev.getId() + " · " + ColdChainRules.STAGES[ev.getStage()]
                    + (ev.isActive() ? " (Aktif)" : "");
        }
        new AlertDialog.Builder(requireContext())
                .setTitle("Pilih kejadian suhu")
                .setItems(labels, (d, which) -> {
                    selectedEventId = events.get(which).getId();
                    stockViewModel.setTransactionEventId(selectedEventId);
                    updateEventSelectorText();
                })
                .show();
    }

    private void updateEventSelectorText() {
        if (selectedEventId != null) {
            binding.eventSelector.setText("Kejadian suhu: " + selectedEventId + "   ﹀");
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
