package com.extend.smart_inventory_cold_chain.ui.activities;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import com.extend.smart_inventory_cold_chain.AppContainer;
import com.extend.smart_inventory_cold_chain.R;
import com.extend.smart_inventory_cold_chain.databinding.ActivityMainBinding;
import com.extend.smart_inventory_cold_chain.model.SensorReading;
import com.extend.smart_inventory_cold_chain.model.TemperatureEvent;
import com.extend.smart_inventory_cold_chain.model.User;
import com.extend.smart_inventory_cold_chain.notification.AlertNotificationHelper;
import com.extend.smart_inventory_cold_chain.repository.AuthRepository;
import com.extend.smart_inventory_cold_chain.viewmodel.TemperatureViewModel;

import static com.extend.smart_inventory_cold_chain.util.Ui.insets;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private AuthRepository authRepository;
    private TemperatureViewModel temperatureViewModel;
    public NavController navController;
    private boolean isAdmin;

    private TemperatureEvent latestActiveEvent;
    private SensorReading latestReading;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            long now = System.currentTimeMillis();
            temperatureViewModel.tick(now);
            checkAndNotify(now);
            handler.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppContainer container = AppContainer.getInstance(this);
        authRepository = container.getAuthRepository();
        User currentUser = authRepository.getCurrentUser();
        if (currentUser == null) {
            logout();
            return;
        }
        isAdmin = currentUser.isAdmin();

        temperatureViewModel = new ViewModelProvider(this, container.getViewModelFactory())
                .get(TemperatureViewModel.class);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        insets(binding.root);

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (navHostFragment != null) {
            navController = navHostFragment.getNavController();
            navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
                if (destination.getId() == R.id.settingsFragment && !isAdmin) {
                    controller.navigate(R.id.dashboardFragment);
                    return;
                }
                renderBottomBar(destination.getId());
            });
        }

        temperatureViewModel.getActiveEvent().observe(this, ev -> {
            latestActiveEvent = ev;
            checkAndNotify(System.currentTimeMillis());
        });
        temperatureViewModel.getLatestReading().observe(this, reading -> {
            latestReading = reading;
            checkAndNotify(System.currentTimeMillis());
        });

        if (savedInstanceState == null) {
            openAlertFromIntent(getIntent());
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && !getSharedPreferences("prefs", MODE_PRIVATE).getBoolean("asked", false)) {
            getSharedPreferences("prefs", MODE_PRIVATE).edit().putBoolean("asked", true).apply();
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 5);
        }
    }

    private void checkAndNotify(long now) {
        if (temperatureViewModel == null) return;
        int quality = temperatureViewModel.computeQuality(latestReading, latestActiveEvent, now);
        AlertNotificationHelper.notifyStageIfNeeded(this, latestActiveEvent, latestReading, quality);
    }

    private void renderBottomBar(int currentId) {
        binding.nav.removeAllViews();
        int[] pages = {R.id.dashboardFragment, R.id.stokFragment, R.id.historyFragment, R.id.settingsFragment};
        String[] names = {"Pantau", "Stok", "Riwayat", "Pengaturan"};
        int[] icons = {R.drawable.ic_home, R.drawable.ic_box, R.drawable.ic_clock, R.drawable.ic_settings};

        boolean showBar = false;
        for (int id : pages) {
            if (id == currentId) {
                showBar = true;
                break;
            }
        }
        binding.nav.setVisibility(showBar ? View.VISIBLE : View.GONE);

        int tabCount = isAdmin ? 4 : 3;
        for (int i = 0; i < tabCount; i++) {
            final int id = pages[i];
            boolean on = id == currentId;
            View item = getLayoutInflater().inflate(R.layout.nav_item, binding.nav, false);
            TextView t = item.findViewById(R.id.nav_text);
            t.setText(names[i]);
            t.setTextColor(ContextCompat.getColor(this, on ? R.color.wine : R.color.muted));
            t.setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
            t.setCompoundDrawablesWithIntrinsicBounds(0, icons[i], 0, 0);
            if (on) {
                t.setBackgroundResource(R.drawable.soft);
            }
            t.setSelected(on);
            t.setOnClickListener(v -> {
                if (!on && navController != null) {
                    navController.navigate(id);
                }
            });
            binding.nav.addView(item);
        }
    }

    public void logout() {
        if (authRepository != null) {
            authRepository.logout();
        } else {
            getSharedPreferences("session", MODE_PRIVATE).edit().clear().apply();
        }
        AlertNotificationHelper.clearAll(this);
        startActivity(new Intent(this, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (temperatureViewModel != null) {
            handler.post(tick);
        }
    }

    @Override
    protected void onStop() {
        handler.removeCallbacks(tick);
        super.onStop();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        openAlertFromIntent(intent);
    }

    private void openAlertFromIntent(Intent intent) {
        if (intent == null || navController == null) return;
        String key = intent.getStringExtra("event");
        if (key != null) {
            Bundle b = new Bundle();
            b.putString("id", key);
            navController.navigate(R.id.alertFragment, b);
            intent.removeExtra("event");
        }
    }
}
