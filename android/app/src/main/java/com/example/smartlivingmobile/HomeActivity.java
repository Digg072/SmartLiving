package com.example.smartlivingmobile;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.widget.Toast;
import com.example.smartlivingmobile.databinding.ActivityHomeBinding;
import android.content.Intent;

public class HomeActivity extends AppCompatActivity {

    private ActivityHomeBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Acesso ao Perfil
        binding.btnPerfil.setOnClickListener(v -> {
            Toast.makeText(
                    this,
                    "O ecrã de Perfil será implementado posteriormente.",
                    Toast.LENGTH_SHORT
            ).show();
        });

        // Navegação inferior
        binding.bottomNavigation.setOnItemSelectedListener(item -> {

            int id = item.getItemId();

            if (id == R.id.navInicio) {
                return true;
            }

            if (id == R.id.navDespensa) {
                Intent intent = new Intent(
                        HomeActivity.this,
                        DespensaActivity.class
                );

                startActivity(intent);
                return false;
            }

            if (id == R.id.navAgregado) {
                Toast.makeText(
                        this,
                        "O ecrã do Agregado será implementado posteriormente.",
                        Toast.LENGTH_SHORT
                ).show();
            }

            return false;
        });
    }
}