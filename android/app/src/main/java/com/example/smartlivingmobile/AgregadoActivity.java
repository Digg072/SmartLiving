package com.example.smartlivingmobile;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.content.Intent;
import android.widget.Toast;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.smartlivingmobile.databinding.ActivityAgregadoBinding;

public class AgregadoActivity extends AppCompatActivity {
    private ActivityAgregadoBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityAgregadoBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });


        // Preparar a lista de membros
        binding.recyclerMembros.setLayoutManager(
                new LinearLayoutManager(this)
        );

        // Selecionar a opção Agregado
        binding.bottomNavigation.setSelectedItemId(R.id.navAgregado);

        // Botão Criar Agregado
        binding.btnCriarAgregado.setOnClickListener(v -> {

            Intent intent = new Intent(
                    AgregadoActivity.this,
                    AgregadoFormActivity.class
            );

            startActivity(intent);
        });

        // Botão Perfil
        binding.btnPerfil.setOnClickListener(v -> {

            Intent intent = new Intent(
                    AgregadoActivity.this,
                    PerfilActivity.class
            );

            startActivity(intent);
        });

        // Navegação inferior
        binding.bottomNavigation.setOnItemSelectedListener(item -> {

            int id = item.getItemId();

            if (id == R.id.navInicio) {
                Intent intent = new Intent(
                        AgregadoActivity.this,
                        HomeActivity.class
                );
                intent.addFlags(
                        Intent.FLAG_ACTIVITY_CLEAR_TOP |
                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                );
                startActivity(intent);
                finish();
                return false;
            }

            if (id == R.id.navDespensa) {
                Intent intent = new Intent(
                        AgregadoActivity.this,
                        DespensaActivity.class
                );
                intent.addFlags(
                        Intent.FLAG_ACTIVITY_CLEAR_TOP |
                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                );
                startActivity(intent);
                finish();
                return false;
            }

            if (id == R.id.navAgregado) {
                return true;
            }

            return false;
        });
    }
}