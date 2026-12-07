package com.example.smartlivingmobile;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.app.DatePickerDialog;
import android.widget.Toast;
import java.util.Calendar;
import java.util.Locale;

import com.example.smartlivingmobile.databinding.ActivityItemFormBinding;

public class ItemFormActivity extends AppCompatActivity {
    private ActivityItemFormBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityItemFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });


        // Botão Voltar
        binding.txtVoltar.setOnClickListener(v -> finish());

        // Escolher data de validade
        binding.edtValidade.setOnClickListener(v -> {

            Calendar calendario = Calendar.getInstance();

            int ano = calendario.get(Calendar.YEAR);
            int mes = calendario.get(Calendar.MONTH);
            int dia = calendario.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog datePicker = new DatePickerDialog(
                    this,
                    (view, anoSelecionado, mesSelecionado, diaSelecionado) -> {

                        String data = String.format(
                                Locale.US,
                                "%04d-%02d-%02d",
                                anoSelecionado,
                                mesSelecionado + 1,
                                diaSelecionado
                        );

                        binding.edtValidade.setText(data);
                    },
                    ano,
                    mes,
                    dia
            );

            datePicker.show();
        });

        // Guardar (será implementado com o Singleton e a API)
        binding.btnGuardarItem.setOnClickListener(v -> {

            Toast.makeText(
                    this,
                    "A gravação será ativada com a ligação à API.",
                    Toast.LENGTH_SHORT
            ).show();

        });
    }
}