package com.example.smartlivingmobile.adaptadores;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartlivingmobile.R;
import com.example.smartlivingmobile.databinding.ItemListaItemBinding;
import com.example.smartlivingmobile.modelo.Item;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;

public class ItemRecyclerAdapter
        extends RecyclerView.Adapter<ItemRecyclerAdapter.ItemViewHolder> {

    private final ArrayList<Item> itens;
    private final Map<Integer, String> categorias;
    private final boolean agruparPorCategoria;
    private final OnItemClickListener listener;

    private final Locale portugal =
            Locale.forLanguageTag("pt-PT");

    public interface OnItemClickListener {
        void onItemClick(Item item);
    }

    public ItemRecyclerAdapter(
            ArrayList<Item> itens,
            Map<Integer, String> categorias,
            boolean agruparPorCategoria,
            OnItemClickListener listener) {

        this.itens = itens;
        this.categorias = categorias;
        this.agruparPorCategoria = agruparPorCategoria;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ItemViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        ItemListaItemBinding binding =
                ItemListaItemBinding.inflate(
                        LayoutInflater.from(parent.getContext()),
                        parent,
                        false
                );

        return new ItemViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ItemViewHolder holder,
            int position) {

        holder.bind(itens.get(position), position);
    }

    @Override
    public int getItemCount() {
        return itens.size();
    }

    class ItemViewHolder extends RecyclerView.ViewHolder {

        private final ItemListaItemBinding binding;

        public ItemViewHolder(ItemListaItemBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(Item item, int position) {

            String nomeCategoria = categorias.getOrDefault(
                    item.getCategoriaId(),
                    "Sem categoria"
            );

            // Cabeçalho de categoria
            boolean novaCategoria =
                    position == 0 ||
                            itens.get(position - 1).getCategoriaId()
                                    != item.getCategoriaId();

            if (agruparPorCategoria && novaCategoria) {

                binding.txtTituloCategoria.setVisibility(
                        View.VISIBLE
                );

                binding.txtTituloCategoria.setText(
                        nomeCategoria
                );

            } else {

                binding.txtTituloCategoria.setVisibility(
                        View.GONE
                );
            }

            // Nome do produto
            binding.txtNomeItem.setText(
                    item.getNome()
            );

            // Quantidade formatada
            NumberFormat formato =
                    NumberFormat.getNumberInstance(portugal);

            int casasDecimais =
                    item.getUnidade().equals("un") ? 0 : 1;

            formato.setMinimumFractionDigits(casasDecimais);
            formato.setMaximumFractionDigits(casasDecimais);

            binding.txtQuantidadeItem.setText(
                    "Quantidade: "
                            + formato.format(item.getQuantidade())
                            + " "
                            + item.getUnidade()
            );

            // Categoria
            binding.txtCategoriaItem.setText(
                    "Categoria: " + nomeCategoria
            );

            // Validade
            String validade = item.getValidade();

            binding.txtAvisoValidade.setVisibility(View.GONE);

            if (validade == null || validade.isEmpty()) {

                binding.txtValidadeItem.setText(
                        "Validade: Sem validade"
                );

            } else {

                try {
                    LocalDate dataValidade =
                            LocalDate.parse(validade);

                    DateTimeFormatter formatoData =
                            DateTimeFormatter.ofPattern(
                                    "dd/MM/yyyy",
                                    portugal
                            );

                    binding.txtValidadeItem.setText(
                            "Validade: "
                                    + dataValidade.format(formatoData)
                    );

                    // Utilizar a data de Portugal
                    LocalDate hoje = LocalDate.now(
                            ZoneId.of("Europe/Lisbon")
                    );

                    if (dataValidade.isBefore(hoje)) {

                        mostrarAviso(
                                "Expirado",
                                R.color.sl_validade_expirada,
                                R.color.white
                        );

                    } else if (dataValidade.isEqual(hoje)) {

                        mostrarAviso(
                                "Expira hoje",
                                R.color.sl_validade_hoje,
                                R.color.white
                        );

                    } else if (!dataValidade.isAfter(
                            hoje.plusDays(3))) {

                        mostrarAviso(
                                "Expira em breve",
                                R.color.sl_validade_breve,
                                R.color.sl_text
                        );
                    }

                } catch (Exception e) {

                    // Manter a data original se não for válida
                    binding.txtValidadeItem.setText(
                            "Validade: " + validade
                    );
                }
            }

            // Abrir os detalhes
            binding.cartaoItem.setOnClickListener(
                    v -> listener.onItemClick(item)
            );
        }

        private void mostrarAviso(
                String mensagem,
                int corFundo,
                int corTexto) {

            binding.txtAvisoValidade.setText(mensagem);

            int fundo = ContextCompat.getColor(
                    binding.getRoot().getContext(),
                    corFundo
            );

            int texto = ContextCompat.getColor(
                    binding.getRoot().getContext(),
                    corTexto
            );

            binding.txtAvisoValidade.setBackgroundTintList(
                    ColorStateList.valueOf(fundo)
            );

            binding.txtAvisoValidade.setTextColor(texto);

            binding.txtAvisoValidade.setVisibility(
                    View.VISIBLE
            );
        }
    }
}