package com.example.smartlivingmobile;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.widget.Toast;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.smartlivingmobile.databinding.ActivityDespensaBinding;
import android.content.Intent;

public class DespensaActivity extends AppCompatActivity {
    private ActivityDespensaBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityDespensaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });


        // Preparar o RecyclerView
        binding.recyclerItens.setLayoutManager(
                new LinearLayoutManager(this)
        );

        // Marcar Despensa como selecionada
        binding.bottomNavigation.setSelectedItemId(R.id.navDespensa);

        // Botão adicionar item
        binding.btnAdicionarItem.setOnClickListener(v -> {

            Intent intent = new Intent(
                    DespensaActivity.this,
                    ItemFormActivity.class
            );

            startActivity(intent);
        });

        // Botão Perfil
        binding.btnPerfil.setOnClickListener(v -> {

            Intent intent = new Intent(
                    DespensaActivity.this,
                    PerfilActivity.class
            );

            startActivity(intent);
        });

        // Navegação inferior
        binding.bottomNavigation.setOnItemSelectedListener(item -> {

            int id = item.getItemId();

            if (id == R.id.navInicio) {
                finish();
                return false;
            }

            if (id == R.id.navDespensa) {
                return true;
            }

            if (id == R.id.navAgregado) {

                Intent intent = new Intent(
                        DespensaActivity.this,
                        AgregadoActivity.class
                );

                startActivity(intent);
                finish();
                return false;
            }

            return false;
        });

    }
}