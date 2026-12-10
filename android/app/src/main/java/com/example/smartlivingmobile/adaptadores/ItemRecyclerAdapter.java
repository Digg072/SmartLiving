package com.example.smartlivingmobile.adaptadores;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartlivingmobile.databinding.ItemListaItemBinding;
import com.example.smartlivingmobile.modelo.Item;

import java.util.ArrayList;

public class ItemRecyclerAdapter
        extends RecyclerView.Adapter<ItemRecyclerAdapter.ItemViewHolder> {

    private final ArrayList<Item> itens;
    private final OnItemClickListener listener;

    // Listener para selecionar um item
    public interface OnItemClickListener {
        void onItemClick(Item item);
    }

    public ItemRecyclerAdapter(
            ArrayList<Item> itens,
            OnItemClickListener listener) {

        this.itens = itens;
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

        Item item = itens.get(position);

        holder.bind(item);
    }

    @Override
    public int getItemCount() {
        return itens.size();
    }

    // ViewHolder
    class ItemViewHolder extends RecyclerView.ViewHolder {

        private final ItemListaItemBinding binding;

        public ItemViewHolder(ItemListaItemBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(Item item) {

            binding.txtNomeItem.setText(
                    item.getNome()
            );

            binding.txtQuantidadeItem.setText(
                    "Quantidade: "
                            + item.getQuantidade()
                            + " "
                            + item.getUnidade()
            );

            String validade = item.getValidade();

            binding.txtValidadeItem.setText(
                    validade == null || validade.isEmpty()
                            ? "Validade: Sem validade"
                            : "Validade: " + validade
            );

            // Abrir os detalhes do item selecionado
            binding.getRoot().setOnClickListener(v -> {
                listener.onItemClick(item);
            });
        }
    }
}