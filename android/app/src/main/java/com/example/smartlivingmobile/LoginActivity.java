package com.example.smartlivingmobile;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.smartlivingmobile.databinding.ActivityLoginBinding;
import android.content.Intent;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
            );

            v.setPadding(
                    systemBars.left,
                    systemBars.top,
                    systemBars.right,
                    systemBars.bottom
            );

            return insets;
        });

        binding.txtConfigServidor.setOnClickListener(v -> {
            Intent intent = new Intent(
                    LoginActivity.this,
                    ConfigServidorActivity.class
            );

            startActivity(intent);
        });

        binding.txtRegistar.setOnClickListener(v -> {
            Intent intent = new Intent(
                    LoginActivity.this,
                    RegistoActivity.class
            );

            startActivity(intent);
        });
    }
}