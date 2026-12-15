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
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.smartlivingmobile.adaptadores.MovimentoRecyclerAdapter;
import com.example.smartlivingmobile.listeners.MovimentosListener;
import com.example.smartlivingmobile.modelo.Movimento;
import com.example.smartlivingmobile.modelo.SingletonGestorSmartLiving;
import java.util.ArrayList;

public class HomeActivity extends AppCompatActivity
        implements MovimentosListener {

    private ActivityHomeBinding binding;
    private boolean aCarregarMovimentos = false;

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

        binding.recyclerMovimentos.setLayoutManager(
                new LinearLayoutManager(this)
        );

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

                binding.layoutInicio.setVisibility(
                        View.VISIBLE
                );

                binding.fragmentContainer.setVisibility(
                        View.GONE
                );

                carregarMovimentos();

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

    private void carregarMovimentos() {

        if (aCarregarMovimentos) {
            return;
        }

        aCarregarMovimentos = true;

        binding.recyclerMovimentos.setVisibility(
                View.GONE
        );

        binding.txtHistoricoVazio.setVisibility(
                View.VISIBLE
        );

        binding.txtHistoricoVazio.setText(
                "A carregar histórico..."
        );

        SingletonGestorSmartLiving
                .getInstance(this)
                .getMovimentosAPI(this);
    }

    @Override
    public void onRefreshListaMovimentos(
            ArrayList<Movimento> movimentos) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        aCarregarMovimentos = false;

        if (movimentos.isEmpty()) {

            binding.recyclerMovimentos.setAdapter(null);

            binding.recyclerMovimentos.setVisibility(
                    View.GONE
            );

            binding.txtHistoricoVazio.setVisibility(
                    View.VISIBLE
            );

            binding.txtHistoricoVazio.setText(
                    "Ainda não existem movimentos de stock."
            );

            return;
        }

        binding.txtHistoricoVazio.setVisibility(
                View.GONE
        );

        binding.recyclerMovimentos.setVisibility(
                View.VISIBLE
        );

        MovimentoRecyclerAdapter adapter =
                new MovimentoRecyclerAdapter(movimentos);

        binding.recyclerMovimentos.setAdapter(adapter);
    }

    @Override
    public void onErroMovimentos(String mensagem) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        aCarregarMovimentos = false;

        binding.recyclerMovimentos.setVisibility(
                View.GONE
        );

        binding.txtHistoricoVazio.setVisibility(
                View.VISIBLE
        );

        binding.txtHistoricoVazio.setText(mensagem);
    }

    @Override
    protected void onResume() {

        super.onResume();

        if (!SingletonGestorSmartLiving
                .getInstance(this)
                .temSessao()) {

            Intent intent = new Intent(
                    this,
                    LoginActivity.class
            );

            intent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);

            finish();

            return;
        }

        if (binding != null &&
                binding.layoutInicio.getVisibility()
                        == View.VISIBLE) {

            carregarMovimentos();
        }
    }

    public void setNavegacaoAtiva(boolean ativa) {

        for (int i = 0;
             i < binding.bottomNavigation.getMenu().size();
             i++) {

            binding.bottomNavigation.getMenu()
                    .getItem(i)
                    .setEnabled(ativa);
        }

        binding.btnPerfil.setEnabled(ativa);
    }
}