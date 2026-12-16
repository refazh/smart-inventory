package com.extend.smart_inventory_cold_chain.ui.fragments;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.extend.smart_inventory_cold_chain.AppContainer;
import com.extend.smart_inventory_cold_chain.R;
import com.extend.smart_inventory_cold_chain.databinding.FragmentStokBinding;
import com.extend.smart_inventory_cold_chain.model.Product;
import com.extend.smart_inventory_cold_chain.model.User;
import com.extend.smart_inventory_cold_chain.ui.adapters.ProductAdapter;
import com.extend.smart_inventory_cold_chain.viewmodel.StockViewModel;
import java.util.Locale;

public class StokFragment extends Fragment {
    private FragmentStokBinding binding;
    private StockViewModel viewModel;
    private ProductAdapter adapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentStokBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity(),
                AppContainer.getInstance(requireContext()).getViewModelFactory())
                .get(StockViewModel.class);

        User user = viewModel.getCurrentUser();
        boolean isAdmin = user != null && user.isAdmin();
        if (user != null) {
            binding.categoryLabel.setText("INVENTARIS  /  " + user.getRole().toUpperCase(Locale.ROOT));
        }
        binding.adminHint.setVisibility(isAdmin ? View.VISIBLE : View.GONE);

        adapter = new ProductAdapter(isAdmin, new ProductAdapter.OnProductActionListener() {
            @Override
            public void onIncoming(Product product) {
                Bundle b = new Bundle();
                b.putString("screen", "Masuk");
                b.putString("id", product.getId());
                Navigation.findNavController(view).navigate(R.id.transactionFragment, b);
            }

            @Override
            public void onOutgoing(Product product) {
                Bundle b = new Bundle();
                b.putString("screen", "Keluar");
                b.putString("id", product.getId());
                Navigation.findNavController(view).navigate(R.id.transactionFragment, b);
            }

            @Override
            public void onEdit(Product product) {
                Bundle b = new Bundle();
                b.putString("id", product.getId());
                Navigation.findNavController(view).navigate(R.id.editFragment, b);
            }
        });

        binding.recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerView.setAdapter(adapter);

        binding.searchBar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                viewModel.setSearchQuery(s == null ? "" : s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        binding.btnAddProduct.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.editFragment)
        );

        viewModel.getFilteredProducts().observe(getViewLifecycleOwner(), products -> {
            adapter.submitList(products);
            binding.listHeading.setText(products == null || products.isEmpty()
                    ? "Persediaan (kosong)"
                    : "Persediaan (" + products.size() + ")");
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
