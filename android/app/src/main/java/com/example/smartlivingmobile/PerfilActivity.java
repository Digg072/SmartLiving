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
import android.view.View;
import android.util.Patterns;
import androidx.appcompat.app.AlertDialog;
import androidx.activity.OnBackPressedCallback;
import com.example.smartlivingmobile.listeners.PerfilListener;
import com.example.smartlivingmobile.modelo.Utilizador;
import com.example.smartlivingmobile.modelo.SingletonGestorSmartLiving;

public class PerfilActivity extends AppCompatActivity
        implements PerfilListener {
    private ActivityPerfilBinding binding;
    private Utilizador perfilAtual;
    private boolean emEdicao = false;
    private boolean ocupado = false;
    private boolean aGuardar = false;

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


        binding.txtVoltar.setOnClickListener(v -> voltar());

        binding.btnEditarPerfil.setOnClickListener(v -> {

            if (perfilAtual == null) {

                carregarPerfil();

            } else if (emEdicao) {

                guardarPerfil();

            } else {

                iniciarEdicao();
            }
        });

        binding.btnCancelarEdicao.setOnClickListener(
                v -> cancelarEdicao()
        );

        binding.btnConfigServidor.setOnClickListener(v -> {

            Intent intent = new Intent(
                    PerfilActivity.this,
                    ConfigServidorActivity.class
            );

            startActivity(intent);
        });

        binding.btnTerminarSessao.setOnClickListener(
                v -> confirmarLogout()
        );

        binding.btnEliminarConta.setOnClickListener(
                v -> confirmarEliminacaoConta()
        );

        getOnBackPressedDispatcher().addCallback(
                this,
                new OnBackPressedCallback(true) {

                    @Override
                    public void handleOnBackPressed() {
                        voltar();
                    }
                }
        );

        carregarPerfil();
    }

    private void carregarPerfil() {

        if (ocupado) {
            return;
        }

        ocupado = true;

        binding.txtEstadoPerfil.setText(
                "A carregar perfil..."
        );

        atualizarFormulario();

        SingletonGestorSmartLiving
                .getInstance(this)
                .getPerfilAPI(this);
    }

    private void mostrarPerfil() {

        if (perfilAtual == null) {
            return;
        }

        binding.edtNome.setText(
                perfilAtual.getNome()
        );

        binding.edtUsername.setText(
                perfilAtual.getUsername()
        );

        binding.edtEmail.setText(
                perfilAtual.getEmail()
        );

        binding.edtTelefone.setText(
                perfilAtual.getTelefone()
        );
    }

    private void atualizarFormulario() {

        boolean editavel = emEdicao && !ocupado;

        binding.edtNome.setEnabled(editavel);

        binding.edtUsername.setEnabled(editavel);

        binding.edtEmail.setEnabled(editavel);

        binding.edtTelefone.setEnabled(editavel);

        binding.btnEditarPerfil.setEnabled(!ocupado);

        binding.btnEditarPerfil.setText(
                emEdicao
                        ? "Guardar alterações"
                        : perfilAtual == null
                          ? "Atualizar perfil"
                          : "Editar perfil"
        );

        binding.btnCancelarEdicao.setVisibility(
                emEdicao ? View.VISIBLE : View.GONE
        );

        binding.btnCancelarEdicao.setEnabled(!ocupado);

        int visibilidade = emEdicao
                ? View.GONE
                : View.VISIBLE;

        binding.btnConfigServidor.setVisibility(visibilidade);

        binding.btnTerminarSessao.setVisibility(visibilidade);

        binding.btnEliminarConta.setVisibility(visibilidade);

        binding.btnConfigServidor.setEnabled(!ocupado);

        binding.btnTerminarSessao.setEnabled(!ocupado);

        binding.btnEliminarConta.setEnabled(!ocupado);

        binding.txtVoltar.setEnabled(!ocupado);
    }

    private void iniciarEdicao() {

        if (ocupado || perfilAtual == null) {
            return;
        }

        emEdicao = true;

        binding.txtEstadoPerfil.setText(
                "Edita os teus dados."
        );

        atualizarFormulario();
    }

    private void cancelarEdicao() {

        if (ocupado) {
            return;
        }

        emEdicao = false;

        mostrarPerfil();

        binding.txtEstadoPerfil.setText(
                "Dados da tua conta."
        );

        atualizarFormulario();
    }

    private void voltar() {

        if (ocupado) {
            return;
        }

        if (emEdicao) {

            cancelarEdicao();

        } else {

            finish();
        }
    }

    private void guardarPerfil() {

        if (ocupado || perfilAtual == null) {
            return;
        }

        String nome = binding.edtNome
                .getText().toString().trim();

        String username = binding.edtUsername
                .getText().toString().trim();

        String email = binding.edtEmail
                .getText().toString().trim();

        String telefone = binding.edtTelefone
                .getText().toString().trim();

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

        if (telefone.length() > 20) {

            binding.edtTelefone.setError(
                    "O telefone deve ter até 20 caracteres."
            );
            return;
        }

        ocupado = true;

        aGuardar = true;

        binding.txtEstadoPerfil.setText(
                "A guardar alterações..."
        );

        atualizarFormulario();

        SingletonGestorSmartLiving
                .getInstance(this)
                .editarPerfilAPI(
                        nome,
                        username,
                        email,
                        telefone,
                        this
                );
    }

    private void voltarAoLogin() {

        Intent intent = new Intent(
                PerfilActivity.this,
                LoginActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);

        finish();
    }

    private void confirmarLogout() {

        if (ocupado) {
            return;
        }

        new AlertDialog.Builder(this)

                .setTitle("Terminar sessão")

                .setMessage(
                        "Tens a certeza de que pretendes "
                                + "terminar sessão?"
                )

                .setPositiveButton(
                        "Terminar sessão",
                        (dialog, which) -> {

                            SingletonGestorSmartLiving
                                    .getInstance(this)
                                    .terminarSessao();

                            voltarAoLogin();
                        }
                )

                .setNegativeButton("Cancelar", null)

                .show();
    }

    private void confirmarEliminacaoConta() {

        if (ocupado) {
            return;
        }

        new AlertDialog.Builder(this)

                .setTitle("Eliminar conta")

                .setMessage(
                        "Tens a certeza de que pretendes "
                                + "eliminar a tua conta?\n\n"
                                + "Deixarás de conseguir iniciar "
                                + "sessão no SmartLiving.\n\n"
                                + "Se pertenceres a um agregado familiar, "
                                + "deverás sair ou eliminá-lo primeiro."
                )

                .setPositiveButton(
                        "Eliminar conta",
                        (dialog, which) -> eliminarConta()
                )

                .setNegativeButton("Cancelar", null)

                .show();
    }

    private void eliminarConta() {

        ocupado = true;

        binding.txtEstadoPerfil.setText(
                "A eliminar conta..."
        );

        atualizarFormulario();

        SingletonGestorSmartLiving
                .getInstance(this)
                .eliminarContaAPI(this);
    }

    @Override
    public void onPerfilCarregado(Utilizador utilizador) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        if (aGuardar) {

            Toast.makeText(
                    this,
                    "Perfil atualizado com sucesso.",
                    Toast.LENGTH_SHORT
            ).show();
        }

        ocupado = false;

        aGuardar = false;

        emEdicao = false;

        perfilAtual = utilizador;

        mostrarPerfil();

        binding.txtEstadoPerfil.setText(
                "Dados da tua conta."
        );

        atualizarFormulario();
    }

    @Override
    public void onErroPerfil(String mensagem) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        ocupado = false;

        aGuardar = false;

        Toast.makeText(
                this,
                mensagem,
                Toast.LENGTH_LONG
        ).show();

        if (!SingletonGestorSmartLiving
                .getInstance(this)
                .temSessao()) {

            voltarAoLogin();
            return;
        }

        binding.txtEstadoPerfil.setText(mensagem);

        atualizarFormulario();
    }

    @Override
    public void onContaEliminada() {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        Toast.makeText(
                this,
                "Conta eliminada com sucesso.",
                Toast.LENGTH_LONG
        ).show();

        voltarAoLogin();
    }
}