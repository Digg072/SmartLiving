package com.example.smartlivingmobile;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.smartlivingmobile.databinding.ActivityLoginBinding;
import android.content.Intent;
import android.widget.Toast;

import org.json.JSONObject;

import com.example.smartlivingmobile.listeners.LoginListener;
import com.example.smartlivingmobile.modelo.SingletonGestorSmartLiving;
import com.example.smartlivingmobile.listeners.ItensListener;
import com.example.smartlivingmobile.modelo.Item;

import java.util.ArrayList;

public class LoginActivity extends AppCompatActivity implements LoginListener {

    private ActivityLoginBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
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
        });

        binding.txtConfigServidor.setOnClickListener(v -> {
            Intent intent = new Intent(
                    LoginActivity.this,
                    ConfigServidorActivity.class
            );

            startActivity(intent);
        });

        binding.txtRegistar.setOnClickListener(v -> {
            Intent intent = new Intent(
                    LoginActivity.this,
                    RegistoActivity.class
            );

            startActivity(intent);
        });

        binding.btnEntrar.setOnClickListener(v -> {

            String username = binding.edtUsername
                    .getText().toString().trim();

            String password = binding.edtPassword
                    .getText().toString();

            if (username.isEmpty()) {
                binding.edtUsername.setError(
                        "Introduz o username."
                );
                return;
            }

            if (password.isEmpty()) {
                binding.edtPassword.setError(
                        "Introduz a password."
                );
                return;
            }

            binding.btnEntrar.setEnabled(false);

            SingletonGestorSmartLiving
                    .getInstance(this)
                    .loginAPI(username, password, this);
        });
    }


    @Override
    public void onValidateLogin(JSONObject utilizador) {

        // O login já foi validado pela API.
        // Vamos carregar a despensa antes de abrir a Home.
        binding.btnEntrar.setText("A carregar despensa...");

        SingletonGestorSmartLiving
                .getInstance(this)
                .getItensDespensaAPI(new ItensListener() {

                    @Override
                    public void onRefreshListaItens(
                            ArrayList<Item> itens,
                            String nomeDespensa) {

                        // Dados guardados no Singleton.
                        abrirHome();
                    }

                    @Override
                    public void onErroItens(String mensagem) {

                        // Permitir entrar mesmo que a despensa
                        // não esteja disponível neste momento.
                        Toast.makeText(
                                LoginActivity.this,
                                "Não foi possível carregar a despensa: "
                                        + mensagem,
                                Toast.LENGTH_LONG
                        ).show();

                        abrirHome();
                    }
                });
    }

    private void abrirHome() {

        Intent intent = new Intent(
                LoginActivity.this,
                HomeActivity.class
        );

        startActivity(intent);
        finish();
    }

    @Override
    public void onErroLogin(String mensagem) {

        binding.btnEntrar.setEnabled(true);

        Toast.makeText(
                this,
                mensagem,
                Toast.LENGTH_LONG
        ).show();
    }
}