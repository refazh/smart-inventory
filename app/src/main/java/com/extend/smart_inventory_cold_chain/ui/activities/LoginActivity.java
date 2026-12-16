package com.extend.smart_inventory_cold_chain.ui.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.extend.smart_inventory_cold_chain.AppContainer;
import com.extend.smart_inventory_cold_chain.database.DemoAccounts;
import com.extend.smart_inventory_cold_chain.databinding.ActivityLoginBinding;
import com.extend.smart_inventory_cold_chain.model.User;
import com.extend.smart_inventory_cold_chain.repository.AuthRepository;

import static com.extend.smart_inventory_cold_chain.util.Ui.insets;
import static com.extend.smart_inventory_cold_chain.util.Ui.val;

public class LoginActivity extends AppCompatActivity {
    private ActivityLoginBinding binding;
    private AuthRepository authRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        insets(binding.scroll);

        authRepository = AppContainer.getInstance(this).getAuthRepository();

        binding.reveal.setOnCheckedChangeListener((buttonView, isChecked) -> {
            binding.password.setInputType(
                    isChecked
                            ? (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD)
                            : (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD)
            );
            binding.password.setSelection(binding.password.length());
        });

        binding.submit.setOnClickListener(v -> {
            String email = val(binding.email);
            String password = binding.password.getText().toString();
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                binding.email.setError("Periksa alamat email");
                return;
            }
            User user = authRepository.login(email, password);
            if (user == null) {
                binding.password.setError("Email atau kata sandi salah");
                return;
            }
            v.setEnabled(false);
            binding.submit.setText("Memeriksa akun…");
            v.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                startActivity(new Intent(this, MainActivity.class));
                finish();
            });
        });

        binding.demoNote.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Masuk sebagai")
                .setItems(new String[]{"Staf Gudang", "Admin"}, (dialog, which) -> {
                    binding.email.setText(which == 0 ? DemoAccounts.STAFF_EMAIL : DemoAccounts.ADMIN_EMAIL);
                    binding.password.setText(DemoAccounts.DEMO_PASSWORD);
                })
                .show());
    }
}
