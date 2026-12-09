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
import android.view.View;
import androidx.fragment.app.Fragment;
import com.example.smartlivingmobile.fragments.DespensaFragment;
import com.example.smartlivingmobile.fragments.AgregadoFragment;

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

            Intent intent = new Intent(
                    HomeActivity.this,
                    PerfilActivity.class
            );

            startActivity(intent);
        });

        // Navegação inferior
        binding.bottomNavigation.setOnItemSelectedListener(item -> {

            int id = item.getItemId();

            if (id == R.id.navInicio) {
                binding.layoutInicio.setVisibility(View.VISIBLE);
                binding.fragmentContainer.setVisibility(View.GONE);
                return true;
            }

            if (id == R.id.navDespensa) {
                carregarFragmento(new DespensaFragment());
                return true;
            }

            if (id == R.id.navAgregado) {
                carregarFragmento(new AgregadoFragment());
                return true;
            }

            return false;
        });
    }

    private void carregarFragmento(Fragment fragment) {

        binding.layoutInicio.setVisibility(View.GONE);
        binding.fragmentContainer.setVisibility(View.VISIBLE);

        getSupportFragmentManager()
                .beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
}