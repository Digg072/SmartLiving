package com.example.smartlivingmobile;

import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.smartlivingmobile.databinding.ActivityConfigServidorBinding;

public class ConfigServidorActivity extends AppCompatActivity {

    public static final String PREFS_NAME = "SmartLivingPrefs";
    public static final String API_URL_KEY = "api_base_url";

    private ActivityConfigServidorBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        // ViewBinding
        binding = ActivityConfigServidorBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Código original do Android Studio
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Aceder às preferências da aplicação
        SharedPreferences preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        // Recuperar o endereço guardado
        String enderecoGuardado = preferences.getString(API_URL_KEY, "");
        binding.edtEnderecoApi.setText(enderecoGuardado);

        // Botão voltar
        binding.txtVoltar.setOnClickListener(v -> finish());

        // Botão guardar
        binding.btnGuardarServidor.setOnClickListener(v -> {

            String endereco = binding.edtEnderecoApi.getText().toString().trim();

            // Remover barras finais
            while (endereco.endsWith("/")) {
                endereco = endereco.substring(0, endereco.length() - 1);
            }

            Uri uri = Uri.parse(endereco);
            String caminho = uri.getPath();

            boolean valido =
                    ("http".equalsIgnoreCase(uri.getScheme())
                            || "https".equalsIgnoreCase(uri.getScheme()))
                            && uri.getHost() != null
                            && !uri.getHost().isEmpty()
                            && caminho != null
                            && caminho.endsWith("/api");

            if (!valido) {
                binding.edtEnderecoApi.setError(
                        "Introduz um URL válido terminado em /api"
                );
                return;
            }

            // Guardar nas SharedPreferences
            preferences.edit()
                    .putString(API_URL_KEY, endereco)
                    .apply();

            Toast.makeText(
                    this,
                    "Endereço guardado com sucesso!",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
        });
    }
}