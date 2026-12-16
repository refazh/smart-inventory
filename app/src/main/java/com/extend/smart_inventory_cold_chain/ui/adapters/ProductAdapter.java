package com.extend.smart_inventory_cold_chain.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.extend.smart_inventory_cold_chain.R;
import com.extend.smart_inventory_cold_chain.databinding.RowStockBinding;
import com.extend.smart_inventory_cold_chain.model.ColdChainRules;
import com.extend.smart_inventory_cold_chain.model.Product;
import java.util.Objects;

/**
 * DiffUtil-backed adapter for the product stock list.
 */
public class ProductAdapter extends ListAdapter<Product, ProductAdapter.ViewHolder> {

    public interface OnProductActionListener {
        void onIncoming(Product product);
        void onOutgoing(Product product);
        void onEdit(Product product);
    }

    private final OnProductActionListener listener;
    private final boolean isAdmin;

    public ProductAdapter(boolean isAdmin, OnProductActionListener listener) {
        super(DIFF_CALLBACK);
        this.isAdmin = isAdmin;
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<Product> DIFF_CALLBACK = new DiffUtil.ItemCallback<Product>() {
        @Override
        public boolean areItemsTheSame(@NonNull Product oldItem, @NonNull Product newItem) {
            return Objects.equals(oldItem.getId(), newItem.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull Product oldItem, @NonNull Product newItem) {
            return Objects.equals(oldItem.getName(), newItem.getName())
                    && Objects.equals(oldItem.getCode(), newItem.getCode())
                    && Objects.equals(oldItem.getUnit(), newItem.getUnit())
                    && oldItem.getStock() == newItem.getStock()
                    && oldItem.getMin() == newItem.getMin()
                    && oldItem.isArchived() == newItem.isArchived();
        }
    };

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        RowStockBinding binding = RowStockBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Product product = getItem(position);
        RowStockBinding b = holder.binding;
        b.name.setText(product.getName());
        b.code.setText(product.getCode() + " · Min " + ColdChainRules.formatAmount(product.getMin()) + " " + product.getUnit());
        b.balance.setText(ColdChainRules.formatAmount(product.getStock()) + " " + product.getUnit());

        int colorRes = product.isLowStock() ? R.color.red : R.color.wine;
        b.balance.setTextColor(ContextCompat.getColor(b.getRoot().getContext(), colorRes));

        b.btnIn.setOnClickListener(v -> listener.onIncoming(product));
        b.btnOut.setOnClickListener(v -> listener.onOutgoing(product));
        b.product.setOnClickListener(v -> {
            if (isAdmin) {
                listener.onEdit(product);
            }
        });
        b.product.setClickable(isAdmin);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final RowStockBinding binding;

        ViewHolder(RowStockBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
