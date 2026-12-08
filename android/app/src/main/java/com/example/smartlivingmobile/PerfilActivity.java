package com.example.smartlivingmobile;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.content.Intent;
import android.widget.Toast;
import com.example.smartlivingmobile.databinding.ActivityPerfilBinding;

public class PerfilActivity extends AppCompatActivity {
    private ActivityPerfilBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityPerfilBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });


        // Botão Voltar
        binding.txtVoltar.setOnClickListener(v -> finish());

        // Editar perfil (posteriormente ligado à API)
        binding.btnEditarPerfil.setOnClickListener(v -> {

            Toast.makeText(
                    this,
                    R.string.perfil_editar_pendente,
                    Toast.LENGTH_SHORT
            ).show();
        });

        // Configuração do Servidor
        binding.btnConfigServidor.setOnClickListener(v -> {

            Intent intent = new Intent(
                    PerfilActivity.this,
                    ConfigServidorActivity.class
            );

            startActivity(intent);
        });

        // Terminar sessão (posteriormente ligado à autenticação)
        binding.btnTerminarSessao.setOnClickListener(v -> {

            Toast.makeText(
                    this,
                    R.string.perfil_sessao_pendente,
                    Toast.LENGTH_SHORT
            ).show();
        });

    }
}