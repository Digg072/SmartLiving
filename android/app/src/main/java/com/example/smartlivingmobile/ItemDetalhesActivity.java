package com.example.smartlivingmobile;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.example.smartlivingmobile.databinding.ActivityItemDetalhesBinding;

public class ItemDetalhesActivity extends AppCompatActivity {
    //Serve para identificar o item selecionado quando ligarmos a listagem aos detalhes
    public static final String EXTRA_ITEM_ID = "item_id";

    private ActivityItemDetalhesBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityItemDetalhesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Botão Voltar
        binding.txtVoltar.setOnClickListener(v -> finish());

        // Receber o ID do item selecionado
        int itemId = getIntent().getIntExtra(EXTRA_ITEM_ID, -1);

        // Os dados do item serão carregados pelo Singleton
        // quando fizermos a integração com a API REST.

        // Até lá, os botões ficam desativados para evitar
        // editar ou eliminar um item que ainda não foi carregado.
        binding.btnEditarItem.setEnabled(false);
        binding.btnEliminarItem.setEnabled(false);
    }
}