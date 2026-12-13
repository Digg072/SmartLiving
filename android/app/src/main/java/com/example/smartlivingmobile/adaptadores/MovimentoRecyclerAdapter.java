package com.example.smartlivingmobile.adaptadores;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartlivingmobile.databinding.ItemListaMovimentoBinding;
import com.example.smartlivingmobile.modelo.Movimento;

import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;

public class MovimentoRecyclerAdapter
        extends RecyclerView.Adapter<
        MovimentoRecyclerAdapter.ItemViewHolder> {

    private final ArrayList<Movimento> movimentos;

    public MovimentoRecyclerAdapter(
            ArrayList<Movimento> movimentos) {

        this.movimentos = movimentos;
    }

    @NonNull
    @Override
    public ItemViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        ItemListaMovimentoBinding binding =
                ItemListaMovimentoBinding.inflate(
                        LayoutInflater.from(
                                parent.getContext()
                        ),
                        parent,
                        false
                );

        return new ItemViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ItemViewHolder holder,
            int position) {

        Movimento movimento = movimentos.get(position);

        holder.bind(movimento);
    }

    @Override
    public int getItemCount() {

        return movimentos.size();
    }

    public static class ItemViewHolder
            extends RecyclerView.ViewHolder {

        private final ItemListaMovimentoBinding binding;

        public ItemViewHolder(
                ItemListaMovimentoBinding binding) {

            super(binding.getRoot());

            this.binding = binding;
        }

        public void bind(Movimento movimento) {

            Locale portugal =
                    Locale.forLanguageTag("pt-PT");

            NumberFormat formato =
                    NumberFormat.getNumberInstance(portugal);

            double anterior =
                    movimento.getQuantidadeAnterior();

            double nova =
                    movimento.getQuantidadeNova();

            double diferenca =
                    nova - anterior;

            binding.txtNomeItem.setText(
                    movimento.getItemNome()
            );

            binding.txtQuantidade.setText(
                    "Quantidade: "
                            + formato.format(anterior)
                            + " → "
                            + formato.format(nova)
            );

            binding.txtUtilizador.setText(
                    "Alterado por "
                            + movimento.getUtilizadorNome()
            );

            if (diferenca > 0) {

                binding.txtDiferenca.setText(
                        "+" + formato.format(diferenca)
                );

                binding.txtDiferenca.setTextColor(
                        Color.parseColor("#218739")
                );

            } else if (diferenca < 0) {

                binding.txtDiferenca.setText(
                        formato.format(diferenca)
                );

                binding.txtDiferenca.setTextColor(
                        Color.parseColor("#C62828")
                );

            } else {

                binding.txtDiferenca.setText("0");

                binding.txtDiferenca.setTextColor(
                        Color.GRAY
                );
            }

            String data = movimento.getDataMovimento();

            try {

                LocalDateTime dataHora = LocalDateTime.parse(
                        data,
                        DateTimeFormatter.ofPattern(
                                "yyyy-MM-dd HH:mm:ss"
                        )
                );

                data = dataHora.format(
                        DateTimeFormatter.ofPattern(
                                "dd/MM/yyyy 'às' HH:mm",
                                portugal
                        )
                );

            } catch (Exception ignored) {
            }

            binding.txtDataMovimento.setText(data);
        }
    }
}