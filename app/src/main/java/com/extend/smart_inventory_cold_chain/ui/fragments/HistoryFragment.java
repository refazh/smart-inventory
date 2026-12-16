package com.extend.smart_inventory_cold_chain.ui.fragments;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import com.extend.smart_inventory_cold_chain.AppContainer;
import com.extend.smart_inventory_cold_chain.R;
import com.extend.smart_inventory_cold_chain.databinding.FragmentHistoryBinding;
import com.extend.smart_inventory_cold_chain.model.ColdChainRules;
import com.extend.smart_inventory_cold_chain.model.SensorReading;
import com.extend.smart_inventory_cold_chain.model.StockTransaction;
import com.extend.smart_inventory_cold_chain.model.TemperatureEvent;
import com.extend.smart_inventory_cold_chain.ui.adapters.HistoryAdapter;
import com.extend.smart_inventory_cold_chain.viewmodel.StockViewModel;
import com.extend.smart_inventory_cold_chain.viewmodel.TemperatureViewModel;
import com.google.android.material.tabs.TabLayoutMediator;
import java.util.ArrayList;
import java.util.List;

import static com.extend.smart_inventory_cold_chain.util.Ui.date;
import static com.extend.smart_inventory_cold_chain.util.Ui.dp;

public class HistoryFragment extends Fragment {
    private static final String[] TAB_TITLES = {"Suhu", "Kejadian", "Stok"};
    private FragmentHistoryBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentHistoryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.viewPager.setAdapter(new FragmentStateAdapter(this) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                return ListPage.newInstance(position);
            }

            @Override
            public int getItemCount() {
                return 3;
            }
        });
        new TabLayoutMediator(binding.tabLayout, binding.viewPager,
                (tab, position) -> tab.setText(TAB_TITLES[position])).attach();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    public static class ListPage extends Fragment {
        private static final String ARG_TYPE = "type";
        private int type;
        private TemperatureViewModel temperatureViewModel;
        private StockViewModel stockViewModel;
        private HistoryAdapter adapter;
        private TextView emptyView;

        public static ListPage newInstance(int type) {
            ListPage f = new ListPage();
            Bundle b = new Bundle();
            b.putInt(ARG_TYPE, type);
            f.setArguments(b);
            return f;
        }

        @Override
        public void onCreate(@Nullable Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            type = getArguments() != null ? getArguments().getInt(ARG_TYPE, 0) : 0;
        }

        @Nullable
        @Override
        public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                                 @Nullable Bundle savedInstanceState) {
            FrameLayout root = new FrameLayout(requireContext());
            RecyclerView rv = new RecyclerView(requireContext());
            rv.setLayoutManager(new LinearLayoutManager(requireContext()));
            rv.setPadding(0, dp(rv, 4), 0, dp(rv, 16));
            rv.setClipToPadding(false);

            adapter = new HistoryAdapter();
            rv.setAdapter(adapter);

            emptyView = new TextView(requireContext());
            emptyView.setText("Belum ada catatan");
            emptyView.setTextColor(ContextCompat.getColor(requireContext(), R.color.muted));
            emptyView.setGravity(Gravity.CENTER);
            emptyView.setVisibility(View.GONE);

            root.addView(rv, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            root.addView(emptyView, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            return root;
        }

        @Override
        public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
            super.onViewCreated(view, savedInstanceState);
            AppContainer container = AppContainer.getInstance(requireContext());
            temperatureViewModel = new ViewModelProvider(requireActivity(), container.getViewModelFactory())
                    .get(TemperatureViewModel.class);

            if (type == 0) {
                temperatureViewModel.getReadings().observe(getViewLifecycleOwner(), readings -> {
                    List<HistoryAdapter.Item> items = new ArrayList<>();
                    if (readings != null) {
                        for (SensorReading r : readings) {
                            String title = r.isValid() ? (r.getTemp() + " °C") : "Sensor tidak valid";
                            String sub = r.isValid() ? ("Kelembapan " + r.getRh() + " % RH") : "Nilai di luar jangkauan";
                            int color = r.isValid() ? R.color.ink : R.color.red;
                            items.add(new HistoryAdapter.Item(
                                    "r_" + r.getId() + "_" + r.getTime(),
                                    title,
                                    sub,
                                    date(r.getTime()),
                                    r.isValid() ? "Valid" : "Invalid",
                                    color,
                                    null
                            ));
                        }
                    }
                    submitItems(items);
                });
            } else if (type == 1) {
                temperatureViewModel.getEvents().observe(getViewLifecycleOwner(), events -> {
                    List<HistoryAdapter.Item> items = new ArrayList<>();
                    if (events != null) {
                        for (TemperatureEvent e : events) {
                            long end = e.isActive() ? System.currentTimeMillis() : e.getEnd();
                            long durMin = Math.max(0L, (end - e.getStart()) / 60_000L);
                            int color = e.getStage() == 0 ? R.color.green : (e.getStage() == 1 ? R.color.amber : R.color.red);
                            items.add(new HistoryAdapter.Item(
                                    e.getId(),
                                    e.getId() + " · " + ColdChainRules.STAGES[e.getStage()],
                                    "Puncak " + e.getPeak() + " °C · " + e.getRh() + " % RH"
                                            + (e.isChecked() ? " · Diperiksa" : ""),
                                    date(e.getStart()),
                                    durMin + " mnt",
                                    color,
                                    () -> {
                                        Bundle b = new Bundle();
                                        b.putString("id", e.getId());
                                        Navigation.findNavController(view).navigate(R.id.alertFragment, b);
                                    }
                            ));
                        }
                    }
                    submitItems(items);
                });
            } else {
                stockViewModel = new ViewModelProvider(requireActivity(), container.getViewModelFactory())
                        .get(StockViewModel.class);
                stockViewModel.getTransactions().observe(getViewLifecycleOwner(), txs -> {
                    List<HistoryAdapter.Item> items = new ArrayList<>();
                    if (txs != null) {
                        for (StockTransaction m : txs) {
                            String eventSuffix = (m.getEventId() != null && !m.getEventId().isEmpty())
                                    ? (" · " + m.getEventId()) : "";
                            String noteSuffix = m.getNote().isEmpty() ? "" : (" · " + m.getNote());
                            String qtyText = (m.getDelta() > 0 ? "+" : "")
                                    + ColdChainRules.formatAmount(m.getDelta()) + " " + m.getUnit();
                            int color = m.getDelta() > 0 ? R.color.green : R.color.wine;
                            Runnable onClick = (m.getEventId() != null && !m.getEventId().isEmpty())
                                    ? () -> {
                                        Bundle b = new Bundle();
                                        b.putString("id", m.getEventId());
                                        Navigation.findNavController(view).navigate(R.id.alertFragment, b);
                                    }
                                    : null;
                            items.add(new HistoryAdapter.Item(
                                    m.getId(),
                                    m.getProductName(),
                                    m.getReason() + eventSuffix + noteSuffix,
                                    date(m.getTime()) + " · " + m.getUser(),
                                    qtyText,
                                    color,
                                    onClick
                            ));
                        }
                    }
                    submitItems(items);
                });
            }
        }

        private void submitItems(List<HistoryAdapter.Item> items) {
            adapter.submitList(items);
            emptyView.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }
}
