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

import com.example.smartlivingmobile.AgregadoFormActivity;
import com.example.smartlivingmobile.databinding.FragmentAgregadoBinding;

public class AgregadoFragment extends Fragment {

    private FragmentAgregadoBinding binding;

    public AgregadoFragment() {
        // Construtor vazio obrigatório
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        binding = FragmentAgregadoBinding.inflate(
                inflater, container, false
        );

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        // Preparar RecyclerView dos membros
        binding.recyclerMembros.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        // Botão Criar Agregado
        binding.btnCriarAgregado.setOnClickListener(v -> {

            Intent intent = new Intent(
                    requireContext(),
                    AgregadoFormActivity.class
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
