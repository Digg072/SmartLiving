package com.example.smartlivingmobile;

import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.smartlivingmobile.databinding.ActivityAgregadoFormBinding;
import com.example.smartlivingmobile.listeners.AlterarAgregadoListener;
import com.example.smartlivingmobile.modelo.SingletonGestorSmartLiving;

public class AgregadoFormActivity extends AppCompatActivity
        implements AlterarAgregadoListener {

    public static final String EXTRA_AGREGADO_ID =
            "agregado_id";

    public static final String EXTRA_AGREGADO_NOME =
            "agregado_nome";

    private ActivityAgregadoFormBinding binding;

    private int agregadoId = -1;

    private boolean aGuardar = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        binding = ActivityAgregadoFormBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(
                binding.main,
                (v, insets) -> {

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
                }
        );

        binding.txtVoltar.setOnClickListener(v -> finish());

        agregadoId = getIntent().getIntExtra(
                EXTRA_AGREGADO_ID,
                -1
        );

        if (agregadoId > 0) {

            binding.txtTituloFormulario.setText(
                    R.string.agregado_form_editar_titulo
            );

            String nome = getIntent().getStringExtra(
                    EXTRA_AGREGADO_NOME
            );

            binding.edtNomeAgregado.setText(nome);

            binding.btnGuardarAgregado.setText(
                    "Guardar Alterações"
            );
        }

        binding.btnGuardarAgregado.setOnClickListener(
                v -> guardarAgregado()
        );
    }

    private void guardarAgregado() {

        if (aGuardar) {
            return;
        }

        String nome = binding.edtNomeAgregado
                .getText()
                .toString()
                .trim();

        if (nome.isEmpty()) {

            binding.edtNomeAgregado.setError(
                    "Introduz o nome do agregado."
            );

            return;
        }

        if (nome.length() > 150) {

            binding.edtNomeAgregado.setError(
                    "O nome não pode exceder 150 caracteres."
            );

            return;
        }

        aGuardar = true;

        atualizarCampos();

        SingletonGestorSmartLiving
                .getInstance(this)
                .guardarAgregadoAPI(
                        agregadoId,
                        nome,
                        this
                );
    }

    private void atualizarCampos() {

        binding.edtNomeAgregado.setEnabled(!aGuardar);

        binding.btnGuardarAgregado.setEnabled(!aGuardar);

        binding.txtVoltar.setEnabled(!aGuardar);

        binding.btnGuardarAgregado.setText(
                aGuardar
                        ? "A guardar..."
                        : agregadoId > 0
                          ? "Guardar Alterações"
                          : "Guardar Agregado"
        );
    }

    @Override
    public void onAgregadoAlterado(String mensagem) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        aGuardar = false;

        Toast.makeText(
                this,
                mensagem,
                Toast.LENGTH_LONG
        ).show();

        finish();
    }

    @Override
    public void onErroAlterarAgregado(String mensagem) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        aGuardar = false;

        atualizarCampos();

        Toast.makeText(
                this,
                mensagem,
                Toast.LENGTH_LONG
        ).show();
    }
}