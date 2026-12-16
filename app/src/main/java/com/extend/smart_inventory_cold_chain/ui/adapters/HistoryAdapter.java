package com.extend.smart_inventory_cold_chain.ui.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.extend.smart_inventory_cold_chain.databinding.RowHistoryBinding;
import java.util.Objects;

/**
 * Reusable DiffUtil-backed adapter for the 3 History tabs (readings, events, stock transactions).
 */
public class HistoryAdapter extends ListAdapter<HistoryAdapter.Item, HistoryAdapter.ViewHolder> {

    public static final class Item {
        public final String id;
        public final String title;
        public final String subtitle;
        public final String time;
        public final String value;
        public final int valueColorRes;
        public final Runnable onClick;

        public Item(String id, String title, String subtitle, String time, String value, int valueColorRes, Runnable onClick) {
            this.id = id;
            this.title = title;
            this.subtitle = subtitle;
            this.time = time;
            this.value = value;
            this.valueColorRes = valueColorRes;
            this.onClick = onClick;
        }
    }

    public HistoryAdapter() {
        super(DIFF_CALLBACK);
    }

    private static final DiffUtil.ItemCallback<Item> DIFF_CALLBACK = new DiffUtil.ItemCallback<Item>() {
        @Override
        public boolean areItemsTheSame(@NonNull Item oldItem, @NonNull Item newItem) {
            return Objects.equals(oldItem.id, newItem.id);
        }

        @Override
        public boolean areContentsTheSame(@NonNull Item oldItem, @NonNull Item newItem) {
            return Objects.equals(oldItem.title, newItem.title)
                    && Objects.equals(oldItem.subtitle, newItem.subtitle)
                    && Objects.equals(oldItem.time, newItem.time)
                    && Objects.equals(oldItem.value, newItem.value)
                    && oldItem.valueColorRes == newItem.valueColorRes;
        }
    };

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        RowHistoryBinding binding = RowHistoryBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Item item = getItem(position);
        RowHistoryBinding b = holder.binding;
        b.title.setText(item.title);
        b.subtitle.setText(item.subtitle);
        b.time.setText(item.time);
        b.value.setText(item.value);
        b.value.setTextColor(ContextCompat.getColor(b.getRoot().getContext(), item.valueColorRes));
        b.getRoot().setOnClickListener(v -> {
            if (item.onClick != null) item.onClick.run();
        });
        b.getRoot().setClickable(item.onClick != null);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final RowHistoryBinding binding;

        ViewHolder(RowHistoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
