package com.example.smartlivingmobile.adaptadores;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartlivingmobile.databinding.ItemListaMembroBinding;
import com.example.smartlivingmobile.modelo.Membro;

import java.util.ArrayList;

public class MembroRecyclerAdapter extends
        RecyclerView.Adapter<MembroRecyclerAdapter.ItemViewHolder> {

    private final ArrayList<Membro> membros;

    private final boolean gestor;

    private final OnRemoverMembroListener listener;

    public interface OnRemoverMembroListener {

        void onRemoverMembro(Membro membro);
    }

    public MembroRecyclerAdapter(
            ArrayList<Membro> membros,
            boolean gestor,
            OnRemoverMembroListener listener) {

        this.membros = membros;
        this.gestor = gestor;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ItemViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        ItemListaMembroBinding binding =
                ItemListaMembroBinding.inflate(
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

        holder.bind(membros.get(position));
    }

    @Override
    public int getItemCount() {

        return membros.size();
    }

    public class ItemViewHolder extends RecyclerView.ViewHolder {

        private final ItemListaMembroBinding binding;

        public ItemViewHolder(
                ItemListaMembroBinding binding) {

            super(binding.getRoot());

            this.binding = binding;
        }

        public void bind(Membro membro) {

            binding.txtUsername.setText(
                    membro.getUsername()
            );

            binding.txtNomeMembro.setText(
                    membro.getNome()
            );

            binding.txtPapelMembro.setText(
                    membro.eGestor()
                            ? "Gestor"
                            : "Membro"
            );

            binding.txtPapelMembro.setTextColor(
                    membro.eGestor()
                            ? Color.parseColor("#218739")
                            : Color.GRAY
            );

            boolean podeRemover =
                    gestor && !membro.eGestor();

            binding.btnRemoverMembro.setVisibility(
                    podeRemover ? View.VISIBLE : View.GONE
            );

            binding.btnRemoverMembro.setOnClickListener(v -> {

                if (podeRemover && listener != null) {

                    listener.onRemoverMembro(membro);
                }
            });
        }
    }
}