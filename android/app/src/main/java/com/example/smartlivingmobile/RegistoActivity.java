package com.example.smartlivingmobile;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.widget.Toast;
import com.example.smartlivingmobile.databinding.ActivityRegistoBinding;
import android.util.Patterns;
import androidx.appcompat.app.AlertDialog;
import com.example.smartlivingmobile.listeners.RegistoListener;
import com.example.smartlivingmobile.modelo.SingletonGestorSmartLiving;

public class RegistoActivity extends AppCompatActivity
        implements RegistoListener {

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
        binding.btnCriarConta.setOnClickListener(
                v -> registar()
        );
    }

    private void registar() {

        String nome = binding.edtNome
                .getText().toString().trim();

        String username = binding.edtUsername
                .getText().toString().trim();

        String email = binding.edtEmail
                .getText().toString().trim();

        String password = binding.edtPassword
                .getText().toString();

        String confirmarPassword =
                binding.edtConfirmarPassword
                        .getText().toString();

        if (nome.isEmpty() || nome.length() > 150) {

            binding.edtNome.setError(
                    "Introduz um nome válido."
            );
            return;
        }

        if (username.length() < 2 ||
                username.length() > 255) {

            binding.edtUsername.setError(
                    "O username deve ter entre 2 e 255 caracteres."
            );
            return;
        }

        if (email.length() > 255 ||
                !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            binding.edtEmail.setError(
                    "Introduz um email válido."
            );
            return;
        }

        if (password.length() < 8) {

            binding.edtPassword.setError(
                    "A password deve ter pelo menos 8 caracteres."
            );
            return;
        }

        if (!password.equals(confirmarPassword)) {

            binding.edtConfirmarPassword.setError(
                    "As passwords não coincidem."
            );
            return;
        }

        setFormularioAtivo(false);

        SingletonGestorSmartLiving
                .getInstance(this)
                .registarAPI(
                        nome,
                        username,
                        email,
                        password,
                        this
                );
    }

    private void setFormularioAtivo(boolean ativo) {

        binding.edtNome.setEnabled(ativo);

        binding.edtUsername.setEnabled(ativo);

        binding.edtEmail.setEnabled(ativo);

        binding.edtPassword.setEnabled(ativo);

        binding.edtConfirmarPassword.setEnabled(ativo);

        binding.btnCriarConta.setEnabled(ativo);

        binding.txtVoltar.setEnabled(ativo);

        binding.txtEntrar.setEnabled(ativo);

        binding.btnCriarConta.setText(
                ativo ? "Criar conta" : "A criar conta..."
        );
    }

    @Override
    public void onRegistoConcluido(String mensagem) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        new AlertDialog.Builder(this)

                .setTitle("Conta criada")

                .setMessage(mensagem)

                .setCancelable(false)

                .setPositiveButton(
                        "Voltar ao login",
                        (dialog, which) -> finish()
                )

                .show();
    }

    @Override
    public void onErroRegisto(String mensagem) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        setFormularioAtivo(true);

        Toast.makeText(
                this,
                mensagem,
                Toast.LENGTH_LONG
        ).show();
    }
}