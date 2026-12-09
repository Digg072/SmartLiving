package com.example.smartlivingmobile.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.smartlivingmobile.ItemFormActivity;
import com.example.smartlivingmobile.databinding.FragmentDespensaBinding;

public class DespensaFragment extends Fragment {

    private FragmentDespensaBinding binding;

    public DespensaFragment() {
        // Construtor vazio obrigatório
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        binding = FragmentDespensaBinding.inflate(
                inflater, container, false
        );

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        // Preparar RecyclerView
        binding.recyclerItens.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        // Adicionar item
        binding.btnAdicionarItem.setOnClickListener(v -> {

            Intent intent = new Intent(
                    requireContext(),
                    ItemFormActivity.class
            );

            startActivity(intent);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}