package com.example.smartlivingmobile;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.widget.Toast;
import com.example.smartlivingmobile.databinding.ActivityRegistoBinding;

public class RegistoActivity extends AppCompatActivity {

    private ActivityRegistoBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityRegistoBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Voltar ao Login
        binding.txtVoltar.setOnClickListener(v -> finish());

        // Já tens conta? Entrar
        binding.txtEntrar.setOnClickListener(v -> finish());

        // O registo será ligado à API posteriormente
        binding.btnCriarConta.setOnClickListener(v -> {
            Toast.makeText(
                    this,
                    "O registo será ativado com a ligação à API.",
                    Toast.LENGTH_SHORT
            ).show();
        });
    }
}