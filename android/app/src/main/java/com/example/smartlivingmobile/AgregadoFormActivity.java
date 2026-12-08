package com.example.smartlivingmobile;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.widget.Toast;
import com.example.smartlivingmobile.databinding.ActivityAgregadoFormBinding;

public class AgregadoFormActivity extends AppCompatActivity {
    public static final String EXTRA_AGREGADO_ID = "agregado_id";

    private ActivityAgregadoFormBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityAgregadoFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });


        // Botão Voltar
        binding.txtVoltar.setOnClickListener(v -> finish());

        // Verificar se estamos a criar ou editar
        int agregadoId = getIntent().getIntExtra(EXTRA_AGREGADO_ID, -1);

        boolean emEdicao = agregadoId > 0;

        if (emEdicao) {
            binding.txtTituloFormulario.setText(
                    R.string.agregado_form_editar_titulo
            );
        }

        // Guardar agregado
        binding.btnGuardarAgregado.setOnClickListener(v -> {

            String nome = binding.edtNomeAgregado
                    .getText()
                    .toString()
                    .trim();

            // Validação básica
            if (nome.isEmpty()) {
                binding.edtNomeAgregado.setError(
                        getString(R.string.agregado_form_nome_obrigatorio)
                );
                return;
            }

            // Futuramente:
            // O Singleton enviará os dados para a API REST.
            // Se emEdicao for true, atualizará o agregado existente.

            Toast.makeText(
                    this,
                    R.string.agregado_form_api_pendente,
                    Toast.LENGTH_SHORT
            ).show();
        });

    }
}