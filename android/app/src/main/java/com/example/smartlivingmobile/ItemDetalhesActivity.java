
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
import android.content.Intent;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;

import com.example.smartlivingmobile.listeners.AlterarItemListener;

public class ItemDetalhesActivity extends AppCompatActivity
        implements ItemListener, AlterarItemListener {

    public static final String EXTRA_ITEM_ID = "item_id";

    private ActivityItemDetalhesBinding binding;
    private int itemId;
    private boolean aEliminar = false;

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

        itemId = getIntent().getIntExtra(
                EXTRA_ITEM_ID,
                -1
        );

        binding.btnEditarItem.setOnClickListener(v -> {

            if (!SingletonGestorSmartLiving
                    .getInstance(this)
                    .podeAlterarDados()) {

                binding.btnEditarItem.setEnabled(false);

                binding.btnEliminarItem.setEnabled(false);

                return;
            }

            Intent intent = new Intent(
                    this,
                    ItemFormActivity.class
            );

            intent.putExtra(
                    ItemFormActivity.EXTRA_ITEM_ID,
                    itemId
            );

            startActivity(intent);
        });

        binding.btnEliminarItem.setOnClickListener(
                v -> confirmarEliminacao()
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
                SingletonGestorSmartLiving
                        .getInstance(this)
                        .getNomeCategoriaEmMemoria(
                                item.getCategoriaId()
                        )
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

        SingletonGestorSmartLiving gestor =
                SingletonGestorSmartLiving.getInstance(this);

        boolean podeAlterar =
                !aEliminar && gestor.podeAlterarDados();

        binding.btnEditarItem.setEnabled(podeAlterar);

        binding.btnEliminarItem.setEnabled(podeAlterar);

        if (gestor.estaOffline()) {

            binding.txtEstadoDetalhes.setText(
                    "Modo offline — Apenas consulta"
            );

            binding.txtEstadoDetalhes.setVisibility(
                    View.VISIBLE
            );
        }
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

    @Override
    protected void onResume() {

        super.onResume();

        if (binding == null || itemId <= 0) {
            return;
        }

        Item item = SingletonGestorSmartLiving
                .getInstance(this)
                .getItemEmMemoria(itemId);

        if (item != null) {

            mostrarItem(item);
        }
    }

    private void confirmarEliminacao() {

        if (!SingletonGestorSmartLiving
                .getInstance(this)
                .podeAlterarDados()) {

            binding.btnEditarItem.setEnabled(false);

            binding.btnEliminarItem.setEnabled(false);

            return;
        }

        if (aEliminar) {
            return;
        }

        String nome = binding.txtNomeItem
                .getText()
                .toString();

        new AlertDialog.Builder(this)

                .setTitle("Eliminar Item")

                .setMessage(
                        "Tens a certeza de que pretendes "
                                + "eliminar o item " + nome + "?"
                                + "\n\nO histórico de alterações "
                                + "de quantidade deste item "
                                + "também será eliminado."
                                + "\n\nEsta ação não pode ser desfeita."
                )

                .setPositiveButton(
                        "Eliminar",
                        (dialog, which) -> eliminarItem()
                )

                .setNegativeButton(
                        "Cancelar",
                        null
                )

                .show();
    }

    private void eliminarItem() {

        if (aEliminar) {
            return;
        }

        aEliminar = true;

        binding.btnEditarItem.setEnabled(false);

        binding.btnEliminarItem.setEnabled(false);

        binding.txtVoltar.setEnabled(false);

        binding.btnEliminarItem.setText("A eliminar...");

        SingletonGestorSmartLiving
                .getInstance(this)
                .eliminarItemAPI(
                        itemId,
                        this
                );
    }

    @Override
    public void onItemAlterado(String mensagem) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        aEliminar = false;

        Toast.makeText(
                this,
                mensagem,
                Toast.LENGTH_LONG
        ).show();

        finish();
    }

    @Override
    public void onErroAlterarItem(String mensagem) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        aEliminar = false;

        boolean podeAlterar =
                SingletonGestorSmartLiving
                        .getInstance(this)
                        .podeAlterarDados();

        binding.btnEditarItem.setEnabled(podeAlterar);

        binding.btnEliminarItem.setEnabled(podeAlterar);

        binding.txtVoltar.setEnabled(true);

        binding.btnEliminarItem.setText(
                R.string.detalhes_eliminar
        );

        Toast.makeText(
                this,
                mensagem,
                Toast.LENGTH_LONG
        ).show();
    }
}