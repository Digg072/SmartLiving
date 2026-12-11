
package com.example.smartlivingmobile;

import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.smartlivingmobile.databinding.ActivityItemDetalhesBinding;
import com.example.smartlivingmobile.listeners.ItemListener;
import com.example.smartlivingmobile.modelo.Item;
import com.example.smartlivingmobile.modelo.SingletonGestorSmartLiving;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class ItemDetalhesActivity extends AppCompatActivity
        implements ItemListener {

    public static final String EXTRA_ITEM_ID = "item_id";

    private ActivityItemDetalhesBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        binding = ActivityItemDetalhesBinding.inflate(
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

        // Edição e eliminação serão implementadas depois
        binding.btnEditarItem.setEnabled(false);
        binding.btnEliminarItem.setEnabled(false);

        int itemId = getIntent().getIntExtra(
                EXTRA_ITEM_ID,
                -1
        );

        SingletonGestorSmartLiving gestor =
                SingletonGestorSmartLiving.getInstance(this);

        // Tentar carregar primeiro da memória
        Item item = gestor.getItemEmMemoria(itemId);

        if (item != null) {

            mostrarItem(item);

        } else if (itemId > 0) {

            // Só consultar a API se não estiver em memória
            binding.txtEstadoDetalhes.setText(
                    "A carregar detalhes..."
            );

            gestor.getItemAPI(itemId, this);

        } else {

            binding.txtEstadoDetalhes.setText(
                    "Item inválido."
            );
        }
    }

    private void mostrarItem(Item item) {

        binding.txtNomeItem.setText(item.getNome());

        Locale portugal = Locale.forLanguageTag("pt-PT");

        NumberFormat formato =
                NumberFormat.getNumberInstance(portugal);

        binding.txtQuantidadeItem.setText(
                formato.format(item.getQuantidade())
        );

        binding.txtUnidadeItem.setText(
                item.getUnidade()
        );

        // A API devolve categoria_id, não o nome
        binding.txtCategoriaItem.setText(
                "ID " + item.getCategoriaId()
        );

        String validade = item.getValidade();

        if (validade == null || validade.isEmpty()) {

            binding.txtValidadeItem.setText(
                    "Sem validade"
            );

        } else {

            try {
                String dataFormatada =
                        LocalDate.parse(validade).format(
                                DateTimeFormatter.ofPattern(
                                        "dd/MM/yyyy",
                                        portugal
                                )
                        );

                binding.txtValidadeItem.setText(
                        dataFormatada
                );

            } catch (Exception e) {
                binding.txtValidadeItem.setText(validade);
            }
        }

        // Esconder a mensagem temporária
        binding.txtEstadoDetalhes.setVisibility(View.GONE);
    }

    @Override
    public void onItemCarregado(Item item) {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        mostrarItem(item);
    }

    @Override
    public void onErroItem(String mensagem) {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        binding.txtEstadoDetalhes.setText(mensagem);
    }
}